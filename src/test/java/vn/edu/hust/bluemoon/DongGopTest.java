package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.*;
import vn.edu.hust.bluemoon.thuphi.*;

/** Kiểm thử theo AC của US-012 (ghi đóng góp tự nguyện). */
@SpringBootTest
@Transactional
@VoiQuyenQuanTri
class DongGopTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired DongGopService dongGopService;
    @Autowired DongGopRepository dongGopRepo;
    @Autowired CongNoService congNoService;
    @Autowired DbGateway db;
    @Autowired JdbcTemplate jdbc;

    static final LocalDate HOM_NAY = LocalDate.now();

    Ho h001, h002;
    KhoanThu quyKhuyenHoc;

    @BeforeEach
    void chuanBi() {
        h001 = hoService.tao(CuDanTest.ho("H001", canHoService.tao(CuDanTest.canHo("A1203", "75.5")).getId(), "Nguyễn Văn An"));
        h002 = hoService.tao(CuDanTest.ho("H002", canHoService.tao(CuDanTest.canHo("A1204", "60")).getId(), "Trần Văn Bình"));
        quyKhuyenHoc = khoanThuService.tao(ThuPhiTest.khoanThu("QKH", LoaiKhoanThu.TU_NGUYEN, null, null), "canbothu");
    }

    DotDongGop moDot(LocalDate tu, LocalDate den) {
        DotDongGopForm f = new DotDongGopForm();
        f.setTenDot("Khuyến học " + tu);
        f.setNgayBatDau(tu.toString());
        f.setNgayKetThuc(den.toString());
        return khoanThuService.moDot(quyKhuyenHoc.getId(), f, "canbothu");
    }

    DotDongGop dotDangMo() {
        return moDot(HOM_NAY.minusDays(3), HOM_NAY.plusDays(20));
    }

    static DongGopForm dongGop(DotDongGop dot, Ho ho, String soTien) {
        DongGopForm f = new DongGopForm();
        f.setDotId(dot.getId());
        f.setHoId(ho == null ? null : ho.getId());
        f.setMaPhien(UUID.randomUUID().toString());
        f.setSoTien(soTien);
        f.setNguoiDong("Nguyễn Văn An");
        return f;
    }

    static String loiCua(Runnable r, String truong) {
        try {
            r.run();
        } catch (NghiepVuException e) {
            return e.getLoi().get(truong);
        }
        throw new AssertionError("Không bị từ chối");
    }

    @Nested
    class US012_DongGop {

        @Test
        void AC1_dotDangMoThiLuuTheoHoVaDot() {
            DotDongGop dot = dotDangMo();
            KetQuaDongGop kq = dongGopService.ghi(dongGop(dot, h001, "200.000"), "thuquy");
            assertThat(kq.ghiTrung()).isFalse();
            DongGopDto d = db.doc(BangDb.DONG_GOP, () -> dongGopRepo.layDto(kq.dongGop().getId())).orElseThrow();
            assertThat(d.maHo()).isEqualTo("H001");
            assertThat(d.chuHo()).isEqualTo("Nguyễn Văn An");
            assertThat(d.dotId()).isEqualTo(dot.getId());
            assertThat(d.soTien()).isEqualByComparingTo("200000");
            assertThat(d.nguoiThu()).isEqualTo("thuquy");
            assertThat(dongGopService.tongCuaDot(dot.getId())).isEqualByComparingTo("200000");
            assertThat(db.doc(BangDb.DONG_GOP, () -> dongGopRepo.cuaHoDto(h001.getId()))).hasSize(1);
        }

        @Test
        void AC2_hoKhongThamGiaKhongBiTinhNo() {
            DotDongGop dot = dotDangMo();
            dongGopService.ghi(dongGop(dot, h001, "200.000"), "thuquy");
            // đóng góp không tạo khoản phải thu cho bất kỳ hộ nào
            assertThat(jdbc.queryForObject("select count(*) from khoan_phai_thu", Long.class)).isZero();
            assertThat(kyThuService.phaiThuCuaHo(h002.getId())).isEmpty();
            assertThat(db.doc(BangDb.DONG_GOP, () -> dongGopRepo.cuaHoDto(h002.getId()))).isEmpty();
            CongNoService.KetQuaCongNo kq = congNoService.locConThieu(HOM_NAY.getMonthValue(), HOM_NAY.getYear(), null);
            assertThat(kq.ds()).isEmpty();
            assertThat(kq.tongConThieu()).isEqualByComparingTo("0");
        }

        @Test
        void AC3_soTienKhongDuongHoacKhongPhaiSoThiTuChoi() {
            DotDongGop dot = dotDangMo();
            for (String so : new String[]{"0", "-50.000", "abc", "7.5", ""}) {
                assertThat(loiCua(() -> dongGopService.ghi(dongGop(dot, h001, so), "thuquy"), "soTien")).as(so).isNotNull();
            }
            assertThat(loiCua(() -> dongGopService.ghi(dongGop(dot, h001, "-50.000"), "thuquy"), "soTien"))
                    .isEqualTo("Số tiền phải lớn hơn 0");
            assertThat(dongGopRepo.count()).isZero();
        }

        @Test
        void AC4_dotDaKetThucThiTuChoi() {
            DotDongGop daKetThuc = moDot(HOM_NAY.minusDays(30), HOM_NAY.minusDays(1));
            assertThat(loiCua(() -> dongGopService.ghi(dongGop(daKetThuc, h001, "100.000"), "thuquy"), "soTien"))
                    .startsWith("Đợt đã kết thúc");
            assertThat(dongGopRepo.count()).isZero();
        }

        @Test
        void dotChuaBatDauCungTuChoi() {
            DotDongGop chuaMo = moDot(HOM_NAY.plusDays(1), HOM_NAY.plusDays(10));
            assertThat(loiCua(() -> dongGopService.ghi(dongGop(chuaMo, h001, "100.000"), "thuquy"), "soTien"))
                    .startsWith("Đợt bắt đầu nhận đóng góp từ ngày");
            assertThat(dongGopRepo.count()).isZero();
        }

        @Test
        void ngayCuoiCuaDotVanNhan() {
            DotDongGop dot = moDot(HOM_NAY.minusDays(5), HOM_NAY);
            dongGopService.ghi(dongGop(dot, h001, "100.000"), "thuquy");
            assertThat(dongGopRepo.count()).isEqualTo(1);
        }

        @Test
        void chuaChonHoThiTuChoi() {
            DotDongGop dot = dotDangMo();
            assertThat(loiCua(() -> dongGopService.ghi(dongGop(dot, null, "100.000"), "thuquy"), "hoId")).isEqualTo("Chưa chọn hộ");
        }

        @Test
        void luuLaiCungFormKhongGhiThem() {
            DotDongGop dot = dotDangMo();
            DongGopForm f = dongGop(dot, h001, "100.000");
            assertThat(dongGopService.ghi(f, "thuquy").ghiTrung()).isFalse();
            assertThat(dongGopService.ghi(f, "thuquy").ghiTrung()).isTrue();
            assertThat(dongGopRepo.count()).isEqualTo(1);
            // hai lần đóng góp khác nhau cùng số tiền đều được ghi
            dongGopService.ghi(dongGop(dot, h001, "100.000"), "thuquy");
            assertThat(dongGopRepo.count()).isEqualTo(2);
        }

        @Test
        void dotKhongTonTaiThiBaoKhongTimThay() {
            assertThatThrownBy(() -> dongGopService.layDot(999_999L)).hasMessage("Không tìm thấy đợt đóng góp");
        }
    }
}
