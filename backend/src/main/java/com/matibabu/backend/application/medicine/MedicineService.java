package com.matibabu.backend.application.medicine;

import com.matibabu.backend.domain.medicine.AtcMappingStatus;
import com.matibabu.backend.domain.medicine.Medicine;
import com.matibabu.backend.domain.medicine.MedicineRepository;
import com.matibabu.backend.exception.MedicineNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class MedicineService {

    private final MedicineRepository medicineRepository;

    public MedicineService(MedicineRepository medicineRepository) {
        this.medicineRepository = medicineRepository;
    }

    public List<Medicine> search(String query) {
        if (query == null || query.isBlank()) {
            return medicineRepository.findAllActive();
        }

        return medicineRepository.search(query);
    }

    public Medicine getById(UUID id) {
        return medicineRepository.findById(id)
                .orElseThrow(() -> new MedicineNotFoundException(id));
    }

    public List<Medicine> listUnresolvedAtcMappings() {
        return medicineRepository.findByAtcMappingStatusIn(
                List.of(AtcMappingStatus.AUTO_MATCHED, AtcMappingStatus.NEEDS_REVIEW)
        );
    }

    @Transactional
    public Medicine confirm(UUID medicineId, String atcCode, UUID reviewedBy) {
        Medicine medicine = getById(medicineId);
        medicine.confirmAtcCode(atcCode, reviewedBy, Instant.now());
        medicineRepository.save(medicine);
        return medicine;
    }

    @Transactional
    public Medicine markUnmapped(UUID medicineId, UUID reviewedBy) {
        Medicine medicine = getById(medicineId);
        medicine.markUnmapped(reviewedBy, Instant.now());
        medicineRepository.save(medicine);
        return medicine;
    }
}