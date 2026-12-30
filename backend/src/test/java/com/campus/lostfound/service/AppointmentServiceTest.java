package com.campus.lostfound.service;

import com.campus.lostfound.common.BizException;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.Appointment;
import com.campus.lostfound.entity.Claim;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.Handover;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.mapper.AppointmentMapper;
import com.campus.lostfound.mapper.ClaimMapper;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.HandoverMapper;
import com.campus.lostfound.mapper.LocationMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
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
class AppointmentServiceTest {

    @Mock
    private AppointmentMapper appointmentMapper;
    @Mock
    private ClaimMapper claimMapper;
    @Mock
    private FoundItemMapper foundItemMapper;
    @Mock
    private LostItemMapper lostItemMapper;
    @Mock
    private LocationMapper locationMapper;
    @Mock
    private HandoverMapper handoverMapper;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private AppointmentService appointmentService;

    private Claim approvedClaim() {
        Claim claim = new Claim();
        claim.setId(7L);
        claim.setClaimantId(2L);
        claim.setFoundItemId(1L);
        claim.setLostItemId(2L);
        claim.setStatus("APPROVED");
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

    private Appointment appointment(String status) {
        Appointment appointment = new Appointment();
        appointment.setId(20L);
        appointment.setClaimId(7L);
        appointment.setStatus(status);
        appointment.setHandoverCode("123456");
        return appointment;
    }

    private void stubParticipants() {
        when(claimMapper.selectById(7L)).thenReturn(approvedClaim());
        when(foundItemMapper.selectById(1L)).thenReturn(found("CLAIMED"));
    }

    @Test
    void createShouldRejectUnapprovedClaim() {
        Claim claim = approvedClaim();
        claim.setStatus("PENDING");
        when(claimMapper.selectById(7L)).thenReturn(claim);

        BizException ex = assertThrows(BizException.class,
                () -> appointmentService.create(2L, new Dtos.AppointmentReq(7L, 1L,
                        LocalDateTime.now().plusDays(1), "图书馆")));
        assertTrue(ex.getMessage().contains("认领通过后"));
        verify(appointmentMapper, never()).insert(any(Appointment.class));
    }

    @Test
    void createShouldRejectDuplicateActiveAppointment() {
        when(claimMapper.selectById(7L)).thenReturn(approvedClaim());
        when(foundItemMapper.selectById(1L)).thenReturn(found("CLAIMED"));
        when(appointmentMapper.selectCount(any())).thenReturn(1L);

        BizException ex = assertThrows(BizException.class,
                () -> appointmentService.create(2L, new Dtos.AppointmentReq(7L, 1L,
                        LocalDateTime.now().plusDays(1), "图书馆")));
        assertTrue(ex.getMessage().contains("进行中的交接预约"));
        verify(appointmentMapper, never()).insert(any(Appointment.class));
    }

    @Test
    void createShouldRejectFoundItemNotClaimed() {
        when(claimMapper.selectById(7L)).thenReturn(approvedClaim());
        when(foundItemMapper.selectById(1L)).thenReturn(found("OPEN"));

        BizException ex = assertThrows(BizException.class,
                () -> appointmentService.create(2L, new Dtos.AppointmentReq(7L, 1L,
                        LocalDateTime.now().plusDays(1), "图书馆")));
        assertTrue(ex.getMessage().contains("无法预约交接"));
        verify(appointmentMapper, never()).insert(any(Appointment.class));
    }

    @Test
    void createShouldInsertPendingAppointmentAndNotifyOtherParty() {
        when(claimMapper.selectById(7L)).thenReturn(approvedClaim());
        when(foundItemMapper.selectById(1L)).thenReturn(found("CLAIMED"));
        when(appointmentMapper.selectCount(any())).thenReturn(0L);
        when(appointmentMapper.insert(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment appointment = invocation.getArgument(0);
            appointment.setId(20L);
            return 1;
        });

        Appointment created = appointmentService.create(2L,
                new Dtos.AppointmentReq(7L, 1L, LocalDateTime.now().plusDays(1), "图书馆"));

        assertNotNull(created.getId());
        assertEquals("PENDING", created.getStatus());
        assertTrue(created.getHandoverCode().matches("\\d{6}"));
        verify(notificationService).push(eq(3L), eq("APPOINTMENT"), anyString(), anyString(), eq(20L));
    }

    @Test
    void updateStatusShouldRejectDoneAppointment() {
        when(appointmentMapper.selectById(20L)).thenReturn(appointment("DONE"));
        stubParticipants();

        BizException ex = assertThrows(BizException.class,
                () -> appointmentService.updateStatus(20L, 2L, "CONFIRMED"));
        assertTrue(ex.getMessage().contains("不能再修改"));
        verify(appointmentMapper, never()).updateById(any(Appointment.class));
    }

    @Test
    void updateStatusShouldRejectRestoringCanceledAppointment() {
        when(appointmentMapper.selectById(20L)).thenReturn(appointment("CANCELED"));
        stubParticipants();

        BizException ex = assertThrows(BizException.class,
                () -> appointmentService.updateStatus(20L, 2L, "CONFIRMED"));
        assertTrue(ex.getMessage().contains("不能恢复"));
        verify(appointmentMapper, never()).updateById(any(Appointment.class));
    }

    @Test
    void handoverShouldRejectCanceledAppointment() {
        when(appointmentMapper.selectById(20L)).thenReturn(appointment("CANCELED"));
        when(claimMapper.selectById(7L)).thenReturn(approvedClaim());
        when(foundItemMapper.selectById(1L)).thenReturn(found("CLAIMED"));

        BizException ex = assertThrows(BizException.class,
                () -> appointmentService.handover(20L, 2L, "123456"));
        assertTrue(ex.getMessage().contains("预约已取消"));
        verify(appointmentMapper, never()).updateById(any(Appointment.class));
    }

    @Test
    void handoverShouldRejectWrongCodeWithoutChangingState() {
        when(appointmentMapper.selectById(20L)).thenReturn(appointment("CONFIRMED"));
        when(claimMapper.selectById(7L)).thenReturn(approvedClaim());
        FoundItem found = found("CLAIMED");
        when(foundItemMapper.selectById(1L)).thenReturn(found);

        BizException ex = assertThrows(BizException.class,
                () -> appointmentService.handover(20L, 2L, "000000"));
        assertTrue(ex.getMessage().contains("交接码不正确"));
        assertEquals("CLAIMED", found.getStatus());
        verify(appointmentMapper, never()).updateById(any(Appointment.class));
        verify(handoverMapper, never()).insert(any(Handover.class));
    }

    @Test
    void handoverShouldCompleteClaimAndUpdateAllStatuses() {
        Appointment appointment = appointment("CONFIRMED");
        Claim claim = approvedClaim();
        FoundItem found = found("CLAIMED");
        LostItem lost = new LostItem();
        lost.setId(2L);
        lost.setUserId(2L);
        lost.setTitle("丢失校园卡");
        lost.setStatus("MATCHED");
        when(appointmentMapper.selectById(20L)).thenReturn(appointment);
        when(claimMapper.selectById(7L)).thenReturn(claim);
        when(foundItemMapper.selectById(1L)).thenReturn(found);
        when(lostItemMapper.selectById(2L)).thenReturn(lost);
        when(appointmentMapper.selectList(any())).thenReturn(List.of());

        Map<String, Object> result = appointmentService.handover(20L, 2L, "123456");

        assertEquals("DONE", appointment.getStatus());
        assertEquals("COMPLETED", claim.getStatus());
        assertEquals("HANDED", found.getStatus());
        assertEquals("CLAIMED", lost.getStatus());
        assertNotNull(result.get("handover"));
        ArgumentCaptor<Handover> captor = ArgumentCaptor.forClass(Handover.class);
        verify(handoverMapper).insert(captor.capture());
        assertEquals("123456", captor.getValue().getHandoverCode());
        verify(notificationService).push(eq(3L), eq("HANDOVER"), anyString(), anyString(), eq(20L));
        verify(notificationService).push(eq(2L), eq("HANDOVER"), anyString(), anyString(), eq(20L));
    }
}
