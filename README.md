# High-Security Dynamic QR Ticket Engine

> A full-stack event ticketing and gate verification system featuring time-rotating Dynamic QR codes (TOTP HMAC-SHA256), atomic anti-double check-in, mobile anti-screenshot protection, and real-time SSE ticket synchronization.

[![Java](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF.svg)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791.svg)](https://www.postgresql.org/)

---

## Problem Solved

Traditional event ticketing systems using static barcodes or QR codes suffer from critical vulnerabilities:
1. **Screenshot Resale Fraud**: A scalper purchases 1 legitimate ticket, takes a screenshot, and resells it to multiple buyers online.
2. **Replay & Concurrency Attacks**: The same ticket code scanned at two turnstiles simultaneously causes double admission.
3. **Stale Client State & Scanner Friction**: Attendees waiting after check-in, gates changing/re-seeding in the DB, or scanners firing repeatedly without cooldown create UX friction and false errors.

### The Solution
* **Dynamic QR Rotation (30s TOTP HMAC-SHA256)**: Each ticket generates a 6-digit cryptographic token using `HMAC-SHA256` (RFC 4226 Dynamic Truncation) that rotates every 30 seconds. Payload format: `<ticketCode>:<totpCode>`.
* **Bounded Grace-Period & Constant-Time Verification**: Backend always validates the current 30s bucket (`offset = 0`) and only accepts the previous bucket (`offset = -1`) within a configurable grace window (`security.totp.grace-period-seconds: 5`), comparing tokens with `MessageDigest.isEqual` to prevent timing side-channels.
* **Gate Pre-Validation & Atomic State Transition**: Check-in validates that the target gate exists and is active (`404 GATE_NOT_FOUND` / `400 GATE_INACTIVE`) before logging or updating, then executes conditional SQL `UPDATE ... WHERE id = :id AND status = 'ISSUED'` with optimistic `@Version` increment so 1 ticket can never pass 2 gates simultaneously.
* **Real-Time SSE Sync**: Upon successful DB commit (`@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`), backend pushes `ticket-checked-in` events over Server-Sent Events (`SseEmitter` + 20s `ping` heartbeat) so the attendee's phone immediately locks out the QR screen and transitions to `CHECKED_IN`.
* **Client Security & Scanner Hardening**: Android app enforces `FLAG_SECURE` (anti-screenshot/screen-recording) and full brightness during `ISSUED` QR display. The Gate Scanner enforces runtime camera permission checks, scan locking, a `3000ms` post-success cooldown, tactile haptic feedback, and automatic gate list reconciliation by `code`.
* **Secret Protection**: `Ticket.secretKey` is annotated with `@JsonIgnore` so Base32 TOTP secrets never leave the backend in JSON payloads.

---

## Repository Structure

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
    │       └── test/java/com/backendapi/    # Context, gate validation, concurrency & seeder tests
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
* **Database & Seeding**: PostgreSQL 16 (`postgres:16-alpine`), Hibernate JPA with `@CreationTimestamp`, `@Version`, and `DataSeeder` (`app.seed.enabled: true`, `@Profile("!prod")`)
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
  * **Attendee Pass (`AttendeeQrScreen`)**: Ticket list with quick demo user switcher (`user_01`..`user_04`), real-time SSE synchronization (`TicketSseDataSource` with 3s auto-reconnect), 30s auto-refreshing Dynamic QR, lazy state re-sync fallback on `INVALID_TICKET_STATUS`, `FLAG_SECURE` + full brightness while displaying `ISSUED` QR, and `ExpiredTicketDetailCard` for `CHECKED_IN` / `REVOKED` tickets. Tapping **Làm mới ↻** reloads both user tickets and active gates.
  * **Gate Scanner (`GateScannerScreen`)**: Active gate selector (`GET /api/gates`) that automatically reloads and reconciles `selectedGate` by `code` on `ON_RESUME`, header refresh (`↻`), and `GATE_NOT_FOUND` / `GATE_INACTIVE` responses; runtime `CAMERA` permission handling (`ON_RESUME` re-check & App Settings fallback); scan-state locking + `3000ms` post-success cooldown; and `HapticUtils` feedback (`VibrationAttributes` on API 33+ / `AudioAttributes` + `View.performHapticFeedback` fallback).

---

## 📡 API Endpoints

Base URL (local): `http://localhost:8080`

| Method | Endpoint | Input / Params | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/tickets/users/{userId}` | Path: `userId` | List all tickets owned by a user (`secretKey` excluded via `@JsonIgnore`) |
| `GET` | `/api/tickets/{ticketId}` | Path: `ticketId` | Get ticket details by numeric ID (`404` if not found) |
| `GET` | `/api/tickets/{ticketId}/qr` | Path: `ticketId`; Header `X-User-Id` or query `userId` | Generate 30s rotating dynamic QR payload (`ticketCode`, `totpCode`, `remainingSeconds`, `payloadString`) |
| `POST` | `/api/tickets/check-in` | JSON `{ ticketCode, totpCode, gateId }` | Validate active gate, check TOTP (current step + 5s grace window), perform atomic check-in, and emit SSE event |
| `GET` | `/api/gates` | — | Get active gates ordered for Gate Scanner station selection |
| `GET` | `/api/tickets/users/{userId}/events` | Path: `userId` (`Accept: text/event-stream`) | Real-time SSE stream (`connected`, 20s `ping`, `ticket-checked-in`) |

### TOTP Validation Window Note
`TotpServiceImpl` uses fixed 30-second time buckets (`epochSecond / 30`). It always accepts codes from the current bucket (`offset = 0`) and only accepts the immediately preceding bucket (`offset = -1`) during the first `security.totp.grace-period-seconds` seconds (default `5s` in `application.yaml`) of the new bucket to handle network latency and boundary scans without leaving old codes valid for a full extra 30 seconds.

---

## Seeded Demo Data

When the database is empty and `app.seed.enabled: true` (default outside `prod` profile), `DataSeeder` inserts:
* **4 Active Gates**: `GATE_A1`, `GATE_A2`, `GATE_B1`, `GATE_VIP`
* **5 `ISSUED` Tickets**:
  * `user_01`: 2 tickets (`Nguyễn Văn An (Vé Standard)`, `Nguyễn Văn An (Vé VIP)`)
  * `user_02`: 1 ticket (`Trần Thị Bình`)
  * `user_03`: 1 ticket (`Lê Hoàng Cường`)
  * `user_04`: 1 ticket (`Phạm Minh Dung`)

---

## 🚀 Quick Start & Usage

### Prerequisites
* Git
* Java 21 LTS
* Docker & Docker Compose (for PostgreSQL 16)
* Android Studio (for building/running `apps/mobile-app`)

### 1. Clone the Repository
```bash
git clone https://github.com/plozdev/qr-ticket-engine.git
cd qr-ticket-engine
```

### 2. Start PostgreSQL Database
```bash
docker compose up -d
```
Wait until the `qr-ticket-postgres` container is healthy on `localhost:5432` (database `ticket_engine`, user/password `postgres`).

### 3. Run Backend API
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

### 4. Configure & Run Mobile App (Emulator & Physical Device)
Open `apps/mobile-app` in Android Studio. Let Gradle sync create `local.properties` automatically (or copy [`apps/mobile-app/local.properties.example`](apps/mobile-app/local.properties.example) to `apps/mobile-app/local.properties`).

By default (when `API_BASE_URL` is omitted), the app builds with `http://10.0.2.2:8080/` (Android Emulator host alias).

To run on a physical device or custom backend URL, edit `apps/mobile-app/local.properties` (gitignored):
1. Keep your `sdk.dir` line and add:
   ```properties
   API_BASE_URL=http://<YOUR_PC_LAN_IP>:8080/
   ```
2. Find `<YOUR_PC_LAN_IP>` on the machine running the backend:
   * **Windows**: Run `ipconfig` in CMD/PowerShell and copy **IPv4 Address** under your active Wi-Fi adapter (e.g. `192.168.1.15`). Ensure Windows Defender Firewall allows inbound TCP port `8080` on your LAN/Private network.
   * **macOS / Linux**: Run `ifconfig` or `ip addr`.
3. **USB Cable alternative (if Wi-Fi blocks LAN traffic)**: Run `adb reverse tcp:8080 tcp:8080` on the PC and set `API_BASE_URL=http://localhost:8080/` in `local.properties`.
4. Build and run the `:app` configuration in Android Studio.

> Cleartext HTTP for local LAN development is enabled via `res/xml/network_security_config.xml`.

### 5. Demo Usage Flow
1. **Attendee Pass (`Vé của tôi` tab)**: Switch between `user_01`..`user_04` and tap any `ISSUED` ticket to display its rotating 30s Dynamic QR (`FLAG_SECURE` and max brightness activate automatically).
2. **Gate Scanner (`Máy quét cổng` tab)**: Run on a second device (or switch tab for single-device API verification), select an active gate (`GATE_A1`..`GATE_VIP`), and point the camera at the Attendee QR.
3. **Real-Time Verification**: Upon a valid scan, the Gate Scanner shows a green check-in confirmation while the Attendee Pass receives the `ticket-checked-in` SSE event and immediately locks the QR screen into `CHECKED_IN`. Scanning the same ticket again is rejected as already used.

---

## 🧪 Tests

Run fast backend unit tests (no database required):
```powershell
cd apps/backend-api
.\mvnw.cmd test "-Dtest=DataSeederTest,GateServiceImplTest,TicketServiceGateValidationTest"
```

Run the full backend test suite (requires PostgreSQL running via `docker compose up -d`):
```powershell
cd apps/backend-api
.\mvnw.cmd test
```

Included test suites:
* [`GateServiceImplTest`](apps/backend-api/src/test/java/com/backendapi/service/GateServiceImplTest.java): Verifies active gate validation (`GATE_NOT_FOUND`, `GATE_INACTIVE`).
* [`TicketServiceGateValidationTest`](apps/backend-api/src/test/java/com/backendapi/service/TicketServiceGateValidationTest.java): Verifies invalid gates abort check-in before logging or ticket lookup.
* [`DataSeederTest`](apps/backend-api/src/test/java/com/backendapi/config/DataSeederTest.java): Verifies idempotent demo data seeding on empty vs populated databases.
* [`CheckInServiceConcurrencyTest`](apps/backend-api/src/test/java/com/backendapi/service/CheckInServiceConcurrencyTest.java): Integration test verifying multi-threaded simultaneous check-ins allow only 1 admission.
* [`BackendApiApplicationTests`](apps/backend-api/src/test/java/com/backendapi/BackendApiApplicationTests.java): Spring Boot context startup integration test.
