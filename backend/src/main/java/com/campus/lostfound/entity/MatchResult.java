package com.campus.lostfound.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("match_results")
public class MatchResult {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long lostItemId;
    private Long foundItemId;
    private Double score;
    private Double categoryScore;
    private Double textScore;
    private Double imageScore;
    private Double timeScore;
    private Double geoScore;
    private String detailJson;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
