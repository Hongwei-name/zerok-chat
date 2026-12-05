package com.zerok.echo.api.dto;

/** 用于提交消息的跨模块命令。 */
public record SendMessageRequestDTO(
        String conversationId,
        String clientMessageId,
        String content,
        String contentType) {
}
