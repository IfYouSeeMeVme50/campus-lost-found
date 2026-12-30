package com.campus.lostfound.service;

import com.campus.lostfound.common.BizException;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.QuestionAttempt;
import com.campus.lostfound.entity.VerificationQuestion;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.mapper.QuestionAttemptMapper;
import com.campus.lostfound.mapper.VerificationQuestionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock
    private VerificationQuestionMapper questionMapper;
    @Mock
    private QuestionAttemptMapper attemptMapper;
    @Mock
    private LostItemMapper lostItemMapper;
    @Mock
    private FoundItemMapper foundItemMapper;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private QuestionService questionService;

    private final List<QuestionAttempt> attempts = new ArrayList<>();
    private VerificationQuestion question;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(questionService, "lockMinutes", 15L);
        attempts.clear();
        question = new VerificationQuestion();
        question.setId(1L);
        question.setItemType("FOUND");
        question.setItemId(1L);
        question.setQuestion("校园卡上的姓名是什么？");
        question.setAnswerHash("hash");
        question.setMaxAttempts(3);
    }

    private void stubAttemptStore() {
        when(attemptMapper.insert(any(QuestionAttempt.class))).thenAnswer(invocation -> {
            QuestionAttempt attempt = invocation.getArgument(0);
            attempt.setId((long) (attempts.size() + 1));
            if (attempt.getCreatedAt() == null) {
                attempt.setCreatedAt(LocalDateTime.now());
            }
            attempts.add(attempt);
            return 1;
        });
        when(attemptMapper.selectList(any())).thenAnswer(invocation -> attempts.stream()
                .sorted(Comparator.comparing(QuestionAttempt::getId).reversed())
                .toList());
        when(passwordEncoder.matches(anyString(), eq("hash")))
                .thenAnswer(invocation -> "李同学".equals(invocation.getArgument(0)));
    }

    @Test
    void shouldLockAfterMaxWrongAttemptsAndRejectEvenCorrectAnswer() {
        stubAttemptStore();
        when(questionMapper.selectById(1L)).thenReturn(question);

        Map<String, Object> first = questionService.answer(1L, 2L, "张三");
        assertFalse((Boolean) first.get("correct"));
        assertFalse((Boolean) first.get("locked"));
        assertEquals(2, first.get("remainingAttempts"));

        Map<String, Object> second = questionService.answer(1L, 2L, "张三");
        assertEquals(1, second.get("remainingAttempts"));

        Map<String, Object> third = questionService.answer(1L, 2L, "张三");
        assertFalse((Boolean) third.get("correct"));
        assertTrue((Boolean) third.get("locked"));
        assertEquals(0, third.get("remainingAttempts"));
        assertNotNull(third.get("lockedUntil"));

        BizException ex = assertThrows(BizException.class,
                () -> questionService.answer(1L, 2L, "李同学"));
        assertEquals(429, ex.getCode());
        assertEquals(3, attempts.size());
        assertEquals(64, attempts.get(0).getAnswerDigest().length());
        assertFalse(attempts.get(0).getAnswerDigest().contains("张三"));
    }

    @Test
    void correctAnswerShouldResetWrongCounter() {
        stubAttemptStore();
        when(questionMapper.selectById(1L)).thenReturn(question);

        Map<String, Object> wrong = questionService.answer(1L, 2L, "张三");
        assertEquals(2, wrong.get("remainingAttempts"));

        Map<String, Object> correct = questionService.answer(1L, 2L, "李同学");
        assertTrue((Boolean) correct.get("correct"));
        assertEquals(3, correct.get("remainingAttempts"));
        assertFalse((Boolean) correct.get("locked"));
        assertEquals(2, attempts.size());
        assertTrue(attempts.get(1).getCorrect());
    }

    @Test
    void lockStateShouldBeIsolatedPerUser() {
        stubAttemptStore();
        when(questionMapper.selectById(1L)).thenReturn(question);
        when(questionMapper.selectList(any())).thenReturn(List.of(question));

        questionService.answer(1L, 2L, "张三");
        questionService.answer(1L, 2L, "张三");
        questionService.answer(1L, 2L, "张三");

        Map<String, Object> lockedRow = questionService.list("FOUND", 1L, 2L).get(0);
        assertTrue((Boolean) lockedRow.get("locked"));
        assertEquals(0, lockedRow.get("remainingAttempts"));

        Map<String, Object> otherUserRow = questionService.list("FOUND", 1L, 3L).get(0);
        assertFalse((Boolean) otherUserRow.get("locked"));
        assertEquals(3, otherUserRow.get("remainingAttempts"));
    }

    @Test
    void createShouldValidateMaxAttemptsAndOwner() {
        Dtos.QuestionReq invalid = new Dtos.QuestionReq("FOUND", 1L, "问题", "答案", 0);
        assertThrows(BizException.class, () -> questionService.create(2L, invalid));

        FoundItem found = new FoundItem();
        found.setId(1L);
        found.setUserId(5L);
        when(foundItemMapper.selectById(1L)).thenReturn(found);
        Dtos.QuestionReq valid = new Dtos.QuestionReq("FOUND", 1L, "问题", "答案", 3);
        BizException forbidden = assertThrows(BizException.class, () -> questionService.create(2L, valid));
        assertEquals(403, forbidden.getCode());
    }
}
