package com.helpbridge.model;

import java.time.LocalDate;

/** A piece of IT equipment owned by a client company. */
public class Asset {
    private int id;
    private String assetTag;
    private String name;
    private AssetCategory category;
    private AssetStatus status;
    private Integer assignedToId;
    private String assignedToName;
    private int enterpriseId;
    private LocalDate purchaseDate;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public AssetCategory getCategory() { return category; }
    public void setCategory(AssetCategory category) { this.category = category; }
    public AssetStatus getStatus() { return status; }
    public void setStatus(AssetStatus status) { this.status = status; }
    public Integer getAssignedToId() { return assignedToId; }
    public void setAssignedToId(Integer assignedToId) { this.assignedToId = assignedToId; }
    public String getAssignedToName() { return assignedToName; }
    public void setAssignedToName(String assignedToName) { this.assignedToName = assignedToName; }
    public int getEnterpriseId() { return enterpriseId; }
    public void setEnterpriseId(int enterpriseId) { this.enterpriseId = enterpriseId; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }

    @Override
    public String toString() {
        return assetTag + " - " + name;
    }
}
