package com.campusfind.conversation.dto;

import java.util.UUID;

/** The viewer's ID is populated only for their own member row. */
public record ConversationMemberResponse(UUID userPublicId, String fullName, String roleSnapshot) { }
