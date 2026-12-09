package com.fluxa.repository;

import com.fluxa.model.Patient;
import com.fluxa.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    List<Patient> findByOwnerOrderByCreatedAtDesc(User owner);
    List<Patient> findByOwnerOrderByFullNameAsc(User owner);
    Optional<Patient> findByIdAndOwner(Long id, User owner);
    long countByOwner(User owner);
    long countByOwnerAndStatus(User owner, String status);

    @Query("select p from Patient p where p.owner = :owner"
            + " and (:q = '' or lower(p.fullName) like concat('%', :q, '%') or lower(coalesce(p.phone, '')) like concat('%', :q, '%'))"
            + " and (:status = '' or p.status = :status)")
    Page<Patient> search(@Param("owner") User owner, @Param("q") String q, @Param("status") String status, Pageable pageable);
}
