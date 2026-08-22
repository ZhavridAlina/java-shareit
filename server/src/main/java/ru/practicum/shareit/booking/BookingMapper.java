package ru.practicum.shareit.booking;

import ru.practicum.shareit.booking.dto.BookingResponseDto;
import ru.practicum.shareit.booking.dto.BookingShortDto;

public class BookingMapper {

    public static BookingResponseDto toBookingResponseDto(Booking booking) {
        BookingResponseDto dto = new BookingResponseDto();
        dto.setId(booking.getId());
        dto.setStart(booking.getStart());
        dto.setEnd(booking.getEnd());
        dto.setStatus(booking.getStatus());

        BookingResponseDto.ItemInfo itemInfo = new BookingResponseDto.ItemInfo();
        itemInfo.setId(booking.getItem().getId());
        itemInfo.setName(booking.getItem().getName());
        dto.setItem(itemInfo);

        BookingResponseDto.UserInfo userInfo = new BookingResponseDto.UserInfo();
        userInfo.setId(booking.getBooker().getId());
        dto.setBooker(userInfo);

        return dto;
    }

    public static BookingShortDto toBookingShortDto(Booking booking) {
        BookingShortDto dto = new BookingShortDto();
        dto.setId(booking.getId());
        dto.setBookerId(booking.getBooker().getId());
        return dto;
    }
}
