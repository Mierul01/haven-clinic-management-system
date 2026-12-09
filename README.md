# Teduh: clinic management for Malaysian klinik

Teduh runs a small clinic's whole day in one place: the front desk checks patients in, the doctor writes the prescription, the cashier prints the bill, and the owner sees what is still owed and which stock runs out next.

It is built with **Java 17, Spring Boot 3.3, Spring Security and Thymeleaf**. The demo clinic, **Klinik Teduh Kajang**, is fictional and comes with sample patients, doctors, rooms and bills in **RM**.

**Live site: [teduh-klinik.onrender.com](https://teduh-klinik.onrender.com)**. Press **Open the demo clinic**, no sign-up needed. It runs on Render's free plan, so the first visit after a quiet spell can take up to a minute to wake up, and the database resets when the site restarts.

![Teduh landing page](docs/screenshots/landing.png)

---

## Try it

```powershell
mvn spring-boot:run
```

Open **http://localhost:8088** and press **Open the demo clinic**. No sign-up or password is needed.

To log in with the form instead, the shared demo account is `demo@teduh.test` / `demo1234`. A new clinic registered from **/register** starts empty and only sees its own records.

---

## The public pages

The landing page is styled like a clinic signboard: cream paper, a deep-green board, Malay labels first with English beside them, and one marigold button for the main action. The first screen shows the demo clinic's real queue, rooms, money owed and stock, and fits inside one screen on a computer.

| Log in | Register |
|---|---|
| ![Login page](docs/screenshots/login.png) | ![Register page](docs/screenshots/register.png) |

- Login and register fit in one screen on computers and phones, with no scrolling.
- The password field has an eye button to show or hide what you typed.
- The login page links to the demo clinic instead of showing a shared password.

<p align="center"><img src="docs/screenshots/login-phone.png" alt="Login page on a phone" width="300"/></p>

---

## The clinic workspace

### Dashboard

Today's queue with one-tap **Check in** and **Complete**, visits this week, rooms right now, items running low, newest patients and latest bills.

![Dashboard](docs/screenshots/dashboard.png)

### Patient page

Open any patient for their details, money still owed, past visits, prescriptions and bills, with buttons to book a visit, write a prescription or create a bill.

![Patient page](docs/screenshots/patient.png)

### Appointments and billing

| Appointments | Billing |
|---|---|
| ![Appointments](docs/screenshots/appointments.png) | ![Billing](docs/screenshots/billing.png) |

- **Appointments:** Today / Upcoming / Past / All tabs. Status moves from **Scheduled** to **Checked in** to **Completed** (or **Cancelled**) straight from the list. A doctor can't be booked twice for the same time.
- **Billing:** bills are numbered for you (`BILL-0001`, ...) and numbers never repeat, even after a delete. Mark **Pending**, **Paid** or **Overdue** from the list and print the bill.

### Reports

Money collected per month, visits per day, visits by status and room use. Printable.

![Reports](docs/screenshots/reports.png)

### Everything else

| Module | What it does |
|---|---|
| **Doctors** | Care team with specialty, phone and email. Mark **Active** or **On Leave**. |
| **Prescriptions** | Medicine linked to a patient and doctor, with a printable slip. |
| **Rooms** | Consultation, ward, ICU and lab rooms with capacity and **Available / Occupied / Maintenance**. |
| **Inventory** | Stock with a reorder level. Restock or record use from the list; stock never goes below zero, and low items show on the dashboard. |
| **Profile** | Change your name, clinic name and password (the shared demo keeps its password). |

Every list is paged (10 per page) with search and filters, every record can be edited, and a patient with records is set to Inactive instead of deleted.

### Pop-ups and loading

Sign-out and delete questions open over a blurred page with the Teduh sun mark. Pages that take longer than a quarter of a second show a small Teduh loading card ("Saving", "Signing out", ...). Both switch off their motion when the computer asks for reduced motion.

![Sign-out dialog](docs/screenshots/sign-out.png)

---

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.3 |
| Security | Spring Security, form login with sessions and CSRF protection |
| Pages | Thymeleaf templates with plain CSS and a little JavaScript |
| Database | H2 file database in `./data/haven` (the web H2 console is off) |
| Data access | Spring Data JPA / Hibernate |
| Build | Maven |

The demo seeder only fills the demo account, so every new registration starts with an empty clinic.

---

## Running it

**Needs:** JDK 17 or newer and Maven 3.9 or newer.

```powershell
mvn spring-boot:run
```

The app listens on **port 8088**. To use another port:

```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8090"
```

| Path | Page |
|---|---|
| `/` | Landing page |
| `/demo` | Opens the demo clinic |
| `/login` | Log in |
| `/register` | Register a clinic |
| `/app` | Dashboard (after signing in) |

---

## Project layout

```
src/main/java/com/fluxa/
  config/        demo data seeder
  model/         Patient, Doctor, Appointment, Bill, Room, ...
  repository/    JPA repositories
  security/      Spring Security and user details
  service/       clinic workspace logic
  web/           public pages and workspace controllers

src/main/resources/
  static/css/    haven.css and app.css (workspace), landing.css (public pages),
                 teduh-ui.css (pop-ups and loading)
  static/js/     teduh-ui.js (pop-ups and loading)
  templates/     public pages, workspace pages and print slips

docs/screenshots/  the pictures in this README
```

---

## Changing it for a real clinic

1. Colours and fonts: `static/css/haven.css` for the workspace, `static/css/landing.css` for the public pages.
2. Clinic name and demo data: the seeder in `config/`.
3. Hosting: any server that runs Java 17 (a VPS, Railway, Render and similar).
4. For real use, swap H2 for PostgreSQL and connect a payment provider to the plans.
