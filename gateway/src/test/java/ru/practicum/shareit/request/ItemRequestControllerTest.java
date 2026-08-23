package ru.practicum.shareit.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemRequestController.class)
class ItemRequestControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ItemRequestClient itemRequestClient;

    @Test
    void add_validRequest_forwardsToClient() throws Exception {
        ItemRequestDto request = new ItemRequestDto();
        request.setDescription("Need a drill");
        when(itemRequestClient.add(anyLong(), any())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(post("/requests")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        verify(itemRequestClient, times(1)).add(anyLong(), any());
    }

    @Test
    void add_blankDescription_returnsBadRequest() throws Exception {
        ItemRequestDto request = new ItemRequestDto();
        request.setDescription("");

        mvc.perform(post("/requests")
                .header("X-Sharer-User-Id", 1L)
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

        verify(itemRequestClient, times(0)).add(anyLong(), any());
    }

    @Test
    void getOwn_forwardsToClient() throws Exception {
        when(itemRequestClient.getOwn(anyLong())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(get("/requests").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk());

        verify(itemRequestClient, times(1)).getOwn(1L);
    }

    @Test
    void getAll_forwardsToClient() throws Exception {
        when(itemRequestClient.getAll(anyLong())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(get("/requests/all").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk());

        verify(itemRequestClient, times(1)).getAll(1L);
    }

    @Test
    void getById_forwardsToClient() throws Exception {
        when(itemRequestClient.getById(anyLong(), anyLong())).thenReturn(ResponseEntity.ok().build());

        mvc.perform(get("/requests/1").header("X-Sharer-User-Id", 1L))
            .andExpect(status().isOk());

        verify(itemRequestClient, times(1)).getById(1L, 1L);
    }
}
