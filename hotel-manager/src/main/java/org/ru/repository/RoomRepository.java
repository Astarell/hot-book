package org.ru.repository;

import jakarta.persistence.LockModeType;
import org.ru.model.entity.RoomEntity;
import org.ru.model.enums.OccupancyStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<RoomEntity, Long>,
        JpaSpecificationExecutor<RoomEntity> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RoomEntity r where r.id = :id")
    Optional<RoomEntity> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select r from RoomEntity r
            where (:hotelId is null or r.hotelId = :hotelId)
              and (:available is null or r.available = :available)
            """)
    List<RoomEntity> findByFilters(@Param("hotelId") Long hotelId,
                                   @Param("available") Boolean available,
                                   Sort sort);

    List<RoomEntity> findAllByHotelId(Long hotelId);

    @Query("""
            select r from RoomEntity r
            where r.available = true
              and not exists (
                  select o.id from RoomOccupancyEntity o
                  where o.roomId = r.id
                    and o.status = :status
                    and o.startDate < :endDate
                    and o.endDate > :startDate
              )
            order by r.timesBooked, r.id
            """)
    List<RoomEntity> findAvailableForPeriod(@Param("startDate") OffsetDateTime startDate,
                                            @Param("endDate") OffsetDateTime endDate,
                                            @Param("status") OccupancyStatus status);
}
