package com.dev.quikkkk.modules.communication.repository;
import com.dev.quikkkk.modules.communication.entity.ChatMessage;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface IChatMessageRepository extends JpaRepository<ChatMessage,String>{
 Page<ChatMessage> findByConversationIdOrderByCreatedDateDesc(String id,Pageable pageable);
 @Query("select count(m) from ChatMessage m where m.conversation.id=:conversationId and m.sender.id<>:userId and m.readAt is null") long countUnread(@Param("conversationId") String conversationId,@Param("userId") String userId);
 @Modifying @Query("update ChatMessage m set m.readAt=:now where m.conversation.id=:conversationId and m.sender.id<>:userId and m.readAt is null") int markIncomingRead(@Param("conversationId") String conversationId,@Param("userId") String userId,@Param("now") java.time.LocalDateTime now);
 @Query("select m from ChatMessage m where m.conversation.id=:conversationId and lower(m.content) like lower(concat('%',:query,'%')) order by m.createdDate desc")
 Page<ChatMessage> search(@Param("conversationId") String conversationId,@Param("query") String query,Pageable pageable);
}