package com.fluxa.repository;

import com.fluxa.model.Doctor;
import com.fluxa.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    List<Doctor> findByOwnerOrderByCreatedAtDesc(User owner);
    List<Doctor> findByOwnerOrderByFullNameAsc(User owner);
    Optional<Doctor> findByIdAndOwner(Long id, User owner);
    long countByOwner(User owner);
    long countByOwnerAndStatus(User owner, String status);

    @Query("select d from Doctor d where d.owner = :owner"
            + " and (:q = '' or lower(d.fullName) like concat('%', :q, '%') or lower(d.specialty) like concat('%', :q, '%'))"
            + " and (:status = '' or d.status = :status)")
    Page<Doctor> search(@Param("owner") User owner, @Param("q") String q, @Param("status") String status, Pageable pageable);
}
