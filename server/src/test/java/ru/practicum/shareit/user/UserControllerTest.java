package ru.practicum.shareit.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    private UserDto userDto(Long id, String name, String email) {
        UserDto dto = new UserDto();
        dto.setId(id);
        dto.setName(name);
        dto.setEmail(email);
        return dto;
    }

    @Test
    void create_returnsCreatedUser() throws Exception {
        UserDto request = userDto(null, "John", "john@example.com");
        UserDto response = userDto(1L, "John", "john@example.com");
        when(userService.create(any())).thenReturn(response);

        mvc.perform(post("/users")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)))
            .andExpect(jsonPath("$.email", is("john@example.com")));
    }

    @Test
    void update_returnsUpdatedUser() throws Exception {
        UserDto request = userDto(null, "Johnny", null);
        UserDto response = userDto(1L, "Johnny", "john@example.com");
        when(userService.update(eq(1L), any())).thenReturn(response);

        mvc.perform(patch("/users/1")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name", is("Johnny")));
    }

    @Test
    void getById_returnsUser() throws Exception {
        when(userService.getById(1L)).thenReturn(userDto(1L, "John", "john@example.com"));

        mvc.perform(get("/users/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)));
    }

    @Test
    void getById_unknownUser_returnsNotFound() throws Exception {
        when(userService.getById(999L)).thenThrow(new NotFoundException("User not found: 999"));

        mvc.perform(get("/users/999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void getAll_returnsUsers() throws Exception {
        when(userService.getAll()).thenReturn(List.of(userDto(1L, "John", "john@example.com")));

        mvc.perform(get("/users"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id", is(1)));
    }

    @Test
    void delete_removesUser() throws Exception {
        mvc.perform(delete("/users/1"))
            .andExpect(status().isOk());

        verify(userService, times(1)).delete(1L);
    }

    @Test
    void create_duplicateEmail_returnsConflict() throws Exception {
        UserDto request = userDto(null, "John", "john@example.com");
        when(userService.create(any())).thenThrow(new ConflictException("Email already in use"));

        mvc.perform(post("/users")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict());
    }
}
