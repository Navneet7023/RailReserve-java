package com.railway.ui;

import com.railway.exception.BookingNotFoundException;
import com.railway.exception.InsufficientSeatsException;
import com.railway.exception.InvalidInputException;
import com.railway.exception.TrainNotFoundException;
import com.railway.model.Coach;
import com.railway.model.CoachType;
import com.railway.model.Passenger;
import com.railway.model.Payment;
import com.railway.model.Ticket;
import com.railway.model.Train;
import com.railway.model.UserProfile;
import com.railway.model.WaitlistType;
import com.railway.pricing.FareStrategy;
import com.railway.repository.InMemoryTicketRepository;
import com.railway.repository.InMemoryTrainRepository;
import com.railway.service.ReservationService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class WebApp {
    private static final int DEFAULT_PORT = 8080;
    private final ReservationService service;

    public WebApp(ReservationService service) {
        this.service = service;
    }

    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            port = Integer.parseInt(envPort.trim());
        } else if (args.length > 0) {
            port = Integer.parseInt(args[0].trim());
        }

        ReservationService service = new ReservationService(
            new InMemoryTrainRepository(),
            new InMemoryTicketRepository()
        );
        service.seedDefaultTrains();

        WebApp app = new WebApp(service);
        app.start(port);
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/", this::handleStatic);
        server.createContext("/api/trains", this::handleTrains);
        server.createContext("/api/estimate", this::handleEstimate);
        server.createContext("/api/bookings", this::handleBookings);
        server.createContext("/api/tickets", this::handleTickets);
        server.createContext("/api/stats", this::handleStats);
        server.createContext("/api/profile", this::handleProfile);
        server.createContext("/api/auth", this::handleAuth);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        
        System.out.println(" RailReserve Web App is running!");
        System.out.println(" Open in browser: http://localhost:" + port);
        System.out.println(" Press Ctrl+C to stop the server.");
      
    }

    private void handleStatic(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        String path = exchange.getRequestURI().getPath();
        String fileName = switch (path) {
            case "/", "/index.html" -> "index.html";
            case "/search", "/search.html" -> "search.html";
            case "/book", "/book.html" -> "book.html";
            case "/status", "/status.html" -> "status.html";
            case "/cancel", "/cancel.html" -> "cancel.html";
            case "/profile", "/profile.html" -> "profile.html";
            case "/login", "/login.html" -> "login.html";
            default -> null;
        };

        if (fileName == null) {
            sendText(exchange, 404, "Page not found: " + path);
            return;
        }

        Path webFile = Path.of("web", fileName);
        if (!Files.exists(webFile)) {
            sendText(exchange, 404, "web/" + fileName + " not found. Run from project root directory.");
            return;
        }
        byte[] bytes = Files.readAllBytes(webFile);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void handleAuth(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();
        try {
            if ("GET".equals(method) && "/api/auth/me".equals(path)) {
                if (!service.isLoggedIn()) {
                    sendJson(exchange, 200, "{\"loggedIn\":false}");
                } else {
                    sendJson(exchange, 200, "{\"loggedIn\":true,\"user\":" + profileToJson(service.getUserProfile()) + "}");
                }
                return;
            }
            if ("POST".equals(method) && "/api/auth/login".equals(path)) {
                String body = readBody(exchange);
                String email = extractString(body, "email");
                String password = extractString(body, "password");
                UserProfile user = service.login(email, password);
                sendJson(exchange, 200, "{\"loggedIn\":true,\"user\":" + profileToJson(user) + "}");
                return;
            }
            if ("POST".equals(method) && "/api/auth/register".equals(path)) {
                String body = readBody(exchange);
                String fullName = extractString(body, "fullName");
                String email = extractString(body, "email");
                String password = extractString(body, "password");
                String phone = extractString(body, "phone");
                int age = extractInt(body, "age");
                String gender = extractString(body, "gender");
                String city = extractString(body, "city");
                CoachType pref = CoachType.fromString(extractString(body, "preferredClass"));
                UserProfile user = service.register(fullName, email, password, phone, age, gender, city, pref);
                sendJson(exchange, 201, "{\"loggedIn\":true,\"user\":" + profileToJson(user) + "}");
                return;
            }
            if ("POST".equals(method) && "/api/auth/logout".equals(path)) {
                service.logout();
                sendJson(exchange, 200, "{\"loggedIn\":false}");
                return;
            }
            sendJson(exchange, 404, "{\"error\":\"Auth endpoint not found\"}");
        } catch (Exception ex) {
            handleException(exchange, ex);
        }
    }

    private void handleTrains(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();
        try {
            if ("POST".equals(method) && path.startsWith("/api/trains/") && path.endsWith("/advance")) {
                String trainNo = path.substring("/api/trains/".length(), path.length() - "/advance".length());
                Train updated = service.advanceTrainStatus(trainNo);
                sendJson(exchange, 200, trainToJson(updated));
                return;
            }
            if ("GET".equals(method) && "/api/trains".equals(path)) {
                Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());
                String source = query.getOrDefault("source", "");
                String destination = query.getOrDefault("destination", "");
                String cls = query.getOrDefault("coachType", "");
                CoachType coachType = cls.isBlank() ? null : CoachType.fromString(cls);
                List<Train> trains = service.searchTrains(source, destination, coachType);
                sendJson(exchange, 200, trainsToJson(trains));
                return;
            }
            sendJson(exchange, 404, "{\"error\":\"Endpoint not found\"}");
        } catch (Exception ex) {
            handleException(exchange, ex);
        }
    }

    private void handleEstimate(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        try {
            String body = readBody(exchange);
            BookingRequest req = parseBookingRequest(body);
            Train train = service.getTrainByNumber(req.trainNumber);
            FareStrategy strategy = service.resolveFareStrategy(req.passengers, req.tatkal);
            double fare = strategy.calculateFare(train, req.coachType, req.passengers);
            String json = "{\"estimatedFare\":" + fare + ",\"fareStrategy\":\"" + escapeJson(strategy.getStrategyName()) + "\"}";
            sendJson(exchange, 200, json);
        } catch (Exception ex) {
            handleException(exchange, ex);
        }
    }

    private void handleBookings(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        try {
            String body = readBody(exchange);
            BookingRequest req = parseBookingRequest(body);
            Ticket ticket = service.bookTicket(
                req.trainNumber,
                req.coachType,
                req.journeyDate,
                req.boardingStation,
                req.passengers,
                req.tatkal,
                req.waitlistType,
                req.paymentMethod
            );
            sendJson(exchange, 201, ticketToJson(ticket));
        } catch (Exception ex) {
            handleException(exchange, ex);
        }
    }

    private void handleTickets(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();
        try {
            if ("GET".equals(method) && "/api/tickets".equals(path)) {
                sendJson(exchange, 200, ticketsToJson(service.getAllTickets()));
                return;
            }
            if ("GET".equals(method) && path.startsWith("/api/tickets/")) {
                String pnr = path.substring("/api/tickets/".length());
                Ticket ticket = service.getTicketByPnr(pnr);
                sendJson(exchange, 200, ticketToJson(ticket));
                return;
            }
            if ("POST".equals(method) && path.startsWith("/api/tickets/") && path.endsWith("/boarding")) {
                String pnr = path.substring("/api/tickets/".length(), path.length() - "/boarding".length());
                String body = readBody(exchange);
                String newStation = extractString(body, "boardingStation");
                Ticket updated = service.changeBoardingPoint(pnr, newStation);
                sendJson(exchange, 200, ticketToJson(updated));
                return;
            }
            if ("POST".equals(method) && path.startsWith("/api/tickets/") && path.endsWith("/cancel")) {
                String pnr = path.substring("/api/tickets/".length(), path.length() - "/cancel".length());
                String body = readBody(exchange);
                String window = extractString(body, "cancellationWindow");
                Ticket cancelled = service.cancelTicket(pnr, window);
                sendJson(exchange, 200, ticketToJson(cancelled));
                return;
            }
            sendJson(exchange, 404, "{\"error\":\"Endpoint not found\"}");
        } catch (Exception ex) {
            handleException(exchange, ex);
        }
    }

    private void handleStats(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, Object> stats = service.getDashboardStats();
        String json = "{"
            + "\"totalTrains\":" + stats.get("totalTrains") + ","
            + "\"totalAvailableSeats\":" + stats.get("totalAvailableSeats") + ","
            + "\"totalBookings\":" + stats.get("totalBookings") + ","
            + "\"confirmedBookings\":" + stats.get("confirmedBookings") + ","
            + "\"racOrWlBookings\":" + stats.get("racOrWlBookings")
            + "}";
        sendJson(exchange, 200, json);
    }

    private void handleProfile(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        String method = exchange.getRequestMethod().toUpperCase();
        try {
            if (!service.isLoggedIn()) {
                sendJson(exchange, 401, "{\"error\":\"Please login to access your profile.\"}");
                return;
            }
            if ("GET".equals(method)) {
                sendJson(exchange, 200, profileToJson(service.getUserProfile()));
                return;
            }
            if ("POST".equals(method)) {
                String body = readBody(exchange);
                String fullName = extractString(body, "fullName");
                String phone = extractString(body, "phone");
                int age = extractInt(body, "age");
                String gender = extractString(body, "gender");
                String city = extractString(body, "city");
                CoachType pref = CoachType.fromString(extractString(body, "preferredClass"));
                UserProfile updated = service.updateUserProfile(fullName, phone, age, gender, city, pref);
                sendJson(exchange, 200, profileToJson(updated));
                return;
            }
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
        } catch (Exception ex) {
            handleException(exchange, ex);
        }
    }

    private boolean handleCorsPreflight(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return true;
        }
        return false;
    }

    private void handleException(HttpExchange exchange, Exception ex) throws IOException {
        int status = 400;
        if (ex instanceof TrainNotFoundException || ex instanceof BookingNotFoundException) {
            status = 404;
        } else if (ex instanceof InsufficientSeatsException) {
            status = 409;
        } else if (!(ex instanceof InvalidInputException || ex instanceof IllegalArgumentException)) {
            status = 500;
        }
        sendJson(exchange, status, "{\"error\":\"" + escapeJson(ex.getMessage()) + "\"}");
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendText(HttpExchange exchange, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> map = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) return map;
        for (String pair : rawQuery.split("&")) {
            String[] parts = pair.split("=", 2);
            String k = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String v = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            map.put(k, v);
        }
        return map;
    }

    private static class BookingRequest {
        String trainNumber;
        CoachType coachType;
        String journeyDate;
        String boardingStation;
        boolean tatkal;
        WaitlistType waitlistType;
        String paymentMethod;
        List<Passenger> passengers = new ArrayList<>();
    }

    private static BookingRequest parseBookingRequest(String json) {
        BookingRequest req = new BookingRequest();
        req.trainNumber = extractString(json, "trainNumber");
        req.coachType = CoachType.fromString(extractString(json, "coachType"));
        req.journeyDate = extractString(json, "journeyDate");
        req.boardingStation = extractString(json, "boardingStation");
        req.tatkal = extractBoolean(json, "tatkal");
        String wl = extractString(json, "waitlistType");
        req.waitlistType = wl.isBlank() ? WaitlistType.GNWL : WaitlistType.fromString(wl);
        String pm = extractString(json, "paymentMethod");
        req.paymentMethod = pm.isBlank() ? "UPI" : pm;

        Matcher arrMatcher = Pattern.compile("\"passengers\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(json);
        if (arrMatcher.find()) {
            String arrBody = arrMatcher.group(1);
            Matcher objMatcher = Pattern.compile("\\{(.*?)\\}", Pattern.DOTALL).matcher(arrBody);
            while (objMatcher.find()) {
                String obj = objMatcher.group(1);
                String name = extractString(obj, "name");
                int age = extractInt(obj, "age");
                String gender = extractString(obj, "gender");
                req.passengers.add(new Passenger(name, age, gender));
            }
        }
        return req;
    }

    private static String extractString(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"(.*?)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private static int extractInt(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(\\d+)").matcher(json);
        if (!m.find()) {
            throw new InvalidInputException("Missing or invalid integer field: " + key);
        }
        return Integer.parseInt(m.group(1));
    }

    private static boolean extractBoolean(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(true|false)").matcher(json);
        return m.find() && Boolean.parseBoolean(m.group(1));
    }

    private static String profileToJson(UserProfile p) {
        return "{"
            + "\"fullName\":\"" + escapeJson(p.getFullName()) + "\","
            + "\"email\":\"" + escapeJson(p.getEmail()) + "\","
            + "\"phone\":\"" + escapeJson(p.getPhone()) + "\","
            + "\"age\":" + p.getAge() + ","
            + "\"gender\":\"" + escapeJson(p.getGender()) + "\","
            + "\"city\":\"" + escapeJson(p.getCity()) + "\","
            + "\"preferredClass\":\"" + p.getPreferredClass().name() + "\""
            + "}";
    }

    private static String trainsToJson(List<Train> trains) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < trains.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(trainToJson(trains.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    private static String trainToJson(Train t) {
        StringBuilder coachesJson = new StringBuilder("[");
        List<Coach> coaches = t.getCoaches();
        for (int i = 0; i < coaches.size(); i++) {
            Coach c = coaches.get(i);
            if (i > 0) coachesJson.append(",");
            coachesJson.append("{")
                .append("\"coachId\":\"").append(escapeJson(c.getCoachId())).append("\",")
                .append("\"coachType\":\"").append(c.getCoachType().name()).append("\",")
                .append("\"coachTypeName\":\"").append(escapeJson(c.getCoachType().getDisplayName())).append("\",")
                .append("\"totalSeats\":").append(c.getTotalSeats()).append(",")
                .append("\"availableSeats\":").append(c.getAvailableSeats()).append(",")
                .append("\"racAvailable\":").append(c.getRacAvailable()).append(",")
                .append("\"amenities\":\"").append(escapeJson(c.getAmenities())).append("\"")
                .append("}");
        }
        coachesJson.append("]");

        StringBuilder routeJson = new StringBuilder("[");
        List<String> route = t.getRouteStations();
        for (int i = 0; i < route.size(); i++) {
            if (i > 0) routeJson.append(",");
            routeJson.append("\"").append(escapeJson(route.get(i))).append("\"");
        }
        routeJson.append("]");

        return "{"
            + "\"trainNumber\":\"" + escapeJson(t.getTrainNumber()) + "\","
            + "\"trainName\":\"" + escapeJson(t.getTrainName()) + "\","
            + "\"source\":\"" + escapeJson(t.getSource()) + "\","
            + "\"destination\":\"" + escapeJson(t.getDestination()) + "\","
            + "\"departureTime\":\"" + escapeJson(t.getDepartureTime()) + "\","
            + "\"arrivalTime\":\"" + escapeJson(t.getArrivalTime()) + "\","
            + "\"distanceKm\":" + t.getDistanceKm() + ","
            + "\"totalAvailableSeats\":" + t.getTotalAvailableSeats() + ","
            + "\"currentStation\":\"" + escapeJson(t.getCurrentStation()) + "\","
            + "\"nextStation\":\"" + escapeJson(t.getNextStation()) + "\","
            + "\"delayMinutes\":" + t.getDelayMinutes() + ","
            + "\"platformNumber\":" + t.getPlatformNumber() + ","
            + "\"routeStations\":" + routeJson + ","
            + "\"fares\":{"
            + "\"SL\":" + t.getClassBaseFare(CoachType.SL) + ","
            + "\"AC_3\":" + t.getClassBaseFare(CoachType.AC_3) + ","
            + "\"AC_1\":" + t.getClassBaseFare(CoachType.AC_1)
            + "},"
            + "\"availability\":{"
            + "\"SL\":" + t.getAvailableSeats(CoachType.SL) + ","
            + "\"AC_3\":" + t.getAvailableSeats(CoachType.AC_3) + ","
            + "\"AC_1\":" + t.getAvailableSeats(CoachType.AC_1)
            + "},"
            + "\"racAvailability\":{"
            + "\"SL\":" + t.getRacSeats(CoachType.SL) + ","
            + "\"AC_3\":" + t.getRacSeats(CoachType.AC_3) + ","
            + "\"AC_1\":" + t.getRacSeats(CoachType.AC_1)
            + "},"
            + "\"coaches\":" + coachesJson
            + "}";
    }

    private static String ticketsToJson(List<Ticket> tickets) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < tickets.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(ticketToJson(tickets.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    private static String ticketToJson(Ticket t) {
        StringBuilder paxJson = new StringBuilder("[");
        List<Passenger> pax = t.getPassengers();
        for (int i = 0; i < pax.size(); i++) {
            Passenger p = pax.get(i);
            if (i > 0) paxJson.append(",");
            paxJson.append("{")
                .append("\"name\":\"").append(escapeJson(p.getName())).append("\",")
                .append("\"age\":").append(p.getAge()).append(",")
                .append("\"gender\":\"").append(escapeJson(p.getGender())).append("\",")
                .append("\"seniorCitizen\":").append(p.isSeniorCitizen())
                .append("}");
        }
        paxJson.append("]");

        StringBuilder seatsJson = new StringBuilder("[");
        List<String> seats = t.getSeatNumbers();
        for (int i = 0; i < seats.size(); i++) {
            if (i > 0) seatsJson.append(",");
            seatsJson.append("\"").append(escapeJson(seats.get(i))).append("\"");
        }
        seatsJson.append("]");

        Payment pay = t.getPayment();
        String payJson = "{"
            + "\"transactionId\":\"" + escapeJson(pay.getTransactionId()) + "\","
            + "\"method\":\"" + escapeJson(pay.getMethod()) + "\","
            + "\"amount\":" + pay.getAmount() + ","
            + "\"status\":\"" + escapeJson(pay.getStatus()) + "\","
            + "\"cancellationFee\":" + pay.getCancellationFee() + ","
            + "\"refundAmount\":" + pay.getRefundAmount() + ","
            + "\"refundId\":\"" + escapeJson(pay.getRefundId()) + "\","
            + "\"cancellationWindow\":\"" + escapeJson(pay.getCancellationWindow()) + "\","
            + "\"paidAt\":\"" + escapeJson(pay.getPaidAt()) + "\""
            + "}";

        return "{"
            + "\"pnr\":\"" + escapeJson(t.getPnr()) + "\","
            + "\"trainNumber\":\"" + escapeJson(t.getTrainNumber()) + "\","
            + "\"trainName\":\"" + escapeJson(t.getTrainName()) + "\","
            + "\"source\":\"" + escapeJson(t.getSource()) + "\","
            + "\"destination\":\"" + escapeJson(t.getDestination()) + "\","
            + "\"boardingStation\":\"" + escapeJson(t.getBoardingStation()) + "\","
            + "\"journeyDate\":\"" + escapeJson(t.getJourneyDate()) + "\","
            + "\"coachId\":\"" + escapeJson(t.getCoachId()) + "\","
            + "\"coachType\":\"" + t.getCoachType().name() + "\","
            + "\"coachTypeName\":\"" + escapeJson(t.getCoachType().getDisplayName()) + "\","
            + "\"fareStrategyName\":\"" + escapeJson(t.getFareStrategyName()) + "\","
            + "\"totalFare\":" + t.getTotalFare() + ","
            + "\"status\":\"" + t.getStatus().name() + "\","
            + "\"statusCode\":\"" + t.getStatus().getCode() + "\","
            + "\"waitlistType\":\"" + t.getWaitlistType().name() + "\","
            + "\"waitlistDescription\":\"" + escapeJson(t.getWaitlistType().getDescription()) + "\","
            + "\"waitlistPosition\":" + t.getWaitlistPosition() + ","
            + "\"bookedAt\":\"" + escapeJson(t.getBookedAtFormatted()) + "\","
            + "\"seatNumbers\":" + seatsJson + ","
            + "\"passengers\":" + paxJson + ","
            + "\"payment\":" + payJson
            + "}";
    }

    private static String escapeJson(String value) {
        if (value == null) return "";
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r");
    }
}
