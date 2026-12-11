package com.aquveillance.model;

public class Volunteer {
    private int id;
    private final String name;
    private final String phone;
    private final String area;

    public Volunteer(String name, String phone, String area) { this(0, name, phone, area); }
    public Volunteer(int id, String name, String phone, String area) {
        this.id = id; this.name = name; this.phone = phone; this.area = area;
    }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getArea() { return area; }
    @Override public String toString() { return name; }
}
