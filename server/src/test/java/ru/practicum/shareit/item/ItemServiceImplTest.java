package ru.practicum.shareit.item;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequestService;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.model.User;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ItemServiceImplTest {

    @Autowired
    private ItemService itemService;

    @Autowired
    private UserService userService;

    @Autowired
    private ItemRequestService itemRequestService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private BookingRepository bookingRepository;

    private Long createUser(String name, String email) {
        UserDto dto = new UserDto();
        dto.setName(name);
        dto.setEmail(email);
        return userService.create(dto).getId();
    }

    private ItemDto newItemDto(String name) {
        ItemDto dto = new ItemDto();
        dto.setName(name);
        dto.setDescription(name + " description");
        dto.setAvailable(true);
        return dto;
    }

    private void persistApprovedPastBooking(Long itemId, Long bookerId) {
        Item item = itemRepository.findById(itemId).orElseThrow();
        User booker = userRepository.findById(bookerId).orElseThrow();

        Booking booking = new Booking();
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStart(LocalDateTime.now().minusDays(2));
        booking.setEnd(LocalDateTime.now().minusDays(1));
        booking.setStatus(BookingStatus.APPROVED);
        bookingRepository.save(booking);
    }

    @Test
    void add_savesItem() {
        Long ownerId = createUser("Owner", "add-owner@example.com");

        ItemDto saved = itemService.add(ownerId, newItemDto("Drill"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Drill");
    }

    @Test
    void add_unknownOwner_throwsNotFound() {
        assertThatThrownBy(() -> itemService.add(999L, newItemDto("Drill")))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void add_withRequestId_linksItemToRequest() {
        Long requestorId = createUser("Requestor", "add-req-owner@example.com");
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Need a drill");
        Long requestId = itemRequestService.add(requestorId, requestDto).getId();

        Long ownerId = createUser("Owner", "add-req-item-owner@example.com");
        ItemDto itemDto = newItemDto("Drill");
        itemDto.setRequestId(requestId);

        ItemDto saved = itemService.add(ownerId, itemDto);

        assertThat(saved.getRequestId()).isEqualTo(requestId);
    }

    @Test
    void add_withUnknownRequestId_throwsNotFound() {
        Long ownerId = createUser("Owner", "add-badreq-owner@example.com");
        ItemDto itemDto = newItemDto("Drill");
        itemDto.setRequestId(999L);

        assertThatThrownBy(() -> itemService.add(ownerId, itemDto))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void update_changesFields() {
        Long ownerId = createUser("Owner", "update-owner@example.com");
        Long itemId = itemService.add(ownerId, newItemDto("Drill")).getId();

        ItemDto update = new ItemDto();
        update.setName("Hammer");
        ItemDto updated = itemService.update(ownerId, itemId, update);

        assertThat(updated.getName()).isEqualTo("Hammer");
        assertThat(updated.getDescription()).isEqualTo("Drill description");
    }

    @Test
    void update_notOwner_throwsNotFound() {
        Long ownerId = createUser("Owner", "update-not-owner1@example.com");
        Long strangerId = createUser("Stranger", "update-not-owner2@example.com");
        Long itemId = itemService.add(ownerId, newItemDto("Drill")).getId();

        ItemDto update = new ItemDto();
        update.setName("Hammer");

        assertThatThrownBy(() -> itemService.update(strangerId, itemId, update))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getById_asOwner_includesBookings() {
        Long ownerId = createUser("Owner", "getbyid-owner@example.com");
        Long bookerId = createUser("Booker", "getbyid-booker@example.com");
        Long itemId = itemService.add(ownerId, newItemDto("Drill")).getId();
        persistApprovedPastBooking(itemId, bookerId);

        ItemWithBookingsDto result = itemService.getById(ownerId, itemId);

        assertThat(result.getLastBooking()).isNotNull();
    }

    @Test
    void getById_asOtherUser_noBookingInfo() {
        Long ownerId = createUser("Owner", "getbyid-other-owner@example.com");
        Long strangerId = createUser("Stranger", "getbyid-other-stranger@example.com");
        Long itemId = itemService.add(ownerId, newItemDto("Drill")).getId();

        ItemWithBookingsDto result = itemService.getById(strangerId, itemId);

        assertThat(result.getLastBooking()).isNull();
        assertThat(result.getNextBooking()).isNull();
    }

    @Test
    void getById_unknownItem_throwsNotFound() {
        Long ownerId = createUser("Owner", "getbyid-unknown@example.com");

        assertThatThrownBy(() -> itemService.getById(ownerId, 999L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAllByOwner_returnsOwnerItems() {
        Long ownerId = createUser("Owner", "getall-owner@example.com");
        itemService.add(ownerId, newItemDto("Drill"));
        itemService.add(ownerId, newItemDto("Hammer"));

        List<ItemWithBookingsDto> items = itemService.getAllByOwner(ownerId);

        assertThat(items).hasSize(2);
    }

    @Test
    void search_blankText_returnsEmpty() {
        assertThat(itemService.search("   ")).isEmpty();
    }

    @Test
    void search_matchingText_returnsItems() {
        Long ownerId = createUser("Owner", "search-owner@example.com");
        itemService.add(ownerId, newItemDto("SuperDrill"));

        List<ItemDto> found = itemService.search("drill");

        assertThat(found).extracting(ItemDto::getName).contains("SuperDrill");
    }

    @Test
    void addComment_withCompletedBooking_savesComment() {
        Long ownerId = createUser("Owner", "comment-owner@example.com");
        Long bookerId = createUser("Booker", "comment-booker@example.com");
        Long itemId = itemService.add(ownerId, newItemDto("Drill")).getId();
        persistApprovedPastBooking(itemId, bookerId);

        CommentDto commentDto = new CommentDto();
        commentDto.setText("Great tool");
        CommentDto saved = itemService.addComment(bookerId, itemId, commentDto);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getAuthorName()).isEqualTo("Booker");
    }

    @Test
    void addComment_withoutCompletedBooking_throwsValidation() {
        Long ownerId = createUser("Owner", "comment-noborrow-owner@example.com");
        Long strangerId = createUser("Stranger", "comment-noborrow-stranger@example.com");
        Long itemId = itemService.add(ownerId, newItemDto("Drill")).getId();

        CommentDto commentDto = new CommentDto();
        commentDto.setText("Great tool");

        assertThatThrownBy(() -> itemService.addComment(strangerId, itemId, commentDto))
            .isInstanceOf(ValidationException.class);
    }
}
