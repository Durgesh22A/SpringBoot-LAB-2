package com.campus.lending.dto.equipment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateEquipmentRequestDTO {

    @NotBlank(message = "Item name is required")
    @Size(max = 150)
    private String name;

    @NotBlank(message = "Asset tag is required")
    @Size(max = 60)
    private String assetTag;

    @Size(max = 1000)
    private String description;

    @NotNull(message = "categoryId is required")
    private Long categoryId;

    public CreateEquipmentRequestDTO() {}

    public CreateEquipmentRequestDTO(String name, String assetTag, String description, Long categoryId) {
        this.name = name;
        this.assetTag = assetTag;
        this.description = description;
        this.categoryId = categoryId;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
}
