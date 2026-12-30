package com.campus.lostfound.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.common.CurrentUser;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentMapper appointmentMapper;
    private final ClaimMapper claimMapper;
    private final FoundItemMapper foundItemMapper;
    private final LostItemMapper lostItemMapper;
    private final LocationMapper locationMapper;
    private final HandoverMapper handoverMapper;
    private final NotificationService notificationService;
    private final SecureRandom random = new SecureRandom();

    public Appointment create(Long userId, Dtos.AppointmentReq req) {
        Claim claim = claimMapper.selectById(req.claimId());
        if (claim == null) {
            throw new BizException(404, "认领申请不存在");
        }
        if (!"APPROVED".equals(claim.getStatus())) {
            throw new BizException("认领通过后才能预约交接");
        }
        FoundItem found = foundItemMapper.selectById(claim.getFoundItemId());
        if (found == null) {
            throw new BizException(404, "拾得记录不存在");
        }
        if (!Objects.equals(claim.getClaimantId(), userId) && !Objects.equals(found.getUserId(), userId)) {
            throw new BizException(403, "只有认领双方可以预约");
        }
        if (!"CLAIMED".equals(found.getStatus())) {
            throw new BizException("拾得物当前状态无法预约交接");
        }
        Long activeAppointments = appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getClaimId, req.claimId())
                .in(Appointment::getStatus, List.of("PENDING", "CONFIRMED")));
        if (activeAppointments != null && activeAppointments > 0) {
            throw new BizException("该认领已有进行中的交接预约，请先完成或取消");
        }
        Appointment appointment = new Appointment();
        appointment.setClaimId(req.claimId());
        appointment.setLocationId(req.locationId());
        appointment.setAppointTime(req.appointTime());
        appointment.setRemark(req.remark());
        appointment.setStatus("PENDING");
        appointment.setHandoverCode(String.format("%06d", random.nextInt(1_000_000)));
        appointmentMapper.insert(appointment);

        Long other = Objects.equals(claim.getClaimantId(), userId) ? found.getUserId() : claim.getClaimantId();
        notificationService.push(other, "APPOINTMENT", "新的交接预约",
                "「" + found.getTitle() + "」的交接预约待确认", appointment.getId());
        return appointment;
    }

    public List<Map<String, Object>> mine(Long userId) {
        List<Claim> claims = claimMapper.selectList(Wrappers.<Claim>lambdaQuery()
                .eq(Claim::getClaimantId, userId));
        List<Long> claimIds = new ArrayList<>(claims.stream().map(Claim::getId).toList());
        List<FoundItem> foundItems = foundItemMapper.selectList(Wrappers.<FoundItem>lambdaQuery()
                .eq(FoundItem::getUserId, userId));
        if (!foundItems.isEmpty()) {
            for (Claim claim : claimMapper.selectList(Wrappers.<Claim>lambdaQuery()
                    .in(Claim::getFoundItemId, foundItems.stream().map(FoundItem::getId).toList()))) {
                if (!claimIds.contains(claim.getId())) {
                    claimIds.add(claim.getId());
                }
            }
        }
        if (claimIds.isEmpty()) {
            return List.of();
        }
        List<Appointment> appointments = appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .in(Appointment::getClaimId, claimIds)
                .orderByDesc(Appointment::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Appointment appointment : appointments) {
            result.add(enrich(appointment));
        }
        return result;
    }

    public Appointment updateStatus(Long appointmentId, Long userId, String status) {
        Appointment appointment = requireParticipant(appointmentId, userId);
        if (!List.of("CONFIRMED", "CANCELED", "PENDING").contains(status)) {
            throw new BizException("不支持的状态");
        }
        if ("DONE".equals(appointment.getStatus())) {
            throw new BizException("交接已完成，不能再修改预约状态");
        }
        if ("CANCELED".equals(appointment.getStatus())) {
            throw new BizException("已取消的预约不能恢复，请重新发起预约");
        }
        appointment.setStatus(status);
        appointment.setUpdatedAt(LocalDateTime.now());
        appointmentMapper.updateById(appointment);
        return appointment;
    }

    public Map<String, Object> handover(Long appointmentId, Long userId, String code) {
        Appointment appointment = requireParticipant(appointmentId, userId);
        if ("DONE".equals(appointment.getStatus())) {
            throw new BizException("交接已完成");
        }
        if ("CANCELED".equals(appointment.getStatus())) {
            throw new BizException("预约已取消，无法完成交接");
        }
        Claim claim = claimMapper.selectById(appointment.getClaimId());
        if (claim == null) {
            throw new BizException(404, "认领申请不存在");
        }
        if (!"APPROVED".equals(claim.getStatus())) {
            throw new BizException("认领申请状态异常，无法完成交接");
        }
        FoundItem found = foundItemMapper.selectById(claim.getFoundItemId());
        if (found == null) {
            throw new BizException(404, "拾得记录不存在");
        }
        if (!"CLAIMED".equals(found.getStatus())) {
            throw new BizException("拾得物当前状态异常，无法完成交接");
        }
        if (appointment.getHandoverCode() == null || !appointment.getHandoverCode().equals(code)) {
            throw new BizException("交接码不正确");
        }

        LocalDateTime now = LocalDateTime.now();
        appointment.setStatus("DONE");
        appointment.setUpdatedAt(now);
        appointmentMapper.updateById(appointment);

        // 同一认领下遗留的其他进行中预约一并取消，保持预约状态一致
        List<Appointment> others = appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getClaimId, appointment.getClaimId())
                .ne(Appointment::getId, appointmentId)
                .in(Appointment::getStatus, List.of("PENDING", "CONFIRMED")));
        if (others != null) {
            for (Appointment other : others) {
                other.setStatus("CANCELED");
                other.setUpdatedAt(now);
                appointmentMapper.updateById(other);
            }
        }

        Handover handover = new Handover();
        handover.setAppointmentId(appointmentId);
        handover.setHandoverCode(code);
        handover.setConfirmedByLoser(true);
        handover.setConfirmedByFinder(true);
        handover.setHandoverTime(now);
        handover.setStatus("CONFIRMED");
        handoverMapper.insert(handover);

        claim.setStatus("COMPLETED");
        claim.setUpdatedAt(now);
        claimMapper.updateById(claim);

        found.setStatus("HANDED");
        found.setUpdatedAt(now);
        foundItemMapper.updateById(found);
        notificationService.push(found.getUserId(), "HANDOVER", "物品交接完成",
                "「" + found.getTitle() + "」已完成交接，感谢你的帮助", appointmentId);

        if (claim.getLostItemId() != null) {
            LostItem lost = lostItemMapper.selectById(claim.getLostItemId());
            if (lost != null) {
                lost.setStatus("CLAIMED");
                lost.setUpdatedAt(now);
                lostItemMapper.updateById(lost);
                notificationService.push(lost.getUserId(), "HANDOVER", "物品已找回",
                        "「" + lost.getTitle() + "」已完成交接", appointmentId);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("appointment", appointment);
        result.put("handover", handover);
        return result;
    }

    private Appointment requireParticipant(Long appointmentId, Long userId) {
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) {
            throw new BizException(404, "预约不存在");
        }
        Claim claim = claimMapper.selectById(appointment.getClaimId());
        FoundItem found = claim == null ? null : foundItemMapper.selectById(claim.getFoundItemId());
        boolean participant = claim != null && (Objects.equals(claim.getClaimantId(), userId)
                || (found != null && Objects.equals(found.getUserId(), userId)));
        if (!participant && !CurrentUser.isAdmin()) {
            throw new BizException(403, "只有交接双方可以操作");
        }
        return appointment;
    }

    private Map<String, Object> enrich(Appointment appointment) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("appointment", appointment);
        Claim claim = claimMapper.selectById(appointment.getClaimId());
        map.put("claim", claim);
        if (claim != null) {
            map.put("foundItem", foundItemMapper.selectById(claim.getFoundItemId()));
            map.put("lostItem", claim.getLostItemId() == null ? null : lostItemMapper.selectById(claim.getLostItemId()));
        }
        map.put("location", appointment.getLocationId() == null ? null : locationMapper.selectById(appointment.getLocationId()));
        return map;
    }
}
