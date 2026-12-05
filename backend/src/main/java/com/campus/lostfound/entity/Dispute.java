package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("disputes")
public class Dispute {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long claimId;
    private Long initiatorId;
    private String reason;
    private String status;
    private String result;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
