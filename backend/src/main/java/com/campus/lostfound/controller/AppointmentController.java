package com.campus.lostfound.controller;

import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.Appointment;
import com.campus.lostfound.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    @PostMapping
    public ApiResponse<Appointment> create(@Valid @RequestBody Dtos.AppointmentReq req) {
        return ApiResponse.ok(appointmentService.create(CurrentUser.id(), req));
    }

    @GetMapping("/mine")
    public ApiResponse<List<Map<String, Object>>> mine() {
        return ApiResponse.ok(appointmentService.mine(CurrentUser.id()));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<Appointment> updateStatus(@PathVariable Long id,
                                                 @Valid @RequestBody Dtos.StatusReq req) {
        return ApiResponse.ok(appointmentService.updateStatus(id, CurrentUser.id(), req.status()));
    }

    @PostMapping("/{id}/handover")
    public ApiResponse<Map<String, Object>> handover(@PathVariable Long id,
                                                     @Valid @RequestBody Dtos.HandoverReq req) {
        return ApiResponse.ok(appointmentService.handover(id, CurrentUser.id(), req.code()));
    }
}
