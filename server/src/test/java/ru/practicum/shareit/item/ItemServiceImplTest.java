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
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.user.UserRepository;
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
    private UserRepository userRepository;
    @Autowired
    private ItemRequestRepository itemRequestRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private ItemRepository itemRepository;

    private User saveUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        return userRepository.save(user);
    }

    private ItemDto newItemDto(String name, boolean available) {
        ItemDto dto = new ItemDto();
        dto.setName(name);
        dto.setDescription(name + " description");
        dto.setAvailable(available);
        return dto;
    }

    @Test
    void add_savesItemWithOwner() {
        User owner = saveUser("Owner", "owner1@example.com");

        ItemDto created = itemService.add(owner.getId(), newItemDto("Drill", true));

        assertThat(created.getId()).isNotNull();
        assertThat(created.getName()).isEqualTo("Drill");
    }

    @Test
    void add_unknownOwner_throwsNotFound() {
        assertThatThrownBy(() -> itemService.add(999L, newItemDto("Drill", true)))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void add_withUnknownRequestId_throwsNotFound() {
        User owner = saveUser("Owner", "owner2@example.com");
        ItemDto itemDto = newItemDto("Drill", true);
        itemDto.setRequestId(999L);

        assertThatThrownBy(() -> itemService.add(owner.getId(), itemDto))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void add_withValidRequestId_linksItemToRequest() {
        User requestor = saveUser("Requestor", "requestor1@example.com");
        User owner = saveUser("Owner", "owner3@example.com");
        ItemRequest request = new ItemRequest();
        request.setDescription("Need a drill");
        request.setRequestor(requestor);
        request.setCreated(LocalDateTime.now());
        request = itemRequestRepository.save(request);

        ItemDto itemDto = newItemDto("Drill", true);
        itemDto.setRequestId(request.getId());
        ItemDto created = itemService.add(owner.getId(), itemDto);

        assertThat(created.getRequestId()).isEqualTo(request.getId());
    }

    @Test
    void update_changesOnlyProvidedFields() {
        User owner = saveUser("Owner", "owner4@example.com");
        ItemDto created = itemService.add(owner.getId(), newItemDto("Drill", true));

        ItemDto patch = new ItemDto();
        patch.setAvailable(false);
        ItemDto updated = itemService.update(owner.getId(), created.getId(), patch);

        assertThat(updated.getName()).isEqualTo("Drill");
        assertThat(updated.getAvailable()).isFalse();
    }

    @Test
    void update_byNonOwner_throwsNotFound() {
        User owner = saveUser("Owner", "owner5@example.com");
        User stranger = saveUser("Stranger", "stranger1@example.com");
        ItemDto created = itemService.add(owner.getId(), newItemDto("Drill", true));

        assertThatThrownBy(() -> itemService.update(stranger.getId(), created.getId(), newItemDto("Hack", true)))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getById_ownerSeesBookingsAndComments() {
        User owner = saveUser("Owner", "owner6@example.com");
        User booker = saveUser("Booker", "booker1@example.com");
        ItemDto created = itemService.add(owner.getId(), newItemDto("Drill", true));

        LocalDateTime now = LocalDateTime.now();
        Booking pastBooking = new Booking();
        pastBooking.setItem(itemRepository.findById(created.getId()).orElseThrow());
        pastBooking.setBooker(booker);
        pastBooking.setStart(now.minusDays(2));
        pastBooking.setEnd(now.minusDays(1));
        pastBooking.setStatus(BookingStatus.APPROVED);
        bookingRepository.save(pastBooking);

        ItemWithBookingsDto dto = itemService.getById(owner.getId(), created.getId());

        assertThat(dto.getLastBooking()).isNotNull();
        assertThat(dto.getLastBooking().getBookerId()).isEqualTo(booker.getId());
    }

    @Test
    void getById_unknownItem_throwsNotFound() {
        User owner = saveUser("Owner", "owner7@example.com");
        assertThatThrownBy(() -> itemService.getById(owner.getId(), 999L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAllByOwner_returnsOwnerItems() {
        User owner = saveUser("Owner", "owner8@example.com");
        itemService.add(owner.getId(), newItemDto("Drill", true));
        itemService.add(owner.getId(), newItemDto("Hammer", true));

        List<ItemWithBookingsDto> items = itemService.getAllByOwner(owner.getId());

        assertThat(items).hasSize(2);
    }

    @Test
    void search_blankText_returnsEmpty() {
        assertThat(itemService.search("   ")).isEmpty();
    }

    @Test
    void search_matchesNameOrDescription() {
        User owner = saveUser("Owner", "owner9@example.com");
        itemService.add(owner.getId(), newItemDto("Drill", true));

        List<ItemDto> found = itemService.search("drill");

        assertThat(found).extracting(ItemDto::getName).containsExactly("Drill");
    }

    @Test
    void addComment_withCompletedBooking_succeeds() {
        User owner = saveUser("Owner", "owner10@example.com");
        User booker = saveUser("Booker", "booker2@example.com");
        ItemDto created = itemService.add(owner.getId(), newItemDto("Drill", true));

        Booking pastBooking = new Booking();
        pastBooking.setItem(itemRepository.findById(created.getId()).orElseThrow());
        pastBooking.setBooker(booker);
        pastBooking.setStart(LocalDateTime.now().minusDays(2));
        pastBooking.setEnd(LocalDateTime.now().minusDays(1));
        pastBooking.setStatus(BookingStatus.APPROVED);
        bookingRepository.save(pastBooking);

        CommentDto commentDto = new CommentDto();
        commentDto.setText("Great tool!");
        CommentDto saved = itemService.addComment(booker.getId(), created.getId(), commentDto);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getAuthorName()).isEqualTo("Booker");
    }

    @Test
    void addComment_withoutCompletedBooking_throwsValidation() {
        User owner = saveUser("Owner", "owner11@example.com");
        User booker = saveUser("Booker", "booker3@example.com");
        ItemDto created = itemService.add(owner.getId(), newItemDto("Drill", true));

        CommentDto commentDto = new CommentDto();
        commentDto.setText("Great tool!");

        assertThatThrownBy(() -> itemService.addComment(booker.getId(), created.getId(), commentDto))
            .isInstanceOf(ValidationException.class);
    }
}
