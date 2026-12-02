package com.railway.pricing;

import com.railway.model.CoachType;
import com.railway.model.Passenger;
import com.railway.model.Train;

import java.util.List;

/**
 * Strategy interface for dynamic fare calculation.
 * Demonstrates Polymorphism and Open/Closed Principle.
 */
public interface FareStrategy {
    String getStrategyName();

    double calculateFare(Train train, CoachType coachType, List<Passenger> passengers);
}
