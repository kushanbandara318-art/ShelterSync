package com.sheltersync.app;

// Source acknowledgement: Initial SQLite implementation assisted by ChatGPT (OpenAI).

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ShelterSyncDb extends SQLiteOpenHelper {
    private static final String DB_NAME = "shelter_sync.db";
    private static final int DB_VERSION = 2;

    public ShelterSyncDb(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE shelter_checkins (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "shelter_id TEXT NOT NULL, shelter_name TEXT NOT NULL, " +
                "people_count INTEGER NOT NULL, created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE evacuation_requests (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "person_name TEXT NOT NULL, phone TEXT NOT NULL, location TEXT NOT NULL, " +
                "people_count INTEGER NOT NULL, support_needed TEXT NOT NULL, " +
                "status TEXT NOT NULL, created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE incident_reports (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "hazard_type TEXT NOT NULL, severity TEXT NOT NULL, location TEXT NOT NULL, " +
                "details TEXT NOT NULL, status TEXT NOT NULL, created_at INTEGER NOT NULL)");
        createLocalSheltersTable(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) createLocalSheltersTable(db);
    }

    private void createLocalSheltersTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE local_shelters (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "address TEXT NOT NULL, contact_number TEXT NOT NULL, " +
                "capacity INTEGER NOT NULL, available INTEGER NOT NULL, " +
                "facilities TEXT NOT NULL, notes TEXT NOT NULL, latitude REAL, longitude REAL)");
    }

    public Shelter saveLocalShelter(String name, String address, String contactNumber,
                                    int capacity, int available, String facilities, String notes,
                                    Double latitude, Double longitude) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("address", address);
        values.put("contact_number", contactNumber);
        values.put("capacity", capacity);
        values.put("available", available);
        values.put("facilities", facilities);
        values.put("notes", notes);
        values.put("latitude", latitude);
        values.put("longitude", longitude);
        long id = getWritableDatabase().insertOrThrow("local_shelters", null, values);
        boolean hasCoordinates = latitude != null && longitude != null;
        return new Shelter("LOCAL-" + id, name, address, capacity, available, facilities, notes,
                hasCoordinates ? latitude : 0, hasCoordinates ? longitude : 0,
                contactNumber, hasCoordinates);
    }

    public List<Shelter> getLocalShelters() {
        List<Shelter> shelters = new ArrayList<>();
        String[] columns = {"id", "name", "address", "capacity", "available", "facilities",
                "notes", "latitude", "longitude", "contact_number"};
        try (Cursor cursor = getReadableDatabase().query(
                "local_shelters", columns, null, null, null, null, "id DESC")) {
            while (cursor.moveToNext()) {
                boolean hasCoordinates = !cursor.isNull(7) && !cursor.isNull(8);
                shelters.add(new Shelter("LOCAL-" + cursor.getLong(0), cursor.getString(1),
                        cursor.getString(2), cursor.getInt(3), cursor.getInt(4), cursor.getString(5),
                        cursor.getString(6), hasCoordinates ? cursor.getDouble(7) : 0,
                        hasCoordinates ? cursor.getDouble(8) : 0, cursor.getString(9), hasCoordinates));
            }
        }
        return shelters;
    }

    public long saveCheckIn(String shelterId, String shelterName, int peopleCount) {
        ContentValues values = new ContentValues();
        values.put("shelter_id", shelterId);
        values.put("shelter_name", shelterName);
        values.put("people_count", peopleCount);
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insertOrThrow("shelter_checkins", null, values);
    }

    public long saveEvacuationRequest(String name, String phone, String location,
                                      int peopleCount, String supportNeeded) {
        ContentValues values = new ContentValues();
        values.put("person_name", name);
        values.put("phone", phone);
        values.put("location", location);
        values.put("people_count", peopleCount);
        values.put("support_needed", supportNeeded);
        values.put("status", "Saved on this device");
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insertOrThrow("evacuation_requests", null, values);
    }

    public long saveIncidentReport(String hazardType, String severity, String location, String details) {
        ContentValues values = new ContentValues();
        values.put("hazard_type", hazardType);
        values.put("severity", severity);
        values.put("location", location);
        values.put("details", details);
        values.put("status", "Saved on this device");
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insertOrThrow("incident_reports", null, values);
    }

    public List<ActivityItem> getEvacuationRequests() {
        List<ActivityItem> items = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                "evacuation_requests",
                new String[]{"person_name", "location", "support_needed", "status", "created_at", "people_count"},
                null, null, null, null, "created_at DESC")) {
            while (cursor.moveToNext()) {
                String name = cursor.getString(0);
                String location = cursor.getString(1);
                String support = cursor.getString(2);
                String status = cursor.getString(3);
                long createdAt = cursor.getLong(4);
                int people = cursor.getInt(5);
                items.add(new ActivityItem("EVACUATION REQUEST", name,
                        location + " · " + people + " people · " + support, status, createdAt));
            }
        }
        return items;
    }

    public List<ActivityItem> getIncidentReports() {
        List<ActivityItem> items = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                "incident_reports",
                new String[]{"hazard_type", "severity", "location", "status", "created_at", "details"},
                null, null, null, null, "created_at DESC")) {
            while (cursor.moveToNext()) {
                String hazard = cursor.getString(0);
                String severity = cursor.getString(1);
                String location = cursor.getString(2);
                String status = cursor.getString(3);
                long createdAt = cursor.getLong(4);
                String details = cursor.getString(5);
                items.add(new ActivityItem("HAZARD REPORT", hazard + " · " + severity,
                        location + " · " + details, status, createdAt));
            }
        }
        return items;
    }

    public List<ActivityItem> getRecentActivity(int limit) {
        List<ActivityItem> all = new ArrayList<>();
        all.addAll(getEvacuationRequests());
        all.addAll(getIncidentReports());

        try (Cursor cursor = getReadableDatabase().query(
                "shelter_checkins",
                new String[]{"shelter_name", "people_count", "created_at"},
                null, null, null, null, "created_at DESC")) {
            while (cursor.moveToNext()) {
                int people = cursor.getInt(1);
                all.add(new ActivityItem("SHELTER CHECK-IN", cursor.getString(0),
                        people + (people == 1 ? " person recorded" : " people recorded"),
                        "Saved on this device", cursor.getLong(2)));
            }
        }

        Collections.sort(all, new Comparator<ActivityItem>() {
            @Override
            public int compare(ActivityItem first, ActivityItem second) {
                return Long.compare(second.createdAt, first.createdAt);
            }
        });
        if (all.size() > limit) {
            return new ArrayList<>(all.subList(0, limit));
        }
        return all;
    }

}
