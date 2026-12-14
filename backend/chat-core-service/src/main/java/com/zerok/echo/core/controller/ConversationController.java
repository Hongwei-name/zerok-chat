package com.zerok.echo.core.controller;

import com.zerok.echo.common.core.result.Result;
import com.zerok.echo.core.config.BearerAuthenticationFilter;
import com.zerok.echo.core.domain.dto.ChatModels.Conversation;
import com.zerok.echo.core.domain.dto.ChatModels.ConversationPage;
import com.zerok.echo.core.domain.dto.ChatModels.DirectRequest;
import com.zerok.echo.core.domain.dto.ChatModels.Message;
import com.zerok.echo.core.domain.dto.ChatModels.MessagePage;
import com.zerok.echo.core.domain.dto.ChatModels.SendRequest;
import com.zerok.echo.core.service.conversation.ConversationService;
import com.zerok.echo.core.service.message.MessageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {
    private final ConversationService conversations;
    private final MessageService messages;

    public ConversationController(ConversationService conversations, MessageService messages) {
        this.conversations = conversations;
        this.messages = messages;
    }

    @PostMapping("/direct")
    public Result<Conversation> saveDirect(
            @RequestAttribute(BearerAuthenticationFilter.AUTHENTICATED_USER_ID_ATTRIBUTE) Long userId,
            @RequestBody DirectRequest request) {
        return Result.success(conversations.saveDirect(userId, request.userId()));
    }

    @GetMapping
    public Result<ConversationPage> listConversations(
            @RequestAttribute(BearerAuthenticationFilter.AUTHENTICATED_USER_ID_ATTRIBUTE) Long userId,
            @RequestParam(required = false) String cursor, @RequestParam(required = false) Integer limit) {
        return Result.success(conversations.listConversations(userId, cursor, limit));
    }

    @GetMapping("/{convId}")
    public Result<Conversation> getConversation(
            @RequestAttribute(BearerAuthenticationFilter.AUTHENTICATED_USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String convId) {
        return Result.success(conversations.getConversation(userId, convId));
    }

    @GetMapping("/{convId}/messages")
    public Result<MessagePage> listMessages(
            @RequestAttribute(BearerAuthenticationFilter.AUTHENTICATED_USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String convId, @RequestParam(required = false) Long beforeSeq,
            @RequestParam(required = false) Long afterSeq, @RequestParam(required = false) Integer limit) {
        return Result.success(messages.listMessages(userId, convId, beforeSeq, afterSeq, limit));
    }

    // 网关转发保留用户 Bearer 凭据，HTTP 路径同样强制成员与关系校验。
    @PostMapping("/{convId}/messages")
    public Result<Message> saveMessage(
            @RequestAttribute(BearerAuthenticationFilter.AUTHENTICATED_USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String convId, @RequestBody SendRequest request) {
        return Result.success(messages.saveMessage(userId, convId, request));
    }
}
