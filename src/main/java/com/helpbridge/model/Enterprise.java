package com.helpbridge.model;

/** A company taking part in the ecosystem (a client company or an IT service provider). */
public class Enterprise {
    private int id;
    private String name;
    private EnterpriseType type;
    private String city;

    public Enterprise() {
    }

    public Enterprise(int id, String name, EnterpriseType type, String city) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.city = city;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public EnterpriseType getType() { return type; }
    public void setType(EnterpriseType type) { this.type = type; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    @Override
    public String toString() {
        return name;
    }
}
