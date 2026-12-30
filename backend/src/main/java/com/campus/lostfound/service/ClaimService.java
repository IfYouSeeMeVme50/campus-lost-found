package com.campus.lostfound.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.Claim;
import com.campus.lostfound.entity.ClaimAttachment;
import com.campus.lostfound.entity.ClaimReview;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.MatchResult;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.mapper.ClaimAttachmentMapper;
import com.campus.lostfound.mapper.ClaimMapper;
import com.campus.lostfound.mapper.ClaimReviewMapper;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.mapper.MatchResultMapper;
import com.campus.lostfound.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ClaimService {

    private final ClaimMapper claimMapper;
    private final ClaimReviewMapper reviewMapper;
    private final ClaimAttachmentMapper attachmentMapper;
    private final FoundItemMapper foundItemMapper;
    private final LostItemMapper lostItemMapper;
    private final MatchResultMapper matchResultMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    public Claim create(Long userId, Dtos.ClaimReq req) {
        FoundItem found = foundItemMapper.selectById(req.foundItemId());
        if (found == null) {
            throw new BizException(404, "拾得记录不存在");
        }
        if (Objects.equals(found.getUserId(), userId)) {
            throw new BizException("不能认领自己拾得的物品");
        }
        if (!"OPEN".equals(found.getStatus())) {
            throw new BizException("该拾得物已认领、已交接或已关闭，无法继续申请");
        }
        if (req.lostItemId() != null) {
            LostItem lost = lostItemMapper.selectById(req.lostItemId());
            if (lost == null || !Objects.equals(lost.getUserId(), userId)) {
                throw new BizException(403, "只能关联自己发布的失物记录");
            }
        }
        List<String> evidence = normalizeEvidence(req.evidenceImages());
        Long duplicated = claimMapper.selectCount(Wrappers.<Claim>lambdaQuery()
                .eq(Claim::getFoundItemId, req.foundItemId())
                .eq(Claim::getClaimantId, userId)
                .in(Claim::getStatus, List.of("PENDING", "APPROVED", "COMPLETED")));
        if (duplicated != null && duplicated > 0) {
            throw new BizException("你已提交过该物品的认领申请，请勿重复提交");
        }
        Claim claim = new Claim();
        claim.setFoundItemId(req.foundItemId());
        claim.setLostItemId(req.lostItemId());
        claim.setClaimantId(userId);
        claim.setMatchId(req.matchId());
        claim.setMessage(req.message());
        claim.setStatus("PENDING");
        claimMapper.insert(claim);
        for (int i = 0; i < evidence.size(); i++) {
            ClaimAttachment attachment = new ClaimAttachment();
            attachment.setClaimId(claim.getId());
            attachment.setUrl(evidence.get(i));
            attachment.setSortOrder(i);
            attachmentMapper.insert(attachment);
        }
        notificationService.push(found.getUserId(), "CLAIM", "收到新的认领申请",
                "有人认领你拾得的「" + found.getTitle() + "」，请及时审核", claim.getId());
        return claim;
    }

    private List<String> normalizeEvidence(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        if (raw.size() > 3) {
            throw new BizException("最多上传 3 张凭证图片");
        }
        List<String> result = new ArrayList<>();
        for (String url : raw) {
            if (url == null || url.isBlank()) {
                continue;
            }
            String trimmed = url.trim();
            if (!trimmed.matches("^/uploads/[A-Za-z0-9/_-]+\\.(?i:jpg|jpeg|png|gif|webp|bmp)$")) {
                throw new BizException("凭证图片地址不合法，请重新上传");
            }
            if (!result.contains(trimmed)) {
                result.add(trimmed);
            }
        }
        return result;
    }

    public List<Map<String, Object>> mine(Long userId) {
        return enrich(claimMapper.selectList(Wrappers.<Claim>lambdaQuery()
                .eq(Claim::getClaimantId, userId)
                .orderByDesc(Claim::getId)));
    }

    public List<Map<String, Object>> received(Long userId, boolean admin) {
        List<Claim> claims;
        if (admin) {
            claims = claimMapper.selectList(Wrappers.<Claim>lambdaQuery().orderByDesc(Claim::getId));
        } else {
            List<Long> foundIds = foundItemMapper.selectList(Wrappers.<FoundItem>lambdaQuery()
                            .eq(FoundItem::getUserId, userId))
                    .stream().map(FoundItem::getId).toList();
            if (foundIds.isEmpty()) {
                return List.of();
            }
            claims = claimMapper.selectList(Wrappers.<Claim>lambdaQuery()
                    .in(Claim::getFoundItemId, foundIds)
                    .orderByDesc(Claim::getId));
        }
        return enrich(claims);
    }

    public Map<String, Object> review(Long claimId, Long reviewerId, Dtos.ReviewReq req) {
        Claim claim = claimMapper.selectById(claimId);
        if (claim == null) {
            throw new BizException(404, "认领申请不存在");
        }
        FoundItem found = foundItemMapper.selectById(claim.getFoundItemId());
        if (found == null) {
            throw new BizException(404, "拾得记录不存在");
        }
        boolean admin = CurrentUser.isAdmin();
        if (!admin && !Objects.equals(found.getUserId(), reviewerId)) {
            throw new BizException(403, "只有拾得者或管理员可以审核");
        }
        if (!"PENDING".equals(claim.getStatus())) {
            throw new BizException("该申请已处理");
        }
        String result = req.result().toUpperCase();
        if (!"APPROVED".equals(result) && !"REJECTED".equals(result)) {
            throw new BizException("审核结果只能是 APPROVED 或 REJECTED");
        }
        if ("APPROVED".equals(result) && !"OPEN".equals(found.getStatus())) {
            throw new BizException("拾得物当前状态不允许通过认领，可能已被认领或关闭");
        }
        ClaimReview review = new ClaimReview();
        review.setClaimId(claimId);
        review.setReviewerId(reviewerId);
        review.setResult(result);
        review.setComment(req.comment());
        reviewMapper.insert(review);

        LocalDateTime now = LocalDateTime.now();
        claim.setStatus(result);
        claim.setUpdatedAt(now);
        claimMapper.updateById(claim);

        if ("APPROVED".equals(result)) {
            closeOtherPendingClaims(claim, reviewerId, found.getTitle(), now);
            found.setStatus("CLAIMED");
            found.setUpdatedAt(now);
            foundItemMapper.updateById(found);
            if (claim.getLostItemId() != null) {
                LostItem lost = lostItemMapper.selectById(claim.getLostItemId());
                if (lost != null) {
                    lost.setStatus("MATCHED");
                    lost.setUpdatedAt(LocalDateTime.now());
                    lostItemMapper.updateById(lost);
                }
            }
            if (claim.getMatchId() != null) {
                MatchResult match = matchResultMapper.selectById(claim.getMatchId());
                if (match != null) {
                    match.setStatus("CONFIRMED");
                    match.setUpdatedAt(LocalDateTime.now());
                    matchResultMapper.updateById(match);
                }
            }
        }
        notificationService.push(claim.getClaimantId(), "CLAIM_REVIEW",
                "认领申请" + ("APPROVED".equals(result) ? "已通过" : "被驳回"),
                "你认领「" + found.getTitle() + "」的申请" +
                        ("APPROVED".equals(result) ? "已通过，可预约交接" : "被驳回：" + nullToEmpty(req.comment())),
                claimId);
        return enrichOne(claim);
    }

    private void closeOtherPendingClaims(Claim approved, Long reviewerId, String itemTitle, LocalDateTime now) {
        List<Claim> others = claimMapper.selectList(Wrappers.<Claim>lambdaQuery()
                .eq(Claim::getFoundItemId, approved.getFoundItemId())
                .eq(Claim::getStatus, "PENDING")
                .ne(Claim::getId, approved.getId()));
        if (others == null || others.isEmpty()) {
            return;
        }
        for (Claim other : others) {
            other.setStatus("REJECTED");
            other.setUpdatedAt(now);
            claimMapper.updateById(other);

            ClaimReview autoReview = new ClaimReview();
            autoReview.setClaimId(other.getId());
            autoReview.setReviewerId(reviewerId);
            autoReview.setResult("REJECTED");
            autoReview.setComment("物品已通过其他认领申请，系统自动关闭");
            reviewMapper.insert(autoReview);

            notificationService.push(other.getClaimantId(), "CLAIM_REVIEW", "认领申请已关闭",
                    "你认领「" + itemTitle + "」的申请已关闭：物品已通过其他认领申请", other.getId());
        }
    }

    private List<Map<String, Object>> enrich(List<Claim> claims) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Claim claim : claims) {
            list.add(enrichOne(claim));
        }
        return list;
    }

    private Map<String, Object> enrichOne(Claim claim) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("claim", claim);
        map.put("foundItem", foundItemMapper.selectById(claim.getFoundItemId()));
        map.put("lostItem", claim.getLostItemId() == null ? null : lostItemMapper.selectById(claim.getLostItemId()));
        User claimant = userMapper.selectById(claim.getClaimantId());
        map.put("claimant", claimant);
        List<String> evidence = new ArrayList<>();
        List<ClaimAttachment> attachments = attachmentMapper.selectList(Wrappers.<ClaimAttachment>lambdaQuery()
                .eq(ClaimAttachment::getClaimId, claim.getId())
                .orderByAsc(ClaimAttachment::getSortOrder)
                .orderByAsc(ClaimAttachment::getId));
        if (attachments != null) {
            for (ClaimAttachment attachment : attachments) {
                evidence.add(attachment.getUrl());
            }
        }
        map.put("evidence", evidence);
        return map;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
