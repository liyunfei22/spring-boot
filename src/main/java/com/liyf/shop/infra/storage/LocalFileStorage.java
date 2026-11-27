package com.liyf.shop.infra.storage;

import com.liyf.shop.common.exception.BizException;
import com.liyf.shop.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * 本地磁盘实现：文件落在 {@code app.upload.dir}（./data/upload），
 * 通过 {@code WebConfig} 把 {@code /uploads/**} 静态映射到该目录由 Web 容器直接吐出来。
 */
@Component
@RequiredArgsConstructor
public class LocalFileStorage implements FileStorage {

    private static final DateTimeFormatter SUB_DIR = DateTimeFormatter.ofPattern("yyyy/MM");

    private final AppProperties appProperties;

    @Override
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("上传文件为空");
        }
        String ext = extensionOf(file.getOriginalFilename());
        validateExtension(ext);

        String sub = LocalDate.now().format(SUB_DIR);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String urlPath = appProperties.getUpload().getUrlPrefix() + "/" + sub + "/" + filename;

        Path target = resolve(urlPath);
        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new BizException("文件保存失败: " + e.getMessage());
        }
        return urlPath;
    }

    @Override
    public void delete(String urlPath) {
        if (urlPath == null || !urlPath.startsWith(appProperties.getUpload().getUrlPrefix())) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(urlPath));
        } catch (IOException ignore) {
            // 删除失败不影响主流程
        }
    }

    private Path resolve(String urlPath) {
        String prefix = appProperties.getUpload().getUrlPrefix(); // /uploads
        String relative = urlPath.substring(prefix.length());     // /2026/11/xx.png
        if (relative.startsWith("/")) {
            relative = relative.substring(1);
        }
        return Paths.get(appProperties.getUpload().getDir(), relative).normalize();
    }

    private String extensionOf(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return "";
        }
        return originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
    }

    private void validateExtension(String ext) {
        List<String> allowed = appProperties.getUpload().getAllowedExtensions();
        if (allowed == null || allowed.isEmpty()) {
            return;
        }
        if (!allowed.contains(ext)) {
            throw new BizException("不支持的文件类型: " + ext);
        }
    }
}