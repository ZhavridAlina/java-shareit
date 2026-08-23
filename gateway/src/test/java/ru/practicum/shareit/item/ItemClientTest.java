package ru.practicum.shareit.item;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(ItemClient.class)
@TestPropertySource(properties = "shareit-server.url=http://localhost:9090")
class ItemClientTest {

    @Autowired
    private ItemClient itemClient;
    @Autowired
    private MockRestServiceServer server;

    private ItemDto itemDto(String name) {
        ItemDto dto = new ItemDto();
        dto.setName(name);
        dto.setDescription(name + " description");
        dto.setAvailable(true);
        return dto;
    }

    @Test
    void add_sendsPostWithUserIdHeader() {
        server.expect(requestTo("http://localhost:9090/items"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("X-Sharer-User-Id", "1"))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.add(1L, itemDto("Drill"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void update_sendsPatch() {
        server.expect(requestTo("http://localhost:9090/items/1"))
            .andExpect(method(HttpMethod.PATCH))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.update(1L, 1L, itemDto("Drill Pro"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getById_sendsGetWithUserIdHeader() {
        server.expect(requestTo("http://localhost:9090/items/1"))
            .andExpect(method(HttpMethod.GET))
            .andExpect(header("X-Sharer-User-Id", "1"))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.getById(1L, 1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void getAllByOwner_sendsGet() {
        server.expect(requestTo("http://localhost:9090/items"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.getAllByOwner(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void search_sendsGetWithTextQueryParam() {
        server.expect(requestTo("http://localhost:9090/items/search?text=drill"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.search("drill");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void addComment_sendsPost() {
        server.expect(requestTo("http://localhost:9090/items/1/comment"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        CommentDto comment = new CommentDto();
        comment.setText("Great!");
        ResponseEntity<Object> response = itemClient.addComment(1L, 1L, comment);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }
}
