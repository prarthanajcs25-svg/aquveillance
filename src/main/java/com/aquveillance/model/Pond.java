package com.aquveillance.model;

public class Pond extends WaterBody {
    public Pond(String name, double areaAcres, String location, String zone) {
        super(name, areaAcres, location, zone);
    }
    public Pond(int id, String name, double areaAcres, String location, String zone) {
        super(id, name, areaAcres, location, zone);
    }
    @Override public String getBodyType() { return "Pond"; }
    @Override public int getMonitoringIntervalDays() { return 14; }
}
