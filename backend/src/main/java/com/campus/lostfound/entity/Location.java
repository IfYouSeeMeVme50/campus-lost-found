package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("locations")
public class Location {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String building;
    private Double latitude;
    private Double longitude;
    private String campus;
    private LocalDateTime createdAt;
}
