package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;


@Data
@EqualsAndHashCode(callSuper = true)
@TableName("conversations")
public class ConversationEntity extends BaseEntity {


    @TableId(value = "conv_id", type = IdType.ASSIGN_ID)
    private Long convId;


    private String conversationType;


    private String title;


    private Long createdBy;


    private Long lastSeq;


    private Long lastMsgId;


    private String lastMsgPreview;


    private LocalDateTime lastMsgTime;
}