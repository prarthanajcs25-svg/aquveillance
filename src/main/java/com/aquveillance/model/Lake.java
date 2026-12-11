package com.aquveillance.model;

public class Lake extends WaterBody {
    public Lake(String name, double areaAcres, String location, String zone) {
        super(name, areaAcres, location, zone);
    }
    public Lake(int id, String name, double areaAcres, String location, String zone) {
        super(id, name, areaAcres, location, zone);
    }
    @Override public String getBodyType() { return "Lake"; }
    @Override public int getMonitoringIntervalDays() { return 7; }
}
