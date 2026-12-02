package com.railway.model;

import com.railway.exception.InsufficientSeatsException;
import com.railway.exception.InvalidInputException;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract base class representing a railway coach.
 * Demonstrates Abstraction, Encapsulation, and Berth Allocation.
 */
public abstract class Coach {
    private static final String[] BERTH_TYPES = {"LB", "MB", "UB", "SL", "SU"};

    private final String coachId;
    private final int totalSeats;
    private int availableSeats;
    private int racAvailable;
    private int nextSeatNumber;
    private int nextRacNumber;

    protected Coach(String coachId, int totalSeats) {
        if (coachId == null || coachId.isBlank()) {
            throw new InvalidInputException("Coach ID cannot be blank.");
        }
        if (totalSeats <= 0) {
            throw new InvalidInputException("Total seats must be positive.");
        }
        this.coachId = coachId;
        this.totalSeats = totalSeats;
        this.availableSeats = totalSeats;
        this.racAvailable = 4;
        this.nextSeatNumber = 1;
        this.nextRacNumber = 1;
    }

    public abstract CoachType getCoachType();

    public abstract String getAmenities();

    public synchronized List<String> allocateSeats(int count) {
        if (count <= 0) {
            throw new InvalidInputException("Passenger count must be at least 1.");
        }
        if (count > availableSeats) {
            throw new InsufficientSeatsException(
                "Only " + availableSeats + " seat(s) available in coach " + coachId + "."
            );
        }
        List<String> allocated = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String berth = BERTH_TYPES[(nextSeatNumber - 1) % BERTH_TYPES.length];
            allocated.add(coachId + "-" + nextSeatNumber + " (" + berth + ")");
            nextSeatNumber++;
            if (nextSeatNumber > totalSeats) {
                nextSeatNumber = 1;
            }
        }
        availableSeats -= count;
        return allocated;
    }

    public synchronized List<String> allocateRacSeats(int count) {
        if (count > racAvailable) {
            throw new InsufficientSeatsException("RAC quota full in coach " + coachId + ".");
        }
        List<String> allocated = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            allocated.add("RAC-" + nextRacNumber + " (" + coachId + ")");
            nextRacNumber++;
        }
        racAvailable -= count;
        return allocated;
    }

    public synchronized void releaseSeats(int count) {
        if (count <= 0) return;
        availableSeats = Math.min(totalSeats, availableSeats + count);
    }

    public synchronized void releaseRacSeats(int count) {
        if (count <= 0) return;
        racAvailable = Math.min(4, racAvailable + count);
    }

    public String getCoachId() { return coachId; }
    public int getTotalSeats() { return totalSeats; }
    public synchronized int getAvailableSeats() { return availableSeats; }
    public synchronized int getRacAvailable() { return racAvailable; }
    public synchronized int getBookedSeats() { return totalSeats - availableSeats; }
}
