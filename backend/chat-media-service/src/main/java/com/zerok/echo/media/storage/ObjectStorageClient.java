package com.zerok.echo.media.storage;

/** 对 MinIO 或其他已配置对象存储服务的抽象。 */
public interface ObjectStorageClient {
    String createUploadUrl(String objectKey);

    String createDownloadUrl(String objectKey);
}
