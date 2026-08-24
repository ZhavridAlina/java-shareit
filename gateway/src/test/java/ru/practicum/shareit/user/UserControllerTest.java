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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.times;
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
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserClient userClient;

    @Test
    void create_validUser_forwardsToClient() throws Exception {
        UserDto request = new UserDto();
        request.setName("John");
        request.setEmail("john@example.com");
        when(userClient.create(any())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(post("/users")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        verify(userClient, times(1)).create(any());
    }

    @Test
    void create_blankName_returnsBadRequestWithoutCallingClient() throws Exception {
        UserDto request = new UserDto();
        request.setName("");
        request.setEmail("john@example.com");

        mvc.perform(post("/users")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

        verify(userClient, times(0)).create(any());
    }

    @Test
    void create_invalidEmail_returnsBadRequest() throws Exception {
        UserDto request = new UserDto();
        request.setName("John");
        request.setEmail("not-an-email");

        mvc.perform(post("/users")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

        verify(userClient, times(0)).create(any());
    }

    @Test
    void update_forwardsToClient() throws Exception {
        UserDto request = new UserDto();
        request.setName("Johnny");
        when(userClient.update(anyLong(), any())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(patch("/users/1")
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        verify(userClient, times(1)).update(1L, request);
    }

    @Test
    void getById_forwardsToClient() throws Exception {
        when(userClient.getById(anyLong())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(get("/users/1"))
            .andExpect(status().isOk());

        verify(userClient, times(1)).getById(1L);
    }

    @Test
    void getAll_forwardsToClient() throws Exception {
        when(userClient.getAll()).thenReturn(ResponseEntity.ok().build());

        mvc.perform(get("/users"))
            .andExpect(status().isOk());

        verify(userClient, times(1)).getAll();
    }

    @Test
    void delete_forwardsToClient() throws Exception {
        when(userClient.delete(anyLong())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(delete("/users/1"))
            .andExpect(status().isOk());

        verify(userClient, times(1)).delete(1L);
    }
}
