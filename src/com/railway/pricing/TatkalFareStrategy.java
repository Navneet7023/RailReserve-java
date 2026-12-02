package com.railway.pricing;

import com.railway.model.CoachType;
import com.railway.model.Passenger;
import com.railway.model.Train;

import java.util.List;

public class TatkalFareStrategy implements FareStrategy {
    private static final double TATKAL_SURCHARGE = 0.30;

    @Override
    public String getStrategyName() {
        return "Tatkal Priority (+30% Surcharge)";
    }

    @Override
    public double calculateFare(Train train, CoachType coachType, List<Passenger> passengers) {
        double basePerPassenger = train.getClassBaseFare(coachType);
        double total = basePerPassenger * (1.0 + TATKAL_SURCHARGE) * passengers.size();
        return Math.round(total * 100.0) / 100.0;
    }
}
