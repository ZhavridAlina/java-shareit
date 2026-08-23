package ru.practicum.shareit.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.user.dto.UserDto;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockBean
    private UserClient userClient;

    private UserDto userDto(String name, String email) {
        UserDto dto = new UserDto();
        dto.setName(name);
        dto.setEmail(email);
        return dto;
    }

    @Test
    void create_validUser_forwardsToClient() throws Exception {
        when(userClient.create(any())).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(post("/users")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(userDto("Alice", "alice@example.com"))))
            .andExpect(status().isOk());

        verify(userClient).create(any());
    }

    @Test
    void create_blankName_rejectedWithoutCallingClient() throws Exception {
        mockMvc.perform(post("/users")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(userDto("", "alice@example.com"))))
            .andExpect(status().isBadRequest());

        verify(userClient, never()).create(any());
    }

    @Test
    void create_invalidEmail_rejectedWithoutCallingClient() throws Exception {
        mockMvc.perform(post("/users")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(userDto("Alice", "not-an-email"))))
            .andExpect(status().isBadRequest());

        verify(userClient, never()).create(any());
    }

    @Test
    void getAll_forwardsToClient() throws Exception {
        when(userClient.getAll()).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(get("/users"))
            .andExpect(status().isOk());
    }

    @Test
    void update_forwardsToClient() throws Exception {
        when(userClient.update(eq(1L), any())).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(patch("/users/1")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(userDto("Alice Updated", null))))
            .andExpect(status().isOk());

        verify(userClient).update(eq(1L), any());
    }

    @Test
    void getById_forwardsToClient() throws Exception {
        when(userClient.getById(1L)).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(get("/users/1"))
            .andExpect(status().isOk());

        verify(userClient).getById(1L);
    }

    @Test
    void delete_forwardsToClient() throws Exception {
        when(userClient.delete(1L)).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(delete("/users/1"))
            .andExpect(status().isOk());

        verify(userClient).delete(1L);
    }
}
