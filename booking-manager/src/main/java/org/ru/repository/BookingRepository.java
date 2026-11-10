package org.ru.repository;

import org.ru.model.entity.BookingEntity;
import org.ru.model.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BookingRepository extends JpaRepository<BookingEntity, Long> {

    Page<BookingEntity> findAllByUserId(Long userId, Pageable pageable);

    Page<BookingEntity> findAllByUserIdAndStatus(Long userId, BookingStatus status, Pageable pageable);

    Optional<BookingEntity> findByRequestId(String requestId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingEntity b set b.status = :to where b.id = :id and b.status = :from")
    int updateStatus(@Param("id") Long id,
                     @Param("from") BookingStatus from,
                     @Param("to") BookingStatus to);
}
