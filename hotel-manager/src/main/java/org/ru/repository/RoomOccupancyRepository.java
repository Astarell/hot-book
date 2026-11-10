package org.ru.repository;

import org.ru.model.entity.RoomOccupancyEntity;
import org.ru.model.enums.OccupancyStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface RoomOccupancyRepository extends JpaRepository<RoomOccupancyEntity, Long> {

    Optional<RoomOccupancyEntity> findByRequestId(String requestId);

    Optional<RoomOccupancyEntity> findByBookingId(Long bookingId);

    @Query("""
            select count(o) from RoomOccupancyEntity o
            where o.roomId = :roomId
              and o.status = :status
              and o.startDate < :endDate
              and o.endDate > :startDate
            """)
    long countOverlaps(@Param("roomId") Long roomId,
                       @Param("status") OccupancyStatus status,
                       @Param("startDate") OffsetDateTime startDate,
                       @Param("endDate") OffsetDateTime endDate);

    @Query("""
            select o from RoomOccupancyEntity o
            where o.status = :status
              and o.startDate < :to
              and o.endDate > :from
            """)
    List<RoomOccupancyEntity> findActiveInPeriod(@Param("status") OccupancyStatus status,
                                                 @Param("from") OffsetDateTime from,
                                                 @Param("to") OffsetDateTime to);
}
