package com.campus.lostfound.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.ItemImage;
import com.campus.lostfound.entity.Location;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.MatchResult;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.ItemImageMapper;
import com.campus.lostfound.mapper.LocationMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.mapper.MatchResultMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final LostItemMapper lostItemMapper;
    private final FoundItemMapper foundItemMapper;
    private final MatchResultMapper matchResultMapper;
    private final LocationMapper locationMapper;
    private final ItemImageMapper itemImageMapper;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Value("${app.match.window-hours:168}")
    private long windowHours;

    @Value("${app.match.max-distance-meters:3000}")
    private double maxDistanceMeters;

    @Value("${app.match.top-n:10}")
    private int topN;

    public List<MatchResult> runForLost(Long lostId) {
        LostItem lost = lostItemMapper.selectById(lostId);
        if (lost == null) {
            throw new BizException(404, "失物记录不存在");
        }
        List<FoundItem> candidates = foundItemMapper.selectList(
                Wrappers.<FoundItem>lambdaQuery().eq(FoundItem::getStatus, "OPEN"));
        Map<Long, Location> locations = loadLocations();
        List<MatchResult> results = new ArrayList<>();
        for (FoundItem found : candidates) {
            if (!withinWindow(lost.getLostTime(), found.getFoundTime())
                    || !withinDistance(lost.getLocationId(), found.getLocationId(), locations)) {
                continue;
            }
            MatchResult result = score(lost, found, locations);
            if (result != null) {
                results.add(result);
            }
        }
        results.sort(Comparator.comparing(MatchResult::getScore).reversed());
        if (results.size() > topN) {
            results = new ArrayList<>(results.subList(0, topN));
        }
        for (MatchResult result : results) {
            saveOrUpdate(result);
        }
        if (!results.isEmpty() && lost.getUserId() != null) {
            MatchResult best = results.get(0);
            FoundItem found = foundItemMapper.selectById(best.getFoundItemId());
            if (found != null && !Objects.equals(found.getUserId(), lost.getUserId())) {
                notificationService.push(lost.getUserId(), "MATCH",
                        "发现疑似拾得物：" + found.getTitle(),
                        "系统为你匹配到相似度 " + Math.round(best.getScore() * 100) + "% 的拾得记录",
                        best.getId());
            }
        }
        return results;
    }

    public List<MatchResult> runForFound(Long foundId) {
        FoundItem found = foundItemMapper.selectById(foundId);
        if (found == null) {
            throw new BizException(404, "拾得记录不存在");
        }
        List<LostItem> candidates = lostItemMapper.selectList(
                Wrappers.<LostItem>lambdaQuery().eq(LostItem::getStatus, "OPEN"));
        Map<Long, Location> locations = loadLocations();
        List<MatchResult> results = new ArrayList<>();
        for (LostItem lost : candidates) {
            if (!withinWindow(lost.getLostTime(), found.getFoundTime())
                    || !withinDistance(lost.getLocationId(), found.getLocationId(), locations)) {
                continue;
            }
            MatchResult result = score(lost, found, locations);
            if (result != null) {
                results.add(result);
            }
        }
        results.sort(Comparator.comparing(MatchResult::getScore).reversed());
        if (results.size() > topN) {
            results = new ArrayList<>(results.subList(0, topN));
        }
        for (MatchResult result : results) {
            saveOrUpdate(result);
        }
        if (!results.isEmpty() && found.getUserId() != null) {
            MatchResult best = results.get(0);
            LostItem lost = lostItemMapper.selectById(best.getLostItemId());
            if (lost != null && !Objects.equals(lost.getUserId(), found.getUserId())) {
                notificationService.push(found.getUserId(), "MATCH",
                        "发现疑似失主：" + lost.getTitle(),
                        "系统为你登记的物品匹配到相似度 " + Math.round(best.getScore() * 100) + "% 的失物记录",
                        best.getId());
            }
        }
        return results;
    }

    public List<MatchResult> listForLost(Long lostId) {
        return matchResultMapper.selectList(Wrappers.<MatchResult>lambdaQuery()
                .eq(MatchResult::getLostItemId, lostId)
                .orderByDesc(MatchResult::getScore));
    }

    public List<MatchResult> listForFound(Long foundId) {
        return matchResultMapper.selectList(Wrappers.<MatchResult>lambdaQuery()
                .eq(MatchResult::getFoundItemId, foundId)
                .orderByDesc(MatchResult::getScore));
    }

    private void saveOrUpdate(MatchResult result) {
        MatchResult existing = matchResultMapper.selectOne(Wrappers.<MatchResult>lambdaQuery()
                .eq(MatchResult::getLostItemId, result.getLostItemId())
                .eq(MatchResult::getFoundItemId, result.getFoundItemId())
                .last("limit 1"));
        result.setUpdatedAt(LocalDateTime.now());
        if (existing == null) {
            result.setStatus("PENDING");
            matchResultMapper.insert(result);
        } else {
            result.setId(existing.getId());
            result.setStatus(existing.getStatus());
            matchResultMapper.updateById(result);
        }
    }

    private MatchResult score(LostItem lost, FoundItem found, Map<Long, Location> locations) {
        double category = MatchScoring.categoryScore(lost.getCategoryId(), found.getCategoryId());
        String lostText = lost.getTitle() + " " + nullToEmpty(lost.getDescription());
        String foundText = found.getTitle() + " " + nullToEmpty(found.getDescription());
        double text = MatchScoring.round4(MatchScoring.textScore(lostText, foundText));
        ImageMatch imageMatch = imageMatch(lost.getId(), found.getId());
        double image = imageMatch.score();
        double time = MatchScoring.round4(MatchScoring.timeScore(lost.getLostTime(), found.getFoundTime()));
        double geo = geoScore(lost.getLocationId(), found.getLocationId(), locations);
        double total = MatchScoring.weightedTotal(category, text, image, time, geo);

        MatchResult result = new MatchResult();
        result.setLostItemId(lost.getId());
        result.setFoundItemId(found.getId());
        result.setScore(MatchScoring.round4(total));
        result.setCategoryScore(MatchScoring.round4(category));
        result.setTextScore(text);
        result.setImageScore(MatchScoring.round4(image));
        result.setTimeScore(time);
        result.setGeoScore(MatchScoring.round4(geo));

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("weights", MatchScoring.weights());
        detail.put("category", MatchScoring.round4(category));
        detail.put("text", text);
        detail.put("image", imageMatch.toDetail());
        detail.put("time", time);
        detail.put("geo", MatchScoring.round4(geo));
        detail.put("explain", imageMatch.available()
                ? "类别一致优先，文本使用字符二元组 Jaccard 相似度，图像使用 pHash(0.6)+色彩直方图(0.4)，时间与距离按指数衰减。"
                : "类别一致优先，文本使用字符二元组 Jaccard 相似度，时间与距离按指数衰减；任一侧缺少可解析图片特征时图像分取中性 0.5。");
        try {
            result.setDetailJson(objectMapper.writeValueAsString(detail));
        } catch (JsonProcessingException e) {
            result.setDetailJson("{}");
        }
        return result;
    }

    private ImageMatch imageMatch(Long lostId, Long foundId) {
        List<ItemImage> lostImages = itemImageMapper.selectList(Wrappers.<ItemImage>lambdaQuery()
                .eq(ItemImage::getItemType, "LOST").eq(ItemImage::getItemId, lostId));
        List<ItemImage> foundImages = itemImageMapper.selectList(Wrappers.<ItemImage>lambdaQuery()
                .eq(ItemImage::getItemType, "FOUND").eq(ItemImage::getItemId, foundId));
        if (lostImages.isEmpty() || foundImages.isEmpty()) {
            return ImageMatch.neutral();
        }
        ImageMatch best = null;
        for (ItemImage lostImage : lostImages) {
            for (ItemImage foundImage : foundImages) {
                ImageFeatureUtil.MatchInfo info = ImageFeatureUtil.match(
                        lostImage.getPhash(), lostImage.getColorFeature(),
                        foundImage.getPhash(), foundImage.getColorFeature());
                if (!info.available()) {
                    continue;
                }
                if (best == null || info.score() > best.rawScore) {
                    best = new ImageMatch(true, info.score(), info.phash(), info.color());
                }
            }
        }
        return best == null ? ImageMatch.neutral() : best;
    }

    private record ImageMatch(boolean available, double rawScore, Double phash, Double color) {
        static ImageMatch neutral() {
            return new ImageMatch(false, MatchScoring.NEUTRAL_SCORE, null, null);
        }

        double score() {
            return MatchScoring.round4(rawScore);
        }

        Map<String, Object> toDetail() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("available", available);
            map.put("score", score());
            map.put("phash", phash == null ? null : MatchScoring.round4(phash));
            map.put("color", color == null ? null : MatchScoring.round4(color));
            return map;
        }
    }

    private boolean withinWindow(LocalDateTime lostTime, LocalDateTime foundTime) {
        if (lostTime == null || foundTime == null) {
            return true;
        }
        return Math.abs(Duration.between(lostTime, foundTime).toHours()) <= windowHours;
    }

    private boolean withinDistance(Long lostLocationId, Long foundLocationId, Map<Long, Location> locations) {
        if (lostLocationId == null || foundLocationId == null) {
            return true;
        }
        Location a = locations.get(lostLocationId);
        Location b = locations.get(foundLocationId);
        if (a == null || b == null || a.getLatitude() == null || a.getLongitude() == null
                || b.getLatitude() == null || b.getLongitude() == null) {
            return true;
        }
        return MatchScoring.haversine(a.getLatitude(), a.getLongitude(), b.getLatitude(), b.getLongitude())
                <= maxDistanceMeters;
    }

    private double geoScore(Long lostLocationId, Long foundLocationId, Map<Long, Location> locations) {
        if (lostLocationId == null || foundLocationId == null) {
            return MatchScoring.NEUTRAL_SCORE;
        }
        Location a = locations.get(lostLocationId);
        Location b = locations.get(foundLocationId);
        if (a == null || b == null || a.getLatitude() == null || a.getLongitude() == null
                || b.getLatitude() == null || b.getLongitude() == null) {
            return MatchScoring.NEUTRAL_SCORE;
        }
        double distance = MatchScoring.haversine(a.getLatitude(), a.getLongitude(), b.getLatitude(), b.getLongitude());
        return MatchScoring.round4(MatchScoring.geoScore(distance));
    }

    private Map<Long, Location> loadLocations() {
        Map<Long, Location> map = new HashMap<>();
        for (Location location : locationMapper.selectList(null)) {
            map.put(location.getId(), location);
        }
        return map;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
