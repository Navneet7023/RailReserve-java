# RailReserve — Java OOP Railway Reservation System

A modular Object-Oriented Railway Reservation System in **Java (JDK 17+)** with an embedded localhost HTTP server (`com.sun.net.httpserver.HttpServer`) and a responsive web interface (`web/index.html`), plus a CLI mode (`ConsoleApp`).

## OOP Architecture (`src/com/railway/`)
- **`model/`**:
  - `Coach` (abstract class with encapsulation and synchronized seat allocation)
  - `SleeperCoach`, `AcThreeTierCoach`, `AcFirstClassCoach` (inheritance & polymorphism)
  - `Train`, `Passenger`, `Ticket`, `CoachType`, `BookingStatus`
- **`pricing/`**:
  - `FareStrategy` (interface)
  - `StandardFareStrategy`, `SeniorCitizenFareStrategy` (40% off for age 60+), `TatkalFareStrategy` (+30% surcharge)
- **`repository/`**:
  - `TrainRepository`, `TicketRepository` interfaces + thread-safe `InMemoryTrainRepository`, `InMemoryTicketRepository`
- **`exception/`**:
  - `TrainNotFoundException`, `InsufficientSeatsException`, `BookingNotFoundException`, `InvalidInputException`
- **`service/`**:
  - `ReservationService` (business logic, PNR generation, seat management, dashboard stats)
- **`ui/`**:
  - `WebApp` (embedded HTTP server on `http://localhost:8080` + REST JSON API)
  - `ConsoleApp` (interactive terminal CLI)
- **`tests/`**:
  - `ReservationServiceTest` (pure Java unit tests, zero external dependencies)

## How to Run on Localhost (Windows PowerShell)
1. Extract `RailReserve_Java_OOP.zip` and open the `RailReserve` folder in VS Code or PowerShell.
2. Ensure JDK 17+ is installed (`javac -version`).
3. Run the automated script:
   ```powershell
   .\run.ps1
   ```
   Or compile & run manually:
   ```powershell
   mkdir out -Force
   javac -d out (Get-ChildItem -Path src -Recurse -Filter *.java).FullName
   java -cp out com.railway.tests.ReservationServiceTest
   java -cp out com.railway.ui.WebApp
   ```
4. Open **http://localhost:8080** in your browser.
