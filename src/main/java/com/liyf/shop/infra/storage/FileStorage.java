package com.liyf.shop.infra.storage;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件存储抽象。先面向接口编程，当前只有本地磁盘实现（{@code LocalFileStorage}），
 * 将来换 MinIO/OSS 只需新增一个实现类并切换 Bean，业务代码零改动。
 */
public interface FileStorage {

    /**
     * 保存上传文件，返回对外访问的相对 URL 路径（如 /uploads/2026/11/xxx.png）。
     */
    String store(MultipartFile file);

    /** 删除指定 URL 路径对应的文件。 */
    void delete(String urlPath);
}