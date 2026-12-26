package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import java.util.List;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.CanHoDto;
import vn.edu.hust.bluemoon.cudan.dto.CanHoForm;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.GioiTinh;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiBienDong;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.service.BienDongHoService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;

/** Kiểm thử theo tiêu chí chấp nhận (AC) của US-001 … US-006. US-001 AC3 phần kỳ thu nằm ở ThuPhiTest. */
@SpringBootTest
@Transactional
@VoiQuyenQuanTri
public class CuDanTest {

    /** Thêm nhân khẩu ghi ngày hôm nay, nên các biến động sau đó trong test cũng dùng ngày hôm nay. */
    static final String HOM_NAY = LocalDate.now().toString();

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired TamTruService tamTruService;
    @Autowired BienDongHoService bienDongHoService;

    public static CanHoForm canHo(String ma, String dienTich) {
        CanHoForm f = new CanHoForm();
        f.setMaCanHo(ma);
        f.setTang(12);
        f.setDienTich(dienTich == null ? null : new BigDecimal(dienTich));
        return f;
    }

    public static HoForm ho(String ma, Long canHoId, String daiDien) {
        HoForm f = new HoForm();
        f.setMaHo(ma);
        f.setCanHoId(canHoId);
        f.setNguoiDaiDien(daiDien);
        return f;
    }

    static NhanKhauForm nhanKhau(String ma, String hoTen, String ngaySinh) {
        NhanKhauForm f = new NhanKhauForm();
        f.setMaNhanKhau(ma);
        f.setHoTen(hoTen);
        f.setNgaySinh(ngaySinh);
        f.setGioiTinh(GioiTinh.NAM);
        return f;
    }

    static ChuyenDiForm chuyenDi(String ngay) {
        ChuyenDiForm f = new ChuyenDiForm();
        f.setNgayChuyenDi(ngay);
        f.setNoiChuyenDen("Quận Cầu Giấy");
        return f;
    }

    Ho taoHo(String maCanHo, String maHo) {
        CanHo c = canHoService.tao(canHo(maCanHo, "75.5"));
        return hoService.tao(ho(maHo, c.getId(), "Nguyễn Văn An"));
    }

    @Nested
    class US001_CanHo {

        @Test
        void AC1_luuCanHoMoiVoiDienTichDuong() {
            CanHo c = canHoService.tao(canHo("a1203", "75.5"));
            assertThat(canHoService.danhSach()).extracting(CanHo::getMaCanHo).contains("A1203");
            assertThat(c.getDienTich()).isEqualByComparingTo("75.5");
        }

        @Test
        void AC2_tuChoiMaTrung() {
            canHoService.tao(canHo("A1203", "75.5"));
            assertThatThrownBy(() -> canHoService.tao(canHo("a1203", "60")))
                    .isInstanceOf(NghiepVuException.class)
                    .satisfies(e -> assertThat(((NghiepVuException) e).getLoi()).containsKey("maCanHo"));
        }

        @Test
        void AC2_tuChoiDienTichKhongDuong() {
            assertThatThrownBy(() -> canHoService.tao(canHo("A1204", "0"))).isInstanceOf(NghiepVuException.class);
            assertThatThrownBy(() -> canHoService.tao(canHo("A1205", "-10"))).isInstanceOf(NghiepVuException.class);
            assertThat(canHoService.danhSach()).isEmpty();
        }

        @Test
        void AC3_suaDienTich() {
            CanHo c = canHoService.tao(canHo("A1203", "75.5"));
            canHoService.capNhat(c.getId(), canHo("KHAC", "80"));
            CanHo sau = canHoService.lay(c.getId());
            assertThat(sau.getDienTich()).isEqualByComparingTo("80");
            assertThat(sau.getMaCanHo()).isEqualTo("A1203");
            // Phần "kỳ đã lập không đổi" kiểm thử ở Sprint 2 (US-009), khi có kỳ thu.
        }
    }

    @Nested
    class US002_Ho {

        @Test
        void AC1_taoHoGanCanHo() {
            Ho h = taoHo("A1203", "h001");
            assertThat(h.getMaHo()).isEqualTo("H001");
            assertThat(h.getCanHo().getMaCanHo()).isEqualTo("A1203");
            assertThat(h.getNguoiDaiDien()).isEqualTo("Nguyễn Văn An");
        }

        @Test
        void AC2_tuChoiMaHoTrung() {
            taoHo("A1203", "H001");
            CanHo c2 = canHoService.tao(canHo("A1204", "60"));
            assertThatThrownBy(() -> hoService.tao(ho("h001", c2.getId(), "Trần Thị Bình")))
                    .isInstanceOf(NghiepVuException.class)
                    .hasMessageContaining("Mã hộ đã tồn tại");
        }

        @Test
        void AC3_chiRaTungTruongThieu() {
            assertThatThrownBy(() -> hoService.tao(ho(" ", null, "")))
                    .isInstanceOf(NghiepVuException.class)
                    .satisfies(e -> assertThat(((NghiepVuException) e).getLoi())
                            .containsOnlyKeys("maHo", "canHoId", "nguoiDaiDien"));
        }

        @Test
        void tuChoiCanHoDaCoHo() {
            Ho h = taoHo("A1203", "H001");
            assertThatThrownBy(() -> hoService.tao(ho("H002", h.getCanHo().getId(), "Trần Thị Bình")))
                    .isInstanceOf(NghiepVuException.class)
                    .hasMessageContaining("đã có hộ");
        }
    }

    @Test
    void chonCanHoChiHienCanChuaCoHoVaTimTheoMa() {
        Long trong1 = canHoService.tao(canHo("TRG_1", "60")).getId();
        Long trong2 = canHoService.tao(canHo("TRGX1", "60")).getId();
        Long coHo = canHoService.tao(canHo("TRG_2", "60")).getId();
        Ho h = hoService.tao(ho("HTRG", coHo, "Nguyễn Văn A"));
        var trang = PageRequest.of(0, 100);

        assertThat(canHoService.dsTrongDto("trg", trang)).extracting(CanHoDto::id).containsExactlyInAnyOrder(trong1, trong2);
        assertThat(canHoService.dsTrongDto(" trg_ ", trang)).as("gạch dưới là chữ thường, không phải ký tự đại diện")
                .extracting(CanHoDto::id).containsExactly(trong1);
        assertThat(canHoService.dsTrongDto(null, trang)).extracting(CanHoDto::id).contains(trong1, trong2).doesNotContain(coHo);

        var f = new NgungHoatDongHoForm();
        f.setNgayDong(HOM_NAY);
        bienDongHoService.ngungHoatDongHo(h.getId(), f, "admin");
        assertThat(canHoService.dsTrongDto("TRG_2", trang)).as("hộ đã đóng thì căn trống lại").extracting(CanHoDto::id).containsExactly(coHo);
    }

    @Nested
    class US004_NhanKhau {

        @Test
        void AC1_themNhanKhauVaoHo() {
            Ho h = taoHo("A1203", "H001");
            nhanKhauService.them(h.getId(), nhanKhau("NK001", "Nguyễn Văn An", "1980-05-20"), "canbo");
            assertThat(nhanKhauService.dangO(h.getId())).extracting(NhanKhau::getHoTen).containsExactly("Nguyễn Văn An");
        }

        @Test
        void AC2_tuChoiThieuHoTen() {
            Ho h = taoHo("A1203", "H001");
            assertThatThrownBy(() -> nhanKhauService.them(h.getId(), nhanKhau("NK001", " ", "1980-05-20"), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("họ tên");
        }

        @Test
        void AC2_tuChoiNgaySinhTuongLai() {
            Ho h = taoHo("A1203", "H001");
            String mai = LocalDate.now().plusDays(1).toString();
            assertThatThrownBy(() -> nhanKhauService.them(h.getId(), nhanKhau("NK001", "Bé Na", mai), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("tương lai");
        }

        @Test
        void AC2_tuChoiNgaySinhKhongTonTai() {
            Ho h = taoHo("A1203", "H001");
            assertThatThrownBy(() -> nhanKhauService.them(h.getId(), nhanKhau("NK001", "Bé Na", "2023-02-30"), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("không tồn tại");
            assertThatThrownBy(() -> nhanKhauService.them(h.getId(), nhanKhau("NK001", "Bé Na", "31/04/2020"), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("không tồn tại");
        }

        @Test
        void AC3_tuChoiMaNhanKhauTrung() {
            Ho h = taoHo("A1203", "H001");
            nhanKhauService.them(h.getId(), nhanKhau("NK001", "Nguyễn Văn An", "1980-05-20"), "canbo");
            assertThatThrownBy(() -> nhanKhauService.them(h.getId(), nhanKhau("nk001", "Trần Văn Bảo", "1990-01-01"), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("Mã nhân khẩu đã tồn tại");
        }
    }

    @Nested
    class US005_BienDong {

        @Test
        void ngayTuongLaiKhongDoiTrangThaiHomNay() {
            var h = taoHo("A1", "H1");
            var nk = nhanKhauService.them(h.getId(), nhanKhau("N", "An", "2000-01-01"), "canbo");
            String mai = LocalDate.now().plusDays(1).toString();
            assertThatThrownBy(() -> nhanKhauService.chuyenDi(h.getId(), nk.getId(), chuyenDi(mai), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("tương lai");
            var f = nhanKhau("N2", "Bình", "2001-01-01");
            f.setNgayChuyenDen(mai);
            assertThatThrownBy(() -> nhanKhauService.chuyenDen(h.getId(), f, "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("tương lai");
            assertThat(nhanKhauService.dangO(h.getId())).extracting(NhanKhau::getId).containsExactly(nk.getId());
        }

        @Test
        void AC1_chuyenDiThiKhongConTrongDanhSachNhungGiuLichSu() {
            Ho h = taoHo("A1203", "H001");
            NhanKhau nk = nhanKhauService.them(h.getId(), nhanKhau("NK001", "Nguyễn Văn An", "1980-05-20"), "canbo");
            nhanKhauService.chuyenDi(h.getId(), nk.getId(), chuyenDi(HOM_NAY), "canbo");
            assertThat(nhanKhauService.dangO(h.getId())).isEmpty();
            assertThat(hoService.chiTiet(h.getId()).lichSu()).extracting(BienDong::getLoai)
                    .containsExactly(LoaiBienDong.CHUYEN_DI, LoaiBienDong.THEM_MOI);
        }

        @Test
        void AC2_chuyenDenThiCoTrongDanhSachHo() {
            Ho h = taoHo("A1203", "H001");
            NhanKhauForm f = nhanKhau("NK002", "Trần Thị Bình", "1985-03-15");
            f.setNgayChuyenDen(HOM_NAY);
            f.setNoiChuyenTu("Hải Phòng");
            nhanKhauService.chuyenDen(h.getId(), f, "canbo");
            assertThat(nhanKhauService.dangO(h.getId())).extracting(NhanKhau::getMaNhanKhau).containsExactly("NK002");
        }

        @Test
        void khongChuyenDenTruocNgayLapHo() {
            Ho h = taoHo("A1203", "H001");
            var f = nhanKhau("NK002", "Trần Thị Bình", "1985-03-15");
            f.setNgayChuyenDen(h.getNgayLap().minusDays(1).toString());
            assertThatThrownBy(() -> nhanKhauService.chuyenDen(h.getId(), f, "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("ngày lập hộ");
            assertThat(nhanKhauService.dangO(h.getId())).isEmpty();
            f.setNgayChuyenDen(h.getNgayLap().toString());
            nhanKhauService.chuyenDen(h.getId(), f, "canbo");
            assertThat(nhanKhauService.dangO(h.getId())).hasSize(1);
        }

        @Test
        void AC2_nguoiDaChuyenDiCoTheChuyenDenHoKhac() {
            Ho h1 = taoHo("A1203", "H001");
            Ho h2 = taoHo("A1204", "H002");
            NhanKhau nk = nhanKhauService.them(h1.getId(), nhanKhau("NK001", "Nguyễn Văn An", "1980-05-20"), "canbo");
            NhanKhauForm f = nhanKhau("NK001", "Nguyễn Văn An", "1980-05-20");
            f.setNgayChuyenDen(HOM_NAY);
            assertThatThrownBy(() -> nhanKhauService.chuyenDen(h2.getId(), f, "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("đang ở hộ H001");
            nhanKhauService.chuyenDi(h1.getId(), nk.getId(), chuyenDi(HOM_NAY), "canbo");
            nhanKhauService.chuyenDen(h2.getId(), f, "canbo");
            assertThat(nhanKhauService.dangO(h2.getId())).extracting(NhanKhau::getMaNhanKhau).containsExactly("NK001");
            assertThat(hoService.chiTiet(h1.getId()).lichSu()).hasSize(2);
        }

        @Test
        void AC3_lichSuCoLoaiNgayHieuLucNguoiGhi() {
            Ho h = taoHo("A1203", "H001");
            NhanKhau nk = nhanKhauService.them(h.getId(), nhanKhau("NK001", "Nguyễn Văn An", "1980-05-20"), "canbo1");
            nhanKhauService.chuyenDi(h.getId(), nk.getId(), chuyenDi(HOM_NAY), "canbo2");
            BienDong moiNhat = hoService.chiTiet(h.getId()).lichSu().getFirst();
            assertThat(moiNhat.getLoai()).isEqualTo(LoaiBienDong.CHUYEN_DI);
            assertThat(moiNhat.getNgayHieuLuc()).isEqualTo(LocalDate.parse(HOM_NAY));
            assertThat(moiNhat.getNguoiGhi()).isEqualTo("canbo2");
        }

        @Test
        void tuChoiNgayChuyenDiTruocNgayVaoHo() {
            Ho h = taoHo("A1203", "H001");
            NhanKhau nk = nhanKhauService.them(h.getId(), nhanKhau("NK001", "Nguyễn Văn An", "1980-05-20"), "canbo");
            String homQua = LocalDate.parse(HOM_NAY).minusDays(1).toString();
            assertThatThrownBy(() -> nhanKhauService.chuyenDi(h.getId(), nk.getId(), chuyenDi(homQua), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("trở đi");
            assertThat(nhanKhauService.dangO(h.getId())).hasSize(1);
        }

        @Test
        void tuChoiNgayChuyenDiKhongTonTai() {
            Ho h = taoHo("A1203", "H001");
            NhanKhau nk = nhanKhauService.them(h.getId(), nhanKhau("NK001", "Nguyễn Văn An", "1980-05-20"), "canbo");
            assertThatThrownBy(() -> nhanKhauService.chuyenDi(h.getId(), nk.getId(), chuyenDi("2026-02-30"), "canbo"))
                    .isInstanceOf(NghiepVuException.class);
            assertThat(nhanKhauService.dangO(h.getId())).hasSize(1);
        }
    }

    @Nested
    class US003_TimSuaHo {

        private List<HoDto> timHo(String tuKhoa) {
            return hoService.dsDto(HoService.KieuTim.CHUA, tuKhoa, PageRequest.of(0, 50));
        }

        @Test
        void AC1_timTheoMaHoHoacCanHo() {
            taoHo("A1203", "H001");
            taoHo("B0705", "H002");
            assertThat(timHo("h002")).extracting(HoDto::maHo).containsExactly("H002");
            assertThat(timHo("a1203")).extracting(HoDto::maHo).containsExactly("H001");
            assertThat(timHo("  ")).hasSize(2);
        }

        @Test
        void AC2_khongKhopThiDanhSachRong() {
            taoHo("A1203", "H001");
            assertThat(timHo("H999")).isEmpty();
            // ký tự đặc biệt của LIKE được hiểu đúng nghĩa đen, không khớp tất cả
            assertThat(timHo("%")).isEmpty();
            assertThat(timHo("_")).isEmpty();
        }

        @Test
        void AC3_suaNguoiDaiDien() {
            Ho h = taoHo("A1203", "H001");
            HoForm f = new HoForm();
            f.setNguoiDaiDien("Trần Thị Bình");
            f.setSoDienThoai("0912 345 678");
            hoService.capNhat(h.getId(), f);
            Ho sau = hoService.lay(h.getId());
            assertThat(sau.getNguoiDaiDien()).isEqualTo("Trần Thị Bình");
            assertThat(sau.getSoDienThoai()).isEqualTo("0912 345 678");
            assertThat(sau.getMaHo()).isEqualTo("H001");
        }

        @Test
        void AC4_xoaTrongTruongBatBuocThiTuChoiGiuDuLieuCu() {
            Ho h = taoHo("A1203", "H001");
            HoForm f = new HoForm();
            f.setNguoiDaiDien("   ");
            f.setSoDienThoai("0999 999 999");
            assertThatThrownBy(() -> hoService.capNhat(h.getId(), f))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("người đại diện");
            Ho sau = hoService.lay(h.getId());
            assertThat(sau.getNguoiDaiDien()).isEqualTo("Nguyễn Văn An");
            assertThat(sau.getSoDienThoai()).isNull();
        }
    }

    @Nested
    class US006_TamTruTamVang {

        NhanKhau nk;
        Ho h;

        @org.junit.jupiter.api.BeforeEach
        void taoNhanKhau() {
            h = taoHo("A1203", "H001");
            nk = nhanKhauService.them(h.getId(), nhanKhau("NK001", "Nguyễn Văn An", "1980-05-20"), "canbo");
        }

        TamTruForm dot(LoaiTamTru loai, String tu, String den) {
            TamTruForm f = new TamTruForm();
            f.setNhanKhauId(nk.getId());
            f.setLoai(loai);
            f.setTuNgay(tu);
            f.setDenNgay(den);
            return f;
        }

        @Test
        void AC1_trongKhoangThiHienTamTru() {
            tamTruService.ghi(h.getId(), dot(LoaiTamTru.TAM_TRU, "2026-12-01", "2027-05-31"), "canbo");
            assertThat(tamTruService.cuTru(h.getId(), LocalDate.of(2026, 12, 1)).get(nk.getId())).startsWith("Tạm trú");
            assertThat(tamTruService.cuTru(h.getId(), LocalDate.of(2027, 5, 31)).get(nk.getId())).isEqualTo("Tạm trú đến 31/05/2027");
            assertThat(tamTruService.cuTru(h.getId(), LocalDate.of(2026, 11, 30)).get(nk.getId())).isNull();
            // hết hạn thì nhắc gia hạn hoặc ghi chuyển đi
            assertThat(tamTruService.cuTru(h.getId(), LocalDate.of(2027, 6, 1)).get(nk.getId())).isEqualTo("Hết hạn tạm trú từ 01/06/2027");
        }

        @Test
        void AC2_tamVangVanThuocHoCu() {
            tamTruService.ghi(h.getId(), dot(LoaiTamTru.TAM_VANG, "2026-12-10", "2027-01-10"), "canbo");
            assertThat(tamTruService.cuTru(h.getId(), LocalDate.of(2026, 12, 25)).get(nk.getId())).isEqualTo("Tạm vắng đến 10/01/2027");
            assertThat(nhanKhauService.dangO(h.getId())).extracting(NhanKhau::getMaNhanKhau).containsExactly("NK001");
            assertThat(tamTruService.cuTru(h.getId(), LocalDate.of(2027, 1, 11)).get(nk.getId())).isNull();
        }

        @Test
        void AC3_ngayKetThucTruocNgayBatDauThiTuChoi() {
            assertThatThrownBy(() -> tamTruService.ghi(h.getId(), dot(LoaiTamTru.TAM_VANG, "2026-12-10", "2026-12-09"), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("Ngày kết thúc");
            assertThat(tamTruService.cuaHo(h.getId())).isEmpty();
        }

        @Test
        void tuChoiThieuNgayHoacNgayKhongTonTai() {
            assertThatThrownBy(() -> tamTruService.ghi(h.getId(), dot(LoaiTamTru.TAM_TRU, "2026-12-01", ""), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("ngày kết thúc");
            assertThatThrownBy(() -> tamTruService.ghi(h.getId(), dot(LoaiTamTru.TAM_TRU, "2026-02-30", "2026-12-01"), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("không tồn tại");
        }

        @Test
        void tuChoiHaiDotTrungThoiGian() {
            tamTruService.ghi(h.getId(), dot(LoaiTamTru.TAM_VANG, "2026-12-10", "2027-01-10"), "canbo");
            assertThatThrownBy(() -> tamTruService.ghi(h.getId(), dot(LoaiTamTru.TAM_TRU, "2027-01-10", "2027-02-10"), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("Trùng thời gian");
            tamTruService.ghi(h.getId(), dot(LoaiTamTru.TAM_VANG, "2027-01-11", "2027-02-10"), "canbo");
            assertThat(tamTruService.cuaHo(h.getId())).hasSize(2);
        }

        @Test
        void nguoiDaChuyenDiKhongGhiDuoc() {
            nhanKhauService.chuyenDi(h.getId(), nk.getId(), chuyenDi(HOM_NAY), "canbo");
            assertThatThrownBy(() -> tamTruService.ghi(h.getId(), dot(LoaiTamTru.TAM_VANG, "2026-12-10", "2027-01-10"), "canbo"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("không còn ở");
        }
    }
}
