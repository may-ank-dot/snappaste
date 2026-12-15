S# SnapPaste — Expiring Code & Confidential Note Vault

![Java CI](https://github.com)
![Java](https://shields.io)
![Spring Boot](https://shields.io)
![MySQL](https://shields.io)
![Docker](https://shields.io)

A full-stack Java web application for creating, encrypting, sharing, and auto-destructing confidential code snippets and text notes. Built with **Java 21**, **Spring Boot 3**, **Spring Security**, and **MySQL**, paired with a Dark Glassmorphism UI and client-side syntax highlighting.

---

## Features

- **AES-256-GCM Encryption at Rest**  
  Derives a 256-bit key via `PBKDF2WithHmacSHA256` (random 16-byte salt) and encrypts protected notes with `AES/GCM/NoPadding` (12-byte IV + 128-bit auth tag) alongside `BCrypt` password verification.

- **Atomic "Burn-on-Read"**  
  Uses `@Transactional` row-level pessimistic locking (`PESSIMISTIC_WRITE` / `SELECT ... FOR UPDATE`) to eliminate race conditions and ensure single-view links self-destruct immediately after reading.

- **Custom Expiration & Background Purge**  
  Supports *Burn on Read*, *15 Minutes*, *1 Hour*, *24 Hours*, *7 Days*, and *Never*, backed by an indexed `@Scheduled` worker that purges expired records every 30 seconds.

- **IP Rate Limiting & Validation**  
  Protects public endpoints against spam and brute-force attempts via a **Bucket4j** token-bucket filter (10 creations/min, 15 unlock attempts/min per IP) and 500 KB payload limits.

- **Unpredictable Short Links**  
  Generates 8-character Base62 slugs via `SecureRandom` and hides protected content behind DTO isolation until explicitly unlocked.

- **Modern Dark Glassmorphism UI**  
  Features Inter & JetBrains Mono typography, custom line numbers, tab indentation, raw text endpoints, and Prism.js syntax highlighting.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 3.2.5 |
| **Security & Crypto** | Spring Security, BCrypt, PBKDF2 + AES-256-GCM |
| **Rate Limiting** | Bucket4j, Jakarta Bean Validation |
| **Database** | MySQL 8+ (Spring Data JPA / Hibernate), H2 (Tests) |
| **Testing & CI** | JUnit 5, Spring MockMvc, GitHub Actions |
| **Deployment** | Multi-stage Alpine Docker Image |
| **Frontend** | HTML5, CSS3, ES6+ JavaScript, Prism.js |

---

## Project Structure

```text
snappaste/
├── .github/workflows/ci.yml      # GitHub Actions Maven CI pipeline
├── src/
│   ├── main/
│   │   ├── java/com/snappaste/
│   │   │   ├── config/           # SecurityConfig, RateLimitFilter, ExceptionHandler
│   │   │   ├── controller/       # REST API endpoints (/api/pastes)
│   │   │   ├── dto/              # Request & Response DTOs
│   │   │   ├── model/            # Paste JPA Entity
│   │   │   ├── repository/       # JPA Repository with PESSIMISTIC_WRITE locks
│   │   │   ├── scheduler/        # ExpiryCleanupScheduler (@Scheduled)
│   │   │   └── service/          # PasteService & EncryptionService
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/           # index.html, view.html, style.css, app.js
│   └── test/
│       ├── java/com/snappaste/   # Encryption, Concurrency & Rate-Limit Tests
│       └── resources/            # H2 test profile
├── Dockerfile
└── pom.xml
```

---

## Getting Started

### Prerequisites

- **JDK 21+**
- **MySQL 8.0+** running on port `3306` *(auto-creates `snappastedb` on startup)*

### 1. Clone the Repository

```bash
git clone https://github.com
cd snappaste
```

### 2. Configure Database (Optional)

Defaults to `localhost:3306/snappastedb` with `root` / `root`. Override via environment variables if needed:

```bash
export DB_URL="jdbc:mysql://localhost:3306/snappastedb?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
```

### 3. Run Tests

```bash
./mvnw clean test
```

### 4. Run Application

```bash
./mvnw spring-boot:run
```

Visit **`http://localhost:8080`** in your browser.

---

## Docker

```bash
# Build image
docker build -t snappaste:latest .

# Run container
docker run -p 8080:8080 \
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/snappastedb?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" \
  -e DB_USERNAME="root" \
  -e DB_PASSWORD="your_mysql_password" \
  snappaste:latest
```

---

## API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/pastes` | Create a new snippet (AES-256 encrypted if password is set) |
| `GET` | `/api/pastes/{id}` | Fetch paste metadata (`content` is `null` if protected) |
| `POST` | `/api/pastes/{id}/unlock` | Verify password, decrypt content, and return snippet |
| `GET` | `/api/pastes/{id}/raw` | View plain-text raw content (`?password=...` if protected) |

---

## License

Distributed under the MIT License. See `LICENSE` for details.
napPaste — Expiring Code & Confidential Note Vault

SnapPaste is a full-stack Java web application for creating, encrypting, sharing, and auto-destructing confidential code snippets and text notes. Built with Java 21, Spring Boot 3, Spring Security, and MySQL, paired with a Dark Glassmorphism frontend featuring client-side syntax highlighting.

Key Features & Security Architecture

• AES-256-GCM Content Encryption at Rest: Password-protected pastes derive a 256-bit secret key using PBKDF2WithHmacSHA256 (with a random 16-byte salt and 12-byte GCM IV) to encrypt snippet content before database persistence, alongside BCrypt password verification.
• Atomic "Burn-on-Read" Concurrency Control: Uses @Transactional row-level pessimistic locking (PESSIMISTIC_WRITE / SELECT ... FOR UPDATE) to eliminate race conditions and guarantee single-view pastes self-destruct after the first read.
• Custom Expiration & Automated Background Purge: Supports Burn on Read, 15 Minutes, 1 Hour, 24 Hours, 7 Days, and Never, backed by an indexed @Scheduled cron worker purging expired records every 30 seconds.
• IP-Based Rate Limiting & Payload Validation: Protects public API endpoints against spam and brute-force guessing using Bucket4j token-bucket filters (10 creations/min, 15 unlock attempts/min per IP) and Bean Validation size caps (500 KB max).
• Modern Dark Glassmorphism UI & Syntax Highlighting: Built with Inter & JetBrains Mono typography, custom line numbers, tab indentation, raw plain-text endpoints, and Prism.js syntax highlighting (Java, Python, SQL, JavaScript, TypeScript, JSON, HTML/CSS, Markdown).

Tech Stack


Layer	Technology
Backend Framework
Java 21, Spring Boot 3.2.5
Security & Cryptography
Spring Security, BCrypt, Java Cryptography Architecture (PBKDF2 + AES-256-GCM)
Rate Limiting & Validation
Bucket4j (Token-Bucket Filter), Jakarta Bean Validation
Data Persistence
Spring Data JPA / Hibernate, MySQL 8+ (H2 in-memory for test profile)
Testing
JUnit 5, Spring MockMvc (Concurrency, Encryption & Rate-Limit Integration Tests)
Frontend UI
HTML5, CSS3 (Glassmorphism), ES6+ JavaScript, Prism.js, FontAwesome 6
Build Tool
Apache Maven (with Maven Wrapper)


Project Structure

Show Code
Download diagram SVG

Quick Start & Local Setup


Prerequisites

• JDK 21 or higher
• MySQL 8.0+ running locally on port 3306 (auto-creates snappastedb on startup)

1. Clone & Configure Database

bash
git clone https://github.com/YOUR_USERNAME/snappaste.git
cd snappaste
Use code with caution.
(Optional) Override database credentials via environment variables if your MySQL username/password differs from root / root:
bash
export DB_URL="jdbc:mysql://localhost:3306/snappastedb?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
Use code with caution.

2. Run Automated Tests (Uses H2 Test Profile)

bash
./mvnw clean test
Use code with caution.

3. Run the Application

bash
./mvnw spring-boot:run
Use code with caution.
Access the web interface at http://localhost:8080.

REST API Reference


Method	Endpoint	Description
POST
/api/pastes	Create a new paste (AES-256 encrypted if password is provided)
GET
/api/pastes/{id}	Retrieve paste metadata (content is null if password-protected)
POST
/api/pastes/{id}/unlock	Verify password, decrypt content, and return snippet
GET
/api/pastes/{id}/raw	Retrieve plain-text raw content (?password=... if protected)


License

Distributed under the MIT License. See LICENSE for details.
