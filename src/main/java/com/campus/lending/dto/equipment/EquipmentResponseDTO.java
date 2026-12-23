package com.campus.lending.dto.equipment;

import com.campus.lending.model.EquipmentItem;

import java.time.LocalDateTime;

public class EquipmentResponseDTO {

    private Long id;
    private String name;
    private String assetTag;
    private String description;
    private Long categoryId;
    private String categoryName;
    private boolean retired;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public EquipmentResponseDTO() {}

    public static EquipmentResponseDTO from(EquipmentItem item) {
        EquipmentResponseDTO dto = new EquipmentResponseDTO();
        dto.id = item.getId();
        dto.name = item.getName();
        dto.assetTag = item.getAssetTag();
        dto.description = item.getDescription();
        dto.categoryId = item.getCategory().getId();
        dto.categoryName = item.getCategory().getName();
        dto.retired = item.isRetired();
        dto.createdAt = item.getCreatedAt();
        dto.updatedAt = item.getUpdatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public boolean isRetired() { return retired; }
    public void setRetired(boolean retired) { this.retired = retired; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
