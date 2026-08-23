package ru.practicum.shareit.request;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(ItemRequestClient.class)
@TestPropertySource(properties = "shareit-server.url=http://localhost:9090")
class ItemRequestClientTest {

    @Autowired
    private ItemRequestClient itemRequestClient;
    @Autowired
    private MockRestServiceServer server;

    @Test
    void create_sendsPostWithUserIdHeader() {
        server.expect(requestTo("http://localhost:9090/requests"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("X-Sharer-User-Id", "1"))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ItemRequestDto dto = new ItemRequestDto();
        dto.setDescription("Need a drill");
        ResponseEntity<Object> response = itemRequestClient.create(1L, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getOwn_sendsGet() {
        server.expect(requestTo("http://localhost:9090/requests"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemRequestClient.getOwn(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getAll_sendsGetToAllPath() {
        server.expect(requestTo("http://localhost:9090/requests/all"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemRequestClient.getAll(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getById_sendsGet() {
        server.expect(requestTo("http://localhost:9090/requests/5"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("{\"id\":5}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemRequestClient.getById(1L, 5L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }
}
