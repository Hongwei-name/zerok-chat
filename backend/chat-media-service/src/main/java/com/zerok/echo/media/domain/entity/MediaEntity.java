package com.zerok.echo.media.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** Media metadata record; binary content remains in object storage. */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("media_asset")
public class MediaEntity extends BaseEntity {
    private Long ownerId;
    private String objectKey;
    private String mediaType;
    private Long sizeBytes;








}
