package com.matibabu.backend.api.medicine;

import com.matibabu.backend.application.medicine.GetMedicineService;
import com.matibabu.backend.application.medicine.ListMedicinesService;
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

    private final ListMedicinesService listMedicinesService;
    private final GetMedicineService getMedicineService;

    public MedicineController(
            ListMedicinesService listMedicinesService,
            GetMedicineService getMedicineService
    ) {
        this.listMedicinesService = listMedicinesService;
        this.getMedicineService = getMedicineService;
    }

    @GetMapping
    public List<MedicineResponse> search(
            @RequestParam(required = false) String query
    ) {
        return listMedicinesService.search(query).stream()
                .map(MedicineResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public MedicineResponse getById(@PathVariable UUID id) {
        return MedicineResponse.from(getMedicineService.getById(id));
    }
}
