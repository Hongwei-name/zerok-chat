package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** Conversation metadata used by the core messaging domain. */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("conversation")
public class ConversationEntity extends BaseEntity {
    private String conversationType;
    private String title;




}
