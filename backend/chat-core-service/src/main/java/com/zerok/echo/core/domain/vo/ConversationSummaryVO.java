package com.zerok.echo.core.domain.vo;

/** 核心服务提供的会话摘要视图。 */
public record ConversationSummaryVO(String conversationId, String title, long unreadCount) {
}
