package com.railway.service;

import com.railway.exception.BookingNotFoundException;
import com.railway.exception.InvalidInputException;
import com.railway.exception.TrainNotFoundException;
import com.railway.model.AcFirstClassCoach;
import com.railway.model.AcThreeTierCoach;
import com.railway.model.BookingStatus;
import com.railway.model.Coach;
import com.railway.model.CoachType;
import com.railway.model.Passenger;
import com.railway.model.Payment;
import com.railway.model.SleeperCoach;
import com.railway.model.Ticket;
import com.railway.model.Train;
import com.railway.model.UserProfile;
import com.railway.model.WaitlistType;
import com.railway.pricing.FareStrategy;
import com.railway.pricing.SeniorCitizenFareStrategy;
import com.railway.pricing.StandardFareStrategy;
import com.railway.pricing.TatkalFareStrategy;
import com.railway.repository.TicketRepository;
import com.railway.repository.TrainRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class ReservationService {
    private final TrainRepository trainRepository;
    private final TicketRepository ticketRepository;
    private final AtomicInteger pnrSequence = new AtomicInteger(100001);
    private final AtomicInteger txnSequence = new AtomicInteger(500001);
    private final AtomicInteger refundSequence = new AtomicInteger(900001);
    private final Map<String, AtomicInteger> waitlistCounters = new ConcurrentHashMap<>();
    private final Map<String, UserProfile> users = new ConcurrentHashMap<>();
    private volatile UserProfile currentUser = null;

    public ReservationService(TrainRepository trainRepository, TicketRepository ticketRepository) {
        this.trainRepository = trainRepository;
        this.ticketRepository = ticketRepository;
        UserProfile demo = new UserProfile(
            "RailReserve User",
            "user@railreserve.in",
            "rail123",
            "+91 9876543210",
            21,
            "M",
            "Jaipur",
            CoachType.AC_3
        );
        users.put(demo.getEmail(), demo);
    }

    public synchronized UserProfile login(String email, String password) {
        if (email == null || email.isBlank()) {
            throw new InvalidInputException("Email cannot be blank.");
        }
        UserProfile user = users.get(email.trim().toLowerCase());
        if (user == null || !user.checkPassword(password)) {
            throw new InvalidInputException("Invalid email or password.");
        }
        this.currentUser = user;
        return user;
    }

    public synchronized UserProfile register(
        String fullName,
        String email,
        String password,
        String phone,
        int age,
        String gender,
        String city,
        CoachType preferredClass
    ) {
        if (email == null || email.isBlank()) {
            throw new InvalidInputException("Email cannot be blank.");
        }
        String key = email.trim().toLowerCase();
        if (users.containsKey(key)) {
            throw new InvalidInputException("An account with email " + key + " already exists.");
        }
        UserProfile profile = new UserProfile(fullName, key, password, phone, age, gender, city, preferredClass);
        users.put(key, profile);
        this.currentUser = profile;
        return profile;
    }

    public synchronized void logout() {
        this.currentUser = null;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public UserProfile getUserProfile() {
        if (currentUser == null) {
            throw new InvalidInputException("No user is currently logged in. Please login first.");
        }
        return currentUser;
    }

    public synchronized UserProfile updateUserProfile(String fullName, String phone, int age, String gender, String city, CoachType preferredClass) {
        UserProfile user = getUserProfile();
        user.update(fullName, phone, age, gender, city, preferredClass);
        return user;
    }

    public void seedDefaultTrains() {
        Train t1 = new Train(
            "12951", "Mumbai Rajdhani Express", "Mumbai Central", "New Delhi",
            "17:00", "08:32", 1384, 0.95,
            List.of("Mumbai Central", "Surat", "Vadodara Jn", "Ratlam Jn", "Kota Jn", "New Delhi"),
            0, 4
        );
        t1.addCoach(new SleeperCoach("S1", 72));
        t1.addCoach(new AcThreeTierCoach("B1", 64));
        t1.addCoach(new AcFirstClassCoach("H1", 6));

        Train t2 = new Train(
            "12002", "Bhopal Shatabdi Express", "New Delhi", "Bhopal Jn",
            "06:00", "14:25", 701, 1.10,
            List.of("New Delhi", "Mathura Jn", "Agra Cantt", "Gwalior Jn", "Jhansi Jn", "Bhopal Jn"),
            10, 2
        );
        t2.addCoach(new AcThreeTierCoach("B1", 64));
        t2.addCoach(new AcFirstClassCoach("H1", 4));

        Train t3 = new Train(
            "12956", "Jaipur Superfast Express", "Jaipur Jn", "Mumbai Central",
            "14:00", "06:55", 1160, 0.85,
            List.of("Jaipur Jn", "Kota Jn", "Ratlam Jn", "Vadodara Jn", "Surat", "Mumbai Central"),
            5, 1
        );
        t3.addCoach(new SleeperCoach("S1", 72));
        t3.addCoach(new SleeperCoach("S2", 72));
        t3.addCoach(new AcThreeTierCoach("B1", 64));

        Train t4 = new Train(
            "12627", "Karnataka Express", "Bengaluru City", "New Delhi",
            "19:20", "09:00", 2406, 0.80,
            List.of("Bengaluru City", "Dharmavaram", "Secunderabad", "Nagpur", "Bhopal Jn", "New Delhi"),
            15, 7
        );
        t4.addCoach(new SleeperCoach("S1", 72));
        t4.addCoach(new AcThreeTierCoach("B1", 64));
        t4.addCoach(new AcFirstClassCoach("H1", 18));

        Train t5 = new Train(
            "12980", "Jaipur Bandra Superfast", "Jaipur Jn", "Bandra Terminus",
            "20:25", "13:15", 1148, 0.88,
            List.of("Jaipur Jn", "Ajmer Jn", "Abu Road", "Ahmedabad Jn", "Surat", "Bandra Terminus"),
            0, 3
        );
        t5.addCoach(new SleeperCoach("S1", 72));
        t5.addCoach(new AcThreeTierCoach("B1", 64));

        trainRepository.save(t1);
        trainRepository.save(t2);
        trainRepository.save(t3);
        trainRepository.save(t4);
        trainRepository.save(t5);
    }

    public List<Train> getAllTrains() {
        return trainRepository.findAll();
    }

    public List<Train> searchTrains(String source, String destination) {
        return trainRepository.search(source, destination);
    }

    public List<Train> searchTrains(String source, String destination, CoachType coachType) {
        List<Train> base = trainRepository.search(source, destination);
        if (coachType == null) {
            return base;
        }
        List<Train> filtered = new ArrayList<>();
        for (Train t : base) {
            if (t.findFirstCoachByType(coachType).isPresent()) {
                filtered.add(t);
            }
        }
        return filtered;
    }

    public Train getTrainByNumber(String trainNumber) {
        return trainRepository.findByNumber(trainNumber)
            .orElseThrow(() -> new TrainNotFoundException("Train not found: " + trainNumber));
    }

    public Train advanceTrainStatus(String trainNumber) {
        Train train = getTrainByNumber(trainNumber);
        train.advanceLiveStatus();
        return train;
    }

    public FareStrategy resolveFareStrategy(List<Passenger> passengers, boolean tatkal) {
        if (tatkal) {
            return new TatkalFareStrategy();
        }
        boolean hasSenior = passengers.stream().anyMatch(Passenger::isSeniorCitizen);
        if (hasSenior) {
            return new SeniorCitizenFareStrategy();
        }
        return new StandardFareStrategy();
    }

    public double estimateFare(String trainNumber, CoachType coachType, List<Passenger> passengers, boolean tatkal) {
        if (passengers == null || passengers.isEmpty()) {
            throw new InvalidInputException("At least one passenger is required.");
        }
        Train train = getTrainByNumber(trainNumber);
        FareStrategy strategy = resolveFareStrategy(passengers, tatkal);
        return strategy.calculateFare(train, coachType, passengers);
    }

    public synchronized Ticket bookTicket(
        String trainNumber,
        CoachType coachType,
        String journeyDate,
        List<Passenger> passengers,
        boolean tatkal
    ) {
        return bookTicket(trainNumber, coachType, journeyDate, null, passengers, tatkal, WaitlistType.GNWL, "UPI");
    }

    public synchronized Ticket bookTicket(
        String trainNumber,
        CoachType coachType,
        String journeyDate,
        String boardingStation,
        List<Passenger> passengers,
        boolean tatkal,
        WaitlistType requestedWaitlistType,
        String paymentMethod
    ) {
        if (passengers == null || passengers.isEmpty()) {
            throw new InvalidInputException("At least one passenger is required.");
        }
        if (journeyDate == null || journeyDate.isBlank()) {
            throw new InvalidInputException("Journey date cannot be blank.");
        }

        Train train = getTrainByNumber(trainNumber);
        if (train.findFirstCoachByType(coachType).isEmpty()) {
            throw new InvalidInputException("Coach class " + coachType.getDisplayName() + " is not available on train " + trainNumber + ".");
        }

        String resolvedBoarding = (boardingStation == null || boardingStation.isBlank())
            ? train.getSource()
            : validateBoardingStation(train, boardingStation);

        FareStrategy strategy = resolveFareStrategy(passengers, tatkal);
        double totalFare = strategy.calculateFare(train, coachType, passengers);
        Payment payment = new Payment("TXN" + txnSequence.getAndIncrement(), paymentMethod, totalFare);

        BookingStatus status;
        WaitlistType wlType = WaitlistType.NONE;
        int wlPosition = 0;
        String coachId;
        List<String> allocatedSeats;

        Optional<Coach> confirmedCoach = train.findCoachWithAvailableSeats(coachType, passengers.size());
        if (confirmedCoach.isPresent()) {
            Coach coach = confirmedCoach.get();
            coachId = coach.getCoachId();
            allocatedSeats = coach.allocateSeats(passengers.size());
            status = BookingStatus.CONFIRMED;
        } else {
            Optional<Coach> racCoach = train.findCoachWithRacSeats(coachType, passengers.size());
            if (racCoach.isPresent()) {
                Coach coach = racCoach.get();
                coachId = coach.getCoachId();
                allocatedSeats = coach.allocateRacSeats(passengers.size());
                status = BookingStatus.RAC;
            } else {
                Coach fallbackCoach = train.findFirstCoachByType(coachType).get();
                coachId = fallbackCoach.getCoachId();
                wlType = tatkal ? WaitlistType.TQWL : (requestedWaitlistType == null || requestedWaitlistType == WaitlistType.NONE ? WaitlistType.GNWL : requestedWaitlistType);
                String counterKey = trainNumber + ":" + coachType.name() + ":" + wlType.name();
                AtomicInteger counter = waitlistCounters.computeIfAbsent(counterKey, k -> new AtomicInteger(1));
                allocatedSeats = new ArrayList<>();
                for (int i = 0; i < passengers.size(); i++) {
                    int pos = counter.getAndIncrement();
                    if (i == 0) wlPosition = pos;
                    allocatedSeats.add(wlType.name() + "-" + pos);
                }
                status = BookingStatus.WAITLISTED;
            }
        }

        String pnr = "PNR" + pnrSequence.getAndIncrement();
        Ticket ticket = new Ticket(
            pnr,
            train.getTrainNumber(),
            train.getTrainName(),
            train.getSource(),
            train.getDestination(),
            resolvedBoarding,
            journeyDate.trim(),
            coachId,
            coachType,
            passengers,
            allocatedSeats,
            strategy.getStrategyName(),
            totalFare,
            status,
            wlType,
            wlPosition,
            payment
        );
        ticketRepository.save(ticket);
        return ticket;
    }

    private String validateBoardingStation(Train train, String station) {
        List<String> route = train.getRouteStations();
        for (int i = 0; i < route.size() - 1; i++) {
            if (route.get(i).equalsIgnoreCase(station.trim())) {
                return route.get(i);
            }
        }
        throw new InvalidInputException(
            "Invalid boarding station '" + station + "'. Valid stations: " + String.join(", ", route.subList(0, Math.max(1, route.size() - 1)))
        );
    }

    public synchronized Ticket changeBoardingPoint(String pnr, String newBoardingStation) {
        Ticket ticket = getTicketByPnr(pnr);
        if (ticket.getStatus() == BookingStatus.CANCELLED) {
            throw new InvalidInputException("Cannot change boarding point for a cancelled ticket.");
        }
        Train train = getTrainByNumber(ticket.getTrainNumber());
        String validated = validateBoardingStation(train, newBoardingStation);
        ticket.setBoardingStation(validated);
        ticketRepository.save(ticket);
        return ticket;
    }

    public double calculateCancellationFeeRate(BookingStatus status, String cancellationWindow) {
        String win = (cancellationWindow == null || cancellationWindow.isBlank()) ? "MORE_THAN_48H" : cancellationWindow.trim().toUpperCase();
        boolean isConfirmed = (status == BookingStatus.CONFIRMED);
        return switch (win) {
            case "MORE_THAN_48H" -> isConfirmed ? 0.10 : 0.05;
            case "12_TO_48H" -> isConfirmed ? 0.25 : 0.10;
            case "4_TO_12H" -> isConfirmed ? 0.50 : 0.15;
            case "LESS_THAN_4H" -> isConfirmed ? 1.00 : 0.20;
            default -> isConfirmed ? 0.10 : 0.05;
        };
    }

    public synchronized Ticket cancelTicket(String pnr) {
        return cancelTicket(pnr, "MORE_THAN_48H");
    }

    public synchronized Ticket cancelTicket(String pnr, String cancellationWindow) {
        Ticket ticket = getTicketByPnr(pnr);
        if (ticket.getStatus() == BookingStatus.CANCELLED) {
            throw new InvalidInputException("Ticket " + ticket.getPnr() + " is already cancelled.");
        }

        Train train = getTrainByNumber(ticket.getTrainNumber());
        if (ticket.getStatus() == BookingStatus.CONFIRMED) {
            train.findCoachById(ticket.getCoachId())
                .ifPresent(coach -> coach.releaseSeats(ticket.getPassengers().size()));
        } else if (ticket.getStatus() == BookingStatus.RAC) {
            train.findCoachById(ticket.getCoachId())
                .ifPresent(coach -> coach.releaseRacSeats(ticket.getPassengers().size()));
        }

        String resolvedWindow = (cancellationWindow == null || cancellationWindow.isBlank()) ? "MORE_THAN_48H" : cancellationWindow.trim().toUpperCase();
        double feeRate = calculateCancellationFeeRate(ticket.getStatus(), resolvedWindow);
        double cancellationFee = Math.round(ticket.getTotalFare() * feeRate * 100.0) / 100.0;
        double refundAmount = Math.max(0.0, Math.round((ticket.getTotalFare() - cancellationFee) * 100.0) / 100.0);
        ticket.getPayment().processRefund("REF" + refundSequence.getAndIncrement(), cancellationFee, refundAmount, resolvedWindow);

        ticket.cancel();
        ticketRepository.save(ticket);
        return ticket;
    }

    public Ticket getTicketByPnr(String pnr) {
        return ticketRepository.findByPnr(pnr)
            .orElseThrow(() -> new BookingNotFoundException("Ticket not found for PNR: " + pnr));
    }

    public List<Ticket> getAllTickets() {
        return ticketRepository.findAll();
    }

    public Map<String, Object> getDashboardStats() {
        List<Train> trains = trainRepository.findAll();
        List<Ticket> tickets = ticketRepository.findAll();

        int totalAvailableSeats = trains.stream().mapToInt(Train::getTotalAvailableSeats).sum();
        long confirmedBookings = tickets.stream().filter(t -> t.getStatus() == BookingStatus.CONFIRMED).count();
        long racOrWlBookings = tickets.stream()
            .filter(t -> t.getStatus() == BookingStatus.RAC || t.getStatus() == BookingStatus.WAITLISTED)
            .count();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalTrains", trains.size());
        stats.put("totalAvailableSeats", totalAvailableSeats);
        stats.put("totalBookings", tickets.size());
        stats.put("confirmedBookings", confirmedBookings);
        stats.put("racOrWlBookings", racOrWlBookings);
        return stats;
    }
}
