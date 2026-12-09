package com.dev.quikkkk.modules.communication.service;
import com.dev.quikkkk.modules.communication.dto.*;
import com.dev.quikkkk.core.dto.MessageResponse;
import java.util.*;
public interface CommunicationService { List<ConversationResponse> conversations(); ConversationResponse open(String otherUserId); ConversationResponse openSupport(String clientUserId); ConversationResponse createTeam(String title, List<String> participantIds); List<ChatMessageResponse> messages(String conversationId,int page,int size); List<ChatMessageResponse> searchMessages(String conversationId,String query,int page,int size); ChatMessageResponse send(String conversationId,ChatMessageRequest request); ChatMessageResponse editMessage(String conversationId,String messageId,String content); MessageResponse markRead(String conversationId); MessageResponse setStatus(String conversationId,boolean active); MessageResponse assign(String conversationId,String assigneeUserId); }
