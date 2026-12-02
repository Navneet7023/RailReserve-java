package com.railway.ui;

import com.railway.model.CoachType;
import com.railway.model.Passenger;
import com.railway.model.Ticket;
import com.railway.model.Train;
import com.railway.model.UserProfile;
import com.railway.model.WaitlistType;
import com.railway.repository.InMemoryTicketRepository;
import com.railway.repository.InMemoryTrainRepository;
import com.railway.service.ReservationService;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ConsoleApp {
    public static void main(String[] args) {
        ReservationService service = new ReservationService(
            new InMemoryTrainRepository(),
            new InMemoryTicketRepository()
        );
        service.seedDefaultTrains();

        Scanner scanner = new Scanner(System.in);
        System.out.println("=== RailReserve OOP Railway Reservation System (Menu-Driven CLI) ===");

        while (true) {
            String authLabel = service.isLoggedIn()
                ? "Logged in as: " + service.getUserProfile().getFullName() + " (" + service.getUserProfile().getEmail() + ")"
                : "Guest Mode (Not logged in)";
            System.out.println("\n--- MAIN MENU [" + authLabel + "] ---");
            System.out.println("1. Train & Seat Search (by Route, Date & Class)");
            System.out.println("2. Book Ticket & Process Payment (CNF / RAC / WL)");
            System.out.println("3. Check PNR Status & Waitlist Quota");
            System.out.println("4. Live Train Running Status");
            System.out.println("5. Change Boarding Point");
            System.out.println("6. Cancel Ticket & Process Refund (Time-Based Fee)");
            System.out.println(service.isLoggedIn() ? "7. View / Update Saved Profile" : "7. Login / Register Account");
            System.out.println(service.isLoggedIn() ? "8. Logout (Return to Guest Menu)" : "8. Exit");
            if (service.isLoggedIn()) System.out.println("9. Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> handleSearch(scanner, service);
                    case "2" -> handleBooking(scanner, service);
                    case "3" -> {
                        System.out.print("Enter PNR: ");
                        printTicket(service.getTicketByPnr(scanner.nextLine()));
                    }
                    case "4" -> handleLiveStatus(scanner, service);
                    case "5" -> {
                        System.out.print("Enter PNR: ");
                        String pnr = scanner.nextLine().trim();
                        System.out.print("Enter new boarding station: ");
                        String station = scanner.nextLine().trim();
                        Ticket updated = service.changeBoardingPoint(pnr, station);
                        System.out.println("Boarding point updated to: " + updated.getBoardingStation());
                    }
                    case "6" -> handleCancellation(scanner, service);
                    case "7" -> {
                        if (service.isLoggedIn()) handleProfile(scanner, service);
                        else handleAuth(scanner, service);
                    }
                    case "8" -> {
                        if (service.isLoggedIn()) {
                            service.logout();
                            System.out.println("Logged out. Returned to Guest Home Menu.");
                        } else {
                            System.out.println("Thank you for using RailReserve!");
                            return;
                        }
                    }
                    case "9" -> {
                        if (service.isLoggedIn()) {
                            System.out.println("Thank you for using RailReserve!");
                            return;
                        }
                        System.out.println("Invalid option.");
                    }
                    default -> System.out.println("Invalid option. Please try again.");
                }
            } catch (Exception ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }

    private static void handleAuth(Scanner scanner, ReservationService service) {
        System.out.print("1) Login  2) Register New Account: ");
        String opt = scanner.nextLine().trim();
        if ("2".equals(opt)) {
            System.out.print("Full Name: ");
            String name = scanner.nextLine();
            System.out.print("Email: ");
            String email = scanner.nextLine();
            System.out.print("Password (min 4 chars): ");
            String pass = scanner.nextLine();
            System.out.print("Phone: ");
            String phone = scanner.nextLine();
            System.out.print("Age: ");
            int age = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Gender (M/F/O): ");
            String gender = scanner.nextLine();
            System.out.print("City: ");
            String city = scanner.nextLine();
            System.out.print("Preferred Class (SL / AC_3 / AC_1): ");
            CoachType pref = CoachType.fromString(scanner.nextLine());
            UserProfile p = service.register(name, email, pass, phone, age, gender, city, pref);
            System.out.println("Registered & logged in as " + p.getFullName());
        } else {
            System.out.print("Email (demo: user@railreserve.in): ");
            String email = scanner.nextLine();
            System.out.print("Password (demo: rail123): ");
            String pass = scanner.nextLine();
            UserProfile p = service.login(email, pass);
            System.out.println("Logged in! Loaded saved profile for " + p.getFullName());
            handleProfile(scanner, service);
        }
    }

    private static void handleSearch(Scanner scanner, ReservationService service) {
        System.out.print("Source station (blank for all): ");
        String src = scanner.nextLine();
        System.out.print("Destination station (blank for all): ");
        String dst = scanner.nextLine();
        System.out.print("Travel Class (SL / AC_3 / AC_1, or blank for all): ");
        String cls = scanner.nextLine().trim();
        CoachType coachType = cls.isEmpty() ? null : CoachType.fromString(cls);

        List<Train> trains = service.searchTrains(src, dst, coachType);
        if (trains.isEmpty()) {
            System.out.println("No trains found.");
            return;
        }
        for (Train t : trains) {
            System.out.printf(
                "%s | %-25s | %s -> %s | SL:Rs.%.0f (%d) | 3A:Rs.%.0f (%d) | 1A:Rs.%.0f (%d)%n",
                t.getTrainNumber(), t.getTrainName(), t.getSource(), t.getDestination(),
                t.getClassBaseFare(CoachType.SL), t.getAvailableSeats(CoachType.SL),
                t.getClassBaseFare(CoachType.AC_3), t.getAvailableSeats(CoachType.AC_3),
                t.getClassBaseFare(CoachType.AC_1), t.getAvailableSeats(CoachType.AC_1)
            );
        }
    }

    private static void handleBooking(Scanner scanner, ReservationService service) {
        System.out.print("Train Number: ");
        String trainNo = scanner.nextLine().trim();
        System.out.print("Coach Type (SL / AC_3 / AC_1): ");
        CoachType coachType = CoachType.fromString(scanner.nextLine());
        System.out.print("Journey Date (YYYY-MM-DD): ");
        String date = scanner.nextLine().trim();
        System.out.print("Boarding Station (blank for train source): ");
        String boarding = scanner.nextLine().trim();
        System.out.print("Tatkal booking? (y/n): ");
        boolean tatkal = scanner.nextLine().trim().equalsIgnoreCase("y");
        System.out.print("Waitlist Quota if full (GNWL / RLWL / PQWL): ");
        WaitlistType wlType = WaitlistType.fromString(scanner.nextLine());
        System.out.print("Payment Method (UPI / Card / NetBanking): ");
        String payMethod = scanner.nextLine().trim();
        System.out.print("Number of passengers: ");
        int count = Integer.parseInt(scanner.nextLine().trim());

        List<Passenger> passengers = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            System.out.print("Passenger " + i + " Name: ");
            String name = scanner.nextLine();
            System.out.print("Passenger " + i + " Age: ");
            int age = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Passenger " + i + " Gender (M/F/O): ");
            String gender = scanner.nextLine();
            passengers.add(new Passenger(name, age, gender));
        }

        Ticket ticket = service.bookTicket(trainNo, coachType, date, boarding, passengers, tatkal, wlType, payMethod);
        printTicket(ticket);
    }

    private static void handleCancellation(Scanner scanner, ReservationService service) {
        System.out.print("Enter PNR to cancel: ");
        String pnr = scanner.nextLine().trim();
        System.out.println("Time before departure: 1) >48h  2) 12-48h  3) 4-12h  4) <4h");
        System.out.print("Select option (1-4): ");
        String opt = scanner.nextLine().trim();
        String window = switch (opt) {
            case "2" -> "12_TO_48H";
            case "3" -> "4_TO_12H";
            case "4" -> "LESS_THAN_4H";
            default -> "MORE_THAN_48H";
        };
        Ticket cancelled = service.cancelTicket(pnr, window);
        System.out.printf("Cancelled PNR %s | Fee: INR %.2f | Refund: INR %.2f | Ref ID: %s%n",
            cancelled.getPnr(),
            cancelled.getPayment().getCancellationFee(),
            cancelled.getPayment().getRefundAmount(),
            cancelled.getPayment().getRefundId());
    }

    private static void handleProfile(Scanner scanner, ReservationService service) {
        UserProfile p = service.getUserProfile();
        System.out.printf("Saved Profile: %s | %s | %s | Age %d (%s) | City: %s | Pref: %s%n",
            p.getFullName(), p.getEmail(), p.getPhone(), p.getAge(), p.getGender(), p.getCity(), p.getPreferredClass().name());
        System.out.print("Update profile? (y/n): ");
        if (!scanner.nextLine().trim().equalsIgnoreCase("y")) return;
        System.out.print("Full Name: ");
        String name = scanner.nextLine();
        System.out.print("Phone: ");
        String phone = scanner.nextLine();
        System.out.print("Age: ");
        int age = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("Gender (M/F/O): ");
        String gender = scanner.nextLine();
        System.out.print("City: ");
        String city = scanner.nextLine();
        System.out.print("Preferred Class (SL / AC_3 / AC_1): ");
        CoachType pref = CoachType.fromString(scanner.nextLine());
        service.updateUserProfile(name, phone, age, gender, city, pref);
        System.out.println("Profile updated successfully.");
    }

    private static void handleLiveStatus(Scanner scanner, ReservationService service) {
        System.out.print("Enter Train Number: ");
        Train t = service.getTrainByNumber(scanner.nextLine().trim());
        System.out.println("Train: " + t.getTrainNumber() + " - " + t.getTrainName());
        System.out.println("Current Station: " + t.getCurrentStation() + " (Platform " + t.getPlatformNumber() + ")");
        System.out.println("Next Halt: " + t.getNextStation());
        System.out.println("Status: " + (t.getDelayMinutes() == 0 ? "On Time" : "Delayed by " + t.getDelayMinutes() + " min"));
        System.out.println("Route: " + String.join(" -> ", t.getRouteStations()));
    }

    private static void printTicket(Ticket t) {
        System.out.println("----------------------------------------");
        System.out.println("PNR: " + t.getPnr() + " | Status: " + t.getStatus() + " (" + t.getStatus().getCode() + ")");
        if (t.getWaitlistType() != WaitlistType.NONE) {
            System.out.println("Waitlist Quota: " + t.getWaitlistType().name() + " - " + t.getWaitlistType().getDescription());
        }
        System.out.println("Train: " + t.getTrainNumber() + " - " + t.getTrainName());
        System.out.println("Route: " + t.getSource() + " -> " + t.getDestination() + " | Boarding: " + t.getBoardingStation());
        System.out.println("Date: " + t.getJourneyDate() + " | Coach: " + t.getCoachId() + " (" + t.getCoachType().getDisplayName() + ")");
        System.out.println("Berths/Status: " + String.join(", ", t.getSeatNumbers()));
        System.out.printf("Payment: %s (%s) | Fare: INR %.2f | Status: %s%n",
            t.getPayment().getTransactionId(), t.getPayment().getMethod(), t.getTotalFare(), t.getPayment().getStatus());
        System.out.println("----------------------------------------");
    }
}
