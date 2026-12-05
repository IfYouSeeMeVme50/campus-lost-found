package com.campus.lostfound.controller;

import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.common.PageResult;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.service.ItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/found")
@RequiredArgsConstructor
public class FoundController {

    private final ItemService itemService;

    @GetMapping
    public ApiResponse<PageResult<FoundItem>> page(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) Long categoryId,
                                                   @RequestParam(required = false) String status) {
        return ApiResponse.ok(itemService.pageFound(page, size, keyword, categoryId, status, null));
    }

    @GetMapping("/mine")
    public ApiResponse<PageResult<FoundItem>> mine(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(itemService.pageFound(page, size, null, null, null, CurrentUser.id()));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.ok(itemService.detailFound(id));
    }

    @PostMapping
    public ApiResponse<FoundItem> create(@Valid @RequestBody Dtos.ItemReq req) {
        return ApiResponse.ok(itemService.createFound(CurrentUser.id(), req));
    }

    @PutMapping("/{id}")
    public ApiResponse<FoundItem> update(@PathVariable Long id, @Valid @RequestBody Dtos.ItemReq req) {
        return ApiResponse.ok(itemService.updateFound(id, req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        itemService.deleteFound(id);
        return ApiResponse.ok();
    }
}
