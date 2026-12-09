package com.fluxa.repository;

import com.fluxa.model.Room;
import com.fluxa.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findByOwnerOrderByCreatedAtDesc(User owner);
    Optional<Room> findByIdAndOwner(Long id, User owner);
    long countByOwner(User owner);
    long countByOwnerAndStatus(User owner, String status);

    @Query("select r from Room r where r.owner = :owner"
            + " and (:q = '' or lower(r.name) like concat('%', :q, '%'))"
            + " and (:status = '' or r.status = :status) and (:type = '' or r.type = :type)")
    Page<Room> search(@Param("owner") User owner, @Param("q") String q, @Param("status") String status,
                      @Param("type") String type, Pageable pageable);
}
