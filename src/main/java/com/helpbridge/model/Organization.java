package com.helpbridge.model;

/** A department or team inside an enterprise. */
public class Organization {
    private int id;
    private int enterpriseId;
    private String enterpriseName;
    private String name;
    private OrgType type;
    private int memberCount;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getEnterpriseId() { return enterpriseId; }
    public void setEnterpriseId(int enterpriseId) { this.enterpriseId = enterpriseId; }
    public String getEnterpriseName() { return enterpriseName; }
    public void setEnterpriseName(String enterpriseName) { this.enterpriseName = enterpriseName; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public OrgType getType() { return type; }
    public void setType(OrgType type) { this.type = type; }
    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; }

    /** Name including the enterprise, e.g. "TechServe IT Solutions - Service Desk". */
    public String getFullName() {
        return enterpriseName == null ? name : enterpriseName + " - " + name;
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Organization other && other.id == id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}
