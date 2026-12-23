package com.campusfind.conversation.repository;

import com.campusfind.conversation.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository extends JpaRepository<Conversation, Integer> {
    List<Conversation> findDistinctByMembers_User_UserIdOrderByLastMessageAtDesc(Integer userId);
    Optional<Conversation> findByPublicId(UUID publicId);
    Optional<Conversation> findFirstByClaim_ClaimIdOrderByCreatedAtAsc(Integer claimId);
    Optional<Conversation> findFirstByItemReport_ReportIdOrderByCreatedAtAsc(Integer reportId);
}
