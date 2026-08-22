package ru.practicum.shareit.request;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestResponseDto;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.user.model.User;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ItemRequestServiceImplTest {

    @Autowired
    private ItemRequestService itemRequestService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ItemRepository itemRepository;
    @Autowired
    private ItemRequestRepository itemRequestRepository;

    private User saveUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        return userRepository.save(user);
    }

    private ItemRequestDto newRequestDto(String description) {
        ItemRequestDto dto = new ItemRequestDto();
        dto.setDescription(description);
        return dto;
    }

    @Test
    void create_savesRequestWithRequestorAndTimestamp() {
        User requestor = saveUser("Requestor", "requestor1@example.com");

        ItemRequestResponseDto created = itemRequestService.create(requestor.getId(), newRequestDto("Need a drill"));

        assertThat(created.getId()).isNotNull();
        assertThat(created.getDescription()).isEqualTo("Need a drill");
        assertThat(created.getCreated()).isNotNull();
        assertThat(created.getItems()).isEmpty();
    }

    @Test
    void create_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> itemRequestService.create(999L, newRequestDto("Need a drill")))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getOwn_returnsOwnRequestsNewestFirstWithResponses() {
        User requestor = saveUser("Requestor", "requestor2@example.com");
        User responder = saveUser("Responder", "responder2@example.com");
        ItemRequestResponseDto first = itemRequestService.create(requestor.getId(), newRequestDto("Need a drill"));
        ItemRequestResponseDto second = itemRequestService.create(requestor.getId(), newRequestDto("Need a hammer"));
        backdateCreated(first.getId(), LocalDateTime.now().minusMinutes(1));

        Item item = new Item();
        item.setName("Drill");
        item.setDescription("Powerful drill");
        item.setAvailable(true);
        item.setOwner(responder);
        item.setRequestId(first.getId());
        itemRepository.save(item);

        List<ItemRequestResponseDto> own = itemRequestService.getOwn(requestor.getId());

        assertThat(own).extracting(ItemRequestResponseDto::getId)
            .containsExactly(second.getId(), first.getId());
        assertThat(own.get(1).getItems()).extracting(i -> i.getOwnerId()).containsExactly(responder.getId());
    }

    @Test
    void getOwn_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> itemRequestService.getOwn(999L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAll_excludesOwnRequests() {
        User requestor = saveUser("Requestor", "requestor3@example.com");
        User otherUser = saveUser("Other", "other3@example.com");
        itemRequestService.create(requestor.getId(), newRequestDto("Need a drill"));
        ItemRequestResponseDto others = itemRequestService.create(otherUser.getId(), newRequestDto("Need a saw"));

        List<ItemRequestResponseDto> all = itemRequestService.getAll(requestor.getId());

        assertThat(all).extracting(ItemRequestResponseDto::getId).containsExactly(others.getId());
    }

    @Test
    void getById_returnsRequestWithResponses() {
        User requestor = saveUser("Requestor", "requestor4@example.com");
        User viewer = saveUser("Viewer", "viewer4@example.com");
        ItemRequestResponseDto created = itemRequestService.create(requestor.getId(), newRequestDto("Need a drill"));

        ItemRequestResponseDto found = itemRequestService.getById(viewer.getId(), created.getId());

        assertThat(found.getId()).isEqualTo(created.getId());
        assertThat(found.getItems()).isEmpty();
    }

    @Test
    void getById_unknownRequest_throwsNotFound() {
        User viewer = saveUser("Viewer", "viewer5@example.com");
        assertThatThrownBy(() -> itemRequestService.getById(viewer.getId(), 999L))
            .isInstanceOf(NotFoundException.class);
    }

    private void backdateCreated(Long requestId, LocalDateTime created) {
        ItemRequest request = itemRequestRepository.findById(requestId).orElseThrow();
        request.setCreated(created);
        itemRequestRepository.save(request);
    }
}
