package com.aquveillance.model;

/** Abstract parent of every monitored water body (Lake, Pond). */
public abstract class WaterBody {
    private static int objectsCreated = 0;   // static member shared by all water bodies

    protected int id;
    protected String name;
    protected double areaAcres;
    protected String location;
    protected String zone;

    protected WaterBody(String name, double areaAcres, String location, String zone) {
        this(0, name, areaAcres, location, zone);
    }

    protected WaterBody(int id, String name, double areaAcres, String location, String zone) {
        this.id = id;
        this.name = name;
        this.areaAcres = areaAcres;
        this.location = location;
        this.zone = zone;
        objectsCreated++;
    }

    public abstract String getBodyType();
    /** How often (in days) this kind of water body should be sampled. */
    public abstract int getMonitoringIntervalDays();

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getAreaAcres() { return areaAcres; }
    public void setAreaAcres(double areaAcres) { this.areaAcres = areaAcres; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }

    public static int getObjectsCreated() { return objectsCreated; }

    @Override
    public String toString() { return name; }
}
