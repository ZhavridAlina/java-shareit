package ru.practicum.shareit.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class UserServiceImplTest {

    @Autowired
    private UserService userService;

    private UserDto newUserDto(String name, String email) {
        UserDto dto = new UserDto();
        dto.setName(name);
        dto.setEmail(email);
        return dto;
    }

    @Test
    void create_savesUser() {
        UserDto saved = userService.create(newUserDto("John", "john@example.com"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("John");
        assertThat(saved.getEmail()).isEqualTo("john@example.com");
    }

    @Test
    void create_duplicateEmail_throwsConflict() {
        userService.create(newUserDto("John", "dup@example.com"));

        assertThatThrownBy(() -> userService.create(newUserDto("Jane", "dup@example.com")))
            .isInstanceOf(ConflictException.class);
    }

    @Test
    void update_changesNameAndEmail() {
        UserDto created = userService.create(newUserDto("John", "update1@example.com"));

        UserDto update = new UserDto();
        update.setName("Johnny");
        update.setEmail("update2@example.com");
        UserDto updated = userService.update(created.getId(), update);

        assertThat(updated.getName()).isEqualTo("Johnny");
        assertThat(updated.getEmail()).isEqualTo("update2@example.com");
    }

    @Test
    void update_emailTakenByAnotherUser_throwsConflict() {
        UserDto first = userService.create(newUserDto("John", "first@example.com"));
        userService.create(newUserDto("Jane", "second@example.com"));

        UserDto update = new UserDto();
        update.setEmail("second@example.com");

        assertThatThrownBy(() -> userService.update(first.getId(), update))
            .isInstanceOf(ConflictException.class);
    }

    @Test
    void update_unknownUser_throwsNotFound() {
        UserDto update = new UserDto();
        update.setName("Ghost");

        assertThatThrownBy(() -> userService.update(999L, update))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getById_returnsUser() {
        UserDto created = userService.create(newUserDto("John", "getbyid@example.com"));

        UserDto found = userService.getById(created.getId());

        assertThat(found.getEmail()).isEqualTo("getbyid@example.com");
    }

    @Test
    void getById_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> userService.getById(999L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAll_returnsCreatedUsers() {
        userService.create(newUserDto("John", "all1@example.com"));
        userService.create(newUserDto("Jane", "all2@example.com"));

        List<UserDto> all = userService.getAll();

        assertThat(all).extracting(UserDto::getEmail).contains("all1@example.com", "all2@example.com");
    }

    @Test
    void delete_removesUser() {
        UserDto created = userService.create(newUserDto("John", "delete@example.com"));

        userService.delete(created.getId());

        assertThatThrownBy(() -> userService.getById(created.getId()))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void delete_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> userService.delete(999L))
            .isInstanceOf(NotFoundException.class);
    }
}
