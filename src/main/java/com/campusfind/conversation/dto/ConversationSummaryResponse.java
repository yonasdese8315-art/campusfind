package com.campusfind.conversation.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ConversationSummaryResponse(UUID publicId, List<ConversationMemberResponse> members,
                                         String lastMessage, LocalDateTime lastMessageAt) { }
