package org.ru.repository;

import org.ru.model.entity.HotelEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HotelRepository extends JpaRepository<HotelEntity, Long> {

    List<HotelEntity> findByNameContainingIgnoreCase(String name);
}
