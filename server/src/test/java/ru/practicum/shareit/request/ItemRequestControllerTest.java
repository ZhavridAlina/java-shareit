package ru.practicum.shareit.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.is;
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
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ItemRequestService itemRequestService;

    private ItemRequestDto responseDto(Long id, String description) {
        ItemRequestDto dto = new ItemRequestDto();
        dto.setId(id);
        dto.setDescription(description);
        dto.setCreated(LocalDateTime.now());
        dto.setItems(Collections.emptyList());
        return dto;
    }

    @Test
    void add_returnsCreatedRequest() throws Exception {
        ItemRequestDto request = new ItemRequestDto();
        request.setDescription("Need a drill");
        when(itemRequestService.add(eq(1L), any())).thenReturn(responseDto(1L, "Need a drill"));

        mvc.perform(post("/requests")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)))
            .andExpect(jsonPath("$.description", is("Need a drill")));
    }

    @Test
    void add_unknownUser_returnsNotFound() throws Exception {
        ItemRequestDto request = new ItemRequestDto();
        request.setDescription("Need a drill");
        when(itemRequestService.add(eq(999L), any())).thenThrow(new NotFoundException("User not found: 999"));

        mvc.perform(post("/requests")
                .header("X-Sharer-User-Id", 999L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound());
    }

    @Test
    void getOwn_returnsOwnRequests() throws Exception {
        when(itemRequestService.getOwn(1L)).thenReturn(List.of(responseDto(1L, "Need a drill")));

        mvc.perform(get("/requests").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id", is(1)));
    }

    @Test
    void getAll_returnsOtherRequests() throws Exception {
        when(itemRequestService.getAll(1L)).thenReturn(List.of(responseDto(2L, "Need a hammer")));

        mvc.perform(get("/requests/all").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id", is(2)));
    }

    @Test
    void getById_returnsRequest() throws Exception {
        when(itemRequestService.getById(1L, 2L)).thenReturn(responseDto(2L, "Need a hammer"));

        mvc.perform(get("/requests/2").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.description", is("Need a hammer")));
    }

    @Test
    void getById_unknownRequest_returnsNotFound() throws Exception {
        when(itemRequestService.getById(1L, 999L)).thenThrow(new NotFoundException("Request not found: 999"));

        mvc.perform(get("/requests/999").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isNotFound());
    }
}
