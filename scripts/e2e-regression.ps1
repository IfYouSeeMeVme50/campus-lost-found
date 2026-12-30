# API-level end-to-end regression for the campus lost-and-found core loop.
# Covers: publish -> match (image features) -> private question lock -> claim with evidence
#         -> duplicate/unauthorized/auto-close rules -> appointment -> handover consistency.
# Usage: powershell -ExecutionPolicy Bypass -File scripts\e2e-regression.ps1
# Note: writes test data into the currently running backend database.
$ErrorActionPreference = 'Stop'
$base = if ($env:E2E_BASE_URL) { $env:E2E_BASE_URL.TrimEnd('/') } else { 'http://localhost:8080/api' }
$script:passed = 0

function Call($method, $path, $body, $token) {
  $headers = @{}
  if ($token) { $headers['Authorization'] = "Bearer $token" }
  $params = @{ Uri = "$base$path"; Method = $method; Headers = $headers; TimeoutSec = 30 }
  if ($null -ne $body) {
    $params['Body'] = [Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json -Depth 8 -Compress))
    $params['ContentType'] = 'application/json; charset=utf-8'
  }
  return Invoke-RestMethod @params
}

function Login($username, $password) {
  $r = Call 'POST' '/auth/login' @{ username = $username; password = $password } $null
  if ($r.code -ne 0) { throw "Login failed for $username : $($r.message)" }
  return $r.data
}

function Check($condition, $name) {
  if ($condition) {
    $script:passed++
    Write-Host "PASS  $name"
  } else {
    throw "FAIL  $name"
  }
}

function Upload($filePath, $token) {
  $out = Join-Path $env:TEMP ("e2e-upload-" + [guid]::NewGuid().ToString('N') + ".json")
  & curl.exe -sS -H "Authorization: Bearer $token" -F "file=@$filePath" "$base/upload" -o $out
  if ($LASTEXITCODE -ne 0) { throw "curl upload failed" }
  $raw = Get-Content $out -Raw -Encoding UTF8
  Remove-Item $out -Force -ErrorAction SilentlyContinue
  $json = $raw | ConvertFrom-Json
  if ($json.code -ne 0) { throw "Upload rejected: $($json.message)" }
  return $json.data
}

$stamp = Get-Date -Format 'MMddHHmmss'
$s1 = Login '20230001' '123456'
$s2 = Login '20230002' '123456'
$tempUsername = "e2e$stamp"
$reg = Call 'POST' '/auth/register' @{ username = $tempUsername; password = '123456'; nickname = 'E2E User' } $null
Check ($reg.code -eq 0) "register temporary third user"
$s3 = Login $tempUsername '123456'

# 1. Prepare local images and upload
Add-Type -AssemblyName System.Drawing
function New-TestImage($path, $color) {
  $bmp = New-Object System.Drawing.Bitmap 160, 120
  $g = [System.Drawing.Graphics]::FromImage($bmp)
  $g.Clear($color)
  $g.FillRectangle([System.Drawing.Brushes]::White, 12, 12, 64, 44)
  $g.FillEllipse([System.Drawing.Brushes]::Gold, 70, 48, 62, 52)
  $g.Dispose()
  $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
  $bmp.Dispose()
}
$itemPng = Join-Path $env:TEMP "e2e-item-$stamp.png"
$proofPng = Join-Path $env:TEMP "e2e-proof-$stamp.png"
New-TestImage $itemPng ([System.Drawing.Color]::FromArgb(40, 80, 140))
New-TestImage $proofPng ([System.Drawing.Color]::FromArgb(120, 60, 40))
$itemUpload = Upload $itemPng $s1.token
$proofUpload = Upload $proofPng $s1.token
Check ($itemUpload.url -like '/uploads/*') "item image uploaded and URL returned"
Check ($itemUpload.phash -and $itemUpload.phash.Length -eq 16) "upload returns 16-hex pHash"
Check ($proofUpload.url -like '/uploads/*') "evidence image uploaded"

# 2. Publish lost and found items with the same image
$now = Get-Date -Format 'yyyy-MM-ddTHH:mm:ss'
$lost = Call 'POST' '/lost' @{ categoryId = 1; locationId = 1; title = "E2E Lost Card $stamp"; description = 'E2E regression lost item'; time = $now; images = @($itemUpload.url) } $s1.token
Check ($lost.code -eq 0) "create lost item"
$found = Call 'POST' '/found' @{ categoryId = 1; locationId = 1; title = "E2E Found Card $stamp"; description = 'E2E regression found item'; time = $now; contact = 'Library desk'; images = @($itemUpload.url) } $s2.token
Check ($found.code -eq 0) "create found item"
$lostId = $lost.data.id
$foundId = $found.data.id

# 3. Matching uses pHash + color features
$matches = Call 'GET' "/matches/lost/$lostId" $null $s1.token
$hit = @($matches.data | Where-Object { $_.foundItemId -eq $foundId }) | Select-Object -First 1
Check ($null -ne $hit) "new found item appears in lost-item matches"
Check ($hit.imageScore -gt 0.95) "same image yields imageScore > 0.95 (actual $($hit.imageScore))"
$matchId = $hit.id

# 4. Private question failure lockout
$q = Call 'POST' '/questions' @{ itemType = 'FOUND'; itemId = $foundId; question = 'E2E private question?'; answer = 'e2e-secret-2026'; maxAttempts = 3 } $s2.token
Check ($q.code -eq 0) "owner creates private question"
$qid = $q.data.id
for ($i = 1; $i -le 3; $i++) {
  $a = Call 'POST' "/questions/$qid/answer" @{ answer = 'wrong-answer' } $s1.token
  Check ($a.code -eq 0 -and $a.data.correct -eq $false) "wrong answer #$i rejected"
}
$lockedTry = Call 'POST' "/questions/$qid/answer" @{ answer = 'e2e-secret-2026' } $s1.token
Check ($lockedTry.code -eq 429) "correct answer rejected with code 429 while locked"

# 5. Claim creation, evidence validation, duplicate and permission rules
$badUrl = Call 'POST' '/claims' @{ foundItemId = $foundId; message = 'bad evidence'; evidenceImages = @('http://evil.example/x.png') } $s3.token
Check ($badUrl.code -ne 0) "external evidence URL rejected"
$tooMany = Call 'POST' '/claims' @{ foundItemId = $foundId; message = 'too many'; evidenceImages = @('/uploads/202612/a.png', '/uploads/202612/b.png', '/uploads/202612/c.png', '/uploads/202612/d.png') } $s3.token
Check ($tooMany.code -ne 0) "more than 3 evidence images rejected"

$claim = Call 'POST' '/claims' @{ foundItemId = $foundId; lostItemId = $lostId; matchId = $matchId; message = 'E2E claim with proof'; evidenceImages = @($proofUpload.url) } $s1.token
Check ($claim.code -eq 0 -and $claim.data.id -gt 0) "claim created with evidence"
$claimId = $claim.data.id

$dup = Call 'POST' '/claims' @{ foundItemId = $foundId; message = 'duplicate claim' } $s1.token
Check ($dup.code -ne 0) "duplicate pending claim rejected"

$mine = Call 'GET' '/claims/mine' $null $s1.token
$mineRow = @($mine.data | Where-Object { $_.claim.id -eq $claimId }) | Select-Object -First 1
Check ($null -ne $mineRow -and @($mineRow.evidence) -contains $proofUpload.url) "claim list returns evidence URL"

$unauth = Call 'POST' "/claims/$claimId/review" @{ result = 'APPROVED'; comment = 'self approve' } $s1.token
Check ($unauth.code -eq 403) "claimant cannot review own claim"

$otherClaim = Call 'POST' '/claims' @{ foundItemId = $foundId; message = 'competing claim' } $s3.token
Check ($otherClaim.code -eq 0) "third user creates competing pending claim"
$otherClaimId = $otherClaim.data.id

$approve = Call 'POST' "/claims/$claimId/review" @{ result = 'APPROVED'; comment = 'proof matches' } $s2.token
Check ($approve.code -eq 0 -and $approve.data.claim.status -eq 'APPROVED') "owner approves claim"

$s3Mine = Call 'GET' '/claims/mine' $null $s3.token
$otherRow = @($s3Mine.data | Where-Object { $_.claim.id -eq $otherClaimId }) | Select-Object -First 1
Check ($otherRow.claim.status -eq 'REJECTED') "other pending claims auto-closed after approval"

$foundAfterApprove = Call 'GET' "/found/$foundId" $null $null
Check ($foundAfterApprove.data.item.status -eq 'CLAIMED') "found item becomes CLAIMED after approval"
$lostAfterApprove = Call 'GET' "/lost/$lostId" $null $null
Check ($lostAfterApprove.data.item.status -eq 'MATCHED') "linked lost item becomes MATCHED after approval"

$reviewAgain = Call 'POST' "/claims/$claimId/review" @{ result = 'APPROVED'; comment = 'again' } $s2.token
Check ($reviewAgain.code -ne 0) "processed claim cannot be reviewed again"

$claimClosedItem = Call 'POST' '/claims' @{ foundItemId = $foundId; message = 'late claim' } $s3.token
Check ($claimClosedItem.code -ne 0) "new claim on CLAIMED item rejected"

# 6. Appointment lifecycle and handover state consistency
$future = (Get-Date).AddDays(1).ToString('yyyy-MM-ddTHH:mm:ss')
$appt = Call 'POST' '/appointments' @{ claimId = $claimId; locationId = 1; appointTime = $future; remark = 'E2E appointment 1' } $s1.token
Check ($appt.code -eq 0) "claimant creates appointment"
$apptId = $appt.data.id
$code1 = $appt.data.handoverCode

$dupAppt = Call 'POST' '/appointments' @{ claimId = $claimId; locationId = 1; appointTime = $future; remark = 'duplicate' } $s2.token
Check ($dupAppt.code -ne 0) "duplicate active appointment rejected"

$cancel = Call 'PATCH' "/appointments/$apptId/status" @{ status = 'CANCELED' } $s1.token
Check ($cancel.code -eq 0 -and $cancel.data.status -eq 'CANCELED') "appointment canceled"

$restore = Call 'PATCH' "/appointments/$apptId/status" @{ status = 'CONFIRMED' } $s2.token
Check ($restore.code -ne 0) "canceled appointment cannot be restored"

$handoverCanceled = Call 'POST' "/appointments/$apptId/handover" @{ code = $code1 } $s1.token
Check ($handoverCanceled.code -ne 0) "handover on canceled appointment rejected"

$appt2 = Call 'POST' '/appointments' @{ claimId = $claimId; locationId = 1; appointTime = $future; remark = 'E2E appointment 2' } $s2.token
Check ($appt2.code -eq 0) "new appointment allowed after cancellation"
$appt2Id = $appt2.data.id
$code2 = $appt2.data.handoverCode
$wrongCode = if ($code2 -eq '000000') { '111111' } else { '000000' }

$wrongHandover = Call 'POST' "/appointments/$appt2Id/handover" @{ code = $wrongCode } $s1.token
Check ($wrongHandover.code -ne 0) "wrong handover code rejected"
$foundStillClaimed = Call 'GET' "/found/$foundId" $null $null
Check ($foundStillClaimed.data.item.status -eq 'CLAIMED') "found item unchanged after wrong handover code"

$handover = Call 'POST' "/appointments/$appt2Id/handover" @{ code = $code2 } $s1.token
Check ($handover.code -eq 0 -and $handover.data.appointment.status -eq 'DONE') "correct handover code completes appointment"

$claimAfter = Call 'GET' '/claims/mine' $null $s1.token
$claimFinal = @($claimAfter.data | Where-Object { $_.claim.id -eq $claimId }) | Select-Object -First 1
Check ($claimFinal.claim.status -eq 'COMPLETED') "claim becomes COMPLETED after handover"
$foundFinal = Call 'GET' "/found/$foundId" $null $null
Check ($foundFinal.data.item.status -eq 'HANDED') "found item becomes HANDED after handover"
$lostFinal = Call 'GET' "/lost/$lostId" $null $null
Check ($lostFinal.data.item.status -eq 'CLAIMED') "lost item becomes CLAIMED after handover"

$updateDone = Call 'PATCH' "/appointments/$appt2Id/status" @{ status = 'CONFIRMED' } $s1.token
Check ($updateDone.code -ne 0) "completed appointment cannot change status"
$handoverAgain = Call 'POST' "/appointments/$appt2Id/handover" @{ code = $code2 } $s1.token
Check ($handoverAgain.code -ne 0) "completed appointment cannot handover again"

Remove-Item $itemPng, $proofPng -Force -ErrorAction SilentlyContinue
Write-Host ""
Write-Host "ALL PASSED ($($script:passed) checks)"
