package com.campusfind.handover.service;

import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.handover.dto.HandoverRequest;
import com.campusfind.handover.dto.HandoverResponse;
import com.campusfind.handover.entity.HandoverType;
import com.campusfind.handover.entity.ItemHandover;
import com.campusfind.handover.repository.ItemHandoverRepository;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

/** Backend 3 handover workflow. Item-report status transitions remain delegated to Backend 2. */
@Service
public class HandoverServiceImpl implements HandoverService {
    private final ItemHandoverRepository handoverRepository;
    private final ClaimRepository claimRepository;
    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public HandoverServiceImpl(ItemHandoverRepository handoverRepository,
                               ClaimRepository claimRepository,
                               UserRepository userRepository) {
        this.handoverRepository = handoverRepository;
        this.claimRepository = claimRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public HandoverResponse recordHandover(HandoverRequest request, Integer officerUserId) {
        Object report = findByPublicId("com.campusfind.item.entity.ItemReport", request.reportPublicId());
        Object office = entityManager.find(loadClass("com.campusfind.location.entity.Office"), request.officeId());
        if (office == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Office not found");
        User officer = userRepository.findById(officerUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Officer not found"));

        Claim claim = null;
        if (request.handoverType() == HandoverType.RECEIVED) {
            if (request.claimPublicId() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "RECEIVED handover must not reference a claim");
            }
        } else if (request.handoverType() == HandoverType.RELEASED) {
            if (request.claimPublicId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "RELEASED handover requires an approved claim");
            }
            if (!request.identityVerified()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Claimant identity must be verified before release");
            }
            claim = claimRepository.findByPublicId(request.claimPublicId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found"));
            if (claim.getStatus() != ClaimStatus.APPROVED) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an approved claim can be released");
            }
            if (!claim.getReport().getPublicId().equals(request.reportPublicId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Claim does not belong to this report");
            }
            if (handoverRepository.existsByClaim_ClaimIdAndHandoverType(claim.getClaimId(), HandoverType.RELEASED)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This claim has already been released");
            }
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported handover type");
        }

        ItemHandover handover = new ItemHandover();
        setRelation(handover, "setReport", report);
        setRelation(handover, "setOffice", office);
        handover.setClaim(claim);
        handover.setOfficer(officer);
        handover.setHandoverType(request.handoverType());
        handover.setGiverName(request.giverName().trim());
        handover.setRecipientName(request.recipientName().trim());
        handover.setIdentityVerified(request.identityVerified());
        handover.setNotes(request.notes() == null || request.notes().isBlank() ? null : request.notes().trim());
        ItemHandover saved = handoverRepository.save(handover);

        // Backend 2 must connect its approved ItemReportService status-transition method here.
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HandoverResponse> getHandoversForReport(UUID reportPublicId, Integer requesterUserId) {
        Object report = findByPublicId("com.campusfind.item.entity.ItemReport", reportPublicId);
        Integer reportId = (Integer) invoke(report, "getReportId");
        return handoverRepository.findByReport_ReportIdOrderByHandoverDateDesc(reportId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HandoverResponse> getMyHandovers(Integer officerUserId) {
        return handoverRepository.findByOfficer_UserIdOrderByHandoverDateDesc(officerUserId)
                .stream().map(this::toResponse).toList();
    }

    private Object findByPublicId(String className, UUID publicId) {
        Class<?> type = loadClass(className);
        List<?> results = entityManager.createQuery("select e from " + type.getSimpleName() + " e where e.publicId = :publicId", type)
                .setParameter("publicId", publicId).setMaxResults(1).getResultList();
        if (results.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Item report not found");
        return results.get(0);
    }

    private Class<?> loadClass(String name) {
        try { return Class.forName(name); }
        catch (ClassNotFoundException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Required Backend 2 entity is not available yet: " + name, ex);
        }
    }

    private void setRelation(Object target, String setterName, Object value) {
        for (Method method : target.getClass().getMethods()) {
            if (method.getName().equals(setterName) && method.getParameterCount() == 1
                    && method.getParameterTypes()[0].isAssignableFrom(value.getClass())) {
                try { method.invoke(target, value); return; }
                catch (ReflectiveOperationException ex) {
                    throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not set handover relation", ex);
                }
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Backend entity relation is not compatible: " + setterName);
    }

    private Object invoke(Object target, String methodName) {
        try { return target.getClass().getMethod(methodName).invoke(target); }
        catch (ReflectiveOperationException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Required Backend 2 entity method is unavailable: " + methodName, ex);
        }
    }

    private HandoverResponse toResponse(ItemHandover h) {
        Object report = h.getReport();
        Object office = h.getOffice();
        return new HandoverResponse(h.getPublicId(), (UUID) invoke(report, "getPublicId"),
                h.getClaim() == null ? null : h.getClaim().getPublicId(), null,
                (Integer) invoke(office, "getOfficeId"), (String) invoke(office, "getOfficeName"),
                h.getHandoverType(), h.getGiverName(), h.getRecipientName(), h.isIdentityVerified(),
                h.getHandoverDate(), h.getNotes());
    }
}
