package ru.practicum.shareit.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookingDto;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockBean
    private BookingClient bookingClient;

    private BookingDto bookingDto(LocalDateTime start, LocalDateTime end) {
        BookingDto dto = new BookingDto();
        dto.setItemId(1L);
        dto.setStart(start);
        dto.setEnd(end);
        return dto;
    }

    @Test
    void create_validBooking_forwardsToClient() throws Exception {
        when(bookingClient.create(eq(1L), any())).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(post("/bookings")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(
                    bookingDto(LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)))))
            .andExpect(status().isOk());

        verify(bookingClient).create(eq(1L), any());
    }

    @Test
    void create_endInPast_rejectedWithoutCallingClient() throws Exception {
        mockMvc.perform(post("/bookings")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(
                    bookingDto(LocalDateTime.now().plusHours(1), LocalDateTime.now().minusHours(1)))))
            .andExpect(status().isBadRequest());

        verify(bookingClient, never()).create(any(), any());
    }

    @Test
    void create_endBeforeStart_rejectedWithoutCallingClient() throws Exception {
        mockMvc.perform(post("/bookings")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(
                    bookingDto(LocalDateTime.now().plusHours(3), LocalDateTime.now().plusHours(2)))))
            .andExpect(status().isBadRequest());

        verify(bookingClient, never()).create(any(), any());
    }

    @Test
    void getAllByBooker_unknownState_rejectedWithoutCallingClient() throws Exception {
        mockMvc.perform(get("/bookings").header("X-Sharer-User-Id", 1L).param("state", "NONSENSE"))
            .andExpect(status().isBadRequest());

        verify(bookingClient, never()).getAllByBooker(any(), any());
    }

    @Test
    void getAllByBooker_knownState_forwardsToClient() throws Exception {
        when(bookingClient.getAllByBooker(eq(1L), eq(BookingState.ALL))).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(get("/bookings").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk());
    }

    @Test
    void approve_forwardsToClient() throws Exception {
        when(bookingClient.approve(1L, 1L, true)).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(patch("/bookings/1")
                .header("X-Sharer-User-Id", 1L)
                .param("approved", "true"))
            .andExpect(status().isOk());

        verify(bookingClient).approve(1L, 1L, true);
    }

    @Test
    void getById_forwardsToClient() throws Exception {
        when(bookingClient.getById(1L, 1L)).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(get("/bookings/1").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk());

        verify(bookingClient).getById(1L, 1L);
    }

    @Test
    void getAllByOwner_forwardsToClient() throws Exception {
        when(bookingClient.getAllByOwner(eq(1L), eq(BookingState.ALL))).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(get("/bookings/owner").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk());

        verify(bookingClient).getAllByOwner(1L, BookingState.ALL);
    }
}
