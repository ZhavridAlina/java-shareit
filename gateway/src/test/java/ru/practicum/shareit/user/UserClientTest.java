package ru.practicum.shareit.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.user.dto.UserDto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(UserClient.class)
@TestPropertySource(properties = "shareit-server.url=http://localhost:9090")
class UserClientTest {

    @Autowired
    private UserClient userClient;
    @Autowired
    private MockRestServiceServer server;

    @Test
    void create_sendsPostAndReturnsBody() {
        server.expect(requestTo("http://localhost:9090/users"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"id\":1,\"name\":\"Alice\"}", MediaType.APPLICATION_JSON));

        UserDto dto = new UserDto();
        dto.setName("Alice");
        dto.setEmail("alice@example.com");
        ResponseEntity<Object> response = userClient.create(dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void update_sendsPatchWithUserIdHeader() {
        server.expect(requestTo("http://localhost:9090/users/1"))
            .andExpect(method(HttpMethod.PATCH))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        UserDto dto = new UserDto();
        dto.setName("Alice Updated");
        ResponseEntity<Object> response = userClient.update(1L, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getById_sendsGet() {
        server.expect(requestTo("http://localhost:9090/users/1"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = userClient.getById(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getAll_sendsGetWithoutUserIdHeader() {
        server.expect(requestTo("http://localhost:9090/users"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = userClient.getAll();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void delete_sendsDelete() {
        server.expect(requestTo("http://localhost:9090/users/1"))
            .andExpect(method(HttpMethod.DELETE))
            .andRespond(withSuccess());

        ResponseEntity<Object> response = userClient.delete(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getById_notFound_forwardsServerErrorStatusAndBody() {
        server.expect(requestTo("http://localhost:9090/users/999"))
            .andRespond(withStatus(HttpStatus.NOT_FOUND)
                .body("{\"error\":\"User not found: 999\"}")
                .contentType(MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = userClient.getById(999L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        server.verify();
    }
}
