package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.VerificationQuestion;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.mapper.VerificationQuestionMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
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
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final VerificationQuestionMapper questionMapper;
    private final LostItemMapper lostItemMapper;
    private final FoundItemMapper foundItemMapper;
    private final PasswordEncoder passwordEncoder;

    @PostMapping
    public ApiResponse<VerificationQuestion> create(@Valid @RequestBody Dtos.QuestionReq req) {
        Long userId = CurrentUser.id();
        requireOwner(req.itemType(), req.itemId(), userId);
        VerificationQuestion question = new VerificationQuestion();
        question.setItemType(req.itemType().toUpperCase());
        question.setItemId(req.itemId());
        question.setQuestion(req.question());
        question.setAnswerHash(passwordEncoder.encode(req.answer().trim().toLowerCase()));
        question.setMaxAttempts(req.maxAttempts() == null ? 3 : req.maxAttempts());
        questionMapper.insert(question);
        question.setAnswerHash(null);
        return ApiResponse.ok(question);
    }

    @GetMapping("/{itemType}/{itemId}")
    public ApiResponse<List<Map<String, Object>>> list(@PathVariable String itemType, @PathVariable Long itemId) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (VerificationQuestion question : questionMapper.selectList(Wrappers.<VerificationQuestion>lambdaQuery()
                .eq(VerificationQuestion::getItemType, itemType.toUpperCase())
                .eq(VerificationQuestion::getItemId, itemId))) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", question.getId());
            row.put("question", question.getQuestion());
            row.put("maxAttempts", question.getMaxAttempts());
            result.add(row);
        }
        return ApiResponse.ok(result);
    }

    @PostMapping("/{id}/answer")
    public ApiResponse<Map<String, Object>> answer(@PathVariable Long id,
                                                   @Valid @RequestBody Dtos.AnswerReq req) {
        VerificationQuestion question = questionMapper.selectById(id);
        if (question == null) {
            throw new BizException(404, "验证问题不存在");
        }
        boolean correct = passwordEncoder.matches(req.answer().trim().toLowerCase(), question.getAnswerHash());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("correct", correct);
        return ApiResponse.ok(result);
    }

    private void requireOwner(String itemType, Long itemId, Long userId) {
        if ("LOST".equalsIgnoreCase(itemType)) {
            LostItem item = lostItemMapper.selectById(itemId);
            if (item == null || !Objects.equals(item.getUserId(), userId)) {
                throw new BizException(403, "只能为自己的记录设置验证问题");
            }
        } else if ("FOUND".equalsIgnoreCase(itemType)) {
            FoundItem item = foundItemMapper.selectById(itemId);
            if (item == null || !Objects.equals(item.getUserId(), userId)) {
                throw new BizException(403, "只能为自己的记录设置验证问题");
            }
        } else {
            throw new BizException("itemType 只能是 LOST 或 FOUND");
        }
    }
}
