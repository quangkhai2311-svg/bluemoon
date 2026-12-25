package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.CongNoService;
import vn.edu.hust.bluemoon.thuphi.service.DongGopService;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;
import vn.edu.hust.bluemoon.thuphi.service.ThongKeService;

/** Kiểm thử theo AC của US-014 (lọc hộ còn thiếu theo kỳ) và US-015 (thống kê thực thu). */
@SpringBootTest
@Transactional
@VoiQuyenQuanTri
class CongNoThongKeTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired DongGopService dongGopService;
    @Autowired CongNoService congNoService;
    @Autowired ThongKeService thongKeService;
    @Autowired JdbcTemplate jdbc;

    static final LocalDate HOM_NAY = LocalDate.now();
    static final String HN = HOM_NAY.toString();

    KhoanThu pdv;
    KyThu ky;

    Ho taoHo(String maCanHo, String maHo, String dienTich) {
        return hoService.tao(CuDanTest.ho(maHo, canHoService.tao(CuDanTest.canHo(maCanHo, dienTich)).getId(), "Chủ hộ " + maHo));
    }

    KhoanPhaiThu phaiThu(KyThu k, String maHo) {
        return kyThuService.dsPhaiThu(k.getId()).stream().filter(p -> p.getHo().getMaHo().equals(maHo)).findFirst().orElseThrow();
    }

    LanNop nop(KyThu k, String maHo, String soTien) {
        return nopTienService.ghi(ThuPhiTest.nop(phaiThu(k, maHo), soTien), "thuquy").lanNop();
    }

    @BeforeEach
    void chuanBi() {
        taoHo("A1203", "H001", "75.5");
        taoHo("A1204", "H002", "60");
        taoHo("A1205", "H003", "80");
        pdv = khoanThuService.tao(ThuPhiTest.khoanThu("PDV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "canbothu");
        ky = kyThuService.lapKy(pdv.getId(), ThuPhiTest.thang(12, 2026), "canbothu").kyThu();
        nop(ky, "H001", "200.000");
        nop(ky, "H002", "420.000");
    }

    @Nested
    class US014_LocHoConThieu {

        @Test
        void AC1_hoNopMotPhanHienVoiSoConThieuDung() {
            CongNoService.KetQuaCongNo kq = congNoService.locConThieu(12, 2026, null);
            PhaiThuDto h001 = kq.ds().stream().filter(p -> p.maHo().equals("H001")).findFirst().orElseThrow();
            assertThat(h001.soPhaiThu()).isEqualByComparingTo("528500");
            assertThat(h001.soDaThu()).isEqualByComparingTo("200000");
            assertThat(h001.soConThieu()).isEqualByComparingTo("328500");
            assertThat(kq.ds()).extracting(PhaiThuDto::maHo).containsExactly("H001", "H003");
            assertThat(kq.tongConThieu()).isEqualByComparingTo("888500");
            assertThat(kq.soHo()).isEqualTo(2);
        }

        @Test
        void AC2_hoDaNopDuKhongHien() {
            assertThat(congNoService.locConThieu(12, 2026, null).ds()).extracting(PhaiThuDto::maHo)
                    .doesNotContain("H002");
        }

        @Test
        void AC3_khongHoNaoThieuThiDanhSachRong() {
            nop(ky, "H001", "328.500");
            nop(ky, "H003", "560.000");
            CongNoService.KetQuaCongNo kq = congNoService.locConThieu(12, 2026, null);
            assertThat(kq.ds()).isEmpty();
            assertThat(kq.coKy()).isTrue();
        }

        @Test
        void locTheoKhoanThu() {
            KhoanThu pvs = khoanThuService.tao(ThuPhiTest.khoanThu("PVS", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "30.000"), "canbothu");
            kyThuService.lapKy(pvs.getId(), ThuPhiTest.thang(12, 2026), "canbothu");
            assertThat(congNoService.locConThieu(12, 2026, null).ds()).hasSize(5);
            assertThat(congNoService.locConThieu(12, 2026, pvs.getId()).ds())
                    .allMatch(p -> p.maKhoanThu().equals("PVS")).hasSize(3);
            assertThat(congNoService.locConThieu(12, 2026, pdv.getId()).ds()).hasSize(2);
        }

        @Test
        void thangChuaLapKyThiCoKyLaFalse() {
            CongNoService.KetQuaCongNo kq = congNoService.locConThieu(11, 2026, null);
            assertThat(kq.ds()).isEmpty();
            assertThat(kq.coKy()).isFalse();
        }
    }

    @Nested
    class US015_ThongKeThucThu {

        @Test
        void AC1_tongThucThuBangTongCacGiaoDichTrongKhoang() {
            ThongKeService.KetQuaThongKe kq = thongKeService.thongKe(HN, HN);
            assertThat(kq.batBuoc()).hasSize(1);
            assertThat(kq.batBuoc().getFirst().soGiaoDich()).isEqualTo(2);
            assertThat(kq.tongBatBuoc()).isEqualByComparingTo("620000");
            assertThat(kq.tongCong()).isEqualByComparingTo("620000");
        }

        @Test
        void AC2_giaoDichNgoaiKhoangKhongCong() {
            LanNop truoc = nop(ky, "H003", "60.000");
            jdbc.update("update lan_nop set thoi_diem = ? where id = ?",
                    java.sql.Timestamp.valueOf(HOM_NAY.minusDays(40).atTime(23, 59, 59)), truoc.getId());
            assertThat(thongKeService.thongKe(HN, HN).tongBatBuoc()).isEqualByComparingTo("620000");
            String ngayDo = HOM_NAY.minusDays(40).toString();
            assertThat(thongKeService.thongKe(ngayDo, ngayDo).tongBatBuoc()).isEqualByComparingTo("60000");
            assertThat(thongKeService.thongKe(ngayDo, HN).tongBatBuoc()).isEqualByComparingTo("680000");
            assertThat(thongKeService.thongKe(HOM_NAY.minusDays(39).toString(), HN).tongBatBuoc()).isEqualByComparingTo("620000");
        }

        @Test
        void AC3_tachRiengPhiBatBuocVaDongGopTuNguyen() {
            KhoanThu qkh = khoanThuService.tao(ThuPhiTest.khoanThu("QKH", LoaiKhoanThu.TU_NGUYEN, null, null), "canbothu");
            DotDongGopForm df = new DotDongGopForm();
            df.setTenDot("Khuyến học");
            df.setNgayBatDau(HOM_NAY.minusDays(1).toString());
            df.setNgayKetThuc(HOM_NAY.plusDays(10).toString());
            DotDongGop dot = khoanThuService.moDot(qkh.getId(), df, "canbothu");
            Ho h003 = hoService.danhSach().stream().filter(x -> x.getMaHo().equals("H003")).findFirst().orElseThrow();
            dongGopService.ghi(DongGopTest.dongGop(dot, h003, "150.000"), "thuquy");

            ThongKeService.KetQuaThongKe kq = thongKeService.thongKe(HN, HN);
            assertThat(kq.batBuoc()).extracting(DongThongKe::maKhoanThu).containsExactly("PDV");
            assertThat(kq.tuNguyen()).extracting(DongThongKe::maKhoanThu).containsExactly("QKH");
            assertThat(kq.tongBatBuoc()).isEqualByComparingTo("620000");
            assertThat(kq.tongTuNguyen()).isEqualByComparingTo("150000");
            assertThat(kq.tongCong()).isEqualByComparingTo("770000");
            assertThat(kq.soGiaoDich()).isEqualTo(3);
        }

        @Test
        void denNgayTruocTuNgayHoacNgaySaiThiTuChoi() {
            assertThat(DongGopTest.loiCua(() -> thongKeService.thongKe("2026-12-10", "2026-12-01"), "denNgay"))
                    .isEqualTo("Đến ngày phải từ ngày bắt đầu trở đi");
            assertThat(DongGopTest.loiCua(() -> thongKeService.thongKe("2026-02-30", HN), "tuNgay")).isEqualTo("Ngày không tồn tại");
        }
    }
}
