package com.campusfind.conversation.controller;

import com.campusfind.conversation.dto.ConversationResponse;
import com.campusfind.conversation.dto.ConversationSummaryResponse;
import com.campusfind.conversation.dto.CreateConversationRequest;
import com.campusfind.conversation.dto.SendMessageRequest;
import com.campusfind.conversation.service.ConversationService;
import com.campusfind.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
public class ConversationController {
    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping
    public List<ConversationSummaryResponse> list(@AuthenticationPrincipal CustomUserDetails user) {
        return conversationService.listForUser(user.getUserId());
    }

    @GetMapping("/{publicId}")
    public ConversationResponse get(@PathVariable UUID publicId,
                                    @AuthenticationPrincipal CustomUserDetails user) {
        return conversationService.get(publicId, user.getUserId());
    }

    @PostMapping
    @PreAuthorize("hasRole('OFFICER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationResponse create(@Valid @RequestBody CreateConversationRequest request,
                                       @AuthenticationPrincipal CustomUserDetails user) {
        return conversationService.create(request, user.getUserId());
    }

    @PostMapping("/{publicId}/messages")
    public ConversationResponse send(@PathVariable UUID publicId,
                                     @Valid @RequestBody SendMessageRequest request,
                                     @AuthenticationPrincipal CustomUserDetails user) {
        return conversationService.send(publicId, request, user.getUserId());
    }
}
