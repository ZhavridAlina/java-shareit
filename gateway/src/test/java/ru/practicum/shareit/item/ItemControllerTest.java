package ru.practicum.shareit.item;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
class ItemControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockBean
    private ItemClient itemClient;

    private ItemDto itemDto(String name, Boolean available) {
        ItemDto dto = new ItemDto();
        dto.setName(name);
        dto.setDescription(name + " description");
        dto.setAvailable(available);
        return dto;
    }

    @Test
    void add_validItem_forwardsToClient() throws Exception {
        when(itemClient.add(eq(1L), any())).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(post("/items")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(itemDto("Drill", true))))
            .andExpect(status().isOk());

        verify(itemClient).add(eq(1L), any());
    }

    @Test
    void add_blankName_rejectedWithoutCallingClient() throws Exception {
        mockMvc.perform(post("/items")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(itemDto("", true))))
            .andExpect(status().isBadRequest());

        verify(itemClient, never()).add(any(), any());
    }

    @Test
    void add_missingAvailable_rejectedWithoutCallingClient() throws Exception {
        mockMvc.perform(post("/items")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(itemDto("Drill", null))))
            .andExpect(status().isBadRequest());

        verify(itemClient, never()).add(any(), any());
    }

    @Test
    void addComment_blankText_rejectedWithoutCallingClient() throws Exception {
        CommentDto comment = new CommentDto();
        comment.setText("  ");

        mockMvc.perform(post("/items/1/comment")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(comment)))
            .andExpect(status().isBadRequest());

        verify(itemClient, never()).addComment(any(), any(), any());
    }

    @Test
    void search_forwardsToClient() throws Exception {
        when(itemClient.search("drill")).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(get("/items/search").param("text", "drill"))
            .andExpect(status().isOk());
    }

    @Test
    void update_forwardsToClient() throws Exception {
        when(itemClient.update(eq(1L), eq(1L), any())).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(patch("/items/1")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(itemDto("Drill Pro", true))))
            .andExpect(status().isOk());

        verify(itemClient).update(eq(1L), eq(1L), any());
    }

    @Test
    void getById_forwardsToClient() throws Exception {
        when(itemClient.getById(1L, 1L)).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(get("/items/1").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk());

        verify(itemClient).getById(1L, 1L);
    }

    @Test
    void getAllByOwner_forwardsToClient() throws Exception {
        when(itemClient.getAllByOwner(1L)).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(get("/items").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk());

        verify(itemClient).getAllByOwner(1L);
    }

    @Test
    void addComment_validText_forwardsToClient() throws Exception {
        CommentDto comment = new CommentDto();
        comment.setText("Great!");
        when(itemClient.addComment(eq(1L), eq(1L), any())).thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(post("/items/1/comment")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(comment)))
            .andExpect(status().isOk());

        verify(itemClient).addComment(eq(1L), eq(1L), any());
    }
}
