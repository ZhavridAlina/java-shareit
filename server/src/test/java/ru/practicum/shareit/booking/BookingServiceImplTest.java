package ru.practicum.shareit.booking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingResponseDto;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.user.model.User;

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
    private UserRepository userRepository;
    @Autowired
    private ItemRepository itemRepository;

    private User saveUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        return userRepository.save(user);
    }

    private Item saveItem(User owner, boolean available) {
        Item item = new Item();
        item.setName("Drill");
        item.setDescription("Powerful drill");
        item.setAvailable(available);
        item.setOwner(owner);
        return itemRepository.save(item);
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
        User owner = saveUser("Owner", "owner1@example.com");
        User booker = saveUser("Booker", "booker1@example.com");
        Item item = saveItem(owner, true);

        BookingResponseDto created = bookingService.create(booker.getId(),
            newBookingDto(item.getId(), LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));

        assertThat(created.getId()).isNotNull();
        assertThat(created.getStatus()).isEqualTo(BookingStatus.WAITING);
    }

    @Test
    void create_endBeforeStart_throwsValidation() {
        User owner = saveUser("Owner", "owner2@example.com");
        User booker = saveUser("Booker", "booker2@example.com");
        Item item = saveItem(owner, true);

        assertThatThrownBy(() -> bookingService.create(booker.getId(),
            newBookingDto(item.getId(), LocalDateTime.now().plusHours(2), LocalDateTime.now().plusHours(1))))
            .isInstanceOf(ValidationException.class);
    }

    @Test
    void create_itemNotAvailable_throwsValidation() {
        User owner = saveUser("Owner", "owner3@example.com");
        User booker = saveUser("Booker", "booker3@example.com");
        Item item = saveItem(owner, false);

        assertThatThrownBy(() -> bookingService.create(booker.getId(),
            newBookingDto(item.getId(), LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2))))
            .isInstanceOf(ValidationException.class);
    }

    @Test
    void create_ownerBooksOwnItem_throwsNotFound() {
        User owner = saveUser("Owner", "owner4@example.com");
        Item item = saveItem(owner, true);

        assertThatThrownBy(() -> bookingService.create(owner.getId(),
            newBookingDto(item.getId(), LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2))))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void approve_byOwner_setsApprovedStatus() {
        User owner = saveUser("Owner", "owner5@example.com");
        User booker = saveUser("Booker", "booker5@example.com");
        Item item = saveItem(owner, true);
        BookingResponseDto created = bookingService.create(booker.getId(),
            newBookingDto(item.getId(), LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));

        BookingResponseDto approved = bookingService.approve(owner.getId(), created.getId(), true);

        assertThat(approved.getStatus()).isEqualTo(BookingStatus.APPROVED);
    }

    @Test
    void approve_byNonOwner_throwsValidation() {
        User owner = saveUser("Owner", "owner6@example.com");
        User booker = saveUser("Booker", "booker6@example.com");
        Item item = saveItem(owner, true);
        BookingResponseDto created = bookingService.create(booker.getId(),
            newBookingDto(item.getId(), LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));

        assertThatThrownBy(() -> bookingService.approve(booker.getId(), created.getId(), true))
            .isInstanceOf(ValidationException.class);
    }

    @Test
    void getById_byBookerOrOwner_returnsBooking() {
        User owner = saveUser("Owner", "owner7@example.com");
        User booker = saveUser("Booker", "booker7@example.com");
        Item item = saveItem(owner, true);
        BookingResponseDto created = bookingService.create(booker.getId(),
            newBookingDto(item.getId(), LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));

        assertThat(bookingService.getById(booker.getId(), created.getId()).getId()).isEqualTo(created.getId());
        assertThat(bookingService.getById(owner.getId(), created.getId()).getId()).isEqualTo(created.getId());
    }

    @Test
    void getById_byStranger_throwsNotFound() {
        User owner = saveUser("Owner", "owner8@example.com");
        User booker = saveUser("Booker", "booker8@example.com");
        User stranger = saveUser("Stranger", "stranger8@example.com");
        Item item = saveItem(owner, true);
        BookingResponseDto created = bookingService.create(booker.getId(),
            newBookingDto(item.getId(), LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));

        assertThatThrownBy(() -> bookingService.getById(stranger.getId(), created.getId()))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAllByBooker_filtersByState() {
        User owner = saveUser("Owner", "owner9@example.com");
        User booker = saveUser("Booker", "booker9@example.com");
        Item item = saveItem(owner, true);
        bookingService.create(booker.getId(),
            newBookingDto(item.getId(), LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));

        List<BookingResponseDto> waiting = bookingService.getAllByBooker(booker.getId(), BookingState.WAITING);
        List<BookingResponseDto> all = bookingService.getAllByBooker(booker.getId(), BookingState.ALL);

        assertThat(waiting).hasSize(1);
        assertThat(all).hasSize(1);
    }

    @Test
    void getAllByBooker_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> bookingService.getAllByBooker(999L, BookingState.ALL))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAllByOwner_returnsOwnerBookings() {
        User owner = saveUser("Owner", "owner10@example.com");
        User booker = saveUser("Booker", "booker10@example.com");
        Item item = saveItem(owner, true);
        bookingService.create(booker.getId(),
            newBookingDto(item.getId(), LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));

        List<BookingResponseDto> ownerBookings = bookingService.getAllByOwner(owner.getId(), BookingState.ALL);

        assertThat(ownerBookings).hasSize(1);
    }

    @Test
    void getAllByOwner_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> bookingService.getAllByOwner(999L, BookingState.ALL))
            .isInstanceOf(NotFoundException.class);
    }
}
