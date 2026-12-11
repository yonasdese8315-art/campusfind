package com.campusfind.handover.service;

import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.handover.dto.HandoverRequest;
import com.campusfind.handover.entity.HandoverType;
import com.campusfind.handover.repository.ItemHandoverRepository;
import com.campusfind.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HandoverServiceImplTest {
    @Mock ItemHandoverRepository handoverRepository;
    @Mock ClaimRepository claimRepository;
    @Mock UserRepository userRepository;
    @Mock EntityManager entityManager;
    @Mock TypedQuery<?> query;
    HandoverServiceImpl service;
    UUID reportId;

    @BeforeEach void setUp() {
        service = new HandoverServiceImpl(handoverRepository, claimRepository, userRepository);
        ReflectionTestUtils.setField(service, "entityManager", entityManager);
        reportId = UUID.randomUUID();
        when(entityManager.createQuery(anyString(), any(Class.class))).thenReturn((TypedQuery) query);
        when(query.setParameter(eq("publicId"), eq(reportId))).thenReturn((TypedQuery) query);
        when(query.setMaxResults(1)).thenReturn((TypedQuery) query);
        when(query.getResultList()).thenReturn(List.of(mock(com.campusfind.item.entity.ItemReport.class)));
        when(entityManager.find(any(Class.class), eq(1))).thenReturn(mock(com.campusfind.location.entity.Office.class));
        when(userRepository.findById(7)).thenReturn(Optional.of(mock(com.campusfind.user.entity.User.class)));
    }

    @Test void receivedHandoverMustNotContainClaim() {
        HandoverRequest request = new HandoverRequest(reportId, UUID.randomUUID(), 1,
                HandoverType.RECEIVED, "Finder", "Officer", false, null);
        assertThrows(ResponseStatusException.class, () -> service.recordHandover(request, 7));
        verify(handoverRepository, never()).save(any());
    }

    @Test void releasedHandoverRequiresClaim() {
        HandoverRequest request = new HandoverRequest(reportId, null, 1,
                HandoverType.RELEASED, "Officer", "Claimant", true, null);
        assertThrows(ResponseStatusException.class, () -> service.recordHandover(request, 7));
        verifyNoInteractions(claimRepository);
        verify(handoverRepository, never()).save(any());
    }

    @Test void releasedHandoverRequiresVerifiedIdentity() {
        HandoverRequest request = new HandoverRequest(reportId, UUID.randomUUID(), 1,
                HandoverType.RELEASED, "Officer", "Claimant", false, null);
        assertThrows(ResponseStatusException.class, () -> service.recordHandover(request, 7));
        verifyNoInteractions(claimRepository);
        verify(handoverRepository, never()).save(any());
    }

    @Test void releasedHandoverRejectsUnapprovedClaim() {
        UUID claimId = UUID.randomUUID();
        Claim claim = mock(Claim.class);
        when(claimRepository.findByPublicId(claimId)).thenReturn(Optional.of(claim));
        when(claim.getStatus()).thenReturn(ClaimStatus.PENDING);
        HandoverRequest request = new HandoverRequest(reportId, claimId, 1,
                HandoverType.RELEASED, "Officer", "Claimant", true, null);
        assertThrows(ResponseStatusException.class, () -> service.recordHandover(request, 7));
        verify(handoverRepository, never()).save(any());
    }
}
