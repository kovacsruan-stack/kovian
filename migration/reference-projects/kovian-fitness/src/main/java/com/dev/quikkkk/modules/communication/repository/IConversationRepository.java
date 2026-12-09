package com.dev.quikkkk.modules.communication.repository;
import com.dev.quikkkk.modules.communication.entity.Conversation;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface IConversationRepository extends JpaRepository<Conversation,String>{
 @Query("select c from Conversation c where (c.userA.id=:a and c.userB.id=:b) or (c.userA.id=:b and c.userB.id=:a)") Optional<Conversation> findBetween(@Param("a")String a,@Param("b")String b);
 @Query(value="select c.* from conversations c where c.id in (select cp.conversation_id from conversation_participants cp where cp.user_id=:u and cp.left_at is null) order by c.last_message_at desc nulls last,c.last_modified_date desc",nativeQuery=true) List<Conversation> findForUser(@Param("u")String u);
 @Query(value="select c.* from conversations c where c.id=:id and c.active=true and exists(select 1 from conversation_participants cp where cp.conversation_id=c.id and cp.user_id=:u and cp.left_at is null)",nativeQuery=true) Optional<Conversation> findAccessible(@Param("id")String id,@Param("u")String u);
 @Query(value="select c.* from conversations c where c.id=:id and exists(select 1 from conversation_participants cp where cp.conversation_id=c.id and cp.user_id=:u and cp.left_at is null)",nativeQuery=true) Optional<Conversation> findAccessibleAnyStatus(@Param("id")String id,@Param("u")String u);
}