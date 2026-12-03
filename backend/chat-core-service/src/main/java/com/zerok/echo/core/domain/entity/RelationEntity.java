package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** User-to-user relationship record. */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_relation")
public class RelationEntity extends BaseEntity {
    private Long userId;
    private Long relatedUserId;
    private String status;






}
