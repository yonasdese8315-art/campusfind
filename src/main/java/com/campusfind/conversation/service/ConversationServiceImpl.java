package com.campusfind.conversation.service;

import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.common.exception.UnauthorizedActionException;
import com.campusfind.conversation.dto.ConversationMemberResponse;
import com.campusfind.conversation.dto.ConversationMessageResponse;
import com.campusfind.conversation.dto.ConversationResponse;
import com.campusfind.conversation.dto.ConversationSummaryResponse;
import com.campusfind.conversation.dto.CreateConversationRequest;
import com.campusfind.conversation.dto.SendMessageRequest;
import com.campusfind.conversation.entity.Conversation;
import com.campusfind.conversation.entity.ConversationMember;
import com.campusfind.conversation.entity.ConversationMessage;
import com.campusfind.conversation.repository.ConversationMemberRepository;
import com.campusfind.conversation.repository.ConversationMessageRepository;
import com.campusfind.conversation.repository.ConversationRepository;
import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.notification.service.NotificationService;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ConversationServiceImpl implements ConversationService {
    private final ConversationRepository conversationRepository;
    private final ConversationMemberRepository memberRepository;
    private final ConversationMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final ClaimRepository claimRepository;
    private final ItemReportRepository itemReportRepository;
    private final NotificationService notificationService;

    public ConversationServiceImpl(ConversationRepository conversationRepository,
                                   ConversationMemberRepository memberRepository,
                                   ConversationMessageRepository messageRepository,
                                   UserRepository userRepository,
                                   UserRoleRepository userRoleRepository,
                                   ClaimRepository claimRepository,
                                   ItemReportRepository itemReportRepository,
                                   NotificationService notificationService) {
        this.conversationRepository = conversationRepository;
        this.memberRepository = memberRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.claimRepository = claimRepository;
        this.itemReportRepository = itemReportRepository;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationSummaryResponse> listForUser(Integer userId) {
        return conversationRepository.findDistinctByMembers_User_UserIdOrderByLastMessageAtDesc(userId).stream()
                .map(conversation -> {
                    String lastMessage = messageRepository
                            .findTopByConversation_ConversationIdOrderByCreatedAtDescMessageIdDesc(
                                    conversation.getConversationId())
                            .map(ConversationMessage::getBody).orElse("");
                    return new ConversationSummaryResponse(conversation.getPublicId(), getMembers(conversation, userId),
                            lastMessage, conversation.getLastMessageAt());
                }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ConversationResponse get(UUID conversationPublicId, Integer userId) {
        Conversation conversation = findMemberConversation(conversationPublicId, userId);
        return toResponse(conversation, userId);
    }

    @Override
    @Transactional
    public ConversationResponse create(CreateConversationRequest request, Integer userId) {
        User officer = getActiveUser(userId);
        requireOfficer(officer);
        if ((request.claimId() == null) == (request.itemReportId() == null)) {
            throw new BadRequestException("Provide exactly one of claimId or itemReportId");
        }

        if (request.claimId() != null) {
            Claim claim = claimRepository.findByPublicId(request.claimId())
                    .orElseThrow(() -> new ResourceNotFoundException("Case not found"));
            ItemReport report = claim.getReport();
            if (report.getReportType() != ReportType.FOUND) {
                throw new ConflictException("Conversations can only be linked to found-item claims");
            }
            requireOpenCase(claim, report);
            User claimant = getActiveCaseParticipant(claim.getClaimant().getUserId());
            var existing = conversationRepository.findFirstByClaim_ClaimIdOrderByCreatedAtAsc(claim.getClaimId());
            if (existing.isPresent()) return reuseExisting(existing.get(), officer);
            return createForCase(officer, claimant, claim, null, request.message());
        }

        ItemReport report = itemReportRepository.findByPublicId(request.itemReportId())
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));
        if (report.getReportType() != ReportType.FOUND) {
            throw new ConflictException("Item-report conversations require a FOUND report");
        }
        requireOpenCase(null, report);
        User finder = getActiveCaseParticipant(report.getUser().getUserId());
        var existing = conversationRepository.findFirstByItemReport_ReportIdOrderByCreatedAtAsc(report.getReportId());
        if (existing.isPresent()) return reuseExisting(existing.get(), officer);
        return createForCase(officer, finder, null, report, request.message());
    }

    @Override
    @Transactional
    public ConversationResponse send(UUID conversationPublicId, SendMessageRequest request, Integer userId) {
        Conversation conversation = findMemberConversation(conversationPublicId, userId);
        requireOpenCase(conversation.getClaim(), conversation.getItemReport());
        User sender = getActiveUser(userId);
        addMessage(conversation, sender, request.body());
        notifyOtherMembers(conversation, sender);
        return toResponse(conversation, userId);
    }

    private void addMessage(Conversation conversation, User sender, String rawBody) {
        String body = rawBody == null ? "" : rawBody.trim();
        if (body.isEmpty()) throw new BadRequestException("Message cannot be blank");

        ConversationMessage message = new ConversationMessage();
        message.setConversation(conversation);
        message.setSender(sender);
        message.setSenderRoleSnapshot(roleSnapshot(sender.getUserId()));
        message.setBody(body);
        message = messageRepository.save(message);
        conversation.setLastMessageAt(message.getCreatedAt());
        conversationRepository.save(conversation);
    }

    private ConversationResponse createForCase(User officer, User caseUser, Claim claim,
                                                ItemReport report, String message) {
        Conversation conversation = new Conversation();
        conversation.setClaim(claim);
        conversation.setItemReport(report);
        conversation = conversationRepository.save(conversation);
        addMember(conversation, officer);
        if (!caseUser.getUserId().equals(officer.getUserId())) addMember(conversation, caseUser);
        addMessage(conversation, officer, message);
        notifyOtherMembers(conversation, officer);
        return toResponse(conversation, officer.getUserId());
    }

    private void notifyOtherMembers(Conversation conversation, User sender) {
        ItemReport report = conversation.getItemReport();
        Claim claim = conversation.getClaim();
        String itemName = report != null ? report.getItemName()
                : claim != null && claim.getReport() != null ? claim.getReport().getItemName() : "your item";
        String safeItemName = itemName == null || itemName.isBlank() ? "your item"
                : itemName.replaceAll("[\\r\\n]+", " ").trim();
        String message = "You received a new message about '" + safeItemName + "'. Open Messages to read it.";

        for (ConversationMember member : memberRepository.findByConversation_ConversationIdOrderByJoinedAtAscMemberIdAsc(
                conversation.getConversationId())) {
            User recipient = member.getUser();
            if (!recipient.getUserId().equals(sender.getUserId())) {
                notificationService.createNotification(recipient, report, claim,
                        NotificationType.MESSAGE_RECEIVED, "New message", message);
            }
        }
    }

    private void addMember(Conversation conversation, User user) {
        ConversationMember member = new ConversationMember();
        member.setConversation(conversation);
        member.setUser(user);
        member.setRoleSnapshot(roleSnapshot(user.getUserId()));
        memberRepository.save(member);
    }

    private ConversationResponse reuseExisting(Conversation conversation, User officer) {
        if (!memberRepository.existsByConversation_ConversationIdAndUser_UserId(
                conversation.getConversationId(), officer.getUserId())) {
            throw new UnauthorizedActionException("Access denied");
        }
        return toResponse(conversation, officer.getUserId());
    }

    private void requireOpenCase(Claim claim, ItemReport report) {
        if (claim != null && (claim.getStatus() == ClaimStatus.REJECTED
                || claim.getStatus() == ClaimStatus.CANCELLED)) {
            throw new ConflictException("Messages cannot be sent for a rejected or cancelled claim");
        }
        if (report == null) return;
        if (report.getReviewStatus() == ReportReviewStatus.REJECTED
                || report.getStatus() == ItemStatus.RETURNED
                || report.getStatus() == ItemStatus.CLOSED) {
            throw new ConflictException("Messages cannot be sent for a rejected or returned case");
        }
    }

    private void requireOfficer(User user) {
        List<String> roles = userRoleRepository.findWithRoleByUserId(user.getUserId()).stream()
                .map(userRole -> userRole.getRole().getRoleName().trim().toUpperCase(Locale.ROOT))
                .toList();
        if (!roles.contains("OFFICER") || roles.contains("ADMIN")) {
            throw new UnauthorizedActionException("Only an OFFICER can create case conversations");
        }
    }

    private Conversation findMemberConversation(UUID publicId, Integer userId) {
        Conversation conversation = conversationRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        if (!memberRepository.existsByConversation_ConversationIdAndUser_UserId(
                conversation.getConversationId(), userId)) {
            throw new UnauthorizedActionException("Access denied");
        }
        return conversation;
    }

    private User getActiveUser(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new UnauthorizedActionException("Only active users can send messages");
        }
        return user;
    }

    private User getActiveCaseParticipant(Integer userId) {
        return userRepository.findById(userId)
                .filter(user -> user.getAccountStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));
    }

    private String roleSnapshot(Integer userId) {
        String snapshot = userRoleRepository.findWithRoleByUserId(userId).stream()
                .map(userRole -> userRole.getRole().getRoleName().trim().toUpperCase(Locale.ROOT))
                .distinct().sorted().collect(Collectors.joining(", "));
        if (snapshot.isBlank()) {
            throw new UnauthorizedActionException("Your account has no assigned role");
        }
        return snapshot;
    }

    private ConversationResponse toResponse(Conversation conversation, Integer viewerUserId) {
        List<ConversationMessageResponse> messages = messageRepository
                .findByConversation_ConversationIdOrderByCreatedAtAscMessageIdAsc(conversation.getConversationId())
                .stream().map(message -> new ConversationMessageResponse(message.getMessageId(),
                        message.getSender().getUserId().equals(viewerUserId)
                                ? message.getSender().getPublicId() : null,
                        message.getSender().getFullName(),
                        message.getSenderRoleSnapshot(), message.getBody(), message.getCreatedAt())).toList();
        return new ConversationResponse(conversation.getPublicId(), conversation.getCreatedAt(),
                conversation.getLastMessageAt(), getMembers(conversation, viewerUserId), messages);
    }

    private List<ConversationMemberResponse> getMembers(Conversation conversation, Integer viewerUserId) {
        return memberRepository.findByConversation_ConversationIdOrderByJoinedAtAscMemberIdAsc(
                        conversation.getConversationId()).stream()
                .map(member -> new ConversationMemberResponse(
                        member.getUser().getUserId().equals(viewerUserId)
                                ? member.getUser().getPublicId() : null,
                        member.getUser().getFullName(), member.getRoleSnapshot())).toList();
    }
}
