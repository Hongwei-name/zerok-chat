package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** Persisted message fields owned by the core service. */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("message")
public class MessageEntity extends BaseEntity {
    private String conversationId;
    private Long senderId;
    private String clientMessageId;
    private String content;
    private Long sequence;










}
