package org.ru.model.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "rooms")
@AllArgsConstructor
@NoArgsConstructor
public class RoomEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hotel_id", nullable = false, updatable = false)
    private Long hotelId;

    @Column(name = "number", nullable = false)
    private Integer number;

    @Column(name = "available", nullable = false)
    private Boolean available;

    @Column(name = "times_booked", nullable = false)
    private Integer timesBooked;
}
