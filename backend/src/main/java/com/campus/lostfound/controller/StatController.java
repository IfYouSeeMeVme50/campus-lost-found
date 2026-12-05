package com.campus.lostfound.controller;

import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.entity.Category;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.Location;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.mapper.CategoryMapper;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.HandoverMapper;
import com.campus.lostfound.mapper.LocationMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.mapper.MatchResultMapper;
import com.campus.lostfound.mapper.UserMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatController {

    private final UserMapper userMapper;
    private final LostItemMapper lostItemMapper;
    private final FoundItemMapper foundItemMapper;
    private final CategoryMapper categoryMapper;
    private final LocationMapper locationMapper;
    private final MatchResultMapper matchResultMapper;
    private final HandoverMapper handoverMapper;

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        long users = userMapper.selectCount(null);
        long lost = lostItemMapper.selectCount(null);
        long found = foundItemMapper.selectCount(null);
        long openLost = lostItemMapper.selectCount(Wrappers.<LostItem>lambdaQuery()
                .eq(LostItem::getStatus, "OPEN"));
        long openFound = foundItemMapper.selectCount(Wrappers.<FoundItem>lambdaQuery()
                .eq(FoundItem::getStatus, "OPEN"));
        long handovers = handoverMapper.selectCount(null);
        long matches = matchResultMapper.selectCount(null);
        double successRate = found == 0 ? 0 : Math.round(handovers * 1000.0 / found) / 10.0;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("users", users);
        result.put("lostItems", lost);
        result.put("foundItems", found);
        result.put("openLost", openLost);
        result.put("openFound", openFound);
        result.put("matches", matches);
        result.put("completedHandovers", handovers);
        result.put("successRate", successRate);
        return ApiResponse.ok(result);
    }

    @GetMapping("/categories")
    public ApiResponse<List<Map<String, Object>>> categories() {
        Map<Long, String> names = new HashMap<>();
        for (Category category : categoryMapper.selectList(null)) {
            names.put(category.getId(), category.getName());
        }
        Map<Long, long[]> counts = new HashMap<>();
        for (LostItem item : lostItemMapper.selectList(null)) {
            counts.computeIfAbsent(item.getCategoryId(), k -> new long[2])[0]++;
        }
        for (FoundItem item : foundItemMapper.selectList(null)) {
            counts.computeIfAbsent(item.getCategoryId(), k -> new long[2])[1]++;
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Long, long[]> entry : counts.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("categoryId", entry.getKey());
            row.put("name", entry.getKey() == null ? "未分类" : names.getOrDefault(entry.getKey(), "其他"));
            row.put("lost", entry.getValue()[0]);
            row.put("found", entry.getValue()[1]);
            result.add(row);
        }
        result.sort(Comparator.comparingLong(m -> -(((Number) m.get("lost")).longValue()
                + ((Number) m.get("found")).longValue())));
        return ApiResponse.ok(result);
    }

    @GetMapping("/trend")
    public ApiResponse<List<Map<String, Object>>> trend() {
        LocalDate start = LocalDate.now().minusDays(6);
        LocalDateTime startTime = start.atStartOfDay();
        Map<String, long[]> buckets = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            buckets.put(start.plusDays(i).toString(), new long[2]);
        }
        for (LostItem item : lostItemMapper.selectList(Wrappers.<LostItem>lambdaQuery()
                .ge(LostItem::getCreatedAt, startTime))) {
            String key = item.getCreatedAt().toLocalDate().toString();
            if (buckets.containsKey(key)) {
                buckets.get(key)[0]++;
            }
        }
        for (FoundItem item : foundItemMapper.selectList(Wrappers.<FoundItem>lambdaQuery()
                .ge(FoundItem::getCreatedAt, startTime))) {
            String key = item.getCreatedAt().toLocalDate().toString();
            if (buckets.containsKey(key)) {
                buckets.get(key)[1]++;
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, long[]> entry : buckets.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", entry.getKey());
            row.put("lost", entry.getValue()[0]);
            row.put("found", entry.getValue()[1]);
            result.add(row);
        }
        return ApiResponse.ok(result);
    }

    @GetMapping("/locations")
    public ApiResponse<List<Map<String, Object>>> locations() {
        Map<Long, String> names = new HashMap<>();
        for (Location location : locationMapper.selectList(null)) {
            names.put(location.getId(), location.getName());
        }
        Map<Long, Integer> counts = new HashMap<>();
        for (LostItem item : lostItemMapper.selectList(null)) {
            if (item.getLocationId() != null) {
                counts.merge(item.getLocationId(), 1, Integer::sum);
            }
        }
        for (FoundItem item : foundItemMapper.selectList(null)) {
            if (item.getLocationId() != null) {
                counts.merge(item.getLocationId(), 1, Integer::sum);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
                .limit(8)
                .forEach(entry -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("locationId", entry.getKey());
                    row.put("name", names.getOrDefault(entry.getKey(), "未知地点"));
                    row.put("count", entry.getValue());
                    result.add(row);
                });
        return ApiResponse.ok(result);
    }
}
