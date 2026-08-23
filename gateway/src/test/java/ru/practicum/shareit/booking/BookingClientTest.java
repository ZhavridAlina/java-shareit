package ru.practicum.shareit.booking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.booking.dto.BookingDto;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(BookingClient.class)
@TestPropertySource(properties = "shareit-server.url=http://localhost:9090")
class BookingClientTest {

    @Autowired
    private BookingClient bookingClient;
    @Autowired
    private MockRestServiceServer server;

    @Test
    void create_sendsPostWithUserIdHeader() {
        server.expect(requestTo("http://localhost:9090/bookings"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("X-Sharer-User-Id", "1"))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        BookingDto dto = new BookingDto();
        dto.setItemId(1L);
        dto.setStart(LocalDateTime.now().plusHours(1));
        dto.setEnd(LocalDateTime.now().plusHours(2));
        ResponseEntity<Object> response = bookingClient.create(1L, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void approve_sendsPatchWithApprovedQueryParam() {
        server.expect(requestTo("http://localhost:9090/bookings/1?approved=true"))
            .andExpect(method(HttpMethod.PATCH))
            .andRespond(withSuccess("{\"id\":1,\"status\":\"APPROVED\"}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = bookingClient.approve(1L, 1L, true);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getById_sendsGet() {
        server.expect(requestTo("http://localhost:9090/bookings/1"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = bookingClient.getById(1L, 1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getAllByBooker_sendsGetWithStateQueryParam() {
        server.expect(requestTo("http://localhost:9090/bookings?state=ALL"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = bookingClient.getAllByBooker(1L, BookingState.ALL);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getAllByOwner_sendsGetWithStateQueryParam() {
        server.expect(requestTo("http://localhost:9090/bookings/owner?state=WAITING"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = bookingClient.getAllByOwner(1L, BookingState.WAITING);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }
}
