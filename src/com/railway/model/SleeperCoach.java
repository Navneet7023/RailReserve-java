package com.railway.model;

public class SleeperCoach extends Coach {
    public SleeperCoach(String coachId, int totalSeats) {
        super(coachId, totalSeats);
    }

    @Override
    public CoachType getCoachType() {
        return CoachType.SL;
    }

    @Override
    public String getAmenities() {
        return "Non-AC 3-tier berths, ceiling fans, charging points";
    }
}
