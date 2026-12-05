package com.zerok.echo.media.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 媒体元数据记录；二进制内容保留在对象存储中。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("media_asset")
public class MediaEntity extends BaseEntity {
    private Long ownerId;
    private String objectKey;
    private String mediaType;
    private Long sizeBytes;








}
