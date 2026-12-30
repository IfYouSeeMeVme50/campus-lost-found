package com.campus.lostfound.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 多因素匹配的纯计算部分：类别、文本、图像、时间、地理加权评分。
 * 独立成类便于单元测试回归。
 */
public final class MatchScoring {

    public static final double W_CATEGORY = 0.28;
    public static final double W_TEXT = 0.27;
    public static final double W_IMAGE = 0.10;
    public static final double W_TIME = 0.18;
    public static final double W_GEO = 0.17;
    public static final double NEUTRAL_SCORE = 0.5;
    private static final double EARTH_RADIUS_METERS = 6371000;

    private MatchScoring() {
    }

    public static Map<String, Double> weights() {
        Map<String, Double> weights = new LinkedHashMap<>();
        weights.put("category", W_CATEGORY);
        weights.put("text", W_TEXT);
        weights.put("image", W_IMAGE);
        weights.put("time", W_TIME);
        weights.put("geo", W_GEO);
        return weights;
    }

    public static double categoryScore(Long lostCategoryId, Long foundCategoryId) {
        return lostCategoryId != null && Objects.equals(lostCategoryId, foundCategoryId) ? 1.0 : 0.0;
    }

    public static Set<String> tokens(String text) {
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

    public static double jaccard(Set<String> a, Set<String> b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return union.isEmpty() ? 0 : (double) intersection.size() / union.size();
    }

    public static double textScore(String lostText, String foundText) {
        return jaccard(tokens(lostText), tokens(foundText));
    }

    /**
     * 时间衰减：无时间信息取中性 0.5，否则 exp(-小时差 / 72)。
     */
    public static double timeScore(LocalDateTime lostTime, LocalDateTime foundTime) {
        if (lostTime == null || foundTime == null) {
            return NEUTRAL_SCORE;
        }
        double hours = Math.abs(Duration.between(lostTime, foundTime).toMinutes()) / 60.0;
        return Math.exp(-hours / 72.0);
    }

    /**
     * 地理衰减：按距离 exp(-米 / 500)；无坐标信息时在调用前取中性 0.5。
     */
    public static double geoScore(double distanceMeters) {
        return Math.exp(-Math.max(0, distanceMeters) / 500.0);
    }

    public static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_RADIUS_METERS * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public static double weightedTotal(double category, double text, double image, double time, double geo) {
        return category * W_CATEGORY + text * W_TEXT + image * W_IMAGE + time * W_TIME + geo * W_GEO;
    }

    public static double round4(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
