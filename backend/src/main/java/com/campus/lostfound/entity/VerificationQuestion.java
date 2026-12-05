package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("verification_questions")
public class VerificationQuestion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String itemType;
    private Long itemId;
    private String question;
    private String answerHash;
    private Integer maxAttempts;
    private LocalDateTime createdAt;
}
