package com.zerok.echo.api.vo;

/** Public user fields safe to share across service boundaries. */
public record UserSummaryVO(Long userId, String displayName, String avatarUrl) {
}
