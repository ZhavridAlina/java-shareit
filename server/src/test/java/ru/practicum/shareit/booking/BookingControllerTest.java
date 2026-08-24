package ru.practicum.shareit.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingResponseDto;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.is;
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
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BookingService bookingService;

    private BookingResponseDto responseDto(Long id, BookingStatus status) {
        BookingResponseDto dto = new BookingResponseDto();
        dto.setId(id);
        dto.setStatus(status);
        dto.setStart(LocalDateTime.now().plusDays(1));
        dto.setEnd(LocalDateTime.now().plusDays(2));
        return dto;
    }

    @Test
    void create_returnsCreatedBooking() throws Exception {
        BookingDto request = new BookingDto();
        request.setItemId(1L);
        request.setStart(LocalDateTime.now().plusDays(1));
        request.setEnd(LocalDateTime.now().plusDays(2));
        when(bookingService.create(eq(1L), any())).thenReturn(responseDto(1L, BookingStatus.WAITING));

        mvc.perform(post("/bookings")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("WAITING")));
    }

    @Test
    void create_itemNotAvailable_returnsBadRequest() throws Exception {
        BookingDto request = new BookingDto();
        request.setItemId(1L);
        request.setStart(LocalDateTime.now().plusDays(1));
        request.setEnd(LocalDateTime.now().plusDays(2));
        when(bookingService.create(eq(1L), any()))
            .thenThrow(new ValidationException("Item is not available for booking"));

        mvc.perform(post("/bookings")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void approve_returnsApprovedBooking() throws Exception {
        when(bookingService.approve(1L, 1L, true)).thenReturn(responseDto(1L, BookingStatus.APPROVED));

        mvc.perform(patch("/bookings/1")
                .header("X-Sharer-User-Id", 1L)
                .param("approved", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("APPROVED")));
    }

    @Test
    void getById_returnsBooking() throws Exception {
        when(bookingService.getById(1L, 1L)).thenReturn(responseDto(1L, BookingStatus.WAITING));

        mvc.perform(get("/bookings/1").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)));
    }

    @Test
    void getById_notParticipant_returnsNotFound() throws Exception {
        when(bookingService.getById(2L, 1L)).thenThrow(new NotFoundException("Access denied to booking: 1"));

        mvc.perform(get("/bookings/1").header("X-Sharer-User-Id", 2L))
            .andExpect(status().isNotFound());
    }

    @Test
    void getAllByBooker_returnsBookings() throws Exception {
        when(bookingService.getAllByBooker(1L, BookingState.ALL))
            .thenReturn(List.of(responseDto(1L, BookingStatus.WAITING)));

        mvc.perform(get("/bookings").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id", is(1)));
    }

    @Test
    void getAllByBooker_unknownState_returnsBadRequest() throws Exception {
        mvc.perform(get("/bookings").header("X-Sharer-User-Id", 1L).param("state", "NONSENSE"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void getAllByOwner_returnsBookings() throws Exception {
        when(bookingService.getAllByOwner(1L, BookingState.WAITING))
            .thenReturn(List.of(responseDto(1L, BookingStatus.WAITING)));

        mvc.perform(get("/bookings/owner").header("X-Sharer-User-Id", 1L).param("state", "WAITING"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id", is(1)));
    }
}
