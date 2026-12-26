package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.hust.bluemoon.ThuPhiTest.khoanThu;
import static vn.edu.hust.bluemoon.ThuPhiTest.thang;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhPhaiThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.ThangNam;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;

@SpringBootTest
@Transactional
@VoiQuyenQuanTri
class XemTruocKyDaLapTest {
    @Autowired CanHoService canHo;
    @Autowired HoService ho;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThu;

    @Test
    void tongDuKienPhaiKhopSoSauLapLaiKhiDienTichThayDoi() {
        var can = canHo.tao(CuDanTest.canHo("A1203", "75.5"));
        ho.tao(CuDanTest.ho("H001", can.getId(), "Nguyễn Văn An"));
        var phi = khoanThuService.tao(khoanThu("PDV", LoaiKhoanThu.BAT_BUOC,
                CachTinh.THEO_DIEN_TICH, "7.000"), "canbothu");
        var ky = kyThu.lapKy(phi.getId(), thang(12, 2026), "canbothu").kyThu();
        canHo.capNhat(can.getId(), CuDanTest.canHo("A1203", "80"));

        var truoc = kyThu.xemTruoc(phi.getId(), new ThangNam(12, 2026));
        kyThu.lapLai(ky.getId());
        var so = kyThu.dsPhaiThu(ky.getId());
        assertThat(so).hasSize(1);
        assertThat(so.getFirst().getSoPhaiThu()).isEqualByComparingTo("528500");
        assertThat(truoc.daLap()).isTrue();
        assertThat(truoc.tongDuKien()).isEqualByComparingTo(so.getFirst().getSoPhaiThu());
    }
    @Test
    void giuMienGiamBoSungHoMoiVaKhongDuBaoThemSauChot() {
        var can = canHo.tao(CuDanTest.canHo("A1203", "75.5"));
        ho.tao(CuDanTest.ho("H001", can.getId(), "Nguyễn Văn An"));
        var phi = khoanThuService.tao(khoanThu("VS", LoaiKhoanThu.BAT_BUOC,
                CachTinh.THEO_HO, "30.000"), "canbothu");
        var ky = kyThu.lapKy(phi.getId(), thang(12, 2026), "canbothu").kyThu();
        var cu = kyThu.dsPhaiThu(ky.getId()).getFirst();
        kyThu.dieuChinhPhaiThu(cu.getId(), new DieuChinhPhaiThuForm("0", "Miễn toàn bộ", cu.getPhienBan()));
        ho.tao(CuDanTest.ho("H002", canHo.tao(CuDanTest.canHo("A1204", "80")).getId(), "Bùi An"));
        var thang = new ThangNam(12, 2026);
        var mo = kyThu.xemTruoc(phi.getId(), thang);
        assertThat(mo.tongDuKien()).isEqualByComparingTo("30000");
        assertThat(mo.soHoLapDuoc()).isEqualTo(2);
        kyThu.chotKy(ky.getId(), "canbothu");
        var chot = kyThu.xemTruoc(phi.getId(), thang);
        assertThat(chot.tongDuKien()).isEqualByComparingTo("0");
        assertThat(chot.soHoLapDuoc()).isEqualTo(1);
    }
}
