package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.entity.Notification;
import com.campus.lostfound.mapper.NotificationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationMapper notificationMapper;

    @GetMapping("/mine")
    public ApiResponse<List<Notification>> mine(@RequestParam(required = false) Boolean unreadOnly) {
        return ApiResponse.ok(notificationMapper.selectList(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, CurrentUser.id())
                .eq(Boolean.TRUE.equals(unreadOnly), Notification::getIsRead, false)
                .orderByDesc(Notification::getId)));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Long> unreadCount() {
        return ApiResponse.ok(notificationMapper.selectCount(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, CurrentUser.id())
                .eq(Notification::getIsRead, false)));
    }

    @RequestMapping(value = "/{id}/read", method = {RequestMethod.PATCH, RequestMethod.POST})
    public ApiResponse<Void> read(@PathVariable Long id) {
        Notification notification = notificationMapper.selectById(id);
        if (notification != null && notification.getUserId().equals(CurrentUser.id())) {
            notification.setIsRead(true);
            notificationMapper.updateById(notification);
        }
        return ApiResponse.ok();
    }

    @RequestMapping(value = "/read-all", method = {RequestMethod.PATCH, RequestMethod.POST})
    public ApiResponse<Void> readAll() {
        for (Notification notification : notificationMapper.selectList(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, CurrentUser.id())
                .eq(Notification::getIsRead, false))) {
            notification.setIsRead(true);
            notificationMapper.updateById(notification);
        }
        return ApiResponse.ok();
    }
}
