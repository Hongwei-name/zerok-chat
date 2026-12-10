package com.zerok.echo.media.storage;


public interface ObjectStorageClient {
    String createUploadUrl(String objectKey);

    String createDownloadUrl(String objectKey);
}
