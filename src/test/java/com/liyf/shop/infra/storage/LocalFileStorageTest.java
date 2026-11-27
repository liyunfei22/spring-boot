package com.liyf.shop.infra.storage;

import com.liyf.shop.common.exception.BizException;
import com.liyf.shop.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 本地文件存储：落盘 + 扩展名白名单，用 @TempDir 隔离，不碰真实 data 目录。 */
class LocalFileStorageTest {

    @TempDir
    Path tempDir;

    private LocalFileStorage storage;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getUpload().setDir(tempDir.toString());
        props.getUpload().setUrlPrefix("/uploads");
        props.getUpload().setAllowedExtensions(List.of("jpg", "png"));
        storage = new LocalFileStorage(props);
    }

    @Test
    @DisplayName("合法文件保存成功，返回 /uploads 路径且文件落盘")
    void storeReturnsUrlAndWritesFile() {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.jpg", "image/jpeg", new byte[]{1, 2, 3});

        String url = storage.store(file);

        assertThat(url).startsWith("/uploads/").endsWith(".jpg");
        Path stored = tempDir.resolve(url.substring("/uploads/".length()));
        assertThat(Files.exists(stored)).isTrue();
    }

    @Test
    @DisplayName("不支持的扩展名抛业务异常")
    void rejectUnsupportedExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "evil.exe", "application/octet-stream", new byte[]{1});

        assertThatThrownBy(() -> storage.store(file))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不支持的文件类型");
    }
}