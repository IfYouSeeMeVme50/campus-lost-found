package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("reports")
public class Report {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long reporterId;
    private String itemType;
    private Long itemId;
    private String reason;
    private String detail;
    private String status;
    private Long handlerId;
    private String handleRemark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
