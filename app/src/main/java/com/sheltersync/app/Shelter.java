package com.sheltersync.app;

public class Shelter {
    public final String id;
    public final String name;
    public final String address;
    public final int capacity;
    public final int available;
    public final String facilities;
    public final String note;
    public final double latitude;
    public final double longitude;
    public final String contactNumber;
    public final boolean hasCoordinates;

    public Shelter(String id, String name, String address, int capacity, int available,
                   String facilities, String note, double latitude, double longitude) {
        this(id, name, address, capacity, available, facilities, note, latitude, longitude, "");
    }

    public Shelter(String id, String name, String address, int capacity, int available,
                   String facilities, String note, double latitude, double longitude,
                   String contactNumber) {
        this(id, name, address, capacity, available, facilities, note, latitude, longitude,
                contactNumber, latitude != 0 || longitude != 0);
    }

    public Shelter(String id, String name, String address, int capacity, int available,
                   String facilities, String note, double latitude, double longitude,
                   String contactNumber, boolean hasCoordinates) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.capacity = capacity;
        this.available = available;
        this.facilities = facilities;
        this.note = note;
        this.latitude = latitude;
        this.longitude = longitude;
        this.contactNumber = contactNumber;
        this.hasCoordinates = hasCoordinates;
    }
}
