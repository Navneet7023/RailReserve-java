package com.railway.model;

public class AcFirstClassCoach extends Coach {
    public AcFirstClassCoach(String coachId, int totalSeats) {
        super(coachId, totalSeats);
    }

    @Override
    public CoachType getCoachType() {
        return CoachType.AC_1;
    }

    @Override
    public String getAmenities() {
        return "Private lockable cabins/coupes, climate control, complimentary meals";
    }
}
