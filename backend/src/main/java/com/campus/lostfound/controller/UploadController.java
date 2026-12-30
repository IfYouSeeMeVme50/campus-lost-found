package com.campus.lostfound.controller;

import com.campus.lostfound.common.ApiResponse;
import com.campus.lostfound.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class UploadController {

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @PostMapping("/api/upload")
    public ApiResponse<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择图片文件");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new BizException("图片不能超过 5MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BizException("仅支持图片文件");
        }
        String original = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "jpg";
        if (!List.of("jpg", "jpeg", "png", "gif", "webp", "bmp").contains(ext)) {
            ext = "jpg";
        }
        String folder = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        Path dir = Paths.get(uploadDir, folder).toAbsolutePath();
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(name));
        } catch (IOException e) {
            throw new BizException(500, "图片保存失败");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("url", "/uploads/" + folder + "/" + name);
        result.put("name", original);
        result.put("size", file.getSize());
        com.campus.lostfound.service.ImageFeatureUtil.Feature feature =
                com.campus.lostfound.service.ImageFeatureUtil.extract(dir.resolve(name));
        if (feature != null) {
            result.put("phash", feature.phash());
            result.put("colorFeature", feature.colorFeature());
        }
        return ApiResponse.ok(result);
    }
}
