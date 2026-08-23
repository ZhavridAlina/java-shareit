package ru.practicum.shareit.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.user.UserClient;
import ru.practicum.shareit.user.dto.UserDto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class UserClientTest {

    private static final String BASE_URL = "http://localhost:9090";

    private UserClient client;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        client = new UserClient(BASE_URL, new RestTemplateBuilder());
        server = MockRestServiceServer.bindTo(client.rest).build();
    }

    private UserDto userDto() {
        UserDto dto = new UserDto();
        dto.setName("John");
        dto.setEmail("john@example.com");
        return dto;
    }

    @Test
    void create_postsToUsersEndpoint() {
        server.expect(requestTo(BASE_URL + "/users"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"id\":1,\"name\":\"John\"}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = client.create(userDto());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void update_patchesUser() {
        server.expect(requestTo(BASE_URL + "/users/1"))
            .andExpect(method(HttpMethod.PATCH))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        client.update(1L, userDto());

        server.verify();
    }

    @Test
    void getById_returnsUser() {
        server.expect(requestTo(BASE_URL + "/users/1"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("{\"id\":1,\"name\":\"John\"}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = client.getById(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getAll_returnsUsers() {
        server.expect(requestTo(BASE_URL + "/users"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        client.getAll();

        server.verify();
    }

    @Test
    void delete_removesUser() {
        server.expect(requestTo(BASE_URL + "/users/1"))
            .andExpect(method(HttpMethod.DELETE))
            .andRespond(withSuccess());

        ResponseEntity<Object> response = client.delete(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getById_serverError_isPassedThrough() {
        server.expect(requestTo(BASE_URL + "/users/999"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withStatus(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"User not found: 999\"}"));

        ResponseEntity<Object> response = client.getById(999L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        server.verify();
    }
}
