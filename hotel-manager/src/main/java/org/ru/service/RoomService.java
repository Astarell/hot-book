package org.ru.service;

import org.ru.model.dto.ConfirmAvailabilityRequestDto;
import org.ru.model.dto.ReleaseRoomRequestDto;
import org.ru.model.dto.RoomAvailabilityDto;
import org.ru.model.dto.RoomCreateRequestDto;
import org.ru.model.dto.RoomDto;
import org.ru.model.dto.RoomStatisticsDto;
import org.ru.model.dto.RoomUpdateRequestDto;

import java.time.OffsetDateTime;
import java.util.List;

public interface RoomService {
    RoomDto saveRoom(RoomCreateRequestDto roomCreateRequestDto);
    RoomDto getRoom(Long id);
    RoomDto updateRoom(Long id, RoomUpdateRequestDto request);
    void deleteRoom(Long id);
    List<RoomDto> getRooms(Long hotelId, Boolean available, String sortBy, String sortDir);
    List<RoomDto> getRecommendedRooms();
    List<RoomDto> getAvailableRooms(OffsetDateTime startDate, OffsetDateTime endDate);
    RoomStatisticsDto getStatistics(Long hotelId, OffsetDateTime from, OffsetDateTime to);
    RoomAvailabilityDto confirmRoomAvailability(Long id, ConfirmAvailabilityRequestDto request);
    RoomAvailabilityDto releaseRoom(Long id, ReleaseRoomRequestDto request);
}
