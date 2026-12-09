package com.fluxa.service;

import com.fluxa.model.*;
import com.fluxa.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class WorkspaceService {

    public static final int PAGE_SIZE = 10;

    public static final Set<String> PATIENT_STATUSES = Set.of("ACTIVE", "INACTIVE");
    public static final Set<String> DOCTOR_STATUSES = Set.of("ACTIVE", "ON_LEAVE");
    public static final Set<String> APPOINTMENT_STATUSES = Set.of("SCHEDULED", "CHECKED_IN", "COMPLETED", "CANCELLED");
    public static final Set<String> PRESCRIPTION_STATUSES = Set.of("ACTIVE", "COMPLETED");
    public static final Set<String> BILL_STATUSES = Set.of("PENDING", "PAID", "OVERDUE");
    public static final Set<String> ROOM_STATUSES = Set.of("AVAILABLE", "OCCUPIED", "MAINTENANCE");
    public static final Set<String> ROOM_TYPES = Set.of("CONSULTATION", "WARD", "ICU", "LAB");

    private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate MAX_DATE = LocalDate.of(2999, 12, 31);

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final BillRepository billRepository;
    private final RoomRepository roomRepository;
    private final SupplyRepository supplyRepository;

    public WorkspaceService(PatientRepository patientRepository,
                            DoctorRepository doctorRepository,
                            AppointmentRepository appointmentRepository,
                            PrescriptionRepository prescriptionRepository,
                            BillRepository billRepository,
                            RoomRepository roomRepository,
                            SupplyRepository supplyRepository) {
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.billRepository = billRepository;
        this.roomRepository = roomRepository;
        this.supplyRepository = supplyRepository;
    }

    // ---------- helpers ----------

    /** Lower-cased search text, or "" when nothing was typed. */
    public static String query(String q) {
        return q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    }

    /** Returns the value when it is one of the allowed values, "" when blank, otherwise rejects it. */
    public static String filter(String value, Set<String> allowed) {
        if (value == null || value.isBlank()) return "";
        if (!allowed.contains(value)) throw new IllegalArgumentException("Unknown filter: " + value);
        return value;
    }

    public static String require(String value, Set<String> allowed, String label) {
        if (value == null || !allowed.contains(value)) {
            throw new IllegalArgumentException("Choose a valid " + label + ".");
        }
        return value;
    }

    public static String requireText(String value, String label, int max) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required.");
        String v = value.trim();
        if (v.length() > max) throw new IllegalArgumentException(label + " is too long (max " + max + " characters).");
        return v;
    }

    public static String optionalText(String value, int max) {
        if (value == null || value.isBlank()) return null;
        String v = value.trim();
        if (v.length() > max) throw new IllegalArgumentException("A field is too long (max " + max + " characters).");
        return v;
    }

    private static PageRequest page(int page, Sort sort) {
        return PageRequest.of(Math.max(page, 0), PAGE_SIZE, sort);
    }

    // ---------- dashboard & reports ----------

    public long lowStockCount(User owner) {
        return supplyRepository.countLowStock(owner);
    }

    public Map<String, Object> dashboard(User owner) {
        LocalDate today = LocalDate.now();
        Map<String, Object> data = new HashMap<>();
        long patientCount = patientRepository.countByOwner(owner);
        long roomCount = roomRepository.countByOwner(owner);
        long todayCount = appointmentRepository.countByOwnerAndAppointmentDate(owner, today);
        BigDecimal paid = billRepository.sumPaidByOwner(owner);
        BigDecimal outstanding = billRepository.sumOutstandingByOwner(owner);

        data.put("patientCount", patientCount);
        data.put("activePatients", patientRepository.countByOwnerAndStatus(owner, "ACTIVE"));
        data.put("doctorCount", doctorRepository.countByOwner(owner));
        data.put("activeDoctors", doctorRepository.countByOwnerAndStatus(owner, "ACTIVE"));
        data.put("todayAppointments", todayCount);
        data.put("todayCompleted", appointmentRepository.countByOwnerAndAppointmentDateAndStatus(owner, today, "COMPLETED"));
        data.put("scheduledCount", appointmentRepository.countByOwnerAndStatus(owner, "SCHEDULED"));
        data.put("checkedInCount", appointmentRepository.countByOwnerAndStatus(owner, "CHECKED_IN"));
        data.put("completedCount", appointmentRepository.countByOwnerAndStatus(owner, "COMPLETED"));
        data.put("cancelledCount", appointmentRepository.countByOwnerAndStatus(owner, "CANCELLED"));
        data.put("activePrescriptions", prescriptionRepository.countByOwnerAndStatus(owner, "ACTIVE"));
        data.put("paidTotal", paid);
        data.put("outstandingTotal", outstanding);
        data.put("overdueCount", billRepository.countByOwnerAndStatus(owner, "OVERDUE"));
        data.put("roomCount", roomCount);
        data.put("availableRooms", roomRepository.countByOwnerAndStatus(owner, "AVAILABLE"));
        data.put("occupiedRooms", roomRepository.countByOwnerAndStatus(owner, "OCCUPIED"));
        data.put("maintenanceRooms", roomRepository.countByOwnerAndStatus(owner, "MAINTENANCE"));
        data.put("supplyCount", supplyRepository.countByOwner(owner));
        data.put("lowStockCount", supplyRepository.countLowStock(owner));
        data.put("lowStock", supplyRepository.lowStock(owner, PageRequest.of(0, 5)));
        data.put("todayQueue", appointmentRepository.findTop8ByOwnerAndAppointmentDateOrderByAppointmentTimeAsc(owner, today));
        data.put("recentAppointments", appointmentRepository.findTop5ByOwnerOrderByAppointmentDateDescAppointmentTimeDesc(owner));
        data.put("recentPatients", patientRepository.search(owner, "", "", PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"))).getContent());
        data.put("recentBills", billRepository.search(owner, "", "", PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"))).getContent());

        BigDecimal billed = paid.add(outstanding);
        data.put("paidPercent", billed.signum() == 0 ? 0 : paid.multiply(BigDecimal.valueOf(100)).divide(billed, 0, java.math.RoundingMode.HALF_UP).intValue());
        data.put("visitsWeek", visitsPerDay(owner, 7));
        return data;
    }

    public Map<String, Object> reports(User owner) {
        Map<String, Object> data = dashboard(owner);
        data.put("revenueMonths", paidPerMonth(owner, 6));
        data.put("visitsFortnight", visitsPerDay(owner, 14));
        return data;
    }

    /** Visits per day for the last n days, oldest first, with a 0-100 bar height. */
    private List<Map<String, Object>> visitsPerDay(User owner, int days) {
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(days - 1L);
        Map<LocalDate, Long> counts = new HashMap<>();
        for (Object[] row : appointmentRepository.countPerDay(owner, from, to)) {
            counts.put((LocalDate) row[0], ((Number) row[1]).longValue());
        }
        long max = counts.values().stream().mapToLong(Long::longValue).max().orElse(0);
        List<Map<String, Object>> out = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            long c = counts.getOrDefault(d, 0L);
            Map<String, Object> m = new HashMap<>();
            m.put("label", d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            m.put("date", d);
            m.put("count", c);
            m.put("height", max == 0 ? 0 : Math.max(6, (int) (c * 100 / max)));
            m.put("today", d.equals(to));
            out.add(m);
        }
        return out;
    }

    /** Paid bill totals for the last n months, oldest first, with a 0-100 bar height. */
    private List<Map<String, Object>> paidPerMonth(User owner, int months) {
        YearMonth now = YearMonth.now();
        YearMonth start = now.minusMonths(months - 1L);
        Map<YearMonth, BigDecimal> sums = new HashMap<>();
        for (Object[] row : billRepository.paidSince(owner, start.atDay(1))) {
            LocalDate date = (LocalDate) row[0];
            if (date == null) continue;
            sums.merge(YearMonth.from(date), (BigDecimal) row[1], BigDecimal::add);
        }
        BigDecimal max = sums.values().stream().max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        List<Map<String, Object>> out = new ArrayList<>();
        for (YearMonth m = start; !m.isAfter(now); m = m.plusMonths(1)) {
            BigDecimal v = sums.getOrDefault(m, BigDecimal.ZERO);
            Map<String, Object> row = new HashMap<>();
            row.put("label", m.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            row.put("amount", v);
            row.put("height", max.signum() == 0 ? 0 : Math.max(6, v.multiply(BigDecimal.valueOf(100)).divide(max, 0, java.math.RoundingMode.HALF_UP).intValue()));
            row.put("current", m.equals(now));
            out.add(row);
        }
        return out;
    }

    // ---------- patients ----------

    public Page<Patient> searchPatients(User owner, String q, String status, int page) {
        return patientRepository.search(owner, query(q), filter(status, PATIENT_STATUSES), page(page, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    /** Every patient, by name, for the pickers in booking, prescription and bill forms (inactive ones are labelled). */
    public List<Patient> patientOptions(User owner) {
        return patientRepository.findByOwnerOrderByFullNameAsc(owner);
    }

    public List<Patient> patients(User owner) {
        return patientRepository.findByOwnerOrderByCreatedAtDesc(owner);
    }

    public Patient getPatient(Long id, User owner) {
        return patientRepository.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found."));
    }

    public Map<String, Object> patientDetail(Long id, User owner) {
        Patient p = getPatient(id, owner);
        Map<String, Object> data = new HashMap<>();
        data.put("patient", p);
        data.put("visits", appointmentRepository.findTop10ByOwnerAndPatientOrderByAppointmentDateDescAppointmentTimeDesc(owner, p));
        data.put("visitCount", appointmentRepository.countByPatient(p));
        data.put("prescriptions", prescriptionRepository.findTop10ByOwnerAndPatientOrderByCreatedAtDesc(owner, p));
        data.put("bills", billRepository.findTop10ByOwnerAndPatientOrderByCreatedAtDesc(owner, p));
        data.put("patientOutstanding", billRepository.sumOutstandingByPatient(owner, p));
        return data;
    }

    @Transactional
    public Patient savePatient(Patient patient) {
        patient.setFullName(requireText(patient.getFullName(), "Full name", 120));
        if (patient.getAge() != null && (patient.getAge() < 0 || patient.getAge() > 130)) {
            throw new IllegalArgumentException("Age must be between 0 and 130.");
        }
        patient.setPhone(optionalText(patient.getPhone(), 30));
        patient.setAllergies(optionalText(patient.getAllergies(), 200));
        require(patient.getStatus(), PATIENT_STATUSES, "patient status");
        return patientRepository.save(patient);
    }

    @Transactional
    public void deletePatient(Long id, User owner) {
        Patient p = getPatient(id, owner);
        long linked = appointmentRepository.countByPatient(p) + prescriptionRepository.countByPatient(p) + billRepository.countByPatient(p);
        if (linked > 0) {
            throw new IllegalArgumentException(p.getFullName() + " has visits, prescriptions or bills on record, so the record is kept. Set the status to Inactive instead.");
        }
        patientRepository.delete(p);
    }

    // ---------- doctors ----------

    public Page<Doctor> searchDoctors(User owner, String q, String status, int page) {
        return doctorRepository.search(owner, query(q), filter(status, DOCTOR_STATUSES), page(page, Sort.by("fullName")));
    }

    public List<Doctor> doctorOptions(User owner) {
        return doctorRepository.findByOwnerOrderByFullNameAsc(owner);
    }

    public Doctor getDoctor(Long id, User owner) {
        return doctorRepository.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found."));
    }

    @Transactional
    public Doctor saveDoctor(Doctor doctor) {
        doctor.setFullName(requireText(doctor.getFullName(), "Full name", 120));
        doctor.setSpecialty(requireText(doctor.getSpecialty(), "Specialty", 80));
        doctor.setPhone(optionalText(doctor.getPhone(), 30));
        doctor.setEmail(optionalText(doctor.getEmail(), 120));
        require(doctor.getStatus(), DOCTOR_STATUSES, "doctor status");
        return doctorRepository.save(doctor);
    }

    @Transactional
    public void deleteDoctor(Long id, User owner) {
        Doctor d = getDoctor(id, owner);
        if (appointmentRepository.countByDoctor(d) + prescriptionRepository.countByDoctor(d) > 0) {
            throw new IllegalArgumentException(d.getFullName() + " has appointments or prescriptions on record, so the record is kept. Set the status to On leave instead.");
        }
        doctorRepository.delete(d);
    }

    // ---------- appointments ----------

    public Page<Appointment> searchAppointments(User owner, String q, String status, String when, int page) {
        LocalDate today = LocalDate.now();
        LocalDate from = MIN_DATE;
        LocalDate to = MAX_DATE;
        Sort sort = Sort.by(Sort.Order.desc("appointmentDate"), Sort.Order.desc("appointmentTime"));
        switch (when == null ? "" : when) {
            case "today" -> { from = today; to = today; sort = Sort.by("appointmentTime"); }
            case "upcoming" -> { from = today.plusDays(1); sort = Sort.by("appointmentDate", "appointmentTime"); }
            case "past" -> to = today.minusDays(1);
            case "", "all" -> { }
            default -> throw new IllegalArgumentException("Unknown date filter.");
        }
        return appointmentRepository.search(owner, query(q), filter(status, APPOINTMENT_STATUSES), from, to, page(page, sort));
    }

    public Appointment getAppointment(Long id, User owner) {
        return appointmentRepository.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found."));
    }

    @Transactional
    public Appointment saveAppointment(Appointment appointment) {
        appointment.setReason(requireText(appointment.getReason(), "Reason", 160));
        require(appointment.getStatus(), APPOINTMENT_STATUSES, "appointment status");
        if (appointment.getDoctor() != null && !"CANCELLED".equals(appointment.getStatus())
                && appointmentRepository.countClashes(appointment.getOwner(), appointment.getDoctor(),
                        appointment.getAppointmentDate(), appointment.getAppointmentTime(),
                        appointment.getId() == null ? 0L : appointment.getId()) > 0) {
            throw new IllegalArgumentException(appointment.getDoctor().getFullName() + " already has a visit at "
                    + appointment.getAppointmentTime() + " on " + appointment.getAppointmentDate().format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)) + ". Pick another time.");
        }
        Appointment saved = appointmentRepository.save(appointment);
        markVisit(saved);
        return saved;
    }

    @Transactional
    public Appointment changeAppointmentStatus(Long id, String status, User owner) {
        Appointment a = getAppointment(id, owner);
        a.setStatus(require(status, APPOINTMENT_STATUSES, "appointment status"));
        Appointment saved = appointmentRepository.save(a);
        markVisit(saved);
        return saved;
    }

    /** A completed visit updates the patient's last-visit date. */
    private void markVisit(Appointment a) {
        if ("COMPLETED".equals(a.getStatus()) && a.getPatient() != null) {
            Patient p = a.getPatient();
            if (p.getLastVisit() == null || p.getLastVisit().isBefore(a.getAppointmentDate())) {
                p.setLastVisit(a.getAppointmentDate());
                patientRepository.save(p);
            }
        }
    }

    @Transactional
    public void deleteAppointment(Long id, User owner) {
        appointmentRepository.delete(getAppointment(id, owner));
    }

    // ---------- prescriptions ----------

    public Page<Prescription> searchPrescriptions(User owner, String q, String status, int page) {
        return prescriptionRepository.search(owner, query(q), filter(status, PRESCRIPTION_STATUSES), page(page, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    public Prescription getPrescription(Long id, User owner) {
        return prescriptionRepository.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new IllegalArgumentException("Prescription not found."));
    }

    @Transactional
    public Prescription savePrescription(Prescription prescription) {
        prescription.setMedication(requireText(prescription.getMedication(), "Medication", 120));
        prescription.setDosage(optionalText(prescription.getDosage(), 60));
        prescription.setInstructions(optionalText(prescription.getInstructions(), 240));
        require(prescription.getStatus(), PRESCRIPTION_STATUSES, "prescription status");
        return prescriptionRepository.save(prescription);
    }

    @Transactional
    public void deletePrescription(Long id, User owner) {
        prescriptionRepository.delete(getPrescription(id, owner));
    }

    // ---------- billing ----------

    public Page<Bill> searchBills(User owner, String q, String status, int page) {
        return billRepository.search(owner, query(q), filter(status, BILL_STATUSES), page(page, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    public Bill getBill(Long id, User owner) {
        return billRepository.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new IllegalArgumentException("Bill not found."));
    }

    public static BigDecimal parseAmount(String amount) {
        BigDecimal value;
        try {
            value = new BigDecimal(amount == null ? "" : amount.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter the amount as a number, for example 45.00.");
        }
        if (value.signum() < 0) throw new IllegalArgumentException("The amount cannot be negative.");
        if (value.compareTo(new BigDecimal("1000000")) >= 0) throw new IllegalArgumentException("The amount is too large.");
        return value.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    @Transactional
    public Bill saveBill(Bill bill) {
        bill.setDescription(requireText(bill.getDescription(), "Description", 160));
        require(bill.getStatus(), BILL_STATUSES, "bill status");
        if (bill.getNumber() == null) bill.setNumber(nextBillNumber(bill.getOwner()));
        return billRepository.save(bill);
    }

    @Transactional
    public Bill changeBillStatus(Long id, String status, User owner) {
        Bill b = getBill(id, owner);
        b.setStatus(require(status, BILL_STATUSES, "bill status"));
        return billRepository.save(b);
    }

    @Transactional
    public void deleteBill(Long id, User owner) {
        billRepository.delete(getBill(id, owner));
    }

    /** Next number after the highest one used, so a deleted bill never makes a number repeat. */
    public String nextBillNumber(User owner) {
        Integer max = billRepository.maxBillSequence(owner);
        return String.format("BILL-%04d", (max == null ? 0 : max) + 1);
    }

    public BigDecimal paidTotal(User owner) {
        return billRepository.sumPaidByOwner(owner);
    }

    public BigDecimal outstandingTotal(User owner) {
        return billRepository.sumOutstandingByOwner(owner);
    }

    // ---------- rooms ----------

    public Page<Room> searchRooms(User owner, String q, String status, String type, int page) {
        return roomRepository.search(owner, query(q), filter(status, ROOM_STATUSES), filter(type, ROOM_TYPES), page(page, Sort.by("name")));
    }

    public Room getRoom(Long id, User owner) {
        return roomRepository.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new IllegalArgumentException("Room not found."));
    }

    @Transactional
    public Room saveRoom(Room room) {
        room.setName(requireText(room.getName(), "Room name", 80));
        require(room.getType(), ROOM_TYPES, "room type");
        require(room.getStatus(), ROOM_STATUSES, "room status");
        if (room.getCapacity() == null || room.getCapacity() < 1 || room.getCapacity() > 500) {
            throw new IllegalArgumentException("Capacity must be between 1 and 500.");
        }
        return roomRepository.save(room);
    }

    @Transactional
    public Room changeRoomStatus(Long id, String status, User owner) {
        Room r = getRoom(id, owner);
        r.setStatus(require(status, ROOM_STATUSES, "room status"));
        return roomRepository.save(r);
    }

    @Transactional
    public void deleteRoom(Long id, User owner) {
        roomRepository.delete(getRoom(id, owner));
    }

    // ---------- inventory ----------

    public Page<Supply> searchSupplies(User owner, String q, boolean lowOnly, int page) {
        return supplyRepository.search(owner, query(q), lowOnly, page(page, Sort.by("name")));
    }

    public Supply getSupply(Long id, User owner) {
        return supplyRepository.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new IllegalArgumentException("Supply not found."));
    }

    @Transactional
    public Supply saveSupply(Supply supply) {
        supply.setName(requireText(supply.getName(), "Item name", 120));
        supply.setCategory(requireText(supply.getCategory(), "Category", 60));
        supply.setUnit(requireText(supply.getUnit(), "Unit", 20));
        if (supply.getQuantity() == null || supply.getQuantity() < 0) throw new IllegalArgumentException("Quantity cannot be negative.");
        if (supply.getReorderLevel() == null || supply.getReorderLevel() < 0) throw new IllegalArgumentException("Reorder level cannot be negative.");
        return supplyRepository.save(supply);
    }

    /** Restock (positive change) or record use (negative change). Stock never goes below zero. */
    @Transactional
    public Supply adjustStock(Long id, int change, User owner) {
        if (change == 0) throw new IllegalArgumentException("Enter how many to add or use.");
        Supply s = getSupply(id, owner);
        int next = s.getQuantity() + change;
        if (next < 0) {
            throw new IllegalArgumentException("Only " + s.getQuantity() + " " + s.getUnit() + " of " + s.getName() + " left.");
        }
        s.setQuantity(next);
        return supplyRepository.save(s);
    }

    @Transactional
    public void deleteSupply(Long id, User owner) {
        supplyRepository.delete(getSupply(id, owner));
    }
}
