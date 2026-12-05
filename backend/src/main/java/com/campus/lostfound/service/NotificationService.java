package com.campus.lostfound.service;

import com.campus.lostfound.entity.Notification;
import com.campus.lostfound.mapper.NotificationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationMapper notificationMapper;

    public void push(Long userId, String type, String title, String content, Long relatedId) {
        if (userId == null) {
            return;
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setIsRead(false);
        n.setRelatedId(relatedId);
        notificationMapper.insert(n);
    }
}
