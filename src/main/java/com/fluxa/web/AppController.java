package com.fluxa.web;

import com.fluxa.model.*;
import com.fluxa.service.UserService;
import com.fluxa.service.WorkspaceService;
import org.springframework.data.domain.Page;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/app")
public class AppController {

    private final UserService userService;
    private final WorkspaceService ws;

    public AppController(UserService userService, WorkspaceService workspaceService) {
        this.userService = userService;
        this.ws = workspaceService;
    }

    @ModelAttribute
    public void addCommon(Model model, Authentication authentication) {
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            User user = userService.findByEmail(authentication.getName());
            model.addAttribute("currentUser", user);
            model.addAttribute("navLowStock", ws.lowStockCount(user));
        }
    }

    private User current(Authentication authentication) {
        return userService.findByEmail(authentication.getName());
    }

    /** Back to the list the form was sent from (keeps search, filter and page), never outside the app. */
    private static String back(String returnTo, String fallback) {
        if (returnTo == null || returnTo.isBlank()) return "redirect:" + fallback;
        String safe = FriendlyErrors.safeReturnPath(returnTo.startsWith("/") ? "http://local" + returnTo : returnTo);
        return "redirect:" + safe;
    }

    /** Puts the page of rows and a base link for the pager, keeping the other filters. */
    private static void list(Model model, String path, Page<?> rows, Map<String, Object> filters) {
        model.addAttribute("rows", rows);
        UriComponentsBuilder b = UriComponentsBuilder.fromPath(path);
        filters.forEach((k, v) -> {
            if (v != null && !String.valueOf(v).isBlank()) b.queryParam(k, v);
        });
        String base = b.encode().build().toUriString();
        model.addAttribute("pagerBase", base + (base.contains("?") ? "&" : "?"));
        filters.forEach(model::addAttribute);
    }

    private static Map<String, Object> filters(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1] == null ? "" : kv[i + 1]);
        return m;
    }

    // ---------- dashboard ----------

    @GetMapping
    public String dashboard(Authentication authentication, Model model) {
        model.addAllAttributes(ws.dashboard(current(authentication)));
        model.addAttribute("page", "dashboard");
        return "app/dashboard";
    }

    // ---------- patients ----------

    @GetMapping("/patients")
    public String patients(Authentication authentication, Model model,
                           @RequestParam(required = false) String q,
                           @RequestParam(required = false) String status,
                           @RequestParam(defaultValue = "0") int page) {
        User user = current(authentication);
        list(model, "/app/patients", ws.searchPatients(user, q, status, page), filters("q", q, "status", status));
        model.addAttribute("page", "patients");
        return "app/patients";
    }

    @GetMapping("/patients/{id}")
    public String patientDetail(Authentication authentication, @PathVariable Long id, Model model) {
        model.addAllAttributes(ws.patientDetail(id, current(authentication)));
        model.addAttribute("page", "patients");
        return "app/patient-detail";
    }

    @PostMapping("/patients")
    public String createPatient(Authentication authentication, @RequestParam String fullName,
                                @RequestParam(required = false) Integer age, @RequestParam(required = false) String gender,
                                @RequestParam(required = false) String phone, @RequestParam(required = false) String bloodType,
                                @RequestParam(required = false) String allergies, @RequestParam(defaultValue = "ACTIVE") String status,
                                @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        Patient p = new Patient();
        p.setOwner(current(authentication));
        fillPatient(p, fullName, age, gender, phone, bloodType, allergies, status);
        ws.savePatient(p);
        ra.addFlashAttribute("message", p.getFullName() + " added.");
        return back(returnTo, "/app/patients");
    }

    @PostMapping("/patients/update")
    public String updatePatient(Authentication authentication, @RequestParam Long id, @RequestParam String fullName,
                                @RequestParam(required = false) Integer age, @RequestParam(required = false) String gender,
                                @RequestParam(required = false) String phone, @RequestParam(required = false) String bloodType,
                                @RequestParam(required = false) String allergies, @RequestParam(defaultValue = "ACTIVE") String status,
                                @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        Patient p = ws.getPatient(id, current(authentication));
        fillPatient(p, fullName, age, gender, phone, bloodType, allergies, status);
        ws.savePatient(p);
        ra.addFlashAttribute("message", p.getFullName() + " updated.");
        return back(returnTo, "/app/patients");
    }

    private static void fillPatient(Patient p, String fullName, Integer age, String gender, String phone,
                                    String bloodType, String allergies, String status) {
        p.setFullName(fullName);
        p.setAge(age);
        p.setGender(gender);
        p.setPhone(phone);
        p.setBloodType(bloodType);
        p.setAllergies(allergies);
        p.setStatus(status);
    }

    @PostMapping("/patients/delete")
    public String deletePatient(Authentication authentication, @RequestParam Long id,
                                @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        ws.deletePatient(id, current(authentication));
        ra.addFlashAttribute("message", "Patient removed.");
        return back(returnTo, "/app/patients");
    }

    // ---------- doctors ----------

    @GetMapping("/doctors")
    public String doctors(Authentication authentication, Model model,
                          @RequestParam(required = false) String q,
                          @RequestParam(required = false) String status,
                          @RequestParam(defaultValue = "0") int page) {
        list(model, "/app/doctors", ws.searchDoctors(current(authentication), q, status, page), filters("q", q, "status", status));
        model.addAttribute("page", "doctors");
        return "app/doctors";
    }

    @PostMapping({"/doctors", "/doctors/update"})
    public String saveDoctor(Authentication authentication, @RequestParam(required = false) Long id,
                             @RequestParam String fullName, @RequestParam String specialty,
                             @RequestParam(required = false) String phone, @RequestParam(required = false) String email,
                             @RequestParam(defaultValue = "ACTIVE") String status,
                             @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        User user = current(authentication);
        Doctor d = id == null ? new Doctor() : ws.getDoctor(id, user);
        if (id == null) d.setOwner(user);
        d.setFullName(fullName);
        d.setSpecialty(specialty);
        d.setPhone(phone);
        d.setEmail(email);
        d.setStatus(status);
        ws.saveDoctor(d);
        ra.addFlashAttribute("message", d.getFullName() + (id == null ? " added." : " updated."));
        return back(returnTo, "/app/doctors");
    }

    @PostMapping("/doctors/delete")
    public String deleteDoctor(Authentication authentication, @RequestParam Long id,
                               @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        ws.deleteDoctor(id, current(authentication));
        ra.addFlashAttribute("message", "Doctor removed.");
        return back(returnTo, "/app/doctors");
    }

    // ---------- appointments ----------

    @GetMapping("/appointments")
    public String appointments(Authentication authentication, Model model,
                               @RequestParam(required = false) String q,
                               @RequestParam(required = false) String status,
                               @RequestParam(defaultValue = "today") String when,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(required = false) Long patientId) {
        User user = current(authentication);
        list(model, "/app/appointments", ws.searchAppointments(user, q, status, when, page),
                filters("q", q, "status", status, "when", when));
        model.addAttribute("patients", ws.patientOptions(user));
        model.addAttribute("doctors", ws.doctorOptions(user));
        model.addAttribute("selectedPatientId", patientId);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("page", "appointments");
        return "app/appointments";
    }

    @PostMapping({"/appointments", "/appointments/update"})
    public String saveAppointment(Authentication authentication, @RequestParam(required = false) Long id,
                                  @RequestParam String reason, @RequestParam(required = false) Long patientId,
                                  @RequestParam(required = false) Long doctorId,
                                  @RequestParam(required = false) String appointmentDate,
                                  @RequestParam(required = false) String appointmentTime,
                                  @RequestParam(defaultValue = "SCHEDULED") String status,
                                  @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        User user = current(authentication);
        Appointment a = id == null ? new Appointment() : ws.getAppointment(id, user);
        if (id == null) a.setOwner(user);
        a.setReason(reason);
        a.setStatus(status);
        a.setPatient(patientId == null ? null : ws.getPatient(patientId, user));
        a.setDoctor(doctorId == null ? null : ws.getDoctor(doctorId, user));
        if (appointmentDate != null && !appointmentDate.isBlank()) a.setAppointmentDate(LocalDate.parse(appointmentDate));
        if (appointmentTime != null && !appointmentTime.isBlank()) a.setAppointmentTime(LocalTime.parse(appointmentTime));
        ws.saveAppointment(a);
        ra.addFlashAttribute("message", id == null ? "Appointment booked for " + a.getAppointmentDate() + " at " + a.getAppointmentTime() + "." : "Appointment updated.");
        return back(returnTo, "/app/appointments");
    }

    @PostMapping("/appointments/status")
    public String updateAppointmentStatus(Authentication authentication, @RequestParam Long id, @RequestParam String status,
                                          @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        Appointment a = ws.changeAppointmentStatus(id, status, current(authentication));
        String who = a.getPatient() != null ? a.getPatient().getFullName() : "The visit";
        ra.addFlashAttribute("message", who + " is now " + a.getStatus().replace('_', ' ').toLowerCase() + ".");
        return back(returnTo, "/app/appointments");
    }

    @PostMapping("/appointments/delete")
    public String deleteAppointment(Authentication authentication, @RequestParam Long id,
                                    @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        ws.deleteAppointment(id, current(authentication));
        ra.addFlashAttribute("message", "Appointment removed.");
        return back(returnTo, "/app/appointments");
    }

    // ---------- prescriptions ----------

    @GetMapping("/prescriptions")
    public String prescriptions(Authentication authentication, Model model,
                                @RequestParam(required = false) String q,
                                @RequestParam(required = false) String status,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(required = false) Long patientId) {
        User user = current(authentication);
        list(model, "/app/prescriptions", ws.searchPrescriptions(user, q, status, page), filters("q", q, "status", status));
        model.addAttribute("patients", ws.patientOptions(user));
        model.addAttribute("doctors", ws.doctorOptions(user));
        model.addAttribute("selectedPatientId", patientId);
        model.addAttribute("page", "prescriptions");
        return "app/prescriptions";
    }

    @PostMapping({"/prescriptions", "/prescriptions/update"})
    public String savePrescription(Authentication authentication, @RequestParam(required = false) Long id,
                                   @RequestParam String medication, @RequestParam(required = false) String dosage,
                                   @RequestParam(required = false) String instructions,
                                   @RequestParam(required = false) Long patientId, @RequestParam(required = false) Long doctorId,
                                   @RequestParam(defaultValue = "ACTIVE") String status,
                                   @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        User user = current(authentication);
        Prescription r = id == null ? new Prescription() : ws.getPrescription(id, user);
        if (id == null) r.setOwner(user);
        r.setMedication(medication);
        r.setDosage(dosage);
        r.setInstructions(instructions);
        r.setStatus(status);
        r.setPatient(patientId == null ? null : ws.getPatient(patientId, user));
        r.setDoctor(doctorId == null ? null : ws.getDoctor(doctorId, user));
        ws.savePrescription(r);
        ra.addFlashAttribute("message", r.getMedication() + (id == null ? " prescribed." : " updated."));
        return back(returnTo, "/app/prescriptions");
    }

    @PostMapping("/prescriptions/delete")
    public String deletePrescription(Authentication authentication, @RequestParam Long id,
                                     @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        ws.deletePrescription(id, current(authentication));
        ra.addFlashAttribute("message", "Prescription removed.");
        return back(returnTo, "/app/prescriptions");
    }

    @GetMapping("/prescriptions/{id}/print")
    public String printPrescription(Authentication authentication, @PathVariable Long id, Model model) {
        model.addAttribute("rx", ws.getPrescription(id, current(authentication)));
        return "app/print-prescription";
    }

    // ---------- billing ----------

    @GetMapping("/billing")
    public String billing(Authentication authentication, Model model,
                          @RequestParam(required = false) String q,
                          @RequestParam(required = false) String status,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(required = false) Long patientId) {
        User user = current(authentication);
        list(model, "/app/billing", ws.searchBills(user, q, status, page), filters("q", q, "status", status));
        model.addAllAttributes(ws.dashboard(user));
        model.addAttribute("patients", ws.patientOptions(user));
        model.addAttribute("nextNumber", ws.nextBillNumber(user));
        model.addAttribute("selectedPatientId", patientId);
        model.addAttribute("page", "billing");
        return "app/billing";
    }

    @PostMapping({"/billing", "/billing/update"})
    public String saveBill(Authentication authentication, @RequestParam(required = false) Long id,
                           @RequestParam String description, @RequestParam String amount,
                           @RequestParam(defaultValue = "PENDING") String status,
                           @RequestParam(required = false) Long patientId,
                           @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        User user = current(authentication);
        Bill b = id == null ? new Bill() : ws.getBill(id, user);
        if (id == null) b.setOwner(user);
        b.setDescription(description);
        b.setAmount(WorkspaceService.parseAmount(amount));
        b.setStatus(status);
        b.setPatient(patientId == null ? null : ws.getPatient(patientId, user));
        ws.saveBill(b);
        ra.addFlashAttribute("message", b.getNumber() + (id == null ? " created." : " updated."));
        return back(returnTo, "/app/billing");
    }

    @PostMapping("/billing/status")
    public String updateBillStatus(Authentication authentication, @RequestParam Long id, @RequestParam String status,
                                   @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        Bill b = ws.changeBillStatus(id, status, current(authentication));
        ra.addFlashAttribute("message", b.getNumber() + " marked " + b.getStatus().toLowerCase() + ".");
        return back(returnTo, "/app/billing");
    }

    @PostMapping("/billing/delete")
    public String deleteBill(Authentication authentication, @RequestParam Long id,
                             @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        ws.deleteBill(id, current(authentication));
        ra.addFlashAttribute("message", "Bill removed.");
        return back(returnTo, "/app/billing");
    }

    @GetMapping("/billing/{id}/print")
    public String printBill(Authentication authentication, @PathVariable Long id, Model model) {
        model.addAttribute("bill", ws.getBill(id, current(authentication)));
        return "app/print-bill";
    }

    // ---------- rooms ----------

    @GetMapping("/rooms")
    public String rooms(Authentication authentication, Model model,
                        @RequestParam(required = false) String q,
                        @RequestParam(required = false) String status,
                        @RequestParam(required = false) String type,
                        @RequestParam(defaultValue = "0") int page) {
        User user = current(authentication);
        list(model, "/app/rooms", ws.searchRooms(user, q, status, type, page), filters("q", q, "status", status, "type", type));
        model.addAllAttributes(ws.dashboard(user));
        model.addAttribute("page", "rooms");
        return "app/rooms";
    }

    @PostMapping({"/rooms", "/rooms/update"})
    public String saveRoom(Authentication authentication, @RequestParam(required = false) Long id,
                           @RequestParam String name, @RequestParam String type,
                           @RequestParam(defaultValue = "AVAILABLE") String status,
                           @RequestParam(defaultValue = "1") Integer capacity,
                           @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        User user = current(authentication);
        Room r = id == null ? new Room() : ws.getRoom(id, user);
        if (id == null) r.setOwner(user);
        r.setName(name);
        r.setType(type);
        r.setStatus(status);
        r.setCapacity(capacity);
        ws.saveRoom(r);
        ra.addFlashAttribute("message", r.getName() + (id == null ? " added." : " updated."));
        return back(returnTo, "/app/rooms");
    }

    @PostMapping("/rooms/status")
    public String updateRoomStatus(Authentication authentication, @RequestParam Long id, @RequestParam String status,
                                   @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        Room r = ws.changeRoomStatus(id, status, current(authentication));
        ra.addFlashAttribute("message", r.getName() + " is now " + r.getStatus().toLowerCase() + ".");
        return back(returnTo, "/app/rooms");
    }

    @PostMapping("/rooms/delete")
    public String deleteRoom(Authentication authentication, @RequestParam Long id,
                             @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        ws.deleteRoom(id, current(authentication));
        ra.addFlashAttribute("message", "Room removed.");
        return back(returnTo, "/app/rooms");
    }

    // ---------- inventory ----------

    @GetMapping("/inventory")
    public String inventory(Authentication authentication, Model model,
                            @RequestParam(required = false) String q,
                            @RequestParam(defaultValue = "false") boolean low,
                            @RequestParam(defaultValue = "0") int page) {
        User user = current(authentication);
        list(model, "/app/inventory", ws.searchSupplies(user, q, low, page), filters("q", q, "low", low ? "true" : ""));
        model.addAllAttributes(ws.dashboard(user));
        model.addAttribute("page", "inventory");
        return "app/inventory";
    }

    @PostMapping({"/inventory", "/inventory/update"})
    public String saveSupply(Authentication authentication, @RequestParam(required = false) Long id,
                             @RequestParam String name, @RequestParam String category,
                             @RequestParam Integer quantity, @RequestParam(defaultValue = "pcs") String unit,
                             @RequestParam(defaultValue = "10") Integer reorderLevel,
                             @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        User user = current(authentication);
        Supply s = id == null ? new Supply() : ws.getSupply(id, user);
        if (id == null) s.setOwner(user);
        s.setName(name);
        s.setCategory(category);
        s.setQuantity(quantity);
        s.setUnit(unit);
        s.setReorderLevel(reorderLevel);
        ws.saveSupply(s);
        ra.addFlashAttribute("message", s.getName() + (id == null ? " added." : " updated."));
        return back(returnTo, "/app/inventory");
    }

    @PostMapping("/inventory/adjust")
    public String adjustSupply(Authentication authentication, @RequestParam Long id, @RequestParam Integer amount,
                               @RequestParam String direction,
                               @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        if (amount == null || amount <= 0) throw new IllegalArgumentException("Enter a number above 0.");
        int change = "use".equals(direction) ? -amount : amount;
        Supply s = ws.adjustStock(id, change, current(authentication));
        ra.addFlashAttribute("message", s.getName() + ": " + s.getQuantity() + " " + s.getUnit() + " left.");
        return back(returnTo, "/app/inventory");
    }

    @PostMapping("/inventory/delete")
    public String deleteSupply(Authentication authentication, @RequestParam Long id,
                               @RequestParam(required = false) String returnTo, RedirectAttributes ra) {
        ws.deleteSupply(id, current(authentication));
        ra.addFlashAttribute("message", "Item removed.");
        return back(returnTo, "/app/inventory");
    }

    // ---------- reports ----------

    @GetMapping("/reports")
    public String reports(Authentication authentication, Model model) {
        model.addAllAttributes(ws.reports(current(authentication)));
        model.addAttribute("page", "reports");
        return "app/reports";
    }

    // ---------- profile ----------

    @GetMapping("/settings")
    public String settings(Model model) {
        model.addAttribute("page", "settings");
        return "app/settings";
    }

    @PostMapping("/settings")
    public String updateSettings(Authentication authentication, @RequestParam String fullName,
                                 @RequestParam(required = false) String companyName, RedirectAttributes ra) {
        userService.updateProfile(current(authentication), fullName, companyName);
        ra.addFlashAttribute("message", "Clinic profile updated.");
        return "redirect:/app/settings";
    }

    @PostMapping("/settings/password")
    public String changePassword(Authentication authentication, @RequestParam String currentPassword,
                                 @RequestParam String newPassword, @RequestParam String confirmPassword,
                                 RedirectAttributes ra) {
        userService.changePassword(current(authentication), currentPassword, newPassword, confirmPassword);
        ra.addFlashAttribute("message", "Password changed.");
        return "redirect:/app/settings";
    }
}
