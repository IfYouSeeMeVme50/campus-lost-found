package com.campus.lostfound.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.QuestionAttempt;
import com.campus.lostfound.entity.VerificationQuestion;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.mapper.QuestionAttemptMapper;
import com.campus.lostfound.mapper.VerificationQuestionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 私密线索验证：答案 BCrypt 哈希校验、失败次数限制、锁定与尝试审计。
 * 连续错误达到 maxAttempts 后锁定 lockMinutes 分钟，锁定期间即使答案正确也拒绝。
 */
@Service
@RequiredArgsConstructor
public class QuestionService {

    private static final int DEFAULT_MAX_ATTEMPTS = 3;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final VerificationQuestionMapper questionMapper;
    private final QuestionAttemptMapper attemptMapper;
    private final LostItemMapper lostItemMapper;
    private final FoundItemMapper foundItemMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.question.lock-minutes:15}")
    private long lockMinutes = 15;

    public VerificationQuestion create(Long userId, Dtos.QuestionReq req) {
        requireOwner(req.itemType(), req.itemId(), userId);
        int maxAttempts = req.maxAttempts() == null ? DEFAULT_MAX_ATTEMPTS : req.maxAttempts();
        if (maxAttempts < 1 || maxAttempts > 10) {
            throw new BizException("maxAttempts 取值范围为 1-10");
        }
        VerificationQuestion question = new VerificationQuestion();
        question.setItemType(req.itemType().toUpperCase());
        question.setItemId(req.itemId());
        question.setQuestion(req.question());
        question.setAnswerHash(passwordEncoder.encode(normalize(req.answer())));
        question.setMaxAttempts(maxAttempts);
        questionMapper.insert(question);
        question.setAnswerHash(null);
        return question;
    }

    public List<Map<String, Object>> list(String itemType, Long itemId, Long userId) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (VerificationQuestion question : questionMapper.selectList(Wrappers.<VerificationQuestion>lambdaQuery()
                .eq(VerificationQuestion::getItemType, itemType.toUpperCase())
                .eq(VerificationQuestion::getItemId, itemId))) {
            AttemptState state = state(question.getId(), userId, maxAttemptsOf(question));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", question.getId());
            row.put("question", question.getQuestion());
            row.put("maxAttempts", maxAttemptsOf(question));
            row.put("remainingAttempts", state.remainingAttempts());
            row.put("locked", state.locked());
            row.put("lockedUntil", state.lockedUntil());
            result.add(row);
        }
        return result;
    }

    public Map<String, Object> answer(Long questionId, Long userId, String rawAnswer) {
        VerificationQuestion question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new BizException(404, "验证问题不存在");
        }
        int maxAttempts = maxAttemptsOf(question);
        AttemptState before = state(questionId, userId, maxAttempts);
        if (before.locked()) {
            throw new BizException(429, "验证已锁定，请在 " + minutesLeft(before.lockedUntil())
                    + " 分钟后重试（" + before.lockedUntil().format(TIME_FORMAT) + " 解锁）");
        }
        String normalized = normalize(rawAnswer);
        boolean correct = passwordEncoder.matches(normalized, question.getAnswerHash());

        QuestionAttempt attempt = new QuestionAttempt();
        attempt.setQuestionId(questionId);
        attempt.setUserId(userId);
        attempt.setAnswerDigest(sha256(normalized));
        attempt.setCorrect(correct);
        attempt.setCreatedAt(LocalDateTime.now());
        attemptMapper.insert(attempt);

        AttemptState after = state(questionId, userId, maxAttempts);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("correct", correct);
        result.put("maxAttempts", maxAttempts);
        result.put("remainingAttempts", after.remainingAttempts());
        result.put("locked", after.locked());
        result.put("lockedUntil", after.lockedUntil());
        if (correct) {
            result.put("message", "验证通过");
        } else if (after.locked()) {
            result.put("message", "答案错误次数过多，验证已锁定至 " + after.lockedUntil().format(TIME_FORMAT));
        } else {
            result.put("message", "答案不正确，还剩 " + after.remainingAttempts() + " 次尝试机会");
        }
        return result;
    }

    /**
     * 根据审计记录计算当前状态：
     * 最近一次答对之后的连续错误次数达到上限即锁定；锁定过期后重新计数。
     */
    private AttemptState state(Long questionId, Long userId, int maxAttempts) {
        int wrongStreak = 0;
        LocalDateTime lastWrongAt = null;
        if (userId != null) {
            List<QuestionAttempt> attempts = attemptMapper.selectList(Wrappers.<QuestionAttempt>lambdaQuery()
                    .eq(QuestionAttempt::getQuestionId, questionId)
                    .eq(QuestionAttempt::getUserId, userId)
                    .orderByDesc(QuestionAttempt::getId));
            if (attempts != null) {
                for (QuestionAttempt attempt : attempts) {
                    if (!Objects.equals(attempt.getUserId(), userId)) {
                        continue;
                    }
                    if (Boolean.TRUE.equals(attempt.getCorrect())) {
                        break;
                    }
                    wrongStreak++;
                    if (lastWrongAt == null) {
                        lastWrongAt = attempt.getCreatedAt();
                    }
                }
            }
        }
        LocalDateTime lockedUntil = null;
        if (wrongStreak >= maxAttempts && lastWrongAt != null) {
            LocalDateTime until = lastWrongAt.plusMinutes(lockMinutes);
            if (LocalDateTime.now().isBefore(until)) {
                lockedUntil = until;
            } else {
                // 锁定已过期，重新给予完整的尝试次数
                wrongStreak = 0;
            }
        }
        int remaining = Math.max(0, maxAttempts - wrongStreak);
        boolean locked = lockedUntil != null;
        return new AttemptState(locked, lockedUntil, locked ? 0 : remaining);
    }

    private long minutesLeft(LocalDateTime lockedUntil) {
        long seconds = Duration.between(LocalDateTime.now(), lockedUntil).getSeconds();
        return Math.max(1, (long) Math.ceil(seconds / 60.0));
    }

    private int maxAttemptsOf(VerificationQuestion question) {
        return question.getMaxAttempts() == null || question.getMaxAttempts() < 1
                ? DEFAULT_MAX_ATTEMPTS : question.getMaxAttempts();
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

    private String normalize(String answer) {
        return answer == null ? "" : answer.trim().toLowerCase();
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }

    private record AttemptState(boolean locked, LocalDateTime lockedUntil, int remainingAttempts) {
    }
}
