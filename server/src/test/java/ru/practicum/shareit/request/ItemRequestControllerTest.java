package ru.practicum.shareit.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestResponseDto;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemRequestController.class)
class ItemRequestControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockBean
    private ItemRequestService itemRequestService;

    private ItemRequestResponseDto responseDto(Long id, String description) {
        ItemRequestResponseDto dto = new ItemRequestResponseDto();
        dto.setId(id);
        dto.setDescription(description);
        dto.setCreated(LocalDateTime.now());
        dto.setItems(Collections.emptyList());
        return dto;
    }

    @Test
    void create_returnsCreatedRequest() throws Exception {
        ItemRequestDto request = new ItemRequestDto();
        request.setDescription("Need a drill");
        when(itemRequestService.create(eq(1L), any())).thenReturn(responseDto(1L, "Need a drill"));

        mockMvc.perform(post("/requests")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.description").value("Need a drill"));
    }

    @Test
    void getOwn_returnsOwnRequests() throws Exception {
        when(itemRequestService.getOwn(1L)).thenReturn(List.of(responseDto(1L, "Need a drill")));

        mockMvc.perform(get("/requests").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void getAll_returnsOtherUsersRequests() throws Exception {
        when(itemRequestService.getAll(1L)).thenReturn(List.of(responseDto(2L, "Need a saw")));

        mockMvc.perform(get("/requests/all").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(2));
    }

    @Test
    void getById_returnsRequest() throws Exception {
        when(itemRequestService.getById(1L, 1L)).thenReturn(responseDto(1L, "Need a drill"));

        mockMvc.perform(get("/requests/1").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.description").value("Need a drill"));
    }
}
