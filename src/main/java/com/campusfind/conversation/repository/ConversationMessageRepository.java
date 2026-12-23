package com.campusfind.conversation.repository;

import com.campusfind.conversation.entity.ConversationMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessage, Long> {
    List<ConversationMessage> findByConversation_ConversationIdOrderByCreatedAtAscMessageIdAsc(Integer conversationId);
    java.util.Optional<ConversationMessage> findTopByConversation_ConversationIdOrderByCreatedAtDescMessageIdDesc(
            Integer conversationId);
}
