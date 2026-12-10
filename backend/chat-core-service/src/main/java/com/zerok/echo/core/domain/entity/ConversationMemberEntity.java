package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;


@Data
@TableName("conversation_members")
public class ConversationMemberEntity {


    private Long convId;


    private Long userId;


    private String role;


    private LocalDateTime mutedUntil;


    private Boolean pinned;


    private Long lastReadSeq;


    private String draft;


    private LocalDateTime draftUpdatedAt;


    private LocalDateTime joinedAt;


    private LocalDateTime leftAt;
}