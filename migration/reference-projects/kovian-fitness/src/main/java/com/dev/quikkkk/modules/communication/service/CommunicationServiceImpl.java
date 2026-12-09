package com.dev.quikkkk.modules.communication.service;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.communication.dto.*;
import com.dev.quikkkk.modules.communication.entity.*;
import com.dev.quikkkk.modules.communication.repository.*;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.notification.dto.request.CreateNotificationRequest;
import com.dev.quikkkk.modules.notification.enums.NotificationPriority;
import com.dev.quikkkk.modules.notification.enums.NotificationType;
import com.dev.quikkkk.modules.notification.service.INotificationService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;
import static com.dev.quikkkk.core.enums.ErrorCode.USER_NOT_FOUND;

@Service @Transactional
public class CommunicationServiceImpl implements CommunicationService {
 private final IConversationRepository conversations; private final org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate jdbc; private final IChatMessageRepository messages; private final IUserRepository users; private final IClientProfileRepository clients; private final ITrainingSessionRepository sessions; private final INotificationService notificationService; private final ConversationCreationService conversationCreationService;
 public CommunicationServiceImpl(IConversationRepository c,IChatMessageRepository m,IUserRepository u,IClientProfileRepository cp,ITrainingSessionRepository s,INotificationService n,ConversationCreationService ccs,org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;conversations=c;messages=m;users=u;clients=cp;sessions=s;notificationService=n;conversationCreationService=ccs;}

 @Override @Transactional(readOnly=true) public List<ConversationResponse> conversations(){
  String me=SecurityUtils.getCurrentUserId();
  return conversations.findForUser(me).stream().filter(c->SecurityUtils.isAdmin()||hasConversationAccess(me,c)).map(c->response(c,me)).toList();
 }
 @Override public ConversationResponse open(String otherUserId){
  String me=SecurityUtils.getCurrentUserId(); if(me.equals(otherUserId))throw new BusinessException(USER_NOT_FOUND);
  User other=users.findById(otherUserId).orElseThrow(()->new BusinessException(USER_NOT_FOUND));
  if(!hasRelationshipAccess(me,otherUserId))throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
  Conversation c=conversations.findBetween(me,otherUserId).orElseGet(()->createConversation(me,other,"DIRECT",""));
  c.setActive(true); c.setClosedAt(null); return response(c,me);
 }
 @Override public ConversationResponse openSupport(String clientUserId){
  String me=SecurityUtils.getCurrentUserId();
  if(!SecurityUtils.isAdmin()&&!SecurityUtils.isTrainer())throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
  if(!hasRelationshipAccess(me,clientUserId))throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
  User client=users.findById(clientUserId).orElseThrow(()->new BusinessException(USER_NOT_FOUND));
  Conversation c=conversations.findBetween(me,clientUserId).orElseGet(()->createConversation(me,client,"SUPPORT","Atendimento"));
  c.setConversationType("SUPPORT"); c.setActive(true); c.setClosedAt(null); c.setAssignedUserId(me); return response(c,me);
 }
 @Override public ConversationResponse createTeam(String title,List<String> participantIds){
  String me=SecurityUtils.getCurrentUserId(); if(!SecurityUtils.isTrainer()&&!SecurityUtils.isAdmin())throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
  LinkedHashSet<String> ids=new LinkedHashSet<>(); ids.add(me); if(participantIds!=null)ids.addAll(participantIds);
  if(ids.size()<2||ids.size()>50||title==null||title.isBlank()||title.length()>180)throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  List<User> members=ids.stream().map(id->users.findById(id).orElseThrow(()->new BusinessException(USER_NOT_FOUND))).toList();
  Conversation c=createConversation(me,members.get(1),"TEAM",title.trim());
  jdbc.update("DELETE FROM conversation_participants WHERE conversation_id=:id",Map.of("id",c.getId()));
  int i=0; for(User u:members){jdbc.update("INSERT INTO conversation_participants(id,conversation_id,user_id,participant_role) VALUES(:id,:conversation,:user,:role)",Map.of("id",UUID.randomUUID().toString(),"conversation",c.getId(),"user",u.getId(),"role",u.getId().equals(me)?"OWNER":"MEMBER"));i++;}
  return response(c,me);
 }
 @Override @Transactional(readOnly=true) public List<ChatMessageResponse> messages(String conversationId,int page,int size){Conversation c=accessible(conversationId);return messages.findByConversationIdOrderByCreatedDateDesc(c.getId(),PageRequest.of(Math.max(page,0),Math.min(Math.max(size,1),100))).getContent().stream().map(this::messageResponse).toList();}
 @Override @Transactional(readOnly=true) public List<ChatMessageResponse> searchMessages(String conversationId,String query,int page,int size){if(query==null||query.isBlank()||query.length()>100)throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);Conversation c=accessible(conversationId);return messages.search(c.getId(),query.trim(),PageRequest.of(Math.max(page,0),Math.min(Math.max(size,1),100))).getContent().stream().map(this::messageResponse).toList();}
 @Override public MessageResponse markRead(String conversationId){Conversation c=accessible(conversationId);String me=SecurityUtils.getCurrentUserId();int updated=messages.markIncomingRead(c.getId(),me,LocalDateTime.now());return new MessageResponse(updated+" messages marked as read");}
 @Override public ChatMessageResponse send(String conversationId,ChatMessageRequest request){
  Conversation c=accessible(conversationId);String me=SecurityUtils.getCurrentUserId();User sender=users.findById(me).orElseThrow(()->new BusinessException(USER_NOT_FOUND));
  String content=request.content()==null?"" : request.content().trim(); if(content.isBlank())throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  ChatMessage m=new ChatMessage();m.setConversation(c);m.setSender(sender);m.setContent(content);m.setReadAt(null);m.setMessageType(request.messageType()==null?"TEXT":request.messageType().trim().toUpperCase(Locale.ROOT));m.setAttachmentUrl(request.attachmentUrl());m.setAttachmentName(request.attachmentName());
  if(request.replyToMessageId()!=null&&!request.replyToMessageId().isBlank())messages.findById(request.replyToMessageId()).filter(x->x.getConversation().getId().equals(c.getId())).ifPresent(m::setReplyToMessage);
  ChatMessage saved=messages.save(m); c.setLastMessageAt(saved.getCreatedDate()); c.setLastModifiedDate(saved.getCreatedDate());
  List<String> recipients=jdbc.queryForList("SELECT user_id FROM conversation_participants WHERE conversation_id=:id AND user_id<>:me AND left_at IS NULL",Map.of("id",c.getId(),"me",me),String.class);
  for(String recipientId:recipients){try{notificationService.sendNotification(CreateNotificationRequest.builder().recipientId(recipientId).type(NotificationType.NEW_MESSAGE).priority(NotificationPriority.NORMAL).title("Nova mensagem").message(sender.getFirstname()+" enviou uma mensagem para você.").actionUrl("/comunicacoes").referenceId(c.getId()).referenceType("CONVERSATION").build());}catch(RuntimeException ignored){}}
  return messageResponse(saved);
 }
 @Override public ChatMessageResponse editMessage(String conversationId,String messageId,String content){
  Conversation c=accessible(conversationId);if(content==null||content.isBlank()||content.length()>5000)throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  ChatMessage m=messages.findById(messageId).filter(x->x.getConversation().getId().equals(c.getId())).orElseThrow(()->new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST));
  if(!m.getSender().getId().equals(SecurityUtils.getCurrentUserId()))throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
  m.setContent(content.trim());m.setEditedAt(LocalDateTime.now());return messageResponse(m);
 }
 @Override public MessageResponse setStatus(String conversationId,boolean active){Conversation c=conversations.findAccessibleAnyStatus(conversationId,SecurityUtils.getCurrentUserId()).orElseThrow(()->new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS));if(!SecurityUtils.isTrainer()&&!SecurityUtils.isAdmin())throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);c.setActive(active);c.setClosedAt(active?null:LocalDateTime.now());return new MessageResponse(active?"Conversa reaberta":"Conversa encerrada");}
 @Override public MessageResponse assign(String conversationId,String assigneeUserId){Conversation c=accessible(conversationId);if(!SecurityUtils.isTrainer()&&!SecurityUtils.isAdmin())throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);users.findById(assigneeUserId).orElseThrow(()->new BusinessException(USER_NOT_FOUND));c.setAssignedUserId(assigneeUserId);jdbc.update("UPDATE conversation_participants SET participant_role='ASSIGNEE' WHERE conversation_id=:id AND user_id=:user",Map.of("id",c.getId(),"user",assigneeUserId));return new MessageResponse("Conversa atribuída");}

 private Conversation accessible(String id){String me=SecurityUtils.getCurrentUserId();return conversations.findAccessible(id,me).orElseThrow(()->new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS));}
 private Conversation createConversation(String me,User other,String type,String title){User mine=users.findById(me).orElseThrow(()->new BusinessException(USER_NOT_FOUND));try{Conversation c=conversationCreationService.create(mine,other);c.setConversationType(type);c.setTitle(title);c.setActive(true);c.setAssignedUserId(type.equals("SUPPORT")?me:null);jdbc.update("INSERT INTO conversation_participants(id,conversation_id,user_id,participant_role) VALUES(:id,:conversation,:user,'OWNER'),(:id2,:conversation,:user2,'MEMBER')",Map.of("id",UUID.randomUUID().toString(),"id2",UUID.randomUUID().toString(),"conversation",c.getId(),"user",me,"user2",other.getId()));return c;}catch(DataIntegrityViolationException ex){return conversations.findBetween(me,other.getId()).orElseThrow(()->ex);}}
 private boolean hasConversationAccess(String me,Conversation c){if(c.getConversationType().equals("TEAM"))return jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM conversation_participants WHERE conversation_id=:id AND user_id=:u AND left_at IS NULL)",Map.of("id",c.getId(),"u",me),Boolean.class);return hasRelationshipAccess(me,c.getUserA().getId().equals(me)?c.getUserB().getId():c.getUserA().getId());}
 private boolean hasRelationshipAccess(String me,String other){if(SecurityUtils.isAdmin())return true;if(SecurityUtils.isTrainer()){var target=clients.findByUserId(other).orElse(null);return target!=null&&sessions.existsSessionWithTrainerUserAndClient(me,target.getId());}if(SecurityUtils.isClient()){var own=clients.findByUserId(me).orElse(null);return own!=null&&sessions.existsSessionWithTrainerUserAndClient(other,own.getId());}return false;}
 private ConversationResponse response(Conversation c,String me){String name;if(c.getConversationType().equals("TEAM"))name=c.getTitle();else{User o=c.getUserA().getId().equals(me)?c.getUserB():c.getUserA();name=(o.getFirstname()+" "+o.getLastname()).trim();}var last=messages.findByConversationIdOrderByCreatedDateDesc(c.getId(),PageRequest.of(0,1)).stream().findFirst().orElse(null);return new ConversationResponse(c.getId(),c.getUserA().getId().equals(me)?c.getUserB().getId():c.getUserA().getId(),name,c.getLastMessageAt(),last==null?null:last.getContent(),c.getConversationType(),c.getTitle(),c.getAssignedUserId(),c.isActive(),messages.countUnread(c.getId(),me));}
 private ChatMessageResponse messageResponse(ChatMessage m){User s=m.getSender();return new ChatMessageResponse(m.getId(),m.getConversation().getId(),s.getId(),(s.getFirstname()+" "+s.getLastname()).trim(),m.getContent(),m.getCreatedDate(),m.getReadAt(),m.getMessageType(),m.getReplyToMessage()==null?null:m.getReplyToMessage().getId(),m.getEditedAt(),m.getAttachmentUrl(),m.getAttachmentName());}
}