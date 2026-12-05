package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("claim_reviews")
public class ClaimReview {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long claimId;
    private Long reviewerId;
    private String result;
    private String comment;
    private LocalDateTime createdAt;
}
