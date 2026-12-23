package com.campus.lending.controller;

import com.campus.lending.dto.equipment.CreateEquipmentRequestDTO;
import com.campus.lending.dto.equipment.EquipmentResponseDTO;
import com.campus.lending.dto.equipment.UpdateEquipmentRequestDTO;
import com.campus.lending.service.CatalogService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/equipment")
public class EquipmentController {

    private final CatalogService catalogService;

    public EquipmentController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public ResponseEntity<List<EquipmentResponseDTO>> searchEquipment(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(catalogService.searchEquipment(categoryId, startDate, endDate));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EquipmentResponseDTO> getEquipmentById(@PathVariable Long id) {
        return ResponseEntity.ok(catalogService.getEquipmentById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('STAFF')")
    public ResponseEntity<EquipmentResponseDTO> createEquipment(@Valid @RequestBody CreateEquipmentRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createEquipment(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('STAFF')")
    public ResponseEntity<EquipmentResponseDTO> updateEquipment(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEquipmentRequestDTO request) {
        return ResponseEntity.ok(catalogService.updateEquipment(id, request));
    }
}
