package com.railway.model;

public enum CoachType {
    SL("Sleeper (SL)", 0.0),
    AC_3("AC 3-Tier (3A)", 500.0),
    AC_1("AC First Class (1A)", 1000.0);

    private final String displayName;
    private final double fareSurcharge;

    CoachType(String displayName, double fareSurcharge) {
        this.displayName = displayName;
        this.fareSurcharge = fareSurcharge;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getFareSurcharge() {
        return fareSurcharge;
    }

    public static CoachType fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Coach type cannot be empty.");
        }
        String normalized = value.trim().toUpperCase();
        for (CoachType type : values()) {
            if (type.name().equals(normalized) || type.displayName.toUpperCase().contains(normalized)) {
                return type;
            }
        }
        if ("3A".equals(normalized)) return AC_3;
        if ("1A".equals(normalized)) return AC_1;
        if ("SLEEPER".equals(normalized)) return SL;
        throw new IllegalArgumentException("Unknown coach type: " + value);
    }
}
