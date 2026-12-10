package com.campusfind.audit;

import com.campusfind.audit.dto.AuditLogResponse;
import com.campusfind.audit.entity.AuditLog;
import com.campusfind.audit.repository.AuditLogRepository;
import com.campusfind.audit.service.AuditLogServiceImpl;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private UserRepository userRepository;

    private AuditLogServiceImpl auditLogService;

    @BeforeEach
    void setUp() {
        auditLogService = new AuditLogServiceImpl(auditLogRepository, userRepository);
    }

    @Test
    void recordRejectsMissingActorOrBlankAction() {
        User actor = user(1, "admin@campusfind.edu");

        assertThrows(IllegalArgumentException.class, () ->
                auditLogService.record(null, "ACTION", null, null, "details"));
        assertThrows(IllegalArgumentException.class, () ->
                auditLogService.record(actor, "   ", null, null, "details"));
    }

    @Test
    void recordTruncatesOversizedActionAndDetails() {
        User actor = user(1, "admin@campusfind.edu");
        String longAction = "A".repeat(80);
        String longDetails = "D".repeat(600);

        auditLogService.record(actor, longAction, null, 42, longDetails);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertEquals(50, saved.getAction().length());
        assertEquals(500, saved.getDetails().length());
        assertEquals(42, saved.getReportId());
    }

    @Test
    void recordByIdsThrowsWhenActorMissing() {
        when(userRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                auditLogService.recordByIds(99, "ACT", null, null, "test"));
    }

    @Test
    void getAuditLogsFiltersByActionAndActor() {
        User admin = user(1, "admin@campusfind.edu");
        User staff = user(2, "staff@campusfind.edu");

        AuditLog entry1 = new AuditLog();
        entry1.setLogId(10);
        entry1.setActor(admin);
        entry1.setTarget(staff);
        entry1.setAction("UPDATE_USER_ROLES");
        entry1.setDetails("Granted OFFICER");
        entry1.setCreatedAt(LocalDateTime.now());

        AuditLog entry2 = new AuditLog();
        entry2.setLogId(11);
        entry2.setActor(staff);
        entry2.setAction("USER_REGISTERED");
        entry2.setCreatedAt(LocalDateTime.now());

        when(auditLogRepository.findAllWithDetailsOrderByCreatedAtDesc()).thenReturn(List.of(entry1, entry2));

        List<AuditLogResponse> filtered = auditLogService.getAuditLogs("update_user_roles", 1);

        assertEquals(1, filtered.size());
        assertEquals("admin@campusfind.edu", filtered.get(0).actorEmail());
        assertEquals("staff@campusfind.edu", filtered.get(0).targetEmail());
        assertNull(filtered.get(0).reportId());
    }

    private User user(Integer id, String email) {
        User user = new User();
        user.setUserId(id);
        user.setEmail(email);
        return user;
    }
}
