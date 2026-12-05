package com.zerok.echo.api.vo;

/** 认证结果契约；令牌签发仍由 chat-auth 模块负责。 */
public record LoginResultVO(String accessToken, long expiresInSeconds, UserSummaryVO user) {
}
