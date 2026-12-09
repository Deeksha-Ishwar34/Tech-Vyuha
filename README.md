# Smart Digital NOC

Student-facing web app built with Java 21, Spring Boot, Spring Security, MySQL, Maven, and static HTML/CSS/JavaScript.

## Run with MySQL

1. Start MySQL and create a database user that can create and update tables.
2. Set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` if your local MySQL settings differ from the defaults in `application.properties`.
3. Run `mvn spring-boot:run` from this directory.
4. Open [http://localhost:4173](http://localhost:4173).

The landing page, student and faculty portals, student dashboard, faculty review dashboard, NOC application form, and public NOC verification page are in `src/main/resources/static`. Student applications and accounts are persisted in MySQL, including PDF supporting documents. Spring Security protects student and faculty pages and API data, and BCrypt stores password hashes. Approved certificates download as PDFs with a unique NOC ID and a QR code that opens public record verification.

## Run with the optional in-memory H2 database

Run `mvn spring-boot:run -Dspring-boot.run.profiles=h2`. H2 is for local demonstrations; its in-memory accounts are cleared when the app stops.

## Run from VS Code for a demo

Open this folder in VS Code and press **Ctrl+Shift+B**. The default task starts the app with the H2 demo profile on port 4174. When the terminal reports that Tomcat started, open [http://localhost:4174](http://localhost:4174). Keep the task terminal running while presenting; press **Ctrl+C** there when you are done.

The H2 demo profile includes these sample accounts, created only in the in-memory H2 database:

- Student: `student@university.edu` / `student123`
- Faculty: `faculty@university.edu` / `password123`

The demo student opens to sample applications matching the student dashboard reference. The faculty portal opens with sample pending, approved, and rejected applications matching the faculty dashboard reference. Newly registered students see their own application list and can submit NOC requests with USN, department, semester, section, NOC type, dates, a PDF supporting document, and a declaration.
