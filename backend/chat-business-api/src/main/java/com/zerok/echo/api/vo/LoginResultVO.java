package com.zerok.echo.api.vo;

/** Authentication result contract; token issuance remains owned by chat-auth. */
public record LoginResultVO(String accessToken, long expiresInSeconds, UserSummaryVO user) {
}
