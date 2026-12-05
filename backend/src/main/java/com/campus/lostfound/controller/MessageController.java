package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.Message;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.mapper.MessageMapper;
import com.campus.lostfound.mapper.UserMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageMapper messageMapper;
    private final UserMapper userMapper;

    @PostMapping
    public ApiResponse<Message> send(@Valid @RequestBody Dtos.MessageReq req) {
        Long me = CurrentUser.id();
        if (Objects.equals(me, req.toUserId())) {
            throw new com.campus.lostfound.common.BizException("不能给自己发消息");
        }
        Message message = new Message();
        message.setConversationKey(conversationKey(me, req.toUserId()));
        message.setFromUserId(me);
        message.setToUserId(req.toUserId());
        message.setContent(req.content());
        message.setIsRead(false);
        messageMapper.insert(message);
        return ApiResponse.ok(message);
    }

    @GetMapping("/with/{userId}")
    public ApiResponse<List<Message>> with(@PathVariable Long userId) {
        Long me = CurrentUser.id();
        String key = conversationKey(me, userId);
        List<Message> messages = messageMapper.selectList(Wrappers.<Message>lambdaQuery()
                .eq(Message::getConversationKey, key)
                .orderByAsc(Message::getId));
        for (Message message : messages) {
            if (Objects.equals(message.getToUserId(), me) && !Boolean.TRUE.equals(message.getIsRead())) {
                message.setIsRead(true);
                messageMapper.updateById(message);
            }
        }
        return ApiResponse.ok(messages);
    }

    @GetMapping("/conversations")
    public ApiResponse<List<Map<String, Object>>> conversations() {
        Long me = CurrentUser.id();
        List<Message> all = messageMapper.selectList(Wrappers.<Message>lambdaQuery()
                .and(w -> w.eq(Message::getFromUserId, me).or().eq(Message::getToUserId, me))
                .orderByDesc(Message::getId));
        Map<Long, Message> latest = new LinkedHashMap<>();
        Map<Long, Integer> unread = new LinkedHashMap<>();
        for (Message message : all) {
            Long other = Objects.equals(message.getFromUserId(), me) ? message.getToUserId() : message.getFromUserId();
            latest.putIfAbsent(other, message);
            if (Objects.equals(message.getToUserId(), me) && !Boolean.TRUE.equals(message.getIsRead())) {
                unread.merge(other, 1, Integer::sum);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Long, Message> entry : latest.entrySet()) {
            User user = userMapper.selectById(entry.getKey());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("userId", entry.getKey());
            row.put("nickname", user == null ? "用户" + entry.getKey() : user.getNickname());
            row.put("lastContent", entry.getValue().getContent());
            row.put("lastTime", entry.getValue().getCreatedAt());
            row.put("unread", unread.getOrDefault(entry.getKey(), 0));
            result.add(row);
        }
        return ApiResponse.ok(result);
    }

    private String conversationKey(Long a, Long b) {
        return Math.min(a, b) + "-" + Math.max(a, b);
    }
}
