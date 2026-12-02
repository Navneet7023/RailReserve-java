package com.railway.model;

public class AcThreeTierCoach extends Coach {
    public AcThreeTierCoach(String coachId, int totalSeats) {
        super(coachId, totalSeats);
    }

    @Override
    public CoachType getCoachType() {
        return CoachType.AC_3;
    }

    @Override
    public String getAmenities() {
        return "Air-conditioned 3-tier berths, bedding kit, reading lights";
    }
}
