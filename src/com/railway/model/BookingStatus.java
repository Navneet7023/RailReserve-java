package com.railway.model;

public enum BookingStatus {
    CONFIRMED("CNF"),
    RAC("RAC"),
    WAITLISTED("WL"),
    CANCELLED("CAN");

    private final String code;

    BookingStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
