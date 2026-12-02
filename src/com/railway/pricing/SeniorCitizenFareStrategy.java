package com.railway.pricing;

import com.railway.model.CoachType;
import com.railway.model.Passenger;
import com.railway.model.Train;

import java.util.List;

public class SeniorCitizenFareStrategy implements FareStrategy {
    private static final double SENIOR_DISCOUNT = 0.40;

    @Override
    public String getStrategyName() {
        return "Senior Citizen Concession (40% Off for 60+)";
    }

    @Override
    public double calculateFare(Train train, CoachType coachType, List<Passenger> passengers) {
        double basePerPassenger = train.getClassBaseFare(coachType);
        double total = 0.0;
        for (Passenger passenger : passengers) {
            if (passenger.isSeniorCitizen()) {
                total += basePerPassenger * (1.0 - SENIOR_DISCOUNT);
            } else {
                total += basePerPassenger;
            }
        }
        return Math.round(total * 100.0) / 100.0;
    }
}
