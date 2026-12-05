package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.entity.CampusVerification;
import com.campus.lostfound.entity.Dispute;
import com.campus.lostfound.entity.Report;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.mapper.CampusVerificationMapper;
import com.campus.lostfound.mapper.DisputeMapper;
import com.campus.lostfound.mapper.ReportMapper;
import com.campus.lostfound.mapper.UserMapper;
import com.campus.lostfound.service.ClaimService;
import com.campus.lostfound.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserMapper userMapper;
    private final CampusVerificationMapper verificationMapper;
    private final ReportMapper reportMapper;
    private final DisputeMapper disputeMapper;
    private final ClaimService claimService;
    private final NotificationService notificationService;

    @GetMapping("/users")
    public ApiResponse<List<User>> users() {
        CurrentUser.requireAdmin();
        return ApiResponse.ok(userMapper.selectList(Wrappers.<User>lambdaQuery().orderByDesc(User::getId)));
    }

    @GetMapping("/verifications")
    public ApiResponse<List<CampusVerification>> verifications(
            @RequestParam(required = false) String status) {
        CurrentUser.requireAdmin();
        return ApiResponse.ok(verificationMapper.selectList(Wrappers.<CampusVerification>lambdaQuery()
                .eq(status != null && !status.isBlank(), CampusVerification::getStatus, status)
                .orderByDesc(CampusVerification::getId)));
    }

    @PatchMapping("/verifications/{id}")
    public ApiResponse<CampusVerification> reviewVerification(@PathVariable Long id,
                                                              @RequestBody Map<String, String> body) {
        CurrentUser.requireAdmin();
        CampusVerification verification = verificationMapper.selectById(id);
        if (verification == null) {
            throw new BizException(404, "认证记录不存在");
        }
        String status = body.getOrDefault("status", "").toUpperCase();
        if (!List.of("APPROVED", "REJECTED").contains(status)) {
            throw new BizException("状态只能是 APPROVED 或 REJECTED");
        }
        verification.setStatus(status);
        verification.setRemark(body.get("remark"));
        verification.setUpdatedAt(LocalDateTime.now());
        verificationMapper.updateById(verification);
        notificationService.push(verification.getUserId(), "VERIFY",
                "校园身份认证" + ("APPROVED".equals(status) ? "已通过" : "被驳回"),
                "APPROVED".equals(status) ? "你的校园身份认证已通过" : "认证被驳回：" + body.getOrDefault("remark", ""),
                verification.getId());
        return ApiResponse.ok(verification);
    }

    @GetMapping("/claims")
    public ApiResponse<List<Map<String, Object>>> claims(@RequestParam(required = false) String status) {
        CurrentUser.requireAdmin();
        List<Map<String, Object>> rows = claimService.received(CurrentUser.id(), true);
        if (status == null || status.isBlank()) {
            return ApiResponse.ok(rows);
        }
        return ApiResponse.ok(rows.stream()
                .filter(row -> {
                    Object claim = row.get("claim");
                    return claim instanceof com.campus.lostfound.entity.Claim c && status.equals(c.getStatus());
                })
                .toList());
    }

    @GetMapping("/reports")
    public ApiResponse<List<Report>> reports(@RequestParam(required = false) String status) {
        CurrentUser.requireAdmin();
        return ApiResponse.ok(reportMapper.selectList(Wrappers.<Report>lambdaQuery()
                .eq(status != null && !status.isBlank(), Report::getStatus, status)
                .orderByDesc(Report::getId)));
    }

    @PatchMapping("/reports/{id}")
    public ApiResponse<Report> handleReport(@PathVariable Long id, @RequestBody Map<String, String> body) {
        CurrentUser.requireAdmin();
        Report report = reportMapper.selectById(id);
        if (report == null) {
            throw new BizException(404, "举报不存在");
        }
        String status = body.getOrDefault("status", "HANDLED").toUpperCase();
        if (!List.of("HANDLED", "REJECTED").contains(status)) {
            throw new BizException("状态只能是 HANDLED 或 REJECTED");
        }
        report.setStatus(status);
        report.setHandlerId(CurrentUser.id());
        report.setHandleRemark(body.get("handleRemark"));
        report.setUpdatedAt(LocalDateTime.now());
        reportMapper.updateById(report);
        notificationService.push(report.getReporterId(), "REPORT",
                "举报处理完成", "你的举报已处理：" + status, report.getId());
        return ApiResponse.ok(report);
    }

    @GetMapping("/disputes")
    public ApiResponse<List<Dispute>> disputes(@RequestParam(required = false) String status) {
        CurrentUser.requireAdmin();
        return ApiResponse.ok(disputeMapper.selectList(Wrappers.<Dispute>lambdaQuery()
                .eq(status != null && !status.isBlank(), Dispute::getStatus, status)
                .orderByDesc(Dispute::getId)));
    }

    @PatchMapping("/disputes/{id}")
    public ApiResponse<Dispute> handleDispute(@PathVariable Long id, @RequestBody Map<String, String> body) {
        CurrentUser.requireAdmin();
        Dispute dispute = disputeMapper.selectById(id);
        if (dispute == null) {
            throw new BizException(404, "争议不存在");
        }
        String status = body.getOrDefault("status", "RESOLVED").toUpperCase();
        if (!List.of("PROCESSING", "RESOLVED", "REJECTED").contains(status)) {
            throw new BizException("不支持的争议状态");
        }
        dispute.setStatus(status);
        dispute.setResult(body.get("result"));
        dispute.setUpdatedAt(LocalDateTime.now());
        disputeMapper.updateById(dispute);
        notificationService.push(dispute.getInitiatorId(), "DISPUTE",
                "争议处理更新", "你的争议已更新为：" + status, dispute.getId());
        return ApiResponse.ok(dispute);
    }
}
