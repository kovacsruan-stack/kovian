package com.dev.quikkkk.modules.communication.dto;
import java.time.LocalDateTime;
public record ChatMessageResponse(String id,String conversationId,String senderId,String senderName,String content,LocalDateTime createdDate,LocalDateTime readAt,String messageType,String replyToMessageId,LocalDateTime editedAt,String attachmentUrl,String attachmentName){}
