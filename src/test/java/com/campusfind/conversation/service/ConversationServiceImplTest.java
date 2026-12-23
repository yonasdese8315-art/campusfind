package com.campusfind.conversation.service;

import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.exception.UnauthorizedActionException;
import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.conversation.dto.CreateConversationRequest;
import com.campusfind.conversation.dto.SendMessageRequest;
import com.campusfind.conversation.entity.Conversation;
import com.campusfind.conversation.entity.ConversationMember;
import com.campusfind.conversation.entity.ConversationMessage;
import com.campusfind.conversation.repository.ConversationMemberRepository;
import com.campusfind.conversation.repository.ConversationMessageRepository;
import com.campusfind.conversation.repository.ConversationRepository;
import com.campusfind.item.entity.CustodyStatus;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.notification.service.NotificationService;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.Role;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserRole;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationServiceImplTest {
    @Mock ConversationRepository conversationRepository;
    @Mock ConversationMemberRepository memberRepository;
    @Mock ConversationMessageRepository messageRepository;
    @Mock UserRepository userRepository;
    @Mock UserRoleRepository userRoleRepository;
    @Mock ClaimRepository claimRepository;
    @Mock ItemReportRepository itemReportRepository;
    @Mock NotificationService notificationService;
    @InjectMocks ConversationServiceImpl service;

    private User sender;
    private User recipient;
    private User finder;
    private Conversation conversation;
    private Claim claim;
    private ItemReport report;
    private final List<ConversationMember> members = new ArrayList<>();
    private final List<ConversationMessage> messages = new ArrayList<>();

    @BeforeEach
    void setUp() {
        sender = user(1, "claimant@campusfind.edu", "Claimant One");
        recipient = user(2, "officer@campusfind.edu", "Officer One");
        finder = user(3, "finder@campusfind.edu", "Finder One");
        conversation = new Conversation();
        conversation.setLastMessageAt(LocalDateTime.now());
        setConversationId(conversation, 10);
        report = foundReport(30, finder);
        claim = claim(20, report, sender, ClaimStatus.PENDING);
        members.clear();
        messages.clear();
        lenient().when(conversationRepository.save(any(Conversation.class))).thenAnswer(invocation -> {
            Conversation saved = invocation.getArgument(0);
            setConversationId(saved, 10);
            return saved;
        });
        lenient().when(memberRepository.save(any(ConversationMember.class))).thenAnswer(invocation -> {
            ConversationMember saved = invocation.getArgument(0);
            setField(saved, "joinedAt", LocalDateTime.now());
            members.add(saved);
            return saved;
        });
        lenient().when(messageRepository.save(any(ConversationMessage.class))).thenAnswer(invocation -> {
            ConversationMessage saved = invocation.getArgument(0);
            setField(saved, "createdAt", LocalDateTime.now());
            setField(saved, "messageId", (long) messages.size() + 1);
            messages.add(saved);
            return saved;
        });
        lenient().when(memberRepository.findByConversation_ConversationIdOrderByJoinedAtAscMemberIdAsc(10))
                .thenAnswer(invocation -> members);
        lenient().when(messageRepository.findByConversation_ConversationIdOrderByCreatedAtAscMessageIdAsc(10))
                .thenAnswer(invocation -> messages);
        lenient().when(userRoleRepository.findWithRoleByUserId(1)).thenReturn(List.of(userRole("USER")));
        lenient().when(userRoleRepository.findWithRoleByUserId(2)).thenReturn(List.of(userRole("OFFICER")));
        lenient().when(userRoleRepository.findWithRoleByUserId(3)).thenReturn(List.of(userRole("USER")));
        lenient().when(userRepository.findById(1)).thenReturn(Optional.of(sender));
        lenient().when(userRepository.findById(2)).thenReturn(Optional.of(recipient));
        lenient().when(userRepository.findById(3)).thenReturn(Optional.of(finder));
    }

    @Test
    void officerCreatesClaimConversationWithOnlyTheClaimantAndOfficer() {
        when(claimRepository.findByPublicId(claim.getPublicId())).thenReturn(Optional.of(claim));

        var result = service.create(new CreateConversationRequest(
                claim.getPublicId(), null, "  Please help me  "), 2);

        assertEquals(2, result.members().size());
        assertEquals("OFFICER", result.members().get(0).roleSnapshot());
        assertEquals("USER", result.members().get(1).roleSnapshot());
        assertEquals(1, result.messages().size());
        assertEquals("Please help me", result.messages().get(0).body());
        assertEquals("OFFICER", result.messages().get(0).senderRoleSnapshot());
        assertEquals("Officer One", result.members().get(0).fullName());
        assertEquals("Claimant One", result.members().get(1).fullName());
        assertEquals(recipient.getPublicId(), result.members().get(0).userPublicId());
        assertNull(result.members().get(1).userPublicId());
        assertEquals(recipient.getPublicId(), result.messages().get(0).senderPublicId());
        verify(notificationService).createNotification(eq(sender), isNull(), eq(claim),
                eq(NotificationType.MESSAGE_RECEIVED), eq("New message"), contains("Open Messages"));
    }

    @Test
    void officerCreatesFoundReportConversationAndReusesExistingOpenCaseConversation() {
        when(itemReportRepository.findByPublicId(report.getPublicId())).thenReturn(Optional.of(report));
        CreateConversationRequest request = new CreateConversationRequest(null, report.getPublicId(), "Found item update");

        var created = service.create(request, 2);
        org.mockito.Mockito.clearInvocations(conversationRepository);
        when(conversationRepository.findFirstByItemReport_ReportIdOrderByCreatedAtAsc(30))
                .thenReturn(Optional.of(conversation));
        when(memberRepository.existsByConversation_ConversationIdAndUser_UserId(10, 2)).thenReturn(true);

        var reused = service.create(request, 2);

        assertEquals(2, created.members().size());
        assertEquals(1, created.messages().size());
        assertEquals(conversation.getPublicId(), reused.publicId());
        verify(conversationRepository, never()).save(any(Conversation.class));
    }

    @Test
    void creationRequiresExactlyOneCaseIdAndAnOfficerRole() {
        assertThrows(BadRequestException.class,
                () -> service.create(new CreateConversationRequest(null, null, "message"), 2));
        assertThrows(BadRequestException.class,
                () -> service.create(new CreateConversationRequest(claim.getPublicId(), report.getPublicId(), "message"), 2));

        when(userRoleRepository.findWithRoleByUserId(2)).thenReturn(List.of(userRole("USER")));
        assertThrows(UnauthorizedActionException.class,
                () -> service.create(new CreateConversationRequest(claim.getPublicId(), null, "message"), 2));
        when(userRoleRepository.findWithRoleByUserId(2))
                .thenReturn(List.of(userRole("OFFICER"), userRole("ADMIN")));
        assertThrows(UnauthorizedActionException.class,
                () -> service.create(new CreateConversationRequest(claim.getPublicId(), null, "message"), 2));
        verify(conversationRepository, never()).save(any(Conversation.class));
    }

    @Test
    void laterMessagesRecordTheSenderCurrentRoleAndKeepEarlierMessages() {
        prepareExistingConversation();
        when(userRepository.findById(1)).thenReturn(Optional.of(sender));
        when(memberRepository.existsByConversation_ConversationIdAndUser_UserId(10, 1)).thenReturn(true);
        when(conversationRepository.findByPublicId(conversation.getPublicId())).thenReturn(Optional.of(conversation));
        ConversationMessage previous = new ConversationMessage();
        previous.setConversation(conversation);
        previous.setSender(sender);
        previous.setSenderRoleSnapshot("USER");
        previous.setBody("Initial message");
        setField(previous, "createdAt", LocalDateTime.now().minusMinutes(1));
        setField(previous, "messageId", 1L);
        messages.add(previous);

        var result = service.send(conversation.getPublicId(), new SendMessageRequest("More detail"), 1);

        assertEquals(2, result.messages().size());
        assertEquals("Initial message", result.messages().get(0).body());
        assertEquals("More detail", result.messages().get(1).body());
        assertEquals("USER", result.messages().get(1).senderRoleSnapshot());
    }

    @Test
    void sendingMessageNotifiesOnlyOtherConversationMembers() {
        prepareExistingConversation();
        conversation.setItemReport(report);
        ConversationMember senderMember = new ConversationMember();
        senderMember.setUser(sender);
        ConversationMember recipientMember = new ConversationMember();
        recipientMember.setUser(recipient);
        when(userRepository.findById(1)).thenReturn(Optional.of(sender));
        when(memberRepository.existsByConversation_ConversationIdAndUser_UserId(10, 1)).thenReturn(true);
        when(conversationRepository.findByPublicId(conversation.getPublicId())).thenReturn(Optional.of(conversation));
        when(memberRepository.findByConversation_ConversationIdOrderByJoinedAtAscMemberIdAsc(10))
                .thenReturn(List.of(senderMember, recipientMember));

        service.send(conversation.getPublicId(), new SendMessageRequest("Please check my claim"), 1);

        verify(notificationService).createNotification(eq(recipient), eq(report), isNull(),
                eq(NotificationType.MESSAGE_RECEIVED), eq("New message"), contains("Found item"));
        verify(notificationService, never()).createNotification(eq(sender), eq(report), isNull(),
                eq(NotificationType.MESSAGE_RECEIVED), eq("New message"), anyString());
    }

    @Test
    void nonMemberCannotReadOrReplyToAConversation() {
        prepareExistingConversation();
        when(conversationRepository.findByPublicId(conversation.getPublicId())).thenReturn(Optional.of(conversation));
        when(memberRepository.existsByConversation_ConversationIdAndUser_UserId(10, 99)).thenReturn(false);

        assertThrows(UnauthorizedActionException.class,
                () -> service.get(conversation.getPublicId(), 99));
        assertThrows(UnauthorizedActionException.class,
                () -> service.send(conversation.getPublicId(), new SendMessageRequest("Private"), 99));
        verify(messageRepository, never()).save(any(ConversationMessage.class));
    }

    @Test
    void finderAndClaimantCannotOpenEachOthersCaseConversations() {
        prepareExistingConversation();
        conversation.setClaim(claim);
        UUID claimConversationId = conversation.getPublicId();
        Conversation reportConversation = new Conversation();
        setConversationId(reportConversation, 11);
        reportConversation.setItemReport(report);
        UUID reportConversationId = reportConversation.getPublicId();
        when(conversationRepository.findByPublicId(claimConversationId)).thenReturn(Optional.of(conversation));
        when(conversationRepository.findByPublicId(reportConversationId)).thenReturn(Optional.of(reportConversation));
        when(memberRepository.existsByConversation_ConversationIdAndUser_UserId(10, 1)).thenReturn(true);
        when(memberRepository.existsByConversation_ConversationIdAndUser_UserId(10, 3)).thenReturn(false);
        when(memberRepository.existsByConversation_ConversationIdAndUser_UserId(11, 3)).thenReturn(true);
        when(memberRepository.existsByConversation_ConversationIdAndUser_UserId(11, 1)).thenReturn(false);
        lenient().when(memberRepository.findByConversation_ConversationIdOrderByJoinedAtAscMemberIdAsc(11))
                .thenReturn(List.of());
        lenient().when(messageRepository.findByConversation_ConversationIdOrderByCreatedAtAscMessageIdAsc(11))
                .thenReturn(List.of());
        lenient().when(messageRepository.findTopByConversation_ConversationIdOrderByCreatedAtDescMessageIdDesc(10))
                .thenReturn(Optional.empty());
        lenient().when(messageRepository.findTopByConversation_ConversationIdOrderByCreatedAtDescMessageIdDesc(11))
                .thenReturn(Optional.empty());
        when(conversationRepository.findDistinctByMembers_User_UserIdOrderByLastMessageAtDesc(1))
                .thenReturn(List.of(conversation));
        when(conversationRepository.findDistinctByMembers_User_UserIdOrderByLastMessageAtDesc(3))
                .thenReturn(List.of(reportConversation));

        assertEquals(List.of(claimConversationId), service.listForUser(1).stream()
                .map(result -> result.publicId()).toList());
        assertEquals(List.of(reportConversationId), service.listForUser(3).stream()
                .map(result -> result.publicId()).toList());
        assertEquals(claimConversationId, service.get(claimConversationId, 1).publicId());
        assertEquals(reportConversationId, service.get(reportConversationId, 3).publicId());
        assertThrows(UnauthorizedActionException.class, () -> service.get(claimConversationId, 3));
        assertThrows(UnauthorizedActionException.class, () -> service.get(reportConversationId, 1));
        assertThrows(UnauthorizedActionException.class,
                () -> service.send(claimConversationId, new SendMessageRequest("Finder message"), 3));
        assertThrows(UnauthorizedActionException.class,
                () -> service.send(reportConversationId, new SendMessageRequest("Claimant message"), 1));
    }

    @Test
    void closedClaimAndRejectedOrReturnedReportCannotReceiveMessagesButHistoryRemainsReadable() {
        prepareExistingConversation();
        conversation.setClaim(claim);
        claim.setStatus(ClaimStatus.REJECTED);
        when(memberRepository.existsByConversation_ConversationIdAndUser_UserId(10, 1)).thenReturn(true);
        when(conversationRepository.findByPublicId(conversation.getPublicId())).thenReturn(Optional.of(conversation));

        assertThrows(ConflictException.class,
                () -> service.send(conversation.getPublicId(), new SendMessageRequest("Reply"), 1));
        assertEquals(0, service.get(conversation.getPublicId(), 1).messages().size());
        verify(messageRepository, never()).save(any(ConversationMessage.class));

        claim.setStatus(ClaimStatus.PENDING);
        conversation.setClaim(null);
        conversation.setItemReport(report);
        report.setReviewStatus(ReportReviewStatus.REJECTED);
        assertThrows(ConflictException.class,
                () -> service.send(conversation.getPublicId(), new SendMessageRequest("Reply"), 1));

        report.setReviewStatus(ReportReviewStatus.APPROVED);
        report.setStatus(ItemStatus.RETURNED);
        assertThrows(ConflictException.class,
                () -> service.send(conversation.getPublicId(), new SendMessageRequest("Reply"), 1));
    }

    @Test
    void serviceTrimsAndRejectsBlankReplies() {
        prepareExistingConversation();
        when(userRepository.findById(1)).thenReturn(Optional.of(sender));
        when(memberRepository.existsByConversation_ConversationIdAndUser_UserId(10, 1)).thenReturn(true);
        when(conversationRepository.findByPublicId(conversation.getPublicId())).thenReturn(Optional.of(conversation));

        assertThrows(BadRequestException.class,
                () -> service.send(conversation.getPublicId(), new SendMessageRequest("  \n "), 1));
        verify(messageRepository, never()).save(any(ConversationMessage.class));
    }

    private void prepareExistingConversation() {
        setField(conversation, "publicId", UUID.randomUUID());
        setField(conversation, "createdAt", LocalDateTime.now());
    }

    private static Claim claim(int id, ItemReport report, User claimant, ClaimStatus status) {
        Claim claim = new Claim();
        setField(claim, "claimId", id);
        setField(claim, "publicId", UUID.randomUUID());
        claim.setReport(report);
        claim.setClaimant(claimant);
        claim.setStatus(status);
        return claim;
    }

    private static ItemReport foundReport(int id, User finder) {
        ItemReport report = new ItemReport();
        report.setReportId(id);
        report.setPublicId(UUID.randomUUID());
        report.setUser(finder);
        report.setItemName("Found item");
        report.setReportType(ReportType.FOUND);
        report.setStatus(ItemStatus.IN_OFFICE);
        report.setReviewStatus(ReportReviewStatus.APPROVED);
        report.setCustodyStatus(CustodyStatus.RECEIVED_IN_OFFICE);
        return report;
    }

    private static User user(int id, String email, String name) {
        User user = new User();
        user.setUserId(id);
        setField(user, "publicId", UUID.randomUUID());
        user.setEmail(email);
        user.setFullName(name);
        user.setAccountStatus(AccountStatus.ACTIVE);
        return user;
    }

    private static UserRole userRole(String roleName) {
        Role role = new Role();
        role.setRoleName(roleName);
        UserRole assignment = new UserRole();
        assignment.setRole(role);
        return assignment;
    }

    private static void setConversationId(Conversation conversation, int id) {
        setField(conversation, "conversationId", id);
        if (conversation.getPublicId() == null) setField(conversation, "publicId", UUID.randomUUID());
        if (conversation.getCreatedAt() == null) setField(conversation, "createdAt", LocalDateTime.now());
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
