package com.matibabu.backend.application.facility;

import com.matibabu.backend.domain.facility.Facility;
import com.matibabu.backend.domain.facility.FacilityRepository;
import com.matibabu.backend.domain.facility.FacilityType;
import com.matibabu.backend.exception.DuplicateMflCodeException;
import com.matibabu.backend.exception.FacilityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FacilityServiceTest {

    private final UUID facilityId = UUID.randomUUID();
    private final FacilityType type = FacilityType.values()[0];

    @Mock
    private FacilityRepository facilityRepository;

    @Mock
    private Facility facility;

    @InjectMocks
    private FacilityService service;

    // Create

    @Test
    void createSavesNewFacility() {
        when(facilityRepository.existsByMflCode("12345")).thenReturn(false);
        when(facilityRepository.save(any(Facility.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Facility result = service.create("Kilimani Clinic", type, "12345");

        assertEquals("Kilimani Clinic", result.getName());
        assertEquals(type, result.getType());
        assertEquals("12345", result.getMflCode());
        verify(facilityRepository).save(result);
    }

    @Test
    void createSkipsDuplicateCheckWhenMflCodeIsNull() {
        when(facilityRepository.save(any(Facility.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Facility result = service.create("Kilimani Clinic", type, null);

        assertNull(result.getMflCode());
        verify(facilityRepository, never()).existsByMflCode(any());
        verify(facilityRepository).save(result);
    }

    @Test
    void createThrowsWhenMflCodeExists() {
        when(facilityRepository.existsByMflCode("12345")).thenReturn(true);

        assertThrows(DuplicateMflCodeException.class,
                () -> service.create("Kilimani Clinic", type, "12345"));
        verify(facilityRepository, never()).save(any());
    }

    // Read

    @Test
    void getByIdReturnsFacility() {
        when(facilityRepository.findById(facilityId)).thenReturn(Optional.of(facility));

        assertSame(facility, service.getById(facilityId));
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(facilityRepository.findById(facilityId)).thenReturn(Optional.empty());

        assertThrows(FacilityNotFoundException.class, () -> service.getById(facilityId));
    }

    @Test
    void listActiveReturnsActiveFacilities() {
        when(facilityRepository.findAllActive()).thenReturn(List.of(facility));

        assertEquals(List.of(facility), service.listActive());
    }

    @Test
    void searchReturnsMatchingFacilities() {
        when(facilityRepository.search("Kili")).thenReturn(List.of(facility));

        assertEquals(List.of(facility), service.search("Kili"));
    }

    // Deactivate

    @Test
    void deactivateDeactivatesThenSaves() {
        when(facilityRepository.findById(facilityId)).thenReturn(Optional.of(facility));
        when(facilityRepository.save(facility)).thenReturn(facility);

        assertSame(facility, service.deactivate(facilityId));

        InOrder order = inOrder(facility, facilityRepository);
        order.verify(facility).deactivate();
        order.verify(facilityRepository).save(facility);
    }

    @Test
    void deactivateThrowsWhenNotFound() {
        when(facilityRepository.findById(facilityId)).thenReturn(Optional.empty());

        assertThrows(FacilityNotFoundException.class, () -> service.deactivate(facilityId));
        verify(facilityRepository, never()).save(any());
    }
}