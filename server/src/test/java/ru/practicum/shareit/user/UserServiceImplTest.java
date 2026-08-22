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
    void create_savesAndReturnsUserWithId() {
        UserDto created = userService.create(newUserDto("Alice", "alice@example.com"));

        assertThat(created.getId()).isNotNull();
        assertThat(created.getName()).isEqualTo("Alice");
        assertThat(created.getEmail()).isEqualTo("alice@example.com");
    }

    @Test
    void create_duplicateEmail_throwsConflict() {
        userService.create(newUserDto("Alice", "dup@example.com"));

        assertThatThrownBy(() -> userService.create(newUserDto("Bob", "dup@example.com")))
            .isInstanceOf(ConflictException.class);
    }

    @Test
    void update_changesOnlyProvidedFields() {
        UserDto created = userService.create(newUserDto("Alice", "alice2@example.com"));

        UserDto patch = new UserDto();
        patch.setName("Alice Updated");
        UserDto updated = userService.update(created.getId(), patch);

        assertThat(updated.getName()).isEqualTo("Alice Updated");
        assertThat(updated.getEmail()).isEqualTo("alice2@example.com");
    }

    @Test
    void update_toEmailInUseByAnotherUser_throwsConflict() {
        userService.create(newUserDto("Bob", "bob@example.com"));
        UserDto created = userService.create(newUserDto("Alice", "alice3@example.com"));

        UserDto patch = new UserDto();
        patch.setEmail("bob@example.com");

        assertThatThrownBy(() -> userService.update(created.getId(), patch))
            .isInstanceOf(ConflictException.class);
    }

    @Test
    void update_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> userService.update(999L, newUserDto("Nobody", "nobody@example.com")))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getById_returnsUser() {
        UserDto created = userService.create(newUserDto("Alice", "alice4@example.com"));

        UserDto found = userService.getById(created.getId());

        assertThat(found).isEqualTo(created);
    }

    @Test
    void getById_unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> userService.getById(999L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAll_returnsAllCreatedUsers() {
        userService.create(newUserDto("Alice", "alice5@example.com"));
        userService.create(newUserDto("Bob", "bob5@example.com"));

        List<UserDto> all = userService.getAll();

        assertThat(all).extracting(UserDto::getEmail)
            .contains("alice5@example.com", "bob5@example.com");
    }

    @Test
    void delete_removesUser() {
        UserDto created = userService.create(newUserDto("Alice", "alice6@example.com"));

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
