package ru.practicum.shareit.request;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ItemRequestServiceImplTest {

    @Autowired
    private ItemRequestService itemRequestService;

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

    private ItemRequestDto newRequestDto(String description) {
        ItemRequestDto dto = new ItemRequestDto();
        dto.setDescription(description);
        return dto;
    }

    @Test
    void add_savesRequestWithTimestamp() {
        Long requestorId = createUser("Requestor", "add-requestor@example.com");

        ItemRequestDto saved = itemRequestService.add(requestorId, newRequestDto("Need a drill"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreated()).isNotNull();
        assertThat(saved.getItems()).isEmpty();
    }

    @Test
    void add_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> itemRequestService.add(999L, newRequestDto("Need a drill")))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getOwn_returnsNewestFirstWithAnswers() throws InterruptedException {
        Long requestorId = createUser("Requestor", "getown-requestor@example.com");
        Long ownerId = createUser("Owner", "getown-owner@example.com");

        Long firstRequestId = itemRequestService.add(requestorId, newRequestDto("Need a drill")).getId();
        Thread.sleep(5);
        Long secondRequestId = itemRequestService.add(requestorId, newRequestDto("Need a hammer")).getId();

        ItemDto itemDto = new ItemDto();
        itemDto.setName("Drill");
        itemDto.setDescription("A drill");
        itemDto.setAvailable(true);
        itemDto.setRequestId(firstRequestId);
        itemService.add(ownerId, itemDto);

        List<ItemRequestDto> own = itemRequestService.getOwn(requestorId);

        assertThat(own).hasSize(2);
        assertThat(own.get(0).getId()).isEqualTo(secondRequestId);
        assertThat(own.get(1).getId()).isEqualTo(firstRequestId);
        assertThat(own.get(1).getItems()).extracting("name").containsExactly("Drill");
    }

    @Test
    void getOwn_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> itemRequestService.getOwn(999L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAll_excludesOwnRequests() {
        Long requestorId = createUser("Requestor", "getall-requestor@example.com");
        Long otherId = createUser("Other", "getall-other@example.com");
        itemRequestService.add(requestorId, newRequestDto("Need a drill"));

        List<ItemRequestDto> all = itemRequestService.getAll(otherId);
        List<ItemRequestDto> own = itemRequestService.getAll(requestorId);

        assertThat(all).hasSize(1);
        assertThat(own).isEmpty();
    }

    @Test
    void getById_returnsRequestWithAnswers() {
        Long requestorId = createUser("Requestor", "getbyid-requestor@example.com");
        Long ownerId = createUser("Owner", "getbyid-owner@example.com");
        Long requestId = itemRequestService.add(requestorId, newRequestDto("Need a drill")).getId();

        ItemDto itemDto = new ItemDto();
        itemDto.setName("Drill");
        itemDto.setDescription("A drill");
        itemDto.setAvailable(true);
        itemDto.setRequestId(requestId);
        itemService.add(ownerId, itemDto);

        ItemRequestDto result = itemRequestService.getById(ownerId, requestId);

        assertThat(result.getItems()).extracting("ownerId").containsExactly(ownerId);
    }

    @Test
    void getById_unknownRequest_throwsNotFound() {
        Long requestorId = createUser("Requestor", "getbyid-unknown-requestor@example.com");

        assertThatThrownBy(() -> itemRequestService.getById(requestorId, 999L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getById_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> itemRequestService.getById(999L, 1L))
            .isInstanceOf(NotFoundException.class);
    }
}
