package com.aquveillance.model;

public class Station {
    private int id;
    private int lakeId;
    private String name;
    private String lakeName;   // filled by joined queries

    public Station(int lakeId, String name) { this(0, lakeId, name, null); }
    public Station(int id, int lakeId, String name, String lakeName) {
        this.id = id; this.lakeId = lakeId; this.name = name; this.lakeName = lakeName;
    }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getLakeId() { return lakeId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLakeName() { return lakeName; }
    @Override public String toString() { return (lakeName != null ? lakeName + " - " : "") + name; }
}
