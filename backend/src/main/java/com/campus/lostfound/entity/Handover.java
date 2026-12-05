package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("handovers")
public class Handover {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long appointmentId;
    private String handoverCode;
    private Boolean confirmedByLoser;
    private Boolean confirmedByFinder;
    private LocalDateTime handoverTime;
    private String status;
    private LocalDateTime createdAt;
}
