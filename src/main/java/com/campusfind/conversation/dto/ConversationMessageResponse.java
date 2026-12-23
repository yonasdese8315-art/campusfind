package com.campusfind.conversation.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/** The sender ID is populated only when the sender is the current viewer. */
public record ConversationMessageResponse(Long messageId, UUID senderPublicId, String senderName,
                                          String senderRoleSnapshot, String body, LocalDateTime createdAt) { }
