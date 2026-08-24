package ru.practicum.shareit.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.item.ItemClient;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ItemClientTest {

    private static final String BASE_URL = "http://localhost:9090";

    private ItemClient client;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        client = new ItemClient(BASE_URL, new RestTemplateBuilder());
        server = MockRestServiceServer.bindTo(client.rest).build();
    }

    private ItemDto itemDto() {
        ItemDto dto = new ItemDto();
        dto.setName("Drill");
        dto.setDescription("Powerful drill");
        dto.setAvailable(true);
        return dto;
    }

    @Test
    void add_postsWithUserHeader() {
        server.expect(requestTo(BASE_URL + "/items"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("X-Sharer-User-Id", "1"))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = client.add(1L, itemDto());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        server.verify();
    }

    @Test
    void update_patchesItem() {
        server.expect(requestTo(BASE_URL + "/items/1"))
            .andExpect(method(HttpMethod.PATCH))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        client.update(1L, 1L, itemDto());

        server.verify();
    }

    @Test
    void getById_returnsItem() {
        server.expect(requestTo(BASE_URL + "/items/1"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        client.getById(1L, 1L);

        server.verify();
    }

    @Test
    void getAllByOwner_returnsItems() {
        server.expect(requestTo(BASE_URL + "/items"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        client.getAllByOwner(1L);

        server.verify();
    }

    @Test
    void search_passesTextParameter() {
        server.expect(requestTo(BASE_URL + "/items/search?text=drill"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        client.search("drill");

        server.verify();
    }

    @Test
    void addComment_postsComment() {
        CommentDto comment = new CommentDto();
        comment.setText("Great tool");

        server.expect(requestTo(BASE_URL + "/items/1/comment"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        client.addComment(1L, 1L, comment);

        server.verify();
    }

    @Test
    void addComment_validationError_isPassedThrough() {
        CommentDto comment = new CommentDto();
        comment.setText("Great tool");

        server.expect(requestTo(BASE_URL + "/items/1/comment"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"User has no completed booking for this item\"}"));

        ResponseEntity<Object> response = client.addComment(1L, 1L, comment);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        server.verify();
    }
}
