package com.campusfind.conversation.service;

import com.campusfind.conversation.dto.ConversationResponse;
import com.campusfind.conversation.dto.ConversationSummaryResponse;
import com.campusfind.conversation.dto.CreateConversationRequest;
import com.campusfind.conversation.dto.SendMessageRequest;

import java.util.List;
import java.util.UUID;

public interface ConversationService {
    List<ConversationSummaryResponse> listForUser(Integer userId);
    ConversationResponse get(UUID conversationPublicId, Integer userId);
    ConversationResponse create(CreateConversationRequest request, Integer userId);
    ConversationResponse send(UUID conversationPublicId, SendMessageRequest request, Integer userId);
}
