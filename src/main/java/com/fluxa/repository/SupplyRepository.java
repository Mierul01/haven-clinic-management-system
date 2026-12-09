package com.fluxa.repository;

import com.fluxa.model.Supply;
import com.fluxa.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface SupplyRepository extends JpaRepository<Supply, Long> {
    List<Supply> findByOwnerOrderByCreatedAtDesc(User owner);
    Optional<Supply> findByIdAndOwner(Long id, User owner);
    long countByOwner(User owner);

    @Query("select count(s) from Supply s where s.owner = ?1 and s.quantity <= s.reorderLevel")
    long countLowStock(User owner);

    @Query("select s from Supply s where s.owner = ?1 and s.quantity <= s.reorderLevel order by s.quantity asc")
    List<Supply> lowStock(User owner, Pageable pageable);

    @Query("select s from Supply s where s.owner = :owner"
            + " and (:q = '' or lower(s.name) like concat('%', :q, '%') or lower(s.category) like concat('%', :q, '%'))"
            + " and (:low = false or s.quantity <= s.reorderLevel)")
    Page<Supply> search(@Param("owner") User owner, @Param("q") String q, @Param("low") boolean low, Pageable pageable);
}
