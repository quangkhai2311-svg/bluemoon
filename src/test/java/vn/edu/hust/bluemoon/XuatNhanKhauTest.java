package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.TraCuuService;

/** Xuất nhân khẩu nhiều lô phải là ảnh chụp tại một thời điểm. Không @Transactional để luồng sửa có giao dịch riêng. */
@SpringBootTest
@VoiQuyenQuanTri
class XuatNhanKhauTest {

    private static final int SO_NGUOI = 401;

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired TraCuuService traCuuService;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void chuanBi() {
        don();
        var can = canHoService.tao(CuDanTest.canHo("XK1", "80"));
        Long hoId = hoService.tao(CuDanTest.ho("HXK1", can.getId(), "Chủ Hộ")).getId();
        var ds = new ArrayList<Object[]>();
        for (int i = 1; i <= SO_NGUOI; i++) ds.add(new Object[]{"XK" + i, hoId, "Tên cũ", LocalDate.of(2000, 1, 1)});
        jdbc.batchUpdate("""
                insert into nhan_khau (ma_nhan_khau, ho_id, ho_ten, ngay_sinh, gioi_tinh, trang_thai)
                values (?, ?, ?, ?, 'NAM', 'DANG_O')
                """, ds);
    }

    @AfterEach
    void don() {
        for (String bang : List.of("nhan_khau", "ho", "can_ho")) jdbc.update("delete from " + bang);
    }

    @Test
    void nguoiKhacSuaGiuaHaiLoThiTepVanLaMotThoiDiem() {
        var daNhan = new ArrayList<TraCuuNhanKhauDto>();
        traCuuService.duyet(null, null, null, null, d -> {
            if (daNhan.isEmpty()) {
                CompletableFuture.runAsync(() -> jdbc.update("update nhan_khau set ho_ten = 'Tên mới'"))
                        .orTimeout(5, TimeUnit.SECONDS).join();
            }
            daNhan.add(d);
        });
        assertThat(daNhan).hasSize(SO_NGUOI).allMatch(d -> d.hoTen().equals("Tên cũ"));
        assertThat(new HashSet<>(daNhan.stream().map(TraCuuNhanKhauDto::id).toList())).hasSize(SO_NGUOI);
        assertThat(jdbc.queryForObject("select count(*) from nhan_khau where ho_ten = 'Tên mới'", Integer.class))
                .isEqualTo(SO_NGUOI);
    }
}
