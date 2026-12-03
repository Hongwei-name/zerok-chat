package com.zerok.echo.audit.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** Immutable operator action metadata for administrative auditing. */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("admin_audit_log")
public class AuditLogEntity extends BaseEntity {
    private Long operatorId;
    private String action;
    private String targetType;
    private String targetId;








}
