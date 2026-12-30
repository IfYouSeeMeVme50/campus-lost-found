package com.campus.lostfound.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.common.PageResult;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.ItemImage;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.MatchResult;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.ItemImageMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.mapper.MatchResultMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ItemService {

    private final LostItemMapper lostItemMapper;
    private final FoundItemMapper foundItemMapper;
    private final ItemImageMapper imageMapper;
    private final MatchResultMapper matchResultMapper;
    private final MatchService matchService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public PageResult<LostItem> pageLost(long page, long size, String keyword, Long categoryId,
                                         String status, Long userId) {
        LambdaQueryWrapper<LostItem> wrapper = Wrappers.lambdaQuery();
        wrapper.and(keyword != null && !keyword.isBlank(), w -> w
                .like(LostItem::getTitle, keyword).or().like(LostItem::getDescription, keyword));
        wrapper.eq(categoryId != null, LostItem::getCategoryId, categoryId);
        wrapper.eq(status != null && !status.isBlank(), LostItem::getStatus, status);
        wrapper.eq(userId != null, LostItem::getUserId, userId);
        wrapper.orderByDesc(LostItem::getId);
        return PageResult.of(lostItemMapper.selectPage(new Page<>(page, Math.min(size, 50)), wrapper));
    }

    public PageResult<FoundItem> pageFound(long page, long size, String keyword, Long categoryId,
                                           String status, Long userId) {
        LambdaQueryWrapper<FoundItem> wrapper = Wrappers.lambdaQuery();
        wrapper.and(keyword != null && !keyword.isBlank(), w -> w
                .like(FoundItem::getTitle, keyword).or().like(FoundItem::getDescription, keyword));
        wrapper.eq(categoryId != null, FoundItem::getCategoryId, categoryId);
        wrapper.eq(status != null && !status.isBlank(), FoundItem::getStatus, status);
        wrapper.eq(userId != null, FoundItem::getUserId, userId);
        wrapper.orderByDesc(FoundItem::getId);
        return PageResult.of(foundItemMapper.selectPage(new Page<>(page, Math.min(size, 50)), wrapper));
    }

    public Map<String, Object> detailLost(Long id) {
        LostItem item = lostItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(404, "失物记录不存在");
        }
        item.setViewCount((item.getViewCount() == null ? 0 : item.getViewCount()) + 1);
        lostItemMapper.updateById(item);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("item", item);
        result.put("images", images("LOST", id));
        List<Map<String, Object>> matches = new ArrayList<>();
        for (MatchResult match : matchService.listForLost(id)) {
            FoundItem found = foundItemMapper.selectById(match.getFoundItemId());
            if (found == null) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("match", match);
            row.put("item", found);
            row.put("scorePercent", Math.round(match.getScore() * 100));
            matches.add(row);
        }
        result.put("matches", matches);
        return result;
    }

    public Map<String, Object> detailFound(Long id) {
        FoundItem item = foundItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(404, "拾得记录不存在");
        }
        item.setViewCount((item.getViewCount() == null ? 0 : item.getViewCount()) + 1);
        foundItemMapper.updateById(item);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("item", item);
        result.put("images", images("FOUND", id));
        List<Map<String, Object>> matches = new ArrayList<>();
        for (MatchResult match : matchService.listForFound(id)) {
            LostItem lost = lostItemMapper.selectById(match.getLostItemId());
            if (lost == null) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("match", match);
            row.put("item", lost);
            row.put("scorePercent", Math.round(match.getScore() * 100));
            matches.add(row);
        }
        result.put("matches", matches);
        return result;
    }

    public LostItem createLost(Long userId, Dtos.ItemReq req) {
        LostItem item = new LostItem();
        item.setUserId(userId);
        item.setCategoryId(req.categoryId());
        item.setLocationId(req.locationId());
        item.setTitle(req.title());
        item.setDescription(req.description());
        item.setLostTime(req.time() == null ? LocalDateTime.now() : req.time());
        item.setContact(req.contact());
        item.setStatus("OPEN");
        item.setViewCount(0);
        item.setCoverUrl(firstImage(req.images()));
        lostItemMapper.insert(item);
        saveImages("LOST", item.getId(), req.images());
        matchService.runForLost(item.getId());
        return item;
    }

    public FoundItem createFound(Long userId, Dtos.ItemReq req) {
        FoundItem item = new FoundItem();
        item.setUserId(userId);
        item.setCategoryId(req.categoryId());
        item.setLocationId(req.locationId());
        item.setTitle(req.title());
        item.setDescription(req.description());
        item.setFoundTime(req.time() == null ? LocalDateTime.now() : req.time());
        item.setStoragePlace(req.storagePlace());
        item.setContact(req.contact());
        item.setStatus("OPEN");
        item.setViewCount(0);
        item.setCoverUrl(firstImage(req.images()));
        foundItemMapper.insert(item);
        saveImages("FOUND", item.getId(), req.images());
        matchService.runForFound(item.getId());
        return item;
    }

    public LostItem updateLost(Long id, Dtos.ItemReq req) {
        LostItem item = lostItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(404, "失物记录不存在");
        }
        CurrentUser.requireSelfOrAdmin(item.getUserId());
        item.setCategoryId(req.categoryId());
        item.setLocationId(req.locationId());
        item.setTitle(req.title());
        item.setDescription(req.description());
        item.setLostTime(req.time());
        item.setContact(req.contact());
        item.setUpdatedAt(LocalDateTime.now());
        if (req.images() != null && !req.images().isEmpty()) {
            item.setCoverUrl(firstImage(req.images()));
            saveImages("LOST", id, req.images());
        }
        lostItemMapper.updateById(item);
        matchService.runForLost(id);
        return item;
    }

    public FoundItem updateFound(Long id, Dtos.ItemReq req) {
        FoundItem item = foundItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(404, "拾得记录不存在");
        }
        CurrentUser.requireSelfOrAdmin(item.getUserId());
        item.setCategoryId(req.categoryId());
        item.setLocationId(req.locationId());
        item.setTitle(req.title());
        item.setDescription(req.description());
        item.setFoundTime(req.time());
        item.setStoragePlace(req.storagePlace());
        item.setContact(req.contact());
        item.setUpdatedAt(LocalDateTime.now());
        if (req.images() != null && !req.images().isEmpty()) {
            item.setCoverUrl(firstImage(req.images()));
            saveImages("FOUND", id, req.images());
        }
        foundItemMapper.updateById(item);
        matchService.runForFound(id);
        return item;
    }

    public void deleteLost(Long id) {
        LostItem item = lostItemMapper.selectById(id);
        if (item == null) {
            return;
        }
        CurrentUser.requireSelfOrAdmin(item.getUserId());
        lostItemMapper.deleteById(id);
        imageMapper.delete(Wrappers.<ItemImage>lambdaQuery()
                .eq(ItemImage::getItemType, "LOST").eq(ItemImage::getItemId, id));
        matchResultMapper.delete(Wrappers.<MatchResult>lambdaQuery().eq(MatchResult::getLostItemId, id));
    }

    public void deleteFound(Long id) {
        FoundItem item = foundItemMapper.selectById(id);
        if (item == null) {
            return;
        }
        CurrentUser.requireSelfOrAdmin(item.getUserId());
        foundItemMapper.deleteById(id);
        imageMapper.delete(Wrappers.<ItemImage>lambdaQuery()
                .eq(ItemImage::getItemType, "FOUND").eq(ItemImage::getItemId, id));
        matchResultMapper.delete(Wrappers.<MatchResult>lambdaQuery().eq(MatchResult::getFoundItemId, id));
    }

    public List<ItemImage> images(String type, Long itemId) {
        return imageMapper.selectList(Wrappers.<ItemImage>lambdaQuery()
                .eq(ItemImage::getItemType, type)
                .eq(ItemImage::getItemId, itemId)
                .orderByAsc(ItemImage::getSortOrder));
    }

    private void saveImages(String type, Long itemId, List<String> urls) {
        if (urls == null) {
            return;
        }
        imageMapper.delete(Wrappers.<ItemImage>lambdaQuery()
                .eq(ItemImage::getItemType, type).eq(ItemImage::getItemId, itemId));
        int order = 0;
        for (String url : urls) {
            if (url == null || url.isBlank()) {
                continue;
            }
            ItemImage image = new ItemImage();
            image.setItemType(type);
            image.setItemId(itemId);
            image.setUrl(url);
            image.setSortOrder(order++);
            ImageFeatureUtil.Feature feature = extractFeature(url);
            if (feature != null) {
                image.setPhash(feature.phash());
                image.setColorFeature(feature.colorFeature());
            }
            imageMapper.insert(image);
        }
    }

    /**
     * 仅解析本系统上传目录下的本地图片；外部地址或文件缺失时返回 null，匹配时按中性处理。
     */
    private ImageFeatureUtil.Feature extractFeature(String url) {
        if (url == null || !url.startsWith("/uploads/")) {
            return null;
        }
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path path = root.resolve(url.substring("/uploads/".length())).normalize();
        if (!path.startsWith(root)) {
            return null;
        }
        return ImageFeatureUtil.extract(path);
    }

    private String firstImage(List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return null;
        }
        return urls.stream().filter(Objects::nonNull).findFirst().orElse(null);
    }
}
