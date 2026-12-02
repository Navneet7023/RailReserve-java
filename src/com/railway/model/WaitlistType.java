package com.railway.model;

public enum WaitlistType {
    NONE("Confirmed / RAC"),
    GNWL("General Waiting List"),
    RLWL("Remote Location Waiting List"),
    PQWL("Pooled Quota Waiting List"),
    TQWL("Tatkal Quota Waiting List");

    private final String description;

    WaitlistType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public static WaitlistType fromString(String val) {
        if (val == null || val.isBlank()) return GNWL;
        String norm = val.trim().toUpperCase();
        for (WaitlistType t : values()) {
            if (t.name().equals(norm)) return t;
        }
        return GNWL;
    }
}
