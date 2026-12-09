package com.dev.quikkkk.modules.communication.dto;
import jakarta.validation.constraints.*;
public record ChatMessageRequest(
 @NotBlank @Size(max=5000) String content,
 @Size(max=30) String messageType,
 String replyToMessageId,
 @Size(max=2000) String attachmentUrl,
 @Size(max=255) String attachmentName
) { public ChatMessageRequest(String content){this(content,"TEXT",null,null,null);} }
