package com.campus.lostfound.controller;

import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.common.PageResult;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.LostItem;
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
@RequestMapping("/api/lost")
@RequiredArgsConstructor
public class LostController {

    private final ItemService itemService;

    @GetMapping
    public ApiResponse<PageResult<LostItem>> page(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) Long categoryId,
                                                  @RequestParam(required = false) String status) {
        return ApiResponse.ok(itemService.pageLost(page, size, keyword, categoryId, status, null));
    }

    @GetMapping("/mine")
    public ApiResponse<PageResult<LostItem>> mine(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(itemService.pageLost(page, size, null, null, null, CurrentUser.id()));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.ok(itemService.detailLost(id));
    }

    @PostMapping
    public ApiResponse<LostItem> create(@Valid @RequestBody Dtos.ItemReq req) {
        return ApiResponse.ok(itemService.createLost(CurrentUser.id(), req));
    }

    @PutMapping("/{id}")
    public ApiResponse<LostItem> update(@PathVariable Long id, @Valid @RequestBody Dtos.ItemReq req) {
        return ApiResponse.ok(itemService.updateLost(id, req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        itemService.deleteLost(id);
        return ApiResponse.ok();
    }
}
