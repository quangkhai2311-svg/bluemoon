package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;

/** V8: kể cả khi sửa thẳng CSDL, bỏ qua mọi kiểm tra của Java, số đã thu vẫn không thể sai. */
@SpringBootTest
@Transactional
@VoiQuyenQuanTri
class RangBuocSoDaThuTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired JdbcTemplate jdbc;

    private Long id;

    @BeforeEach
    void lapKhoan() {
        var can = canHoService.tao(CuDanTest.canHo("RB101", "80"));
        hoService.tao(CuDanTest.ho("HRB1", can.getId(), "Chủ Hộ Một"));
        var khoan = khoanThuService.tao(
                ThuPhiTest.khoanThu("RB_DV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "500.000"), "admin");
        Long kyId = kyThuService.lapKy(khoan.getId(), ThuPhiTest.thang(9, 2026), "admin").kyThu().getId();
        id = kyThuService.dsPhaiThu(kyId).getFirst().getId();
    }

    private void suaThang(String cot) {
        jdbc.update("update khoan_phai_thu set " + cot + " where id = ?", id);
    }

    @Test
    void nhanTuKhongDenDuSoPhaiThu() {
        suaThang("so_da_thu = 500000");
        suaThang("so_da_thu = 0");
        assertThat(jdbc.queryForObject("select so_da_thu from khoan_phai_thu where id = ?", Long.class, id)).isZero();
    }

    @Test
    void chanSoDaThuAm() {
        biChan("so_da_thu = -1");
    }

    @Test
    void chanThuVuotSoPhaiThu() {
        biChan("so_da_thu = 500001");
    }

    @Test
    void chanTienTrenKhoanChuaLapDuoc() {
        biChan("so_phai_thu = null, so_da_thu = 1");
    }

    private void biChan(String cot) {
        assertThatThrownBy(() -> suaThang(cot)).isInstanceOf(DataAccessException.class)
                .hasMessageContainingAll("ck_phai_thu_so_da_thu");
    }
}
