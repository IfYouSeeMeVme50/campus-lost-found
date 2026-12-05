package com.campus.lostfound.controller;

import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.MatchResult;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.mapper.MatchResultMapper;
import com.campus.lostfound.service.MatchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;
    private final MatchResultMapper matchResultMapper;
    private final LostItemMapper lostItemMapper;
    private final FoundItemMapper foundItemMapper;

    @GetMapping("/lost/{lostId}")
    public ApiResponse<List<MatchResult>> forLost(@PathVariable Long lostId) {
        return ApiResponse.ok(matchService.listForLost(lostId));
    }

    @GetMapping("/found/{foundId}")
    public ApiResponse<List<MatchResult>> forFound(@PathVariable Long foundId) {
        return ApiResponse.ok(matchService.listForFound(foundId));
    }

    @PostMapping("/run")
    public ApiResponse<Map<String, Object>> run(@RequestBody Dtos.MatchRunReq req) {
        CurrentUser.id();
        Map<String, Object> result = new LinkedHashMap<>();
        if (req.lostItemId() != null) {
            result.put("lost", matchService.runForLost(req.lostItemId()));
        }
        if (req.foundItemId() != null) {
            result.put("found", matchService.runForFound(req.foundItemId()));
        }
        if (result.isEmpty()) {
            throw new BizException("请提供 lostItemId 或 foundItemId");
        }
        return ApiResponse.ok(result);
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<MatchResult> updateStatus(@PathVariable Long id,
                                                 @Valid @RequestBody Dtos.StatusReq req) {
        MatchResult match = matchResultMapper.selectById(id);
        if (match == null) {
            throw new BizException(404, "匹配记录不存在");
        }
        LostItem lost = lostItemMapper.selectById(match.getLostItemId());
        FoundItem found = foundItemMapper.selectById(match.getFoundItemId());
        Long userId = CurrentUser.id();
        boolean participant = (lost != null && Objects.equals(lost.getUserId(), userId))
                || (found != null && Objects.equals(found.getUserId(), userId));
        if (!participant && !CurrentUser.isAdmin()) {
            throw new BizException(403, "只有匹配双方可以操作");
        }
        if (!List.of("PENDING", "CONFIRMED", "REJECTED").contains(req.status())) {
            throw new BizException("不支持的状态");
        }
        match.setStatus(req.status());
        match.setUpdatedAt(LocalDateTime.now());
        matchResultMapper.updateById(match);
        return ApiResponse.ok(match);
    }
}
