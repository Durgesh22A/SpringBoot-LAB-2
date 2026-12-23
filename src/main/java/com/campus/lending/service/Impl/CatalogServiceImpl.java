package com.campus.lending.service.Impl;

import com.campus.lending.dto.category.CategoryResponseDTO;
import com.campus.lending.dto.category.CreateCategoryRequestDTO;
import com.campus.lending.dto.equipment.CreateEquipmentRequestDTO;
import com.campus.lending.dto.equipment.EquipmentResponseDTO;
import com.campus.lending.dto.equipment.UpdateEquipmentRequestDTO;
import com.campus.lending.exception.DuplicateResourceException;
import com.campus.lending.exception.ResourceNotFoundException;
import com.campus.lending.model.Category;
import com.campus.lending.model.EquipmentItem;
import com.campus.lending.model.LoanStatus;
import com.campus.lending.repository.CategoryRepository;
import com.campus.lending.repository.EquipmentItemRepository;
import com.campus.lending.service.CatalogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

@Service
@Transactional
public class CatalogServiceImpl implements CatalogService {

    private static final EnumSet<LoanStatus> BLOCKING_STATUSES =
            EnumSet.of(LoanStatus.APPROVED, LoanStatus.CHECKED_OUT);

    private final CategoryRepository categoryRepository;
    private final EquipmentItemRepository equipmentItemRepository;

    public CatalogServiceImpl(CategoryRepository categoryRepository,
                              EquipmentItemRepository equipmentItemRepository) {
        this.categoryRepository = categoryRepository;
        this.equipmentItemRepository = equipmentItemRepository;
    }

    @Override
    public CategoryResponseDTO createCategory(CreateCategoryRequestDTO requestDTO) {
        String trimmedName = requestDTO.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new DuplicateResourceException("Category already exists: " + trimmedName);
        }
        Category saved = categoryRepository.save(new Category(trimmedName, requestDTO.getDescription()));
        return CategoryResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponseDTO> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(CategoryResponseDTO::from)
                .toList();
    }

    @Override
    public EquipmentResponseDTO createEquipment(CreateEquipmentRequestDTO requestDTO) {
        String assetTag = requestDTO.getAssetTag().trim();
        if (equipmentItemRepository.existsByAssetTagIgnoreCase(assetTag)) {
            throw new DuplicateResourceException("Asset tag already exists: " + assetTag);
        }
        Category category = categoryRepository.findById(requestDTO.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + requestDTO.getCategoryId()));
        EquipmentItem item = equipmentItemRepository.save(new EquipmentItem(
                requestDTO.getName().trim(),
                assetTag,
                requestDTO.getDescription(),
                category
        ));
        return EquipmentResponseDTO.from(item);
    }

    @Override
    public EquipmentResponseDTO updateEquipment(Long itemId, UpdateEquipmentRequestDTO requestDTO) {
        EquipmentItem item = equipmentItemRepository.findDetailedById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment item not found with id: " + itemId));
        String assetTag = requestDTO.getAssetTag().trim();
        if (equipmentItemRepository.existsByAssetTagIgnoreCaseAndIdNot(assetTag, itemId)) {
            throw new DuplicateResourceException("Asset tag already exists: " + assetTag);
        }
        Category category = categoryRepository.findById(requestDTO.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + requestDTO.getCategoryId()));

        item.setName(requestDTO.getName().trim());
        item.setAssetTag(assetTag);
        item.setDescription(requestDTO.getDescription());
        item.setCategory(category);
        item.setRetired(requestDTO.isRetired());

        return EquipmentResponseDTO.from(equipmentItemRepository.save(item));
    }

    @Override
    @Transactional(readOnly = true)
    public EquipmentResponseDTO getEquipmentById(Long itemId) {
        EquipmentItem item = equipmentItemRepository.findDetailedById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment item not found with id: " + itemId));
        return EquipmentResponseDTO.from(item);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EquipmentResponseDTO> searchEquipment(Long categoryId, LocalDate startDate, LocalDate endDate) {
        if ((startDate == null) != (endDate == null)) {
            throw new IllegalArgumentException("Both startDate and endDate must be provided when filtering by dates");
        }
        if (startDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate cannot be before startDate");
        }

        List<EquipmentItem> items;
        if (startDate != null && categoryId != null) {
            items = equipmentItemRepository.findAvailableByCategoryAndDates(categoryId, startDate, endDate, BLOCKING_STATUSES);
        } else if (startDate != null) {
            items = equipmentItemRepository.findAvailableForDates(startDate, endDate, BLOCKING_STATUSES);
        } else if (categoryId != null) {
            items = equipmentItemRepository.findActiveByCategory(categoryId);
        } else {
            items = equipmentItemRepository.findAllActive();
        }
        return items.stream().map(EquipmentResponseDTO::from).toList();
    }
}
