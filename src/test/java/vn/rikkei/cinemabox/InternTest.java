package vn.rikkei.cinemabox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class InternTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String readCleanSql(String relativePath) throws Exception {
        String content = Files.readString(Path.of(relativePath));
        StringBuilder sb = new StringBuilder();
        for (String line : content.lines().toList()) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--") && !trimmed.isEmpty()) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString().trim();
    }

    @Test
    void testI1PhimHanhDong() throws Exception {
        String sql = readCleanSql("sql/intern/i1_phim_hanh_dong.sql");
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        assertTrue(rows.size() >= 4);

        // Kiểm tra đúng tên cột: title, release_date
        Map<String, Object> first = rows.get(0);
        assertTrue(first.containsKey("TITLE") || first.containsKey("title"));
        assertTrue(first.containsKey("RELEASE_DATE") || first.containsKey("release_date"));

        // Kiểm tra thứ tự: release_date DESC
        // 'Cuộc Đua Cuối Cùng' (2026-12-01) phải đứng trước 'Biệt Đội Sấm Sét' (2026-11-14)
        String firstTitle = String.valueOf(first.get("TITLE") != null ? first.get("TITLE") : first.get("title"));
        assertEquals("Cuộc Đua Cuối Cùng", firstTitle);
    }

    @Test
    void testI2SuatChieu0512() throws Exception {
        String sql = readCleanSql("sql/intern/i2_suat_chieu_05_12.sql");
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        assertEquals(6, rows.size());

        // Kiểm tra cột: title, room_name, start_time, available_seats
        Map<String, Object> first = rows.get(0);
        assertTrue(first.containsKey("ROOM_NAME") || first.containsKey("room_name"));
        assertTrue(first.containsKey("AVAILABLE_SEATS") || first.containsKey("available_seats"));

        // Tất cả phải >= 20 ghế
        for (Map<String, Object> row : rows) {
            Object seatsObj = row.get("AVAILABLE_SEATS") != null ? row.get("AVAILABLE_SEATS") : row.get("available_seats");
            int seats = ((Number) seatsObj).intValue();
            assertTrue(seats >= 20);
        }
    }

    @Test
    void testI3VeCuaKhach() throws Exception {
        String sql = readCleanSql("sql/intern/i3_ve_cua_khach.sql");
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        assertEquals(3, rows.size());

        // Cột: booking_id, title, start_time, quantity, total_amount
        Map<String, Object> first = rows.get(0);
        assertTrue(first.containsKey("BOOKING_ID") || first.containsKey("booking_id"));
        assertTrue(first.containsKey("QUANTITY") || first.containsKey("quantity"));
        assertTrue(first.containsKey("TOTAL_AMOUNT") || first.containsKey("total_amount"));
    }

    @Test
    void testShowtimeApiGetById() throws Exception {
        mvc.perform(get("/api/showtimes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.movieTitle").value("Biệt Đội Sấm Sét"))
                .andExpect(jsonPath("$.roomName").value("Phòng IMAX"))
                .andExpect(jsonPath("$.startTime").value("2026-12-04T19:00:00"))
                .andExpect(jsonPath("$.price").value(120000))
                .andExpect(jsonPath("$.availableSeats").value(35));
    }

    @Test
    void testShowtimeApiNotFound() throws Exception {
        mvc.perform(get("/api/showtimes/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/showtimes/9999"));
    }
}
