package com.zerok.echo.core.domain.dto;

/** 由传输适配器传递到消息领域的内部命令。 */
public record MessageCommand(
        String conversationId,
        Long senderId,
        String clientMessageId,
        String content) {
}
