# 🎫 High-Security Dynamic QR Ticket Engine

> A full-stack event ticketing and gate verification system featuring time-rotating Dynamic QR codes (TOTP HMAC-SHA256), atomic anti-double check-in, mobile anti-screenshot protection, and real-time SSE ticket synchronization.

[![Java](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF.svg)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791.svg)](https://www.postgresql.org/)

---

## 📌 Problem Solved

Traditional event ticketing systems using static barcodes or QR codes suffer from critical vulnerabilities:
1. **Screenshot Resale Fraud**: A scalper purchases 1 legitimate ticket, takes a screenshot, and resells it to multiple buyers online.
2. **Replay & Concurrency Attacks**: The same ticket code scanned at two turnstiles simultaneously causes double admission.
3. **Stale Client State & Scanner Friction**: Attendees waiting after check-in or gates scanning rapidly without cooldown create UX friction and false errors.

### The Solution
* **Dynamic QR Rotation (30s TOTP HMAC-SHA256)**: Each ticket generates a 6-digit cryptographic token using `HMAC-SHA256` (RFC 4226 Dynamic Truncation) that rotates every 30 seconds. Payload format: `<ticketCode>:<totpCode>`.
* **Clock Drift Tolerance & Constant-Time Verification**: Backend validates both the current and previous 30s time buckets (`offset -1..0`) and compares codes using `MessageDigest.isEqual` to mitigate timing side-channels.
* **Atomic State Transition**: Concurrency-safe check-in via conditional SQL `UPDATE ... WHERE id = :id AND status = 'ISSUED'` with optimistic `@Version` increment, guaranteeing that 1 ticket can never pass 2 gates simultaneously.
* **Real-Time SSE Sync**: Upon successful DB commit (`@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`), backend pushes `ticket-checked-in` events over Server-Sent Events (`SseEmitter` + 20s `ping` heartbeat) so the attendee's phone immediately locks out the QR screen and transitions to `CHECKED_IN`.
* **Client Security & Scanner Hardening**: Android app enforces `FLAG_SECURE` (anti-screenshot/screen-recording) and full brightness during `ISSUED` QR display, while the Gate Scanner applies runtime camera permission handling, scan locking, a `3000ms` post-success cooldown, and tactile haptic feedback.
* **Secret Protection**: `Ticket.secretKey` is annotated with `@JsonIgnore` so Base32 TOTP secrets never leave the backend in JSON payloads.

---

## 🗂️ Repository Structure

```text
qr-ticket-engine/
├── .gitignore
├── README.md
├── docker-compose.yaml                      # PostgreSQL 16 local database container
└── apps/
    ├── backend-api/                         # Spring Boot 4.1.2 REST + SSE API & TOTP Engine
    │   ├── pom.xml
    │   └── src/
    │       ├── main/java/com/backendapi/
    │       │   ├── config/                  # DataSeeder (demo gates & tickets)
    │       │   ├── controller/              # TicketController, GateController
    │       │   ├── dto/                     # Request/Response DTOs & TicketCheckedInEvent
    │       │   ├── entity/                  # Ticket, Gate, CheckInLog
    │       │   ├── enums/                   # TicketStatus, CheckInResultStatus
    │       │   ├── exception/               # GlobalExceptionHandler & domain exceptions
    │       │   ├── repository/              # JPA repositories (incl. atomic check-in update)
    │       │   └── service/                 # TicketService, GateService, TotpService, TicketSseService
    │       ├── main/resources/
    │       │   └── application.yaml
    │       └── test/java/com/backendapi/    # Context, concurrency & seeder tests
    └── mobile-app/                          # Android Jetpack Compose App
        ├── gradle/libs.versions.toml
        ├── local.properties.example         # Template for per-machine API_BASE_URL
        └── app/
            ├── build.gradle.kts             # Reads API_BASE_URL into BuildConfig.DEFAULT_BASE_URL
            └── src/main/java/com/ticketapp/
                ├── core/                    # CameraX, ML Kit analyzer, ZXing QR, FLAG_SECURE, Haptics
                ├── data/                    # Retrofit/OkHttp, TicketSseDataSource, DTOs, Repositories
                ├── domain/                  # Repository interfaces & NetworkResult wrapper
                └── ui/                      # ViewModels, Navigation, Compose screens & theme
```

---

## 🏗️ Architecture & Tech Stack

### Backend (`apps/backend-api`)
* **Runtime & Framework**: Java 21 LTS, Spring Boot `4.1.2` (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
* **Database & Seeding**: PostgreSQL 16 (`postgres:16-alpine`), Hibernate JPA with immutable entity constructors, `@CreationTimestamp`, `@Version`, and `DataSeeder` (`app.seed.enabled: true`, `@Profile("!prod")`)
* **Security & Crypto**: Apache Commons Codec `1.17.1` (Base32) + `javax.crypto.Mac` (`HmacSHA256`), `@JsonIgnore` on `Ticket.secretKey`, `MessageDigest.isEqual`
* **API Docs**: Springdoc OpenAPI / Swagger UI (`2.8.3`)
* **Architecture**: 3-Tier Layered Architecture (`Controller` → `Service` → `Repository`) with `Ticket` as the DDD Aggregate Root (`TicketServiceImpl` handles QR generation, TOTP validation, atomic check-in, and event publishing) + independent audit trail (`CheckInLog`)
* **Real-Time SSE**: `spring.jpa.open-in-view: false`, `@EnableScheduling`, `TicketCheckedInEvent`, and `TicketSseServiceImpl` (`SseEmitter(0L)`, `ConcurrentHashMap`, `CopyOnWriteArrayList`, `connected` greeting, 20s `ping` heartbeat)

### Mobile App (`apps/mobile-app`)
* **Language & UI**: Kotlin `2.2.10`, Jetpack Compose (BOM `2026.02.01`, Material 3, Navigation Compose `2.10.2`), AGP `9.5.3` (`minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`)
* **Architecture**: Clean Architecture + MVVM + Unidirectional Data Flow (`StateFlow`, `NetworkResult`, `BaseRepository`)
* **Networking & Real-Time**: Retrofit `3.0.0`, Gson Converter, OkHttp Logging Interceptor `5.5.1`, OkHttp SSE (`okhttp-sse:5.5.1`), `local.properties`-driven `BuildConfig.DEFAULT_BASE_URL`
* **Camera, QR & Permissions**: CameraX `1.7.0` (`STRATEGY_KEEP_ONLY_LATEST`), Google ML Kit Barcode Scanning `17.3.0`, ZXing Core `3.5.4`, Accompanist Permissions `0.37.3`
* **Key Mobile Features**:
  * **Attendee Pass (`AttendeeQrScreen`)**: Ticket list with quick demo user switcher (`user_01`..`user_04`), real-time SSE synchronization (`TicketSseDataSource` with 3s auto-reconnect), 30s auto-refreshing Dynamic QR, server status re-sync on selection / `INVALID_TICKET_STATUS`, `FLAG_SECURE` + full brightness while showing `ISSUED` QR, and `ExpiredTicketDetailCard` for `CHECKED_IN` / `REVOKED` tickets.
  * **Gate Scanner (`GateScannerScreen`)**: Active gate selector (`GET /api/gates`), runtime `CAMERA` permission handling (`ON_RESUME` re-check & App Settings fallback), scan-state locking + `3000ms` post-success cooldown, and `HapticUtils` (`VibrationAttributes` on API 33+ / `AudioAttributes` + `View.performHapticFeedback` fallback).

---

## 📡 API Endpoints

Base URL (local): `http://localhost:8080`

| Method | Endpoint | Input / Params | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/tickets/users/{userId}` | Path: `userId` | List all tickets owned by a user (`secretKey` excluded via `@JsonIgnore`) |
| `GET` | `/api/tickets/{ticketId}` | Path: `ticketId` | Get ticket details by numeric ID (`404` if not found) |
| `GET` | `/api/tickets/{ticketId}/qr` | Path: `ticketId`; Header `X-User-Id` or query `userId` | Generate 30s rotating dynamic QR payload (`ticketCode`, `totpCode`, `remainingSeconds`, `payloadString`) |
| `POST` | `/api/tickets/check-in` | JSON `{ ticketCode, totpCode, gateId }` | Validate TOTP (`offset -1..0`) & perform atomic check-in; emits SSE event on success |
| `GET` | `/api/gates` | — | Get active gates ordered for Gate Scanner station selection |
| `GET` | `/api/tickets/users/{userId}/events` | Path: `userId` (`Accept: text/event-stream`) | Real-time SSE stream (`connected`, 20s `ping`, `ticket-checked-in`) |

### TOTP Validation Window Note
`TotpServiceImpl` uses fixed 30-second time buckets (`epochSecond / 30`) and accepts `offset = -1..0` (current bucket and the immediately preceding bucket) to handle clock drift and boundary scans. This means a code generated at the end of bucket `N - 1` remains valid during bucket `N` until bucket `N + 1` begins.

---

## 🌱 Seeded Demo Data

When the database is empty and `app.seed.enabled: true` (default outside `prod` profile), `DataSeeder` inserts:
* **4 Active Gates**: `GATE_A1`, `GATE_A2`, `GATE_B1`, `GATE_VIP`
* **5 `ISSUED` Tickets**:
  * `user_01`: 2 tickets (`Nguyễn Văn An (Vé Standard)`, `Nguyễn Văn An (Vé VIP)`)
  * `user_02`: 1 ticket (`Trần Thị Bình`)
  * `user_03`: 1 ticket (`Lê Hoàng Cường`)
  * `user_04`: 1 ticket (`Phạm Minh Dung`)

---

## 🚀 Quick Start

### Prerequisites
* Java 21 LTS
* Docker & Docker Compose (for PostgreSQL 16)
* Android Studio (for running `apps/mobile-app`)

### 1. Start PostgreSQL Database
```bash
docker compose up -d
```

### 2. Run Backend API
```bash
cd apps/backend-api
./mvnw spring-boot:run
```
On Windows PowerShell:
```powershell
cd apps/backend-api
.\mvnw.cmd spring-boot:run
```

Interactive API docs once running:
* **Swagger UI**: `http://localhost:8080/swagger-ui/index.html`
* **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

### 3. Configure & Run Mobile App (Emulator & Physical Device)
Open `apps/mobile-app` in Android Studio. By default (when `API_BASE_URL` is not set), the app builds with `http://10.0.2.2:8080/` (Android Emulator host alias).

To run on a physical device or custom backend URL, configure `apps/mobile-app/local.properties` (gitignored — see [`apps/mobile-app/local.properties.example`](apps/mobile-app/local.properties.example)):
1. Keep your existing `sdk.dir` line and add:
   ```properties
   API_BASE_URL=http://<YOUR_PC_LAN_IP>:8080/
   ```
2. Find `<YOUR_PC_LAN_IP>` on the machine running the backend:
   * **Windows**: Run `ipconfig` in CMD/PowerShell and copy **IPv4 Address** under your active Wi-Fi adapter (e.g. `192.168.1.15`). Ensure Windows Defender Firewall allows inbound TCP port `8080` on your LAN/Private network.
   * **macOS / Linux**: Run `ifconfig` or `ip addr`.
3. **USB Cable alternative (if Wi-Fi blocks LAN traffic)**: Run `adb reverse tcp:8080 tcp:8080` on the PC and set `API_BASE_URL=http://localhost:8080/` in `local.properties`.

> Cleartext HTTP for local LAN development is enabled via `res/xml/network_security_config.xml`.
> Tip for dual-device testing: Run Attendee Pass on an Emulator (or physical phone) and Gate Scanner on the second device pointing to the same local backend over LAN IP.

---

## 🧪 Tests

Run backend unit & concurrency tests (requires PostgreSQL running for integration tests):
```powershell
cd apps/backend-api
.\mvnw.cmd test
```
* [`CheckInServiceConcurrencyTest`](apps/backend-api/src/test/java/com/backendapi/service/CheckInServiceConcurrencyTest.java): Verifies multi-threaded simultaneous check-ins allow only 1 admission.
* [`DataSeederTest`](apps/backend-api/src/test/java/com/backendapi/config/DataSeederTest.java): Verifies idempotent demo data seeding on empty vs populated databases.
