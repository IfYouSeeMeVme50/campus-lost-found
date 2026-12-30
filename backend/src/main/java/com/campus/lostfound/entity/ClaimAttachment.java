package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("claim_attachments")
public class ClaimAttachment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long claimId;
    private String url;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
