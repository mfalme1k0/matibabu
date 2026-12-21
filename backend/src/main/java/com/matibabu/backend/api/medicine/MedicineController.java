package com.matibabu.backend.api.medicine;

import com.matibabu.backend.application.medicine.MedicineService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/medicines")
public class MedicineController {

    private final MedicineService medicineService;

    public MedicineController(MedicineService medicineService) {
        this.medicineService = medicineService;
    }

    @GetMapping
    public List<MedicineResponse> search(
            @RequestParam(required = false) String query
    ) {
        return medicineService.search(query).stream()
                .map(MedicineResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public MedicineResponse getById(@PathVariable UUID id) {
        return MedicineResponse.from(medicineService.getById(id));
    }
}