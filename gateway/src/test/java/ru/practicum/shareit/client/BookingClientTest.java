package ru.practicum.shareit.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.booking.BookingClient;
import ru.practicum.shareit.booking.BookingState;
import ru.practicum.shareit.booking.dto.BookItemRequestDto;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BookingClientTest {

    private static final String BASE_URL = "http://localhost:9090";

    private BookingClient client;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        client = new BookingClient(BASE_URL, new RestTemplateBuilder());
        server = MockRestServiceServer.bindTo(client.rest).build();
    }

    @Test
    void create_postsBooking() {
        BookItemRequestDto dto = new BookItemRequestDto();
        dto.setItemId(1L);
        dto.setStart(LocalDateTime.now().plusDays(1));
        dto.setEnd(LocalDateTime.now().plusDays(2));

        server.expect(requestTo(BASE_URL + "/bookings"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = client.create(1L, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void approve_patchesWithApprovedParam() {
        server.expect(requestTo(BASE_URL + "/bookings/1?approved=true"))
            .andExpect(method(HttpMethod.PATCH))
            .andRespond(withSuccess("{\"id\":1,\"status\":\"APPROVED\"}", MediaType.APPLICATION_JSON));

        client.approve(1L, 1L, true);

        server.verify();
    }

    @Test
    void getById_returnsBooking() {
        server.expect(requestTo(BASE_URL + "/bookings/1"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        client.getById(1L, 1L);

        server.verify();
    }

    @Test
    void getAllByBooker_passesStateParam() {
        server.expect(requestTo(BASE_URL + "/bookings?state=ALL"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        client.getAllByBooker(1L, BookingState.ALL);

        server.verify();
    }

    @Test
    void getAllByOwner_passesStateParam() {
        server.expect(requestTo(BASE_URL + "/bookings/owner?state=WAITING"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        client.getAllByOwner(1L, BookingState.WAITING);

        server.verify();
    }

    @Test
    void approve_notOwner_errorIsPassedThrough() {
        server.expect(requestTo(BASE_URL + "/bookings/1?approved=true"))
            .andExpect(method(HttpMethod.PATCH))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"Only the item owner can approve the booking\"}"));

        ResponseEntity<Object> response = client.approve(1L, 1L, true);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        server.verify();
    }
}
