# MediTrack — Real-Time Hospital Management & Bed Allocation System

A full-stack Java project for managing hospital wards, beds, doctors, patients,
and admissions — with **live, real-time bed status updates** pushed to every
connected browser via WebSockets. Built as a portfolio / academic project, but
structured the way a production Spring Boot app would be.

## Tech Stack

| Layer      | Technology |
|------------|------------|
| Backend    | Java 17, Spring Boot 3.3 (Web, Data JPA, WebSocket, Validation) |
| Real-time  | STOMP over WebSocket (SockJS fallback) |
| Database   | H2 in-memory (zero setup) — MySQL config included and ready to swap in |
| Frontend   | HTML5, CSS3, vanilla JavaScript (no build step), STOMP.js / SockJS client |
| Build tool | Maven |

No Node.js, no npm install, no separate frontend server — the frontend is
served directly by Spring Boot as static resources, and talks to the backend
over REST + WebSocket.

## Features

- **Live bed grid** — every bed in every ward, color-coded by status
  (Available / Occupied / Reserved / Cleaning / Maintenance).
- **Real-time sync** — admit or discharge a patient in one browser tab and
  watch the bed grid update instantly in every other open tab/browser,
  no refresh needed (powered by a STOMP topic: `/topic/beds`).
- **One-click admission** — click any available bed to admit an existing
  patient, or register a brand-new patient and admit them in the same step.
- **Discharge & transfer** — free up a bed on discharge, or move a patient to
  a different bed while keeping their admission history.
- **Dashboard** — live occupancy rate, per-ward occupancy bars, and a
  scrolling activity feed of everything happening across the hospital.
- **Doctor & ward directories**, patient registry, and full admission history.
- **Sample data auto-seeded** on first run so the app is immediately explorable.

## Project Structure

```
meditrack/
├── pom.xml
├── src/main/java/com/meditrack/
│   ├── MediTrackApplication.java     # entry point
│   ├── config/
│   │   ├── WebSocketConfig.java      # STOMP/WebSocket setup
│   │   ├── WebConfig.java            # CORS
│   │   └── DataSeeder.java           # demo data on startup
│   ├── model/                        # JPA entities (Ward, Bed, Doctor, Patient, Admission)
│   ├── repository/                   # Spring Data JPA repositories
│   ├── dto/                          # request/response payloads
│   ├── service/                      # business logic (bed allocation rules live here)
│   ├── controller/                   # REST endpoints
│   └── exception/                    # centralized error handling
└── src/main/resources/
    ├── application.properties
    └── static/                       # frontend: index.html, css/, js/
```

## Getting Started

### Prerequisites
- JDK 17+
- Maven 3.6+ (or use an IDE like IntelliJ IDEA / VS Code with the Java extension pack)

### Run it

```bash
cd meditrack
mvn spring-boot:run
```

Then open **http://localhost:8080** in your browser. Open it in two browser
windows side by side to see the real-time sync in action — admit a patient in
one window and watch the bed grid update live in the other.

The H2 console (for inspecting the database directly) is available at
**http://localhost:8080/h2-console** — JDBC URL: `jdbc:h2:mem:meditrackdb`,
username `sa`, blank password.

### Switching to MySQL

By default the app uses an in-memory H2 database so it runs with zero setup.
To persist data with MySQL instead:

1. Create the database: `CREATE DATABASE meditrack;`
2. In `src/main/resources/application.properties`, comment out the H2 block
   and uncomment the MySQL block (already included at the bottom of the file).
3. Update the username/password to match your MySQL instance.
4. Re-run `mvn spring-boot:run`.

## API Overview

| Method | Endpoint                          | Description |
|--------|------------------------------------|--------------|
| GET    | `/api/wards`                       | List all wards |
| GET    | `/api/beds`                        | List all beds |
| GET    | `/api/beds/ward/{wardId}`          | Beds in a specific ward |
| PATCH  | `/api/beds/{id}/status`            | Manually change a bed's status |
| GET    | `/api/patients`                    | List patients |
| POST   | `/api/patients`                    | Register a patient |
| GET    | `/api/doctors`                     | List doctors |
| GET    | `/api/admissions/active`           | Currently admitted patients |
| POST   | `/api/admissions`                  | Admit an existing patient to a bed |
| POST   | `/api/admissions/new-patient`      | Register + admit a new patient in one step |
| POST   | `/api/admissions/{id}/discharge`   | Discharge a patient, free the bed |
| POST   | `/api/admissions/{id}/transfer`    | Move a patient to a different bed |
| GET    | `/api/dashboard/stats`             | Aggregate occupancy statistics |

WebSocket endpoint: `/ws` (SockJS). Subscribe to `/topic/beds` to receive a
`BedStatusUpdateMessage` every time a bed's status changes anywhere in the app.

## How the Real-Time Piece Works

1. A client connects to `/ws` and subscribes to `/topic/beds`.
2. Whenever `AdmissionService` or `BedService` changes a bed's status
   (admit, discharge, transfer, or a manual status edit), it calls
   `SimpMessagingTemplate.convertAndSend("/topic/beds", message)`.
3. Every subscribed browser receives the message instantly and re-fetches
   the affected data, updates the bed grid, and logs the event to the
   activity feed — no polling involved.

## Possible Extensions

This is intentionally scoped to be a clear, complete example rather than an
exhaustive hospital system. Natural next steps if you want to extend it:
- Role-based login (Admin / Doctor / Nurse / Receptionist) with Spring Security + JWT
- Bed reservation with expiry timers
- Billing / insurance module
- Notifications (SMS/email) on discharge or critical bed shortage
- Analytics: average length of stay, readmission rates, ward utilization trends over time

## License

Free to use for learning, coursework, and portfolio projects.
