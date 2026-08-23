package ru.practicum.shareit.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookItemRequestDto;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BookingClient bookingClient;

    private BookItemRequestDto validRequest() {
        BookItemRequestDto dto = new BookItemRequestDto();
        dto.setItemId(1L);
        dto.setStart(LocalDateTime.now().plusDays(1));
        dto.setEnd(LocalDateTime.now().plusDays(2));
        return dto;
    }

    @Test
    void create_validRequest_forwardsToClient() throws Exception {
        when(bookingClient.create(anyLong(), any())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(post("/bookings")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(validRequest())))
            .andExpect(status().isOk());

        verify(bookingClient, times(1)).create(anyLong(), any());
    }

    @Test
    void create_endBeforeStart_returnsBadRequest() throws Exception {
        BookItemRequestDto request = new BookItemRequestDto();
        request.setItemId(1L);
        request.setStart(LocalDateTime.now().plusDays(2));
        request.setEnd(LocalDateTime.now().plusDays(1));

        mvc.perform(post("/bookings")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

        verify(bookingClient, times(0)).create(anyLong(), any());
    }

    @Test
    void create_pastStart_returnsBadRequest() throws Exception {
        BookItemRequestDto request = new BookItemRequestDto();
        request.setItemId(1L);
        request.setStart(LocalDateTime.now().minusDays(1));
        request.setEnd(LocalDateTime.now().plusDays(1));

        mvc.perform(post("/bookings")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

        verify(bookingClient, times(0)).create(anyLong(), any());
    }

    @Test
    void getAllByBooker_unknownState_returnsBadRequestWithoutCallingClient() throws Exception {
        mvc.perform(get("/bookings").header("X-Sharer-User-Id", 1L).param("state", "NONSENSE"))
            .andExpect(status().isBadRequest());

        verify(bookingClient, times(0)).getAllByBooker(anyLong(), any());
    }

    @Test
    void getAllByBooker_validState_forwardsToClient() throws Exception {
        when(bookingClient.getAllByBooker(anyLong(), any())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(get("/bookings").header("X-Sharer-User-Id", 1L).param("state", "ALL"))
            .andExpect(status().isOk());

        verify(bookingClient, times(1)).getAllByBooker(1L, BookingState.ALL);
    }

    @Test
    void getAllByOwner_forwardsToClient() throws Exception {
        when(bookingClient.getAllByOwner(anyLong(), any())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(get("/bookings/owner").header("X-Sharer-User-Id", 1L).param("state", "WAITING"))
            .andExpect(status().isOk());

        verify(bookingClient, times(1)).getAllByOwner(1L, BookingState.WAITING);
    }

    @Test
    void approve_forwardsToClient() throws Exception {
        when(bookingClient.approve(anyLong(), anyLong(), anyBoolean())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(patch("/bookings/1").header("X-Sharer-User-Id", 1L).param("approved", "true"))
            .andExpect(status().isOk());

        verify(bookingClient, times(1)).approve(1L, 1L, true);
    }

    @Test
    void getById_forwardsToClient() throws Exception {
        when(bookingClient.getById(anyLong(), anyLong())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(get("/bookings/1").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk());

        verify(bookingClient, times(1)).getById(1L, 1L);
    }
}
