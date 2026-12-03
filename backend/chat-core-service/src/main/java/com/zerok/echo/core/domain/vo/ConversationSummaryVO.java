package com.zerok.echo.core.domain.vo;

/** Core-service view of a conversation summary. */
public record ConversationSummaryVO(String conversationId, String title, long unreadCount) {
}
