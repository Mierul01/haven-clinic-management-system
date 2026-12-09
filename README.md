# Teduh Clinic Management System

**Teduh** is a clinic and hospital management SaaS built with **Java** and **Spring Boot**.

It gives a small clinic one workspace for the work that happens every day: patients, appointments, doctors, prescriptions, billing, rooms, inventory, and reports. Visitors can browse a public website, try a one-click demo, or register their own clinic account.

Local URL after you start the app: [http://localhost:8088](http://localhost:8088)

---

## Dashboard preview

This is the clinic workspace after login. The layout is built around a calm forest-green palette, a slim icon rail, and rounded cards so staff can see today’s work at a glance.

![Teduh clinic dashboard](docs/dashboard.png)

**How to read this screen**

| Area | What it does |
|------|----------------|
| **Left icon rail** | Quick jump to Dashboard, Patients, Appointments, Doctors, Prescriptions, Billing, Rooms, Inventory, Reports, Profile, and Sign out |
| **Top bar** | Teduh logo, main links (Dashboard, Patients, Appointments, Billing, Doctors, Inventory, Reports), and the signed-in user avatar |
| **Welcome header** | Greets the doctor and names the clinic. **Book appointment** is the primary action |
| **Today’s appointments card** | Large green card with today’s visit count and shortcuts to the schedule and patient list |
| **Care pulse** | Bar chart of **Scheduled**, **Checked in**, and **Completed** visits |
| **Stat cards** | Patients, available rooms, outstanding billing, and visits today |
| **Recent appointments** | Latest visits with patient, doctor, time, and status badges |
| **Recent patients** | Newest people under care, with age and status |

The screenshot above is the live demo: **Klinik Teduh Kajang**, Malaysian patient and doctor names, and billing in **RM**.

---

## Why this system exists

Front-desk and clinical staff usually juggle paper lists, WhatsApp chats, and separate spreadsheets. Teduh puts those pieces in one product:

1. **Public site** — explain the product, show pricing, and let people try it.
2. **Secure workspace** — each clinic account only sees its own patients, bills, rooms, and stock.
3. **Day-to-day operations** — book a visit, check a patient in, write a prescription, raise a bill, free a room, restock supplies.

It is meant as a complete starter you can demo, host, or customize for a real clinic.

---

## How the product is organized

### 1. Public website (no login)

Anyone can open the marketing site first.

| Page | Purpose |
|------|---------|
| **Landing** | Brand intro, Try Demo / Register / Login, features, and pricing |
| **Features** | Longer product explanation |
| **Pricing** | Solo, Practice, and Hospital Wing plans |
| **Login** | Sign in to an existing clinic |
| **Register** | Create a new clinic account |
| **Try Demo** | Instant workspace — no signup |

### 2. Clinic workspace (after login or demo)

Every clinic gets its own data. Every list is paged (10 per page) with search and filters, every record can be edited, and removing anything asks first.

#### Dashboard
Today's queue with one-tap **Check in** and **Complete**, visits this week, rooms right now, items running low, newest patients and latest bills.

#### Patients
People under care: name, age, gender, phone, blood type and allergies. Open a name for the patient page: facts, money still owed, past visits, prescriptions and bills, with buttons to book a visit, write a prescription or create a bill. A patient with records is kept (set them to Inactive instead).

#### Appointments
Today / Upcoming / Past / All tabs. Status moves through **Scheduled, Checked in, Completed** or **Cancelled** straight from the list. A doctor can't be double-booked at the same date and time, and completing a visit updates the patient's last visit.

#### Doctors
Care team roster with specialty, phone and email. Mark **Active** or **On Leave**.

#### Prescriptions
Medication linked to a patient and doctor, with a printable prescription slip.

#### Billing
Bills numbered for you (`BILL-0001`, ...); numbers never repeat, even after a delete. Status **Pending**, **Paid** or **Overdue** from the list, and a printable bill.

#### Rooms
Consultation, Ward, ICU and Lab rooms with capacity and **Available / Occupied / Maintenance**, filterable by type and status.

#### Inventory
Stock with a reorder level. Restock or record use from the list (stock never goes below zero); low items show in the sidebar badge and on the dashboard.

#### Reports
Money collected per month (6 months), visits per day (14 days), visits by status and room use. Printable.

#### Profile
Open from the avatar. Edit your name and clinic name, change your password (needs the current one, at least 8 characters; the shared demo keeps its password), then sign out with a confirmation dialog.

---

## Authentication

| Method | What happens |
|--------|----------------|
| **Try Demo** | One click into the seeded demo clinic |
| **Register** | Creates a new clinic account, then you sign in |
| **Login** | Email + password, session-based |
| **Sign out** | Confirm with SweetAlert, then the session ends |

### Demo account

- **Email:** `demo@teduh.test`
- **Password:** `demo1234`
- Or click **Try Demo** on the landing page

Demo data is a Malaysian clinic (**Klinik Teduh Kajang**) with Malay, Chinese Malaysian, and Indian Malaysian sample patients and doctors. Billing uses **RM**.

### Demo people

| Role | Name |
|------|------|
| Clinic owner | Ahmad Faizal |
| Doctors | Dr. Ahmad Faizal, Dr. Nur Aisyah Kamal, Dr. Kavitha Rajendran |
| Patients | Siti Aminah binti Osman, Tan Wei Ming, Nur Qalesya binti Hafiz, Rajan a/l Muthusamy |

---

## Tech stack

| Layer | Technology |
|-------|------------|
| Language | Java 17 |
| Framework | Spring Boot 3.3 |
| Security | Spring Security (form login + session) |
| UI | Thymeleaf templates + custom CSS (`haven.css`, `landing.css`) |
| Database | H2 file database (`./data/haven`). The web H2 console is switched off because it gives full database access |
| ORM | Spring Data JPA / Hibernate |
| Build | Maven |

Each logged-in user owns their clinic records. The seeder only fills the demo account so a new registration starts empty.

---

## How to run

### Requirements

- JDK 17+
- Maven 3.9+ (or the bundled Maven under `.tools/` if present)

### Start

```bash
mvn spring-boot:run
```

Windows, using bundled Maven:

```bash
.\.tools\maven\apache-maven-3.9.16\bin\mvn.cmd spring-boot:run
```

Open **http://localhost:8088**

The app listens on **port 8088** (not 8080).

### Useful paths

| Path | Description |
|------|-------------|
| `/` | Landing page |
| `/demo` | Enter demo workspace |
| `/login` | Login |
| `/register` | Register |
| `/app` | Dashboard (after auth) |

---

## Project structure

```
src/main/java/com/fluxa/
  config/          # Demo data seeder
  model/           # Patient, Doctor, Appointment, Bill, Room, etc.
  repository/      # JPA repositories
  security/        # Spring Security + user details
  service/         # Clinic workspace logic
  web/             # Marketing + app controllers

src/main/resources/
  static/css/      # Teduh UI styles
  templates/       # Landing + workspace pages
  application.properties

docs/
  dashboard.png    # README screenshot
```

---

## Selling / customizing

Teduh is structured so you can:

1. Rebrand colors and fonts in `src/main/resources/static/css/haven.css`
2. Host on a VPS, Railway, Render, or similar
3. Point website CTAs to `/demo`, `/register`, or pricing
4. Later swap H2 for PostgreSQL and add real payment (Stripe) on the pricing plans

---

## License / ownership

Built as a portfolio and sellable SaaS starter for clinic and hospital operations.
