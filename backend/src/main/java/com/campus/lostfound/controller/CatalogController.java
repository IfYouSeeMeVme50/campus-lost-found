package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.common.CurrentUser;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.Category;
import com.campus.lostfound.entity.Location;
import com.campus.lostfound.mapper.CategoryMapper;
import com.campus.lostfound.mapper.LocationMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {

    private final CategoryMapper categoryMapper;
    private final LocationMapper locationMapper;

    @GetMapping("/categories")
    public ApiResponse<List<Category>> categories() {
        return ApiResponse.ok(categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                .orderByAsc(Category::getSortOrder).orderByAsc(Category::getId)));
    }

    @PostMapping("/categories")
    public ApiResponse<Category> createCategory(@Valid @RequestBody Dtos.CategoryReq req) {
        CurrentUser.requireAdmin();
        Category category = new Category();
        category.setName(req.name());
        category.setParentId(req.parentId() == null ? 0L : req.parentId());
        category.setIcon(req.icon());
        category.setSortOrder(req.sortOrder() == null ? 0 : req.sortOrder());
        categoryMapper.insert(category);
        return ApiResponse.ok(category);
    }

    @PutMapping("/categories/{id}")
    public ApiResponse<Category> updateCategory(@PathVariable Long id, @Valid @RequestBody Dtos.CategoryReq req) {
        CurrentUser.requireAdmin();
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BizException(404, "分类不存在");
        }
        category.setName(req.name());
        category.setParentId(req.parentId() == null ? 0L : req.parentId());
        category.setIcon(req.icon());
        category.setSortOrder(req.sortOrder() == null ? 0 : req.sortOrder());
        categoryMapper.updateById(category);
        return ApiResponse.ok(category);
    }

    @DeleteMapping("/categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        CurrentUser.requireAdmin();
        categoryMapper.deleteById(id);
        return ApiResponse.ok();
    }

    @GetMapping("/locations")
    public ApiResponse<List<Location>> locations() {
        return ApiResponse.ok(locationMapper.selectList(Wrappers.<Location>lambdaQuery()
                .orderByAsc(Location::getId)));
    }

    @PostMapping("/locations")
    public ApiResponse<Location> createLocation(@Valid @RequestBody Dtos.LocationReq req) {
        CurrentUser.requireAdmin();
        Location location = new Location();
        location.setName(req.name());
        location.setBuilding(req.building());
        location.setLatitude(req.latitude());
        location.setLongitude(req.longitude());
        location.setCampus(req.campus());
        locationMapper.insert(location);
        return ApiResponse.ok(location);
    }

    @DeleteMapping("/locations/{id}")
    public ApiResponse<Void> deleteLocation(@PathVariable Long id) {
        CurrentUser.requireAdmin();
        locationMapper.deleteById(id);
        return ApiResponse.ok();
    }
}
