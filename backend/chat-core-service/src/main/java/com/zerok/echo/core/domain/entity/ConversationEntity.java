package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

/** 核心消息领域使用的会话元数据。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("conversations")
public class ConversationEntity extends BaseEntity {

    /**
     * 会话ID (主键)
     */
    @TableId(value = "conv_id", type = IdType.ASSIGN_ID)
    private Long convId;

    /**
     * 会话类型 (SINGLE/GROUP)
     */
    private String conversationType;

    /**
     * 会话标题/群名
     */
    private String title;

    /**
     * 创建者ID
     */
    private Long createdBy;

    /**
     * 会话内最新消息的序列号
     */
    private Long lastSeq;

    /**
     * 最新消息ID
     */
    private Long lastMsgId;

    /**
     * 最新消息预览
     */
    private String lastMsgPreview;

    /**
     * 最新消息时间
     */
    private LocalDateTime lastMsgTime;
}