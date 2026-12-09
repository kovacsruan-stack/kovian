package com.dev.quikkkk.modules.communication.service;

import com.dev.quikkkk.modules.communication.entity.Conversation;
import com.dev.quikkkk.modules.communication.repository.IConversationRepository;
import com.dev.quikkkk.modules.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConversationCreationService {

    private final IConversationRepository conversations;

    public ConversationCreationService(IConversationRepository conversations) {
        this.conversations = conversations;
    }

    /**
     * Creates a conversation in an independent transaction so a unique-key
     * race does not mark the caller transaction as rollback-only.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Conversation create(User userA, User userB) {
        Conversation conversation = new Conversation();
        conversation.setUserA(userA);
        conversation.setUserB(userB);
        return conversations.saveAndFlush(conversation);
    }
}
