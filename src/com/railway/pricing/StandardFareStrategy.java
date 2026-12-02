package com.railway.pricing;

import com.railway.model.CoachType;
import com.railway.model.Passenger;
import com.railway.model.Train;

import java.util.List;

public class StandardFareStrategy implements FareStrategy {
    @Override
    public String getStrategyName() {
        return "Standard Fare";
    }

    @Override
    public double calculateFare(Train train, CoachType coachType, List<Passenger> passengers) {
        double perPassenger = train.getClassBaseFare(coachType);
        return Math.round(perPassenger * passengers.size() * 100.0) / 100.0;
    }
}
