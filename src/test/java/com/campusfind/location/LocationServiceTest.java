package com.campusfind.location;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.location.dto.LocationMapper;
import com.campusfind.location.dto.LocationRequest;
import com.campusfind.location.dto.LocationResponse;
import com.campusfind.location.entity.Location;
import com.campusfind.location.repository.LocationRepository;
import com.campusfind.location.service.LocationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocationServiceTest {
    @Mock LocationRepository locationRepository;
    @Mock ItemReportRepository itemReportRepository;
    @Mock AuditLogService auditLogService;

    private LocationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LocationServiceImpl(locationRepository, itemReportRepository, new LocationMapper(),
                auditLogService, Location.DEFAULT_CAMPUS_NAME);
    }

    @Test
    void newUnverifiedLocationIsAnInactiveDraft() {
        when(locationRepository.findAll()).thenReturn(List.of());
        when(locationRepository.save(any(Location.class))).thenAnswer(invocation -> {
            Location saved = invocation.getArgument(0);
            saved.setLocationId(10);
            return saved;
        });

        LocationResponse created = service.createLocation(7,
                new LocationRequest(null, "OTHER", "New building", null, null,
                        null, null, false, null, true));

        assertTrue(created.draft());
        assertFalse(created.active());
        assertFalse(created.coordinatesVerified());
        assertEquals(null, created.latitude());
    }

    @Test
    void verifiedLocationRecordsCoordinatesSourceActorAndTime() {
        when(locationRepository.findAll()).thenReturn(List.of());
        when(locationRepository.save(any(Location.class))).thenAnswer(invocation -> {
            Location saved = invocation.getArgument(0);
            saved.setLocationId(11);
            return saved;
        });

        LocationResponse created = service.createLocation(7,
                new LocationRequest(null, "LIBRARY", "Library", null, null,
                        new BigDecimal("11.597268"), new BigDecimal("37.395785"), true,
                        "Verified from the university campus map", true));

        assertFalse(created.draft());
        assertTrue(created.active());
        assertTrue(created.coordinatesVerified());
        assertEquals(7, created.coordinatesVerifiedByUserId());
        assertEquals("Verified from the university campus map", created.coordinateSource());
        assertEquals(new BigDecimal("11.597268"), created.latitude());
        assertTrue(created.coordinatesVerifiedAt() != null);
    }

    @Test
    void coordinatesMustBePairedAndVerifiedCoordinatesNeedSource() {
        when(locationRepository.findAll()).thenReturn(List.of());
        assertThrows(BadRequestException.class, () -> service.createLocation(7,
                new LocationRequest(null, "OTHER", "Incomplete", null, null,
                        new BigDecimal("11.5"), null, false, null, false)));

        when(locationRepository.findAll()).thenReturn(List.of());
        assertThrows(BadRequestException.class, () -> service.createLocation(7,
                new LocationRequest(null, "OTHER", "Missing source", null, null,
                        new BigDecimal("11.5"), new BigDecimal("37.4"), true, null, true)));
    }

    @Test
    void draftCannotBeActivatedUntilCoordinatesAreVerified() {
        Location draft = new Location();
        draft.setLocationId(3);
        draft.setBuildingName("Draft location");
        draft.setDraft(true);
        when(locationRepository.findById(3)).thenReturn(Optional.of(draft));
        assertThrows(BadRequestException.class, () -> service.updateLocationStatus(7, 3, true));
    }
}
