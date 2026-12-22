package com.matibabu.backend.application.medicine;

import com.matibabu.backend.domain.medicine.AtcMappingStatus;
import com.matibabu.backend.domain.medicine.Medicine;
import com.matibabu.backend.domain.medicine.MedicineRepository;
import com.matibabu.backend.exception.MedicineNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedicineServiceTest {

    private final UUID medicineId = UUID.randomUUID();
    private final UUID reviewerId = UUID.randomUUID();

    @Mock
    private MedicineRepository medicineRepository;

    @Mock
    private Medicine medicine;

    @InjectMocks
    private MedicineService service;

    // Search

    @Test
    void searchWithNullQueryReturnsActiveMedicines() {
        when(medicineRepository.findAllActive()).thenReturn(List.of(medicine));

        assertEquals(List.of(medicine), service.search(null));
        verify(medicineRepository, never()).search(any());
    }

    @Test
    void searchWithBlankQueryReturnsActiveMedicines() {
        when(medicineRepository.findAllActive()).thenReturn(List.of(medicine));

        assertEquals(List.of(medicine), service.search("   "));
        verify(medicineRepository, never()).search(any());
    }

    @Test
    void searchWithQueryReturnsMatches() {
        when(medicineRepository.search("para")).thenReturn(List.of(medicine));

        assertEquals(List.of(medicine), service.search("para"));
        verify(medicineRepository, never()).findAllActive();
    }

    // Read

    @Test
    void getByIdReturnsMedicine() {
        when(medicineRepository.findById(medicineId)).thenReturn(Optional.of(medicine));

        assertSame(medicine, service.getById(medicineId));
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(medicineRepository.findById(medicineId)).thenReturn(Optional.empty());

        assertThrows(MedicineNotFoundException.class, () -> service.getById(medicineId));
    }

    @Test
    void listUnresolvedAtcMappingsQueriesUnresolvedStatuses() {
        List<AtcMappingStatus> statuses =
                List.of(AtcMappingStatus.AUTO_MATCHED, AtcMappingStatus.NEEDS_REVIEW);
        when(medicineRepository.findByAtcMappingStatusIn(statuses))
                .thenReturn(List.of(medicine));

        assertEquals(List.of(medicine), service.listUnresolvedAtcMappings());
    }

    // Resolve

    @Test
    void confirmSetsAtcCodeThenSaves() {
        when(medicineRepository.findById(medicineId)).thenReturn(Optional.of(medicine));

        assertSame(medicine, service.confirm(medicineId, "N02BE01", reviewerId));

        InOrder order = inOrder(medicine, medicineRepository);
        order.verify(medicine).confirmAtcCode(eq("N02BE01"), eq(reviewerId), any(Instant.class));
        order.verify(medicineRepository).save(medicine);
    }

    @Test
    void confirmThrowsWhenNotFound() {
        when(medicineRepository.findById(medicineId)).thenReturn(Optional.empty());

        assertThrows(MedicineNotFoundException.class,
                () -> service.confirm(medicineId, "N02BE01", reviewerId));
        verify(medicineRepository, never()).save(any());
    }

    @Test
    void markUnmappedUpdatesThenSaves() {
        when(medicineRepository.findById(medicineId)).thenReturn(Optional.of(medicine));

        assertSame(medicine, service.markUnmapped(medicineId, reviewerId));

        InOrder order = inOrder(medicine, medicineRepository);
        order.verify(medicine).markUnmapped(eq(reviewerId), any(Instant.class));
        order.verify(medicineRepository).save(medicine);
    }

    @Test
    void markUnmappedThrowsWhenNotFound() {
        when(medicineRepository.findById(medicineId)).thenReturn(Optional.empty());

        assertThrows(MedicineNotFoundException.class,
                () -> service.markUnmapped(medicineId, reviewerId));
        verify(medicineRepository, never()).save(any());
    }
}