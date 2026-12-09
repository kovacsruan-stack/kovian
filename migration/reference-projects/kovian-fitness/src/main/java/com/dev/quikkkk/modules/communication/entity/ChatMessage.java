package com.dev.quikkkk.modules.communication.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="chat_messages", indexes={@Index(name="idx_chat_message_conversation_created",columnList="conversation_id,created_date")})
public class ChatMessage extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="conversation_id",nullable=false) private Conversation conversation;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="sender_id",nullable=false) private User sender;
 @Column(nullable=false,columnDefinition="TEXT") private String content;
 @Column(name="read_at") private LocalDateTime readAt;
 @Column(name="message_type",nullable=false,length=30) private String messageType="TEXT";
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="reply_to_message_id") private ChatMessage replyToMessage;
 @Column(name="edited_at") private LocalDateTime editedAt;
 @Column(name="attachment_url",columnDefinition="TEXT") private String attachmentUrl;
 @Column(name="attachment_name",length=255) private String attachmentName;
 public Conversation getConversation(){return conversation;} public void setConversation(Conversation v){conversation=v;} public User getSender(){return sender;} public void setSender(User v){sender=v;} public String getContent(){return content;} public void setContent(String v){content=v;} public LocalDateTime getReadAt(){return readAt;} public void setReadAt(LocalDateTime v){readAt=v;} public String getMessageType(){return messageType;} public void setMessageType(String v){messageType=v;} public ChatMessage getReplyToMessage(){return replyToMessage;} public void setReplyToMessage(ChatMessage v){replyToMessage=v;} public LocalDateTime getEditedAt(){return editedAt;} public void setEditedAt(LocalDateTime v){editedAt=v;} public String getAttachmentUrl(){return attachmentUrl;} public void setAttachmentUrl(String v){attachmentUrl=v;} public String getAttachmentName(){return attachmentName;} public void setAttachmentName(String v){attachmentName=v;}
}