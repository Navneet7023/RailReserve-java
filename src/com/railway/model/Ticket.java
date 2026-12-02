package com.railway.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

public class Ticket {
    private final String pnr;
    private final String trainNumber;
    private final String trainName;
    private final String source;
    private final String destination;
    private String boardingStation;
    private final String journeyDate;
    private final String coachId;
    private final CoachType coachType;
    private final List<Passenger> passengers;
    private final List<String> seatNumbers;
    private final String fareStrategyName;
    private final double totalFare;
    private BookingStatus status;
    private final WaitlistType waitlistType;
    private final int waitlistPosition;
    private final Payment payment;
    private final LocalDateTime bookedAt;

    public Ticket(
        String pnr,
        String trainNumber,
        String trainName,
        String source,
        String destination,
        String boardingStation,
        String journeyDate,
        String coachId,
        CoachType coachType,
        List<Passenger> passengers,
        List<String> seatNumbers,
        String fareStrategyName,
        double totalFare,
        BookingStatus status,
        WaitlistType waitlistType,
        int waitlistPosition,
        Payment payment
    ) {
        this.pnr = pnr;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.source = source;
        this.destination = destination;
        this.boardingStation = boardingStation;
        this.journeyDate = journeyDate;
        this.coachId = coachId;
        this.coachType = coachType;
        this.passengers = List.copyOf(passengers);
        this.seatNumbers = List.copyOf(seatNumbers);
        this.fareStrategyName = fareStrategyName;
        this.totalFare = Math.round(totalFare * 100.0) / 100.0;
        this.status = status;
        this.waitlistType = waitlistType;
        this.waitlistPosition = waitlistPosition;
        this.payment = payment;
        this.bookedAt = LocalDateTime.now();
    }

    public void cancel() {
        this.status = BookingStatus.CANCELLED;
    }

    public void setBoardingStation(String boardingStation) {
        this.boardingStation = boardingStation;
    }

    public String getPnr() { return pnr; }
    public String getTrainNumber() { return trainNumber; }
    public String getTrainName() { return trainName; }
    public String getSource() { return source; }
    public String getDestination() { return destination; }
    public String getBoardingStation() { return boardingStation; }
    public String getJourneyDate() { return journeyDate; }
    public String getCoachId() { return coachId; }
    public CoachType getCoachType() { return coachType; }
    public List<Passenger> getPassengers() { return Collections.unmodifiableList(passengers); }
    public List<String> getSeatNumbers() { return Collections.unmodifiableList(seatNumbers); }
    public String getFareStrategyName() { return fareStrategyName; }
    public double getTotalFare() { return totalFare; }
    public BookingStatus getStatus() { return status; }
    public WaitlistType getWaitlistType() { return waitlistType; }
    public int getWaitlistPosition() { return waitlistPosition; }
    public Payment getPayment() { return payment; }
    public String getBookedAtFormatted() {
        return bookedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
