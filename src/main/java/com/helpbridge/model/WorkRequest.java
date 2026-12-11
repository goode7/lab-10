package com.helpbridge.model;

import com.helpbridge.exception.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

/**
 * Base class for every work request. Each subclass defines its own life cycle
 * (which status changes are allowed), so the rules live in one place and the
 * rest of the application can treat all requests the same way.
 */
public abstract class WorkRequest {

    private int id;
    private String title;
    private String description;
    private Priority priority = Priority.MEDIUM;
    private RequestStatus status;
    private RequestCategory category = RequestCategory.OTHER;

    private int senderId;
    private String senderName;
    private int senderOrgId;
    private String senderOrgName;
    private int senderEnterpriseId;
    private String senderEnterpriseName;

    private Integer receiverId;
    private String receiverName;
    private int receiverOrgId;
    private String receiverOrgName;
    private int receiverEnterpriseId;
    private String receiverEnterpriseName;

    private Integer parentId;
    private Integer assetId;
    private String assetTag;
    private BigDecimal estimatedCost;
    private String resolutionNote;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime resolvedAt;

    protected WorkRequest() {
        this.status = initialStatus();
    }

    /** The kind of request. */
    public abstract RequestType getType();

    /** Status a new request starts in. */
    public abstract RequestStatus initialStatus();

    /** Allowed status changes: current status -> statuses it may move to. */
    protected abstract Map<RequestStatus, Set<RequestStatus>> transitions();

    public boolean canMoveTo(RequestStatus next) {
        return transitions().getOrDefault(status, Set.of()).contains(next);
    }

    /** Changes the status, or explains why the change is not allowed. */
    public void moveTo(RequestStatus next) {
        if (!canMoveTo(next)) {
            throw new ValidationException(getType().label() + " #" + id + " is " + status.label()
                    + " and cannot be changed to " + next.label() + ".");
        }
        status = next;
    }

    /** True when no further status change is possible. */
    public boolean isFinished() {
        return transitions().getOrDefault(status, Set.of()).isEmpty();
    }

    /** Text shown in the "From" column. */
    public String getFromDisplay() {
        return senderName + " (" + senderOrgName + ")";
    }

    /** Text shown in the "To" column. */
    public String getToDisplay() {
        String org = receiverEnterpriseId != senderEnterpriseId && receiverEnterpriseName != null
                ? receiverEnterpriseName + " - " + receiverOrgName
                : receiverOrgName;
        return receiverName == null ? org + " (unassigned)" : receiverName + " (" + org + ")";
    }

    // ---- getters and setters ----
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public RequestStatus getStatus() { return status; }
    /** Used when loading from the database. Business code should call {@link #moveTo}. */
    public void setStatus(RequestStatus status) { this.status = status; }
    public RequestCategory getCategory() { return category; }
    public void setCategory(RequestCategory category) { this.category = category; }
    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public int getSenderOrgId() { return senderOrgId; }
    public void setSenderOrgId(int senderOrgId) { this.senderOrgId = senderOrgId; }
    public String getSenderOrgName() { return senderOrgName; }
    public void setSenderOrgName(String senderOrgName) { this.senderOrgName = senderOrgName; }
    public int getSenderEnterpriseId() { return senderEnterpriseId; }
    public void setSenderEnterpriseId(int senderEnterpriseId) { this.senderEnterpriseId = senderEnterpriseId; }
    public String getSenderEnterpriseName() { return senderEnterpriseName; }
    public void setSenderEnterpriseName(String senderEnterpriseName) { this.senderEnterpriseName = senderEnterpriseName; }
    public Integer getReceiverId() { return receiverId; }
    public void setReceiverId(Integer receiverId) { this.receiverId = receiverId; }
    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }
    public int getReceiverOrgId() { return receiverOrgId; }
    public void setReceiverOrgId(int receiverOrgId) { this.receiverOrgId = receiverOrgId; }
    public String getReceiverOrgName() { return receiverOrgName; }
    public void setReceiverOrgName(String receiverOrgName) { this.receiverOrgName = receiverOrgName; }
    public int getReceiverEnterpriseId() { return receiverEnterpriseId; }
    public void setReceiverEnterpriseId(int receiverEnterpriseId) { this.receiverEnterpriseId = receiverEnterpriseId; }
    public String getReceiverEnterpriseName() { return receiverEnterpriseName; }
    public void setReceiverEnterpriseName(String receiverEnterpriseName) { this.receiverEnterpriseName = receiverEnterpriseName; }
    public Integer getParentId() { return parentId; }
    public void setParentId(Integer parentId) { this.parentId = parentId; }
    public Integer getAssetId() { return assetId; }
    public void setAssetId(Integer assetId) { this.assetId = assetId; }
    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
    public BigDecimal getEstimatedCost() { return estimatedCost; }
    public void setEstimatedCost(BigDecimal estimatedCost) { this.estimatedCost = estimatedCost; }
    public String getResolutionNote() { return resolutionNote; }
    public void setResolutionNote(String resolutionNote) { this.resolutionNote = resolutionNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    @Override
    public String toString() {
        return "#" + id + " " + title;
    }
}
