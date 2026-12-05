package com.campus.lostfound.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.Location;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.MatchResult;
import com.campus.lostfound.mapper.FoundItemMapper;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final LostItemMapper lostItemMapper;
    private final FoundItemMapper foundItemMapper;
    private final MatchResultMapper matchResultMapper;
    private final LocationMapper locationMapper;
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
            result.setId(result.getId());
        } else {
            result.setId(existing.getId());
            result.setStatus(existing.getStatus());
            matchResultMapper.updateById(result);
        }
    }

    private MatchResult score(LostItem lost, FoundItem found, Map<Long, Location> locations) {
        double category = Objects.equals(lost.getCategoryId(), found.getCategoryId())
                && lost.getCategoryId() != null ? 1.0 : 0.0;
        Set<String> lostTokens = tokens(lost.getTitle() + " " + nullToEmpty(lost.getDescription()));
        Set<String> foundTokens = tokens(found.getTitle() + " " + nullToEmpty(found.getDescription()));
        double text = jaccard(lostTokens, foundTokens);
        double image = 0.5;
        double time = timeScore(lost.getLostTime(), found.getFoundTime());
        double geo = geoScore(lost.getLocationId(), found.getLocationId(), locations);
        double total = category * 0.28 + text * 0.27 + image * 0.10 + time * 0.18 + geo * 0.17;

        MatchResult result = new MatchResult();
        result.setLostItemId(lost.getId());
        result.setFoundItemId(found.getId());
        result.setScore(round(total));
        result.setCategoryScore(round(category));
        result.setTextScore(round(text));
        result.setImageScore(round(image));
        result.setTimeScore(round(time));
        result.setGeoScore(round(geo));

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("weights", Map.of("category", 0.28, "text", 0.27, "image", 0.10, "time", 0.18, "geo", 0.17));
        detail.put("category", round(category));
        detail.put("text", round(text));
        detail.put("image", round(image));
        detail.put("time", round(time));
        detail.put("geo", round(geo));
        detail.put("explain", "类别一致优先，文本使用字符二元组 Jaccard 相似度，时间与距离按指数衰减；图像特征暂为中性占位。");
        try {
            result.setDetailJson(objectMapper.writeValueAsString(detail));
        } catch (JsonProcessingException e) {
            result.setDetailJson("{}");
        }
        return result;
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
        if (a == null || b == null || a.getLatitude() == null || b.getLatitude() == null) {
            return true;
        }
        return haversine(a.getLatitude(), a.getLongitude(), b.getLatitude(), b.getLongitude()) <= maxDistanceMeters;
    }

    private double timeScore(LocalDateTime lostTime, LocalDateTime foundTime) {
        if (lostTime == null || foundTime == null) {
            return 0.5;
        }
        double hours = Math.abs(Duration.between(lostTime, foundTime).toMinutes()) / 60.0;
        return Math.exp(-hours / 72.0);
    }

    private double geoScore(Long lostLocationId, Long foundLocationId, Map<Long, Location> locations) {
        if (lostLocationId == null || foundLocationId == null) {
            return 0.5;
        }
        Location a = locations.get(lostLocationId);
        Location b = locations.get(foundLocationId);
        if (a == null || b == null || a.getLatitude() == null || b.getLatitude() == null) {
            return 0.5;
        }
        double distance = haversine(a.getLatitude(), a.getLongitude(), b.getLatitude(), b.getLongitude());
        return Math.exp(-distance / 500.0);
    }

    private double haversine(double lat1, double lon1, double lat2, double lon2) {
        double earth = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return earth * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private Set<String> tokens(String text) {
        Set<String> result = new HashSet<>();
        if (text == null) {
            return result;
        }
        String clean = text.replaceAll("[\\p{Punct}\\s]+", "");
        for (int i = 0; i + 1 < clean.length(); i++) {
            result.add(clean.substring(i, i + 2));
        }
        for (String word : text.split("[\\s,，。;；、]+")) {
            if (word.length() >= 2) {
                result.add(word);
            }
        }
        return result;
    }

    private double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return union.isEmpty() ? 0 : (double) intersection.size() / union.size();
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

    private double round(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
