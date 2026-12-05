package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("appointments")
public class Appointment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long claimId;
    private Long locationId;
    private LocalDateTime appointTime;
    private String status;
    private String remark;
    private String handoverCode;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
