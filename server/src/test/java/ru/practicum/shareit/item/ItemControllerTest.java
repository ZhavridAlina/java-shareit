package ru.practicum.shareit.item;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;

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

@WebMvcTest(ItemController.class)
class ItemControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ItemService itemService;

    private ItemDto itemDto(Long id, String name) {
        ItemDto dto = new ItemDto();
        dto.setId(id);
        dto.setName(name);
        dto.setDescription(name + " description");
        dto.setAvailable(true);
        return dto;
    }

    @Test
    void add_returnsCreatedItem() throws Exception {
        ItemDto request = itemDto(null, "Drill");
        when(itemService.add(eq(1L), any())).thenReturn(itemDto(1L, "Drill"));

        mvc.perform(post("/items")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)))
            .andExpect(jsonPath("$.name", is("Drill")));
    }

    @Test
    void add_unknownOwner_returnsNotFound() throws Exception {
        ItemDto request = itemDto(null, "Drill");
        when(itemService.add(eq(999L), any())).thenThrow(new NotFoundException("User not found: 999"));

        mvc.perform(post("/items")
                .header("X-Sharer-User-Id", 999L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound());
    }

    @Test
    void update_returnsUpdatedItem() throws Exception {
        ItemDto request = new ItemDto();
        request.setName("Hammer");
        when(itemService.update(eq(1L), eq(1L), any())).thenReturn(itemDto(1L, "Hammer"));

        mvc.perform(patch("/items/1")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name", is("Hammer")));
    }

    @Test
    void getById_returnsItem() throws Exception {
        ItemWithBookingsDto dto = new ItemWithBookingsDto();
        dto.setId(1L);
        dto.setName("Drill");
        when(itemService.getById(1L, 1L)).thenReturn(dto);

        mvc.perform(get("/items/1").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)));
    }

    @Test
    void getAllByOwner_returnsItems() throws Exception {
        ItemWithBookingsDto dto = new ItemWithBookingsDto();
        dto.setId(1L);
        dto.setName("Drill");
        when(itemService.getAllByOwner(1L)).thenReturn(List.of(dto));

        mvc.perform(get("/items").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id", is(1)));
    }

    @Test
    void search_returnsMatchingItems() throws Exception {
        when(itemService.search("drill")).thenReturn(List.of(itemDto(1L, "Drill")));

        mvc.perform(get("/items/search").param("text", "drill"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name", is("Drill")));
    }

    @Test
    void addComment_returnsCreatedComment() throws Exception {
        CommentDto request = new CommentDto();
        request.setText("Great tool");
        CommentDto response = new CommentDto();
        response.setId(1L);
        response.setText("Great tool");
        response.setAuthorName("Booker");
        when(itemService.addComment(eq(1L), eq(1L), any())).thenReturn(response);

        mvc.perform(post("/items/1/comment")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authorName", is("Booker")));
    }

    @Test
    void addComment_withoutCompletedBooking_returnsBadRequest() throws Exception {
        CommentDto request = new CommentDto();
        request.setText("Great tool");
        when(itemService.addComment(eq(1L), eq(1L), any()))
            .thenThrow(new ValidationException("User has no completed booking for this item"));

        mvc.perform(post("/items/1/comment")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }
}
