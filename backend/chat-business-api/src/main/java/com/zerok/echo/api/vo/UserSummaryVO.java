package com.zerok.echo.api.vo;

/** 可跨服务边界安全共享的公开用户字段。 */
public record UserSummaryVO(Long userId, String displayName, String avatarUrl) {
}
