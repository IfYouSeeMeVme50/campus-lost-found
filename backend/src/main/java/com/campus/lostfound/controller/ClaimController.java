package com.campus.lostfound.controller;

import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.Claim;
import com.campus.lostfound.service.ClaimService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/claims")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimService claimService;

    @PostMapping
    public ApiResponse<Claim> create(@Valid @RequestBody Dtos.ClaimReq req) {
        return ApiResponse.ok(claimService.create(CurrentUser.id(), req));
    }

    @GetMapping("/mine")
    public ApiResponse<List<Map<String, Object>>> mine() {
        return ApiResponse.ok(claimService.mine(CurrentUser.id()));
    }

    @GetMapping("/received")
    public ApiResponse<List<Map<String, Object>>> received() {
        return ApiResponse.ok(claimService.received(CurrentUser.id(), CurrentUser.isAdmin()));
    }

    @RequestMapping(value = "/{id}/review", method = {RequestMethod.PATCH, RequestMethod.POST})
    public ApiResponse<Map<String, Object>> review(@PathVariable Long id,
                                                   @Valid @RequestBody Dtos.ReviewReq req) {
        return ApiResponse.ok(claimService.review(id, CurrentUser.id(), req));
    }
}
