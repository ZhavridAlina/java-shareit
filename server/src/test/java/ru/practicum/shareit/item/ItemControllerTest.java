package ru.practicum.shareit.item;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;

import java.util.List;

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
    private MockMvc mockMvc;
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
        when(itemService.add(eq(1L), any())).thenReturn(itemDto(1L, "Drill"));

        mockMvc.perform(post("/items")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(itemDto(null, "Drill"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.name").value("Drill"));
    }

    @Test
    void update_returnsUpdatedItem() throws Exception {
        when(itemService.update(eq(1L), eq(1L), any())).thenReturn(itemDto(1L, "Drill Pro"));

        mockMvc.perform(patch("/items/1")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(itemDto(null, "Drill Pro"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Drill Pro"));
    }

    @Test
    void getById_returnsItemWithBookings() throws Exception {
        ItemWithBookingsDto dto = new ItemWithBookingsDto();
        dto.setId(1L);
        dto.setName("Drill");
        when(itemService.getById(1L, 1L)).thenReturn(dto);

        mockMvc.perform(get("/items/1").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Drill"));
    }

    @Test
    void getAllByOwner_returnsList() throws Exception {
        ItemWithBookingsDto dto = new ItemWithBookingsDto();
        dto.setId(1L);
        dto.setName("Drill");
        when(itemService.getAllByOwner(1L)).thenReturn(List.of(dto));

        mockMvc.perform(get("/items").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void search_returnsMatchingItems() throws Exception {
        when(itemService.search("drill")).thenReturn(List.of(itemDto(1L, "Drill")));

        mockMvc.perform(get("/items/search").param("text", "drill"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("Drill"));
    }

    @Test
    void addComment_returnsCreatedComment() throws Exception {
        CommentDto request = new CommentDto();
        request.setText("Great!");
        CommentDto response = new CommentDto();
        response.setId(1L);
        response.setText("Great!");
        response.setAuthorName("Alice");
        when(itemService.addComment(eq(1L), eq(1L), any())).thenReturn(response);

        mockMvc.perform(post("/items/1/comment")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authorName").value("Alice"));
    }
}
