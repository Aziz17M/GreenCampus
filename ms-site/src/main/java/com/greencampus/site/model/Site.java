package com.greencampus.site.model;

import jakarta.persistence.*;

@Entity
public class Site {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    private long version;
    private String name;
    private double latitude;
    private double longitude;
    private double areaSqm;
    private int capacity;
    private String soilType;
    @Enumerated(EnumType.STRING)
    private SiteStatus status = SiteStatus.AVAILABLE;

    protected Site() {}

    public Site(String name, double latitude, double longitude, double areaSqm, int capacity, String soilType) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.areaSqm = areaSqm;
        this.capacity = capacity;
        this.soilType = soilType;
    }

    public Site(String name, double latitude, double longitude, double areaSqm, int capacity, String soilType,
                SiteStatus status) {
        this(name, latitude, longitude, areaSqm, capacity, soilType);
        this.status = status;
    }

    public void setStatus(SiteStatus status) { this.status = status; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public double getAreaSqm() { return areaSqm; }
    public int getCapacity() { return capacity; }
    public String getSoilType() { return soilType; }
    public SiteStatus getStatus() { return status; }
}
