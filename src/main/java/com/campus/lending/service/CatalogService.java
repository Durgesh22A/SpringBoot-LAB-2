package com.campus.lending.service;

import com.campus.lending.dto.category.CategoryResponseDTO;
import com.campus.lending.dto.category.CreateCategoryRequestDTO;
import com.campus.lending.dto.equipment.CreateEquipmentRequestDTO;
import com.campus.lending.dto.equipment.EquipmentResponseDTO;
import com.campus.lending.dto.equipment.UpdateEquipmentRequestDTO;

import java.time.LocalDate;
import java.util.List;

public interface CatalogService {
    CategoryResponseDTO createCategory(CreateCategoryRequestDTO requestDTO);
    List<CategoryResponseDTO> getAllCategories();
    EquipmentResponseDTO createEquipment(CreateEquipmentRequestDTO requestDTO);
    EquipmentResponseDTO updateEquipment(Long itemId, UpdateEquipmentRequestDTO requestDTO);
    EquipmentResponseDTO getEquipmentById(Long itemId);
    List<EquipmentResponseDTO> searchEquipment(Long categoryId, LocalDate startDate, LocalDate endDate);
}
