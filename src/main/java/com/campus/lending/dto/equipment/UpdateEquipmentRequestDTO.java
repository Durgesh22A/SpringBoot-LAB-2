package com.campus.lending.dto.equipment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UpdateEquipmentRequestDTO {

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

    private boolean retired;

    public UpdateEquipmentRequestDTO() {}

    public UpdateEquipmentRequestDTO(String name, String assetTag, String description, Long categoryId, boolean retired) {
        this.name = name;
        this.assetTag = assetTag;
        this.description = description;
        this.categoryId = categoryId;
        this.retired = retired;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public boolean isRetired() { return retired; }
    public void setRetired(boolean retired) { this.retired = retired; }
}
