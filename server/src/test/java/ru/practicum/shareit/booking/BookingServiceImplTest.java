package ru.practicum.shareit.booking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingResponseDto;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.user.dto.UserDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class BookingServiceImplTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private UserService userService;

    @Autowired
    private ItemService itemService;

    private Long createUser(String name, String email) {
        UserDto dto = new UserDto();
        dto.setName(name);
        dto.setEmail(email);
        return userService.create(dto).getId();
    }

    private Long createItem(Long ownerId, String name, boolean available) {
        ItemDto dto = new ItemDto();
        dto.setName(name);
        dto.setDescription(name + " description");
        dto.setAvailable(available);
        return itemService.add(ownerId, dto).getId();
    }

    private BookingDto newBookingDto(Long itemId, LocalDateTime start, LocalDateTime end) {
        BookingDto dto = new BookingDto();
        dto.setItemId(itemId);
        dto.setStart(start);
        dto.setEnd(end);
        return dto;
    }

    @Test
    void create_savesBookingInWaitingStatus() {
        Long ownerId = createUser("Owner", "create-owner@example.com");
        Long bookerId = createUser("Booker", "create-booker@example.com");
        Long itemId = createItem(ownerId, "Drill", true);

        BookingResponseDto saved = bookingService.create(bookerId,
            newBookingDto(itemId, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2)));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(BookingStatus.WAITING);
    }

    @Test
    void create_endBeforeStart_throwsValidation() {
        Long ownerId = createUser("Owner", "create-badend-owner@example.com");
        Long bookerId = createUser("Booker", "create-badend-booker@example.com");
        Long itemId = createItem(ownerId, "Drill", true);

        assertThatThrownBy(() -> bookingService.create(bookerId,
            newBookingDto(itemId, LocalDateTime.now().plusDays(2), LocalDateTime.now().plusDays(1))))
            .isInstanceOf(ValidationException.class);
    }

    @Test
    void create_itemNotAvailable_throwsValidation() {
        Long ownerId = createUser("Owner", "create-unavail-owner@example.com");
        Long bookerId = createUser("Booker", "create-unavail-booker@example.com");
        Long itemId = createItem(ownerId, "Drill", false);

        assertThatThrownBy(() -> bookingService.create(bookerId,
            newBookingDto(itemId, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2))))
            .isInstanceOf(ValidationException.class);
    }

    @Test
    void create_ownerBooksOwnItem_throwsNotFound() {
        Long ownerId = createUser("Owner", "create-self-owner@example.com");
        Long itemId = createItem(ownerId, "Drill", true);

        assertThatThrownBy(() -> bookingService.create(ownerId,
            newBookingDto(itemId, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2))))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void approve_byOwner_setsApprovedStatus() {
        Long ownerId = createUser("Owner", "approve-owner@example.com");
        Long bookerId = createUser("Booker", "approve-booker@example.com");
        Long itemId = createItem(ownerId, "Drill", true);
        Long bookingId = bookingService.create(bookerId,
            newBookingDto(itemId, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2))).getId();

        BookingResponseDto approved = bookingService.approve(ownerId, bookingId, true);

        assertThat(approved.getStatus()).isEqualTo(BookingStatus.APPROVED);
    }

    @Test
    void approve_byNonOwner_throwsValidation() {
        Long ownerId = createUser("Owner", "approve-notowner-owner@example.com");
        Long bookerId = createUser("Booker", "approve-notowner-booker@example.com");
        Long itemId = createItem(ownerId, "Drill", true);
        Long bookingId = bookingService.create(bookerId,
            newBookingDto(itemId, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2))).getId();

        assertThatThrownBy(() -> bookingService.approve(bookerId, bookingId, true))
            .isInstanceOf(ValidationException.class);
    }

    @Test
    void getById_asBookerOrOwner_returnsBooking() {
        Long ownerId = createUser("Owner", "getbyid-owner@example.com");
        Long bookerId = createUser("Booker", "getbyid-booker@example.com");
        Long itemId = createItem(ownerId, "Drill", true);
        Long bookingId = bookingService.create(bookerId,
            newBookingDto(itemId, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2))).getId();

        assertThat(bookingService.getById(bookerId, bookingId).getId()).isEqualTo(bookingId);
        assertThat(bookingService.getById(ownerId, bookingId).getId()).isEqualTo(bookingId);
    }

    @Test
    void getById_notParticipant_throwsNotFound() {
        Long ownerId = createUser("Owner", "getbyid-denied-owner@example.com");
        Long bookerId = createUser("Booker", "getbyid-denied-booker@example.com");
        Long strangerId = createUser("Stranger", "getbyid-denied-stranger@example.com");
        Long itemId = createItem(ownerId, "Drill", true);
        Long bookingId = bookingService.create(bookerId,
            newBookingDto(itemId, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2))).getId();

        assertThatThrownBy(() -> bookingService.getById(strangerId, bookingId))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAllByBooker_returnsBookerBookings() {
        Long ownerId = createUser("Owner", "byBooker-owner@example.com");
        Long bookerId = createUser("Booker", "byBooker-booker@example.com");
        Long itemId = createItem(ownerId, "Drill", true);
        bookingService.create(bookerId,
            newBookingDto(itemId, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2)));

        List<BookingResponseDto> result = bookingService.getAllByBooker(bookerId, BookingState.ALL);

        assertThat(result).hasSize(1);
    }

    @Test
    void getAllByBooker_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> bookingService.getAllByBooker(999L, BookingState.ALL))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAllByOwner_returnsOwnerBookings() {
        Long ownerId = createUser("Owner", "byOwner-owner@example.com");
        Long bookerId = createUser("Booker", "byOwner-booker@example.com");
        Long itemId = createItem(ownerId, "Drill", true);
        bookingService.create(bookerId,
            newBookingDto(itemId, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2)));

        List<BookingResponseDto> result = bookingService.getAllByOwner(ownerId, BookingState.WAITING);

        assertThat(result).hasSize(1);
    }

    @Test
    void getAllByOwner_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> bookingService.getAllByOwner(999L, BookingState.ALL))
            .isInstanceOf(NotFoundException.class);
    }
}
