package com.fluxa.repository;

import com.fluxa.model.Bill;
import com.fluxa.model.Patient;
import com.fluxa.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BillRepository extends JpaRepository<Bill, Long> {
    List<Bill> findByOwnerOrderByCreatedAtDesc(User owner);
    List<Bill> findTop10ByOwnerAndPatientOrderByCreatedAtDesc(User owner, Patient patient);
    Optional<Bill> findByIdAndOwner(Long id, User owner);
    long countByOwner(User owner);
    long countByOwnerAndStatus(User owner, String status);
    long countByPatient(Patient patient);

    @Query("select coalesce(sum(b.amount), 0) from Bill b where b.owner = ?1 and b.status = 'PAID'")
    BigDecimal sumPaidByOwner(User owner);

    @Query("select coalesce(sum(b.amount), 0) from Bill b where b.owner = ?1 and b.status in ('PENDING','OVERDUE')")
    BigDecimal sumOutstandingByOwner(User owner);

    @Query("select coalesce(sum(b.amount), 0) from Bill b where b.owner = ?1 and b.patient = ?2 and b.status in ('PENDING','OVERDUE')")
    BigDecimal sumOutstandingByPatient(User owner, Patient patient);

    @Query("select max(cast(substring(b.number, 6) as integer)) from Bill b where b.owner = ?1 and b.number like 'BILL-%'")
    Integer maxBillSequence(User owner);

    @Query("select b.billDate, b.amount from Bill b where b.owner = :owner and b.status = 'PAID' and b.billDate >= :from")
    List<Object[]> paidSince(@Param("owner") User owner, @Param("from") LocalDate from);

    @Query("select b from Bill b left join b.patient p where b.owner = :owner"
            + " and (:q = '' or lower(b.number) like concat('%', :q, '%') or lower(b.description) like concat('%', :q, '%')"
            + "      or lower(coalesce(p.fullName, '')) like concat('%', :q, '%'))"
            + " and (:status = '' or b.status = :status)")
    Page<Bill> search(@Param("owner") User owner, @Param("q") String q, @Param("status") String status, Pageable pageable);
}
