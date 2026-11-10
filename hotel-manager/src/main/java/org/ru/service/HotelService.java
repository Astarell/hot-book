package org.ru.service;

import org.ru.model.dto.HotelCreateRequestDto;
import org.ru.model.dto.HotelDto;

import java.util.List;

public interface HotelService {
    HotelDto saveHotel(HotelCreateRequestDto hotelCreateRequestDto);
    HotelDto getHotel(Long id);
    HotelDto updateHotel(Long id, HotelCreateRequestDto hotelCreateRequestDto);
    void deleteHotel(Long id);
    boolean existsById(Long id);
    List<HotelDto> getHotels(String name);
}
