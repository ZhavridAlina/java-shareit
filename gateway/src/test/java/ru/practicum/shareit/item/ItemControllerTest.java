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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
class ItemControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ItemClient itemClient;

    @Test
    void add_validItem_forwardsToClient() throws Exception {
        ItemDto request = new ItemDto();
        request.setName("Drill");
        request.setDescription("Powerful drill");
        request.setAvailable(true);
        when(itemClient.add(anyLong(), any())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(post("/items")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        verify(itemClient, times(1)).add(anyLong(), any());
    }

    @Test
    void add_blankName_returnsBadRequest() throws Exception {
        ItemDto request = new ItemDto();
        request.setName("");
        request.setDescription("Powerful drill");
        request.setAvailable(true);

        mvc.perform(post("/items")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

        verify(itemClient, times(0)).add(anyLong(), any());
    }

    @Test
    void add_missingAvailable_returnsBadRequest() throws Exception {
        ItemDto request = new ItemDto();
        request.setName("Drill");
        request.setDescription("Powerful drill");

        mvc.perform(post("/items")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

        verify(itemClient, times(0)).add(anyLong(), any());
    }

    @Test
    void addComment_blankText_returnsBadRequest() throws Exception {
        CommentDto request = new CommentDto();
        request.setText("");

        mvc.perform(post("/items/1/comment")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

        verify(itemClient, times(0)).addComment(anyLong(), anyLong(), any());
    }
}
