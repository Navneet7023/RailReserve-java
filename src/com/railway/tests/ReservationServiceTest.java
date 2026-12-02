package com.railway.tests;

import com.railway.exception.InvalidInputException;
import com.railway.model.BookingStatus;
import com.railway.model.CoachType;
import com.railway.model.Passenger;
import com.railway.model.Ticket;
import com.railway.model.Train;
import com.railway.model.UserProfile;
import com.railway.model.WaitlistType;
import com.railway.repository.InMemoryTicketRepository;
import com.railway.repository.InMemoryTrainRepository;
import com.railway.service.ReservationService;

import java.util.List;

public class ReservationServiceTest {
    public static void main(String[] args) {
        ReservationService service = new ReservationService(
            new InMemoryTrainRepository(),
            new InMemoryTicketRepository()
        );
        service.seedDefaultTrains();

        // 1. Default logged-out state
        assertTrue(!service.isLoggedIn(), "Should start logged out");

        // 2. Login -> enters saved profile -> update -> logout
        UserProfile loggedIn = service.login("user@railreserve.in", "rail123");
        assertTrue(service.isLoggedIn(), "Should be logged in");
        assertTrue(loggedIn.getEmail().equals("user@railreserve.in"), "Email should match");
        service.updateUserProfile("Navneet", "9999999999", 21, "M", "Jaipur", CoachType.AC_3);
        assertTrue(service.getUserProfile().getFullName().equals("Navneet"), "Profile name should update");

        service.logout();
        assertTrue(!service.isLoggedIn(), "Should be logged out after logout()");

        boolean threw = false;
        try { service.getUserProfile(); } catch (InvalidInputException e) { threw = true; }
        assertTrue(threw, "getUserProfile should fail when logged out");

        // 3. Register new user
        UserProfile reg = service.register("Priya", "priya@example.com", "pass123", "8888888888", 24, "F", "Kota", CoachType.SL);
        assertTrue(service.isLoggedIn() && reg.getFullName().equals("Priya"), "Register should log in new user");

        // 4. Verify Sleeper fare (200-500) and +500 difference per class
        for (Train t : service.getAllTrains()) {
            double sl = t.getClassBaseFare(CoachType.SL);
            double ac3 = t.getClassBaseFare(CoachType.AC_3);
            double ac1 = t.getClassBaseFare(CoachType.AC_1);
            assertTrue(sl >= 200 && sl <= 500, "Sleeper fare must be between 200 and 500");
            assertTrue(Math.abs((ac3 - sl) - 500.0) < 0.01, "AC_3 must be +500 over SL");
            assertTrue(Math.abs((ac1 - ac3) - 500.0) < 0.01, "AC_1 must be +500 over AC_3");
        }

        // 5. Time-based cancellation fee
        Ticket t1 = service.bookTicket("12951", CoachType.SL, "2026-12-15", "Surat",
            List.of(new Passenger("Aarav", 28, "M")), false, WaitlistType.GNWL, "UPI");
        Ticket cancelled = service.cancelTicket(t1.getPnr(), "12_TO_48H");
        assertTrue(cancelled.getStatus() == BookingStatus.CANCELLED, "Ticket should be CANCELLED");
        assertTrue(Math.abs(cancelled.getPayment().getCancellationFee() - t1.getTotalFare() * 0.25) < 0.05, "25% fee expected");

        System.out.println("ALL TESTS PASSED SUCCESSFULLY!");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError("Assertion failed: " + message);
    }
}
