package ru.practicum.shareit.booking.dto;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class BookingDtoJsonTest {

    @Autowired
    private JacksonTester<BookingDto> json;

    @Test
    void serialize_writesLocalDateTimeAsIsoString() throws Exception {
        BookingDto dto = new BookingDto();
        dto.setItemId(1L);
        dto.setStart(LocalDateTime.of(2026, 1, 2, 10, 30));
        dto.setEnd(LocalDateTime.of(2026, 1, 3, 10, 30));

        var result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.itemId").isEqualTo(1);
        assertThat(result).extractingJsonPathStringValue("$.start").isEqualTo("2026-01-02T10:30:00");
        assertThat(result).extractingJsonPathStringValue("$.end").isEqualTo("2026-01-03T10:30:00");
    }

    @Test
    void deserialize_parsesIsoStringIntoLocalDateTime() throws Exception {
        String content = "{\"itemId\":1,\"start\":\"2026-01-02T10:30:00\",\"end\":\"2026-01-03T10:30:00\"}";

        BookingDto dto = json.parse(content).getObject();

        assertThat(dto.getItemId()).isEqualTo(1L);
        assertThat(dto.getStart()).isEqualTo(LocalDateTime.of(2026, 1, 2, 10, 30));
        assertThat(dto.getEnd()).isEqualTo(LocalDateTime.of(2026, 1, 3, 10, 30));
    }
}
