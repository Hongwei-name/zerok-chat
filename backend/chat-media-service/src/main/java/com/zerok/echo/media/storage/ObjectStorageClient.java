package com.zerok.echo.media.storage;

/** Abstraction over MinIO or another configured object-storage provider. */
public interface ObjectStorageClient {
    String createUploadUrl(String objectKey);

    String createDownloadUrl(String objectKey);
}
