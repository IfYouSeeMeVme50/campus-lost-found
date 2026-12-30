package com.campus.lostfound.controller;

import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.VerificationQuestion;
import com.campus.lostfound.service.QuestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    @PostMapping
    public ApiResponse<VerificationQuestion> create(@Valid @RequestBody Dtos.QuestionReq req) {
        return ApiResponse.ok(questionService.create(CurrentUser.id(), req));
    }

    @GetMapping("/{itemType}/{itemId}")
    public ApiResponse<List<Map<String, Object>>> list(@PathVariable String itemType, @PathVariable Long itemId) {
        return ApiResponse.ok(questionService.list(itemType, itemId, CurrentUser.idOrNull()));
    }

    @PostMapping("/{id}/answer")
    public ApiResponse<Map<String, Object>> answer(@PathVariable Long id,
                                                   @Valid @RequestBody Dtos.AnswerReq req) {
        return ApiResponse.ok(questionService.answer(id, CurrentUser.id(), req.answer()));
    }
}
