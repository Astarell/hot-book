package org.ru.service.impl;

import lombok.RequiredArgsConstructor;
import org.ru.handler.exception.HotelNotFoundException;
import org.ru.mapper.HotelEntityMapper;
import org.ru.model.dto.HotelCreateRequestDto;
import org.ru.model.dto.HotelDto;
import org.ru.model.entity.HotelEntity;
import org.ru.repository.HotelRepository;
import org.ru.service.HotelService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HotelServiceImpl implements HotelService {

    private final HotelRepository hotelRepository;
    private final HotelEntityMapper hotelEntityMapper;

    @Transactional
    @Override
    public HotelDto saveHotel(HotelCreateRequestDto hotelCreateRequestDto) {
        HotelEntity hotelEntity = new HotelEntity();
        hotelEntity.setName(hotelCreateRequestDto.name());
        hotelEntity.setAddress(hotelCreateRequestDto.address());
        return hotelEntityMapper.hotelEntityToDto(hotelRepository.save(hotelEntity));
    }

    @Transactional(readOnly = true)
    @Override
    public HotelDto getHotel(Long id) {
        return hotelEntityMapper.hotelEntityToDto(findHotel(id));
    }

    @Transactional
    @Override
    public HotelDto updateHotel(Long id, HotelCreateRequestDto hotelCreateRequestDto) {
        HotelEntity hotelEntity = findHotel(id);
        hotelEntity.setName(hotelCreateRequestDto.name());
        hotelEntity.setAddress(hotelCreateRequestDto.address());
        return hotelEntityMapper.hotelEntityToDto(hotelEntity);
    }

    @Transactional
    @Override
    public void deleteHotel(Long id) {
        hotelRepository.delete(findHotel(id));
    }

    @Transactional(readOnly = true)
    @Override
    public boolean existsById(Long id) {
        return hotelRepository.existsById(id);
    }

    @Transactional(readOnly = true)
    @Override
    public List<HotelDto> getHotels(String name) {
        List<HotelEntity> hotels = name == null || name.isBlank()
                ? hotelRepository.findAll()
                : hotelRepository.findByNameContainingIgnoreCase(name.trim());
        return hotels.stream()
                .map(hotelEntityMapper::hotelEntityToDto)
                .toList();
    }

    private HotelEntity findHotel(Long id) {
        return hotelRepository.findById(id)
                .orElseThrow(() -> new HotelNotFoundException(id));
    }
}
