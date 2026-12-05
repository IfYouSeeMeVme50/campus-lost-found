package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("claims")
public class Claim {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long lostItemId;
    private Long foundItemId;
    private Long claimantId;
    private Long matchId;
    private String message;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
