SnapPaste — Expiring Code & Confidential Note Vault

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