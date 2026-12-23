package com.campusfind.conversation.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ConversationResponse(UUID publicId, LocalDateTime createdAt, LocalDateTime lastMessageAt,
                                   List<ConversationMemberResponse> members,
                                   List<ConversationMessageResponse> messages) { }
