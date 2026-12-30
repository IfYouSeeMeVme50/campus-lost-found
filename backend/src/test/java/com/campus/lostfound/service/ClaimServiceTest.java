package com.campus.lostfound.service;

import com.campus.lostfound.common.BizException;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.Claim;
import com.campus.lostfound.entity.ClaimReview;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.MatchResult;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.mapper.ClaimMapper;
import com.campus.lostfound.mapper.ClaimReviewMapper;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.mapper.MatchResultMapper;
import com.campus.lostfound.mapper.UserMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

    @Mock
    private ClaimMapper claimMapper;
    @Mock
    private ClaimReviewMapper reviewMapper;
    @Mock
    private FoundItemMapper foundItemMapper;
    @Mock
    private LostItemMapper lostItemMapper;
    @Mock
    private MatchResultMapper matchResultMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ClaimService claimService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private Claim claim(Long id, String status) {
        Claim claim = new Claim();
        claim.setId(id);
        claim.setFoundItemId(1L);
        claim.setLostItemId(2L);
        claim.setClaimantId(2L);
        claim.setMatchId(5L);
        claim.setStatus(status);
        return claim;
    }

    private FoundItem found(String status) {
        FoundItem found = new FoundItem();
        found.setId(1L);
        found.setUserId(3L);
        found.setTitle("图书馆捡到校园卡");
        found.setStatus(status);
        return found;
    }

    private void stubEnrich(FoundItem found) {
        when(foundItemMapper.selectById(1L)).thenReturn(found);
        LostItem lost = new LostItem();
        lost.setId(2L);
        lost.setUserId(2L);
        lost.setStatus("OPEN");
        when(lostItemMapper.selectById(2L)).thenReturn(lost);
        User claimant = new User();
        claimant.setId(2L);
        claimant.setNickname("李同学");
        when(userMapper.selectById(2L)).thenReturn(claimant);
    }

    @Test
    void approveByOwnerShouldUpdateClaimFoundLostAndMatch() {
        Claim claim = claim(10L, "PENDING");
        FoundItem found = found("OPEN");
        LostItem lost = new LostItem();
        lost.setId(2L);
        lost.setStatus("OPEN");
        MatchResult match = new MatchResult();
        match.setId(5L);
        match.setStatus("PENDING");
        when(claimMapper.selectById(10L)).thenReturn(claim);
        when(foundItemMapper.selectById(1L)).thenReturn(found);
        when(lostItemMapper.selectById(2L)).thenReturn(lost);
        when(matchResultMapper.selectById(5L)).thenReturn(match);
        User claimant = new User();
        claimant.setId(2L);
        when(userMapper.selectById(2L)).thenReturn(claimant);

        Map<String, Object> result = claimService.review(10L, 3L, new Dtos.ReviewReq("APPROVED", "信息吻合"));

        Claim updated = (Claim) result.get("claim");
        assertEquals("APPROVED", updated.getStatus());
        assertEquals("CLAIMED", found.getStatus());
        assertEquals("MATCHED", lost.getStatus());
        assertEquals("CONFIRMED", match.getStatus());

        ArgumentCaptor<ClaimReview> captor = ArgumentCaptor.forClass(ClaimReview.class);
        verify(reviewMapper).insert(captor.capture());
        assertEquals("APPROVED", captor.getValue().getResult());
        assertEquals(3L, captor.getValue().getReviewerId());
        verify(notificationService).push(eq(2L), eq("CLAIM_REVIEW"), anyString(), anyString(), eq(10L));
    }

    @Test
    void rejectByAdminShouldNotChangeItemStatus() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                1L, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        Claim claim = claim(10L, "PENDING");
        FoundItem found = found("OPEN");
        when(claimMapper.selectById(10L)).thenReturn(claim);
        when(foundItemMapper.selectById(1L)).thenReturn(found);
        when(lostItemMapper.selectById(2L)).thenReturn(null);
        when(userMapper.selectById(2L)).thenReturn(null);

        Map<String, Object> result = claimService.review(10L, 1L, new Dtos.ReviewReq("REJECTED", "描述不符"));

        assertEquals("REJECTED", ((Claim) result.get("claim")).getStatus());
        assertEquals("OPEN", found.getStatus());
        verify(foundItemMapper, never()).updateById(any(FoundItem.class));
        verify(lostItemMapper, never()).updateById(any(LostItem.class));
        verify(matchResultMapper, never()).updateById(any(MatchResult.class));
        verify(notificationService).push(eq(2L), eq("CLAIM_REVIEW"), anyString(), anyString(), eq(10L));
    }

    @Test
    void nonOwnerNonAdminCannotReview() {
        when(claimMapper.selectById(10L)).thenReturn(claim(10L, "PENDING"));
        when(foundItemMapper.selectById(1L)).thenReturn(found("OPEN"));

        BizException ex = assertThrows(BizException.class,
                () -> claimService.review(10L, 99L, new Dtos.ReviewReq("APPROVED", "")));
        assertEquals(403, ex.getCode());
        verify(claimMapper, never()).updateById(any(Claim.class));
    }

    @Test
    void processedClaimCannotBeReviewedAgain() {
        when(claimMapper.selectById(10L)).thenReturn(claim(10L, "APPROVED"));
        when(foundItemMapper.selectById(1L)).thenReturn(found("CLAIMED"));

        BizException ex = assertThrows(BizException.class,
                () -> claimService.review(10L, 3L, new Dtos.ReviewReq("APPROVED", "")));
        assertTrue(ex.getMessage().contains("已处理"));
    }

    @Test
    void reviewResultMustBeApprovedOrRejected() {
        when(claimMapper.selectById(10L)).thenReturn(claim(10L, "PENDING"));
        when(foundItemMapper.selectById(1L)).thenReturn(found("OPEN"));

        BizException ex = assertThrows(BizException.class,
                () -> claimService.review(10L, 3L, new Dtos.ReviewReq("UNKNOWN", "")));
        assertTrue(ex.getMessage().contains("APPROVED"));
    }

    @Test
    void createShouldRejectOwnFoundItemAndDuplicatedPending() {
        FoundItem own = found("OPEN");
        own.setUserId(2L);
        when(foundItemMapper.selectById(1L)).thenReturn(own);
        BizException ownEx = assertThrows(BizException.class,
                () -> claimService.create(2L, new Dtos.ClaimReq(1L, null, null, "认领")));
        assertTrue(ownEx.getMessage().contains("自己拾得"));

        FoundItem others = found("OPEN");
        when(foundItemMapper.selectById(1L)).thenReturn(others);
        when(claimMapper.selectCount(any())).thenReturn(1L);
        BizException dupEx = assertThrows(BizException.class,
                () -> claimService.create(2L, new Dtos.ClaimReq(1L, null, null, "认领")));
        assertTrue(dupEx.getMessage().contains("已提交过"));
        verify(claimMapper, never()).insert(any(Claim.class));
    }

    @Test
    void createShouldInsertPendingClaimAndNotifyFinder() {
        when(foundItemMapper.selectById(1L)).thenReturn(found("OPEN"));
        when(claimMapper.selectCount(any())).thenReturn(0L);
        when(claimMapper.insert(any(Claim.class))).thenAnswer(invocation -> {
            Claim claim = invocation.getArgument(0);
            claim.setId(99L);
            return 1;
        });

        Claim created = claimService.create(2L, new Dtos.ClaimReq(1L, null, null, "这是我的校园卡"));

        assertNotNull(created.getId());
        assertEquals("PENDING", created.getStatus());
        assertEquals(2L, created.getClaimantId());
        verify(notificationService).push(eq(3L), eq("CLAIM"), anyString(), anyString(), eq(99L));
    }
}
