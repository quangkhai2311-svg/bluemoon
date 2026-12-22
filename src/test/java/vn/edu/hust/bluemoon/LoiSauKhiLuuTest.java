package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.hust.bluemoon.api.live.LiveEventBus;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;

/** Lỗi ở bước sau COMMIT không được báo thành lỗi lưu, nếu không người dùng sẽ nhập lại. */
@SpringBootTest
@AutoConfigureMockMvc
class LoiSauKhiLuuTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean LiveEventBus bus;

    @AfterEach
    void don() {
        jdbc.update("delete from can_ho where ma_can_ho = 'SAULUU1'");
    }

    @Test
    void khongGuiDuocThongBaoCapNhatThiVanBaoLuuThanhCong() throws Exception {
        doThrow(new RedisConnectionFailureException("mất Redis")).when(bus).phatTan(any());
        var quyen = QuyenChuoi.moRongAuthorities(QuyenChuoi.TOAN_QUYEN).stream().map(SimpleGrantedAuthority::new).toList();
        mvc.perform(post("/api/can-ho").with(user("admin").authorities(quyen)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maCanHo\":\"SAULUU1\",\"tang\":\"3\",\"dienTich\":\"50\"}"))
                .andExpect(status().isCreated());
        verify(bus).phatTan(any());
        assertThat(jdbc.queryForObject("select count(*) from can_ho where ma_can_ho = 'SAULUU1'", Integer.class)).isEqualTo(1);
    }
}
