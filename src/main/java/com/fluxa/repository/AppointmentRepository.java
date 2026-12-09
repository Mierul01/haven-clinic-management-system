package com.fluxa.repository;

import com.fluxa.model.Appointment;
import com.fluxa.model.Doctor;
import com.fluxa.model.Patient;
import com.fluxa.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByOwnerOrderByAppointmentDateDescAppointmentTimeDesc(User owner);
    List<Appointment> findTop5ByOwnerOrderByAppointmentDateDescAppointmentTimeDesc(User owner);
    List<Appointment> findTop8ByOwnerAndAppointmentDateOrderByAppointmentTimeAsc(User owner, LocalDate date);
    List<Appointment> findTop10ByOwnerAndPatientOrderByAppointmentDateDescAppointmentTimeDesc(User owner, Patient patient);
    Optional<Appointment> findByIdAndOwner(Long id, User owner);
    long countByOwnerAndStatus(User owner, String status);
    long countByOwnerAndAppointmentDate(User owner, LocalDate date);
    long countByOwnerAndAppointmentDateAndStatus(User owner, LocalDate date, String status);
    long countByPatient(Patient patient);
    long countByDoctor(Doctor doctor);

    @Query("select count(a) from Appointment a where a.owner = :owner and a.doctor = :doctor"
            + " and a.appointmentDate = :date and a.appointmentTime = :time and a.status <> 'CANCELLED'"
            + " and (:excludeId = 0L or a.id <> :excludeId)")
    long countClashes(@Param("owner") User owner, @Param("doctor") Doctor doctor, @Param("date") LocalDate date,
                      @Param("time") LocalTime time, @Param("excludeId") Long excludeId);

    @Query("select a from Appointment a left join a.patient p left join a.doctor d where a.owner = :owner"
            + " and (:q = '' or lower(a.reason) like concat('%', :q, '%')"
            + "      or lower(coalesce(p.fullName, '')) like concat('%', :q, '%')"
            + "      or lower(coalesce(d.fullName, '')) like concat('%', :q, '%'))"
            + " and (:status = '' or a.status = :status)"
            + " and a.appointmentDate >= :from and a.appointmentDate <= :to")
    Page<Appointment> search(@Param("owner") User owner, @Param("q") String q, @Param("status") String status,
                             @Param("from") LocalDate from, @Param("to") LocalDate to, Pageable pageable);

    @Query("select a.appointmentDate, count(a) from Appointment a where a.owner = :owner"
            + " and a.appointmentDate >= :from and a.appointmentDate <= :to group by a.appointmentDate")
    List<Object[]> countPerDay(@Param("owner") User owner, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
