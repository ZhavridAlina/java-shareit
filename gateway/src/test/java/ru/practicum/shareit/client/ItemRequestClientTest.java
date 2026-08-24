package ru.practicum.shareit.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.request.ItemRequestClient;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ItemRequestClientTest {

    private static final String BASE_URL = "http://localhost:9090";

    private ItemRequestClient client;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        client = new ItemRequestClient(BASE_URL, new RestTemplateBuilder());
        server = MockRestServiceServer.bindTo(client.rest).build();
    }

    private ItemRequestDto requestDto() {
        ItemRequestDto dto = new ItemRequestDto();
        dto.setDescription("Need a drill");
        return dto;
    }

    @Test
    void add_postsRequest() {
        server.expect(requestTo(BASE_URL + "/requests"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = client.add(1L, requestDto());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getOwn_returnsOwnRequests() {
        server.expect(requestTo(BASE_URL + "/requests"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        client.getOwn(1L);

        server.verify();
    }

    @Test
    void getAll_returnsOtherRequests() {
        server.expect(requestTo(BASE_URL + "/requests/all"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        client.getAll(1L);

        server.verify();
    }

    @Test
    void getById_returnsRequest() {
        server.expect(requestTo(BASE_URL + "/requests/1"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        client.getById(1L, 1L);

        server.verify();
    }

    @Test
    void getById_unknownRequest_errorIsPassedThrough() {
        server.expect(requestTo(BASE_URL + "/requests/999"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withStatus(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"Request not found: 999\"}"));

        ResponseEntity<Object> response = client.getById(1L, 999L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        server.verify();
    }
}
