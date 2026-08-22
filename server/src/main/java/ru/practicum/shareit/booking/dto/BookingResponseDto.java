package ru.practicum.shareit.booking.dto;

import lombok.Data;
import ru.practicum.shareit.booking.BookingStatus;

import java.time.LocalDateTime;

@Data
public class BookingResponseDto {
    private Long id;
    private LocalDateTime start;
    private LocalDateTime end;
    private BookingStatus status;
    private ItemInfo item;
    private UserInfo booker;

    @Data
    public static class ItemInfo {
        private Long id;
        private String name;
    }

    @Data
    public static class UserInfo {
        private Long id;
    }
}
