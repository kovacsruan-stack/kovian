package com.dev.quikkkk.modules.communication.dto;
import java.time.LocalDateTime;
public record ConversationResponse(String id,String otherUserId,String otherUserName,LocalDateTime lastMessageAt,String lastMessage,String conversationType,String title,String assignedUserId,boolean active,long unreadCount){}
