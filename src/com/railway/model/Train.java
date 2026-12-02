package com.railway.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class Train {
    private final String trainNumber;
    private final String trainName;
    private final String source;
    private final String destination;
    private final String departureTime;
    private final String arrivalTime;
    private final int distanceKm;
    private final double baseFarePerKm;
    private final List<String> routeStations;
    private final List<Coach> coaches = new ArrayList<>();

    private int currentStationIndex;
    private int delayMinutes;
    private int platformNumber;

    public Train(
        String trainNumber,
        String trainName,
        String source,
        String destination,
        String departureTime,
        String arrivalTime,
        int distanceKm,
        double baseFarePerKm,
        List<String> routeStations,
        int delayMinutes,
        int platformNumber
    ) {
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.source = source;
        this.destination = destination;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.distanceKm = distanceKm;
        this.baseFarePerKm = baseFarePerKm;
        this.routeStations = List.copyOf(routeStations);
        this.currentStationIndex = Math.min(1, Math.max(0, routeStations.size() - 1));
        this.delayMinutes = delayMinutes;
        this.platformNumber = platformNumber;
    }

    /**
     * Sleeper base fare scaled cleanly between INR 200 and INR 500 by route distance.
     * AC 3-Tier adds +500; AC First Class adds +1000 (+500 over 3A).
     */
    public double getBaseSleeperFare() {
        double ratio = Math.max(0.0, Math.min(1.0, (distanceKm - 500.0) / 2000.0));
        return Math.round(200.0 + ratio * 300.0);
    }

    public double getClassBaseFare(CoachType coachType) {
        return getBaseSleeperFare() + coachType.getFareSurcharge();
    }

    public void addCoach(Coach coach) {
        coaches.add(coach);
    }

    public Optional<Coach> findCoachWithAvailableSeats(CoachType type, int requiredSeats) {
        for (Coach coach : coaches) {
            if (coach.getCoachType() == type && coach.getAvailableSeats() >= requiredSeats) {
                return Optional.of(coach);
            }
        }
        return Optional.empty();
    }

    public Optional<Coach> findCoachWithRacSeats(CoachType type, int requiredSeats) {
        for (Coach coach : coaches) {
            if (coach.getCoachType() == type && coach.getRacAvailable() >= requiredSeats) {
                return Optional.of(coach);
            }
        }
        return Optional.empty();
    }

    public Optional<Coach> findFirstCoachByType(CoachType type) {
        for (Coach coach : coaches) {
            if (coach.getCoachType() == type) {
                return Optional.of(coach);
            }
        }
        return Optional.empty();
    }

    public Optional<Coach> findCoachById(String coachId) {
        for (Coach coach : coaches) {
            if (coach.getCoachId().equalsIgnoreCase(coachId)) {
                return Optional.of(coach);
            }
        }
        return Optional.empty();
    }

    public int getAvailableSeats(CoachType type) {
        int total = 0;
        for (Coach coach : coaches) {
            if (coach.getCoachType() == type) total += coach.getAvailableSeats();
        }
        return total;
    }

    public int getRacSeats(CoachType type) {
        int total = 0;
        for (Coach coach : coaches) {
            if (coach.getCoachType() == type) total += coach.getRacAvailable();
        }
        return total;
    }

    public int getTotalAvailableSeats() {
        int total = 0;
        for (Coach coach : coaches) total += coach.getAvailableSeats();
        return total;
    }

    public synchronized void advanceLiveStatus() {
        if (routeStations.size() > 1) {
            currentStationIndex = (currentStationIndex + 1) % routeStations.size();
        }
    }

    public synchronized String getCurrentStation() {
        return routeStations.isEmpty() ? source : routeStations.get(currentStationIndex);
    }

    public synchronized String getNextStation() {
        if (routeStations.isEmpty()) return destination;
        if (currentStationIndex + 1 < routeStations.size()) {
            return routeStations.get(currentStationIndex + 1);
        }
        return "Terminated at " + destination;
    }

    public String getTrainNumber() { return trainNumber; }
    public String getTrainName() { return trainName; }
    public String getSource() { return source; }
    public String getDestination() { return destination; }
    public String getDepartureTime() { return departureTime; }
    public String getArrivalTime() { return arrivalTime; }
    public int getDistanceKm() { return distanceKm; }
    public double getBaseFarePerKm() { return baseFarePerKm; }
    public List<String> getRouteStations() { return routeStations; }
    public synchronized int getDelayMinutes() { return delayMinutes; }
    public synchronized int getPlatformNumber() { return platformNumber; }
    public List<Coach> getCoaches() { return Collections.unmodifiableList(coaches); }
}
