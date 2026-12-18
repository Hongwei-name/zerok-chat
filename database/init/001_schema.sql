-- 回声（Echo）数据库初始化脚本
-- 用途：在空库上一次性建立完整表结构，是 echo_chat 数据库结构的唯一真源。
-- 来源：由本地 MySQL 8.0.46 的 echo_chat 库导出，仅结构，不含任何业务数据。
-- 约定：任何数据库结构变更都必须同步更新本文件与 database/README.md，规则见 database/README.md。
--
-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: echo_chat
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `echo_chat`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `echo_chat` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `echo_chat`;

--
-- Table structure for table `audit_events`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `audit_events` (
  `audit_id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '审计日志ID(自增)',
  `actor_user_id` bigint unsigned DEFAULT NULL COMMENT '操作者用户ID',
  `action` varchar(64) NOT NULL COMMENT '动作(BAN_USER/DELETE_MSG等)',
  `target_type` varchar(32) NOT NULL COMMENT '目标类型(USER/MESSAGE)',
  `target_id` varchar(128) DEFAULT NULL COMMENT '目标ID',
  `reason` varchar(512) DEFAULT NULL COMMENT '操作原因',
  `metadata` json DEFAULT NULL COMMENT '附加信息',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '操作时间',
  PRIMARY KEY (`audit_id`),
  KEY `idx_audit_events_actor` (`actor_user_id`,`created_at`),
  KEY `idx_audit_events_target` (`target_type`,`target_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统审计事件表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `conversation_members`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `conversation_members` (
  `conv_id` bigint unsigned NOT NULL COMMENT '会话ID',
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `role` varchar(16) NOT NULL DEFAULT 'MEMBER' COMMENT '成员角色(OWNER/ADMIN/MEMBER)',
  `muted_until` datetime(3) DEFAULT NULL COMMENT '禁言到期时间',
  `pinned` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否置顶',
  `last_read_seq` bigint unsigned NOT NULL DEFAULT '0' COMMENT '最后已读消息序列号',
  `draft` json DEFAULT NULL COMMENT '草稿内容',
  `draft_updated_at` datetime(3) DEFAULT NULL COMMENT '草稿更新时间',
  `joined_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '加入时间',
  `left_at` datetime(3) DEFAULT NULL COMMENT '退出时间(为空代表在群)',
  PRIMARY KEY (`conv_id`,`user_id`),
  KEY `idx_conversation_members_user` (`user_id`,`joined_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会话成员表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `conversations`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `conversations` (
  `conv_id` bigint unsigned NOT NULL COMMENT '会话ID',
  `conversation_type` varchar(16) NOT NULL COMMENT '会话类型(SINGLE/GROUP)',
  `title` varchar(128) DEFAULT NULL COMMENT '群名称/会话标题',
  `created_by` bigint unsigned DEFAULT NULL COMMENT '创建者用户ID',
  `last_seq` bigint unsigned NOT NULL DEFAULT '0' COMMENT '最新消息序列号',
  `last_msg_id` bigint unsigned DEFAULT NULL COMMENT '最新消息ID',
  `last_msg_preview` varchar(500) DEFAULT NULL COMMENT '最新消息预览文本',
  `last_msg_time` datetime(3) DEFAULT NULL COMMENT '最新消息时间',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`conv_id`),
  KEY `idx_conversations_last_msg_time` (`last_msg_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会话表(单聊/群聊)';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `device_push_tokens`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `device_push_tokens` (
  `push_token_hash` binary(32) NOT NULL COMMENT '推送令牌哈希',
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `device_id` varchar(128) NOT NULL COMMENT '设备ID',
  `platform` varchar(24) NOT NULL COMMENT '平台',
  `app_version` varchar(64) DEFAULT NULL COMMENT 'App版本',
  `push_token_ciphertext` varbinary(2048) NOT NULL COMMENT '加密后的推送Token',
  `is_active` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否有效',
  `last_registered_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '最后注册时间',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`push_token_hash`),
  KEY `idx_device_push_tokens_user` (`user_id`,`device_id`,`is_active`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备推送令牌表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `friendships`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `friendships` (
  `user_low_id` bigint unsigned NOT NULL COMMENT '较小的用户ID',
  `user_high_id` bigint unsigned NOT NULL COMMENT '较大的用户ID',
  `requested_by` bigint unsigned NOT NULL COMMENT '发起申请的用户ID',
  `status` varchar(16) NOT NULL DEFAULT 'PENDING' COMMENT '关系状态(PENDING/ACCEPTED等)',
  `blocked_by_user_id` bigint unsigned DEFAULT NULL COMMENT '拉黑发起方用户ID(为空代表未拉黑)',
  `low_remark` varchar(64) DEFAULT NULL,
  `high_remark` varchar(64) DEFAULT NULL,
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`user_low_id`,`user_high_id`),
  KEY `idx_friendships_requested_by` (`requested_by`,`status`),
  KEY `idx_friendships_blocked_by` (`blocked_by_user_id`,`status`),
  CONSTRAINT `chk_friendships_user_order` CHECK ((`user_low_id` < `user_high_id`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='好友关系表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `media_objects`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `media_objects` (
  `file_key` varchar(255) NOT NULL COMMENT '文件唯一标识',
  `owner_user_id` bigint unsigned NOT NULL COMMENT '上传者用户ID',
  `storage_provider` varchar(24) NOT NULL COMMENT '存储服务商(MinIO/OSS)',
  `object_key` varchar(512) NOT NULL COMMENT '存储桶内对象Key',
  `content_type` varchar(128) NOT NULL COMMENT 'MIME类型',
  `size_bytes` bigint unsigned NOT NULL COMMENT '文件大小(字节)',
  `width` int unsigned DEFAULT NULL COMMENT '宽度',
  `height` int unsigned DEFAULT NULL COMMENT '高度',
  `duration_ms` int unsigned DEFAULT NULL COMMENT '时长(毫秒)',
  `scan_status` varchar(24) NOT NULL DEFAULT 'SCAN_PENDING' COMMENT '扫描状态(SCAN_PENDING/SCAN_PASSED/SCAN_REJECTED)',
  `scan_completed_at` datetime(3) DEFAULT NULL COMMENT '扫描完成时间',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`file_key`),
  KEY `idx_media_objects_owner` (`owner_user_id`,`created_at`),
  KEY `idx_media_objects_scan` (`scan_status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='媒体文件对象表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `message_edit_histories`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `message_edit_histories` (
  `msg_id` bigint unsigned NOT NULL COMMENT '消息ID',
  `version` int unsigned NOT NULL COMMENT '版本号',
  `editor_id` bigint unsigned NOT NULL COMMENT '编辑者用户ID',
  `content` json NOT NULL COMMENT '编辑内容快照',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '编辑时间',
  PRIMARY KEY (`msg_id`,`version`),
  KEY `idx_message_edit_histories_editor` (`editor_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息编辑历史表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `message_outbox`
--

CREATE TABLE `message_outbox` (
  `msg_id` bigint unsigned NOT NULL COMMENT '消息ID',
  `conv_id` bigint unsigned NOT NULL COMMENT '会话ID',
  `payload` json NOT NULL COMMENT '待投递事件JSON',
  `attempts` int unsigned NOT NULL DEFAULT '0' COMMENT '失败尝试次数',
  `published_at` datetime(3) DEFAULT NULL COMMENT '成功投递时间',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`msg_id`),
  KEY `idx_message_outbox_pending` (`published_at`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息事件可靠投递发件箱';

--
-- Table structure for table `message_reactions`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `message_reactions` (
  `conv_id` bigint unsigned NOT NULL COMMENT '会话ID',
  `msg_id` bigint unsigned NOT NULL COMMENT '消息ID',
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `reaction_code` varchar(64) NOT NULL COMMENT '表态代码(LIKE/LOVE等)',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '表态时间',
  PRIMARY KEY (`conv_id`,`msg_id`,`user_id`,`reaction_code`),
  KEY `idx_message_reactions_message` (`conv_id`,`msg_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息表态回应表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `message_read_cursors`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `message_read_cursors` (
  `conv_id` bigint unsigned NOT NULL COMMENT '会话ID',
  `msg_id` bigint unsigned NOT NULL COMMENT '消息ID',
  `user_id` bigint unsigned NOT NULL COMMENT '已读用户ID',
  `read_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '读取时间',
  PRIMARY KEY (`conv_id`,`msg_id`,`user_id`),
  KEY `idx_message_read_cursors_user` (`conv_id`,`user_id`,`read_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息已读游标表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `messages`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `messages` (
  `msg_id` bigint unsigned NOT NULL COMMENT '消息ID(雪花ID)',
  `conv_id` bigint unsigned NOT NULL COMMENT '会话ID',
  `seq` bigint unsigned NOT NULL COMMENT '会话内单调递增序列号',
  `sender_id` bigint unsigned NOT NULL COMMENT '发送者用户ID',
  `client_msg_id` varchar(128) NOT NULL COMMENT '客户端生成的消息ID(幂等)',
  `content_type` varchar(32) NOT NULL COMMENT '消息类型(TEXT/IMAGE/VOICE等)',
  `content` json NOT NULL COMMENT '消息具体内容',
  `reply_to_msg_id` bigint unsigned DEFAULT NULL COMMENT '引用的消息ID',
  `status` varchar(24) NOT NULL DEFAULT 'SENT' COMMENT '消息状态',
  `recalled_at` datetime(3) DEFAULT NULL COMMENT '撤回时间(为空代表未撤回)',
  `version` int unsigned NOT NULL DEFAULT '1' COMMENT '版本号(用于编辑控制)',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '发送时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`msg_id`),
  UNIQUE KEY `uk_messages_conv_seq` (`conv_id`,`seq`),
  UNIQUE KEY `uk_messages_conv_sender_client` (`conv_id`,`sender_id`,`client_msg_id`),
  KEY `idx_messages_conv_created` (`conv_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `schema_migrations`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `schema_migrations` (
  `version` varchar(32) NOT NULL COMMENT '版本号',
  `description` varchar(255) NOT NULL COMMENT '迁移描述',
  `applied_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '执行时间',
  PRIMARY KEY (`version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据库版本迁移记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `user_account`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_account` (
  `user_id` bigint unsigned NOT NULL,
  `account` varchar(64) NOT NULL,
  `password_hash` varchar(100) NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'ACTIVE',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_user_account_account` (`account`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `user_devices`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_devices` (
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `device_id` varchar(128) NOT NULL COMMENT '设备唯一标识',
  `platform` varchar(24) NOT NULL COMMENT '平台(iOS/Android/Web)',
  `client_version` varchar(64) DEFAULT NULL COMMENT '客户端版本号',
  `refresh_token_hash` binary(32) NOT NULL COMMENT '刷新令牌哈希',
  `refresh_token_expires_at` datetime(3) NOT NULL COMMENT '令牌过期时间',
  `last_active_at` datetime(3) DEFAULT NULL COMMENT '最后活跃时间',
  `revoked_at` datetime(3) DEFAULT NULL COMMENT '吊销时间(踢下线)',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`user_id`,`device_id`),
  UNIQUE KEY `uk_user_devices_refresh_hash` (`refresh_token_hash`),
  KEY `idx_user_devices_expiry` (`refresh_token_expires_at`,`revoked_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户设备会话表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `users`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `user_id` bigint unsigned NOT NULL COMMENT '用户唯一标识(雪花ID)',
  `username` varchar(64) NOT NULL COMMENT '账号(唯一)',
  `nickname` varchar(64) NOT NULL COMMENT '用户昵称',
  `avatar_url` varchar(512) DEFAULT NULL COMMENT '头像URL',
  `status` varchar(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '账号状态(如:ACTIVE, BANNED)',
  `account_role` enum('USER','ADMIN') NOT NULL DEFAULT 'USER',
  `privacy_settings` json DEFAULT NULL COMMENT '隐私设置(JSON格式)',
  `last_active_at` datetime(3) DEFAULT NULL COMMENT '最后活跃时间',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_users_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户基础资料表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed
