package com.fluxa.repository;

import com.fluxa.model.Doctor;
import com.fluxa.model.Patient;
import com.fluxa.model.Prescription;
import com.fluxa.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByOwnerOrderByCreatedAtDesc(User owner);
    List<Prescription> findTop10ByOwnerAndPatientOrderByCreatedAtDesc(User owner, Patient patient);
    Optional<Prescription> findByIdAndOwner(Long id, User owner);
    long countByOwnerAndStatus(User owner, String status);
    long countByPatient(Patient patient);
    long countByDoctor(Doctor doctor);

    @Query("select r from Prescription r left join r.patient p left join r.doctor d where r.owner = :owner"
            + " and (:q = '' or lower(r.medication) like concat('%', :q, '%')"
            + "      or lower(coalesce(p.fullName, '')) like concat('%', :q, '%')"
            + "      or lower(coalesce(d.fullName, '')) like concat('%', :q, '%'))"
            + " and (:status = '' or r.status = :status)")
    Page<Prescription> search(@Param("owner") User owner, @Param("q") String q, @Param("status") String status, Pageable pageable);
}
