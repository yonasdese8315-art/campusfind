package com.campusfind.conversation.repository;

import com.campusfind.conversation.entity.ConversationMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConversationMemberRepository extends JpaRepository<ConversationMember, Integer> {
    boolean existsByConversation_ConversationIdAndUser_UserId(Integer conversationId, Integer userId);
    List<ConversationMember> findByConversation_ConversationIdOrderByJoinedAtAscMemberIdAsc(Integer conversationId);
}
