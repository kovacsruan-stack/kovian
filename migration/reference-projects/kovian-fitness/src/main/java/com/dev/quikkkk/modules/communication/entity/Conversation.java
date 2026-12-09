package com.dev.quikkkk.modules.communication.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.User;
import jakarta.persistence.*;

@Entity
@Table(name="conversations", indexes={
    @Index(name="idx_conversation_user_a", columnList="user_a_id"),
    @Index(name="idx_conversation_user_b", columnList="user_b_id")
})
public class Conversation extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="user_a_id", nullable=false)
    private User userA;

    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="user_b_id", nullable=false)
    private User userB;

    @Column(nullable=false)
    private boolean active=true;

    @Column(length=180)
    private String title;

    @Column(name="conversation_type", nullable=false, length=40)
    private String conversationType="DIRECT";

    @Column(name="assigned_user_id", length=36)
    private String assignedUserId;

    @Column(name="last_message_at")
    private java.time.LocalDateTime lastMessageAt;

    @Column(name="closed_at")
    private java.time.LocalDateTime closedAt;

    @Column(name="metadata", columnDefinition="jsonb")
    private String metadata;

    public String getTitle(){return title;}
    public void setTitle(String v){title=v;}
    public String getConversationType(){return conversationType;}
    public void setConversationType(String v){conversationType=v;}
    public String getAssignedUserId(){return assignedUserId;}
    public void setAssignedUserId(String v){assignedUserId=v;}
    public java.time.LocalDateTime getLastMessageAt(){return lastMessageAt;}
    public void setLastMessageAt(java.time.LocalDateTime v){lastMessageAt=v;}
    public java.time.LocalDateTime getClosedAt(){return closedAt;}
    public void setClosedAt(java.time.LocalDateTime v){closedAt=v;}
    public User getUserA(){return userA;}
    public void setUserA(User v){userA=v;}
    public User getUserB(){return userB;}
    public void setUserB(User v){userB=v;}
    public boolean isActive(){return active;}
    public void setActive(boolean v){active=v;}
    public String getMetadata(){return metadata;}
    public void setMetadata(String v){metadata=v;}
}
