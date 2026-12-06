package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户关系记录表实体类
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_relations")
public class RelationEntity extends BaseEntity {


    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;

    /**
     * 目标用户ID
     */
    private Long targetUserId;

    /**
     * 关系类型: 1-好友, 2-拉黑, 3-关注
     */
    private Integer relationType;

    /**
     * 状态: 0-申请中, 1-已建立
     */
    private Integer status;

}