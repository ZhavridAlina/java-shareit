package ru.practicum.shareit.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingResponseDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockBean
    private BookingService bookingService;

    private BookingResponseDto responseDto(Long id, BookingStatus status) {
        BookingResponseDto dto = new BookingResponseDto();
        dto.setId(id);
        dto.setStatus(status);
        return dto;
    }

    @Test
    void create_returnsCreatedBooking() throws Exception {
        BookingDto request = new BookingDto();
        request.setItemId(1L);
        request.setStart(LocalDateTime.now().plusHours(1));
        request.setEnd(LocalDateTime.now().plusHours(2));
        when(bookingService.create(eq(1L), any())).thenReturn(responseDto(1L, BookingStatus.WAITING));

        mockMvc.perform(post("/bookings")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("WAITING"));
    }

    @Test
    void approve_returnsApprovedBooking() throws Exception {
        when(bookingService.approve(1L, 1L, true)).thenReturn(responseDto(1L, BookingStatus.APPROVED));

        mockMvc.perform(patch("/bookings/1")
                .header("X-Sharer-User-Id", 1L)
                .param("approved", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void getById_returnsBooking() throws Exception {
        when(bookingService.getById(1L, 1L)).thenReturn(responseDto(1L, BookingStatus.WAITING));

        mockMvc.perform(get("/bookings/1").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getAllByBooker_returnsList() throws Exception {
        when(bookingService.getAllByBooker(1L, BookingState.ALL))
            .thenReturn(List.of(responseDto(1L, BookingStatus.WAITING)));

        mockMvc.perform(get("/bookings").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void getAllByOwner_returnsList() throws Exception {
        when(bookingService.getAllByOwner(1L, BookingState.ALL))
            .thenReturn(List.of(responseDto(1L, BookingStatus.WAITING)));

        mockMvc.perform(get("/bookings/owner").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void getAllByBooker_unknownState_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/bookings").header("X-Sharer-User-Id", 1L).param("state", "NONSENSE"))
            .andExpect(status().isBadRequest());
    }
}
