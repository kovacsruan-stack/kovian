package com.dev.quikkkk.modules.communication.controller;
import com.dev.quikkkk.modules.communication.dto.*;
import com.dev.quikkkk.modules.communication.service.CommunicationService;
import com.dev.quikkkk.core.dto.MessageResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/v1/communications") public class CommunicationController {
 private final CommunicationService service; public CommunicationController(CommunicationService s){service=s;}
 @GetMapping @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')") public List<ConversationResponse> conversations(){return service.conversations();}
 @PostMapping("/conversations/{userId}") @PreAuthorize("isAuthenticated()") public ConversationResponse open(@PathVariable String userId){return service.open(userId);}
 @PostMapping("/support/{clientUserId}") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public ConversationResponse support(@PathVariable String clientUserId){return service.openSupport(clientUserId);}
 @PostMapping("/team") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public ConversationResponse team(@RequestParam String title,@RequestBody List<String> participantIds){return service.createTeam(title,participantIds);}
 @GetMapping("/conversations/{conversationId}/messages") @PreAuthorize("isAuthenticated()") public List<ChatMessageResponse> messages(@PathVariable String conversationId,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="50")int size){return service.messages(conversationId,page,size);}
 @GetMapping("/conversations/{conversationId}/messages/search") @PreAuthorize("isAuthenticated()") public List<ChatMessageResponse> search(@PathVariable String conversationId,@RequestParam String q,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="50")int size){return service.searchMessages(conversationId,q,page,size);}
 @PostMapping("/conversations/{conversationId}/read") @PreAuthorize("isAuthenticated()") public MessageResponse markRead(@PathVariable String conversationId){return service.markRead(conversationId);}
 @PostMapping("/conversations/{conversationId}/messages") @PreAuthorize("isAuthenticated()") public ChatMessageResponse send(@PathVariable String conversationId,@Valid @RequestBody ChatMessageRequest request){return service.send(conversationId,request);}
 @PatchMapping("/conversations/{conversationId}/messages/{messageId}") @PreAuthorize("isAuthenticated()") public ChatMessageResponse edit(@PathVariable String conversationId,@PathVariable String messageId,@RequestBody Map<String,String> body){return service.editMessage(conversationId,messageId,body.get("content"));}
 @PatchMapping("/conversations/{conversationId}/status") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public MessageResponse status(@PathVariable String conversationId,@RequestParam boolean active){return service.setStatus(conversationId,active);}
 @PatchMapping("/conversations/{conversationId}/assignment") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public MessageResponse assignment(@PathVariable String conversationId,@RequestParam String assigneeUserId){return service.assign(conversationId,assigneeUserId);}
}