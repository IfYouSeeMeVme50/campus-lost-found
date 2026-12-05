package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.Dispute;
import com.campus.lostfound.entity.Report;
import com.campus.lostfound.mapper.DisputeMapper;
import com.campus.lostfound.mapper.ReportMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReportController {

    private final ReportMapper reportMapper;
    private final DisputeMapper disputeMapper;

    @PostMapping("/reports")
    public ApiResponse<Report> report(@Valid @RequestBody Dtos.ReportReq req) {
        Report report = new Report();
        report.setReporterId(CurrentUser.id());
        report.setItemType(req.itemType());
        report.setItemId(req.itemId());
        report.setReason(req.reason());
        report.setDetail(req.detail());
        report.setStatus("PENDING");
        reportMapper.insert(report);
        return ApiResponse.ok(report);
    }

    @GetMapping("/reports/mine")
    public ApiResponse<List<Report>> myReports() {
        return ApiResponse.ok(reportMapper.selectList(Wrappers.<Report>lambdaQuery()
                .eq(Report::getReporterId, CurrentUser.id())
                .orderByDesc(Report::getId)));
    }

    @PostMapping("/disputes")
    public ApiResponse<Dispute> dispute(@Valid @RequestBody Dtos.DisputeReq req,
                                        @RequestParam Long claimId) {
        Dispute dispute = new Dispute();
        dispute.setClaimId(claimId);
        dispute.setInitiatorId(CurrentUser.id());
        dispute.setReason(req.reason());
        dispute.setStatus("OPEN");
        disputeMapper.insert(dispute);
        return ApiResponse.ok(dispute);
    }

    @GetMapping("/disputes/mine")
    public ApiResponse<List<Dispute>> myDisputes() {
        return ApiResponse.ok(disputeMapper.selectList(Wrappers.<Dispute>lambdaQuery()
                .eq(Dispute::getInitiatorId, CurrentUser.id())
                .orderByDesc(Dispute::getId)));
    }
}
