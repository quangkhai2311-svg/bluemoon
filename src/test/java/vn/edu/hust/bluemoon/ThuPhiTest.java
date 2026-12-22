package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaGhiNop;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaLapKy;
import vn.edu.hust.bluemoon.thuphi.dto.KhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.KyThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu;
import vn.edu.hust.bluemoon.thuphi.repo.LanNopRepository;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/** Kiểm thử theo AC của US-008, US-009, US-010, US-011 và phần "kỳ đã lập không đổi" của US-001 AC3. */
@SpringBootTest
@Transactional
@VoiQuyenQuanTri
class ThuPhiTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired LanNopRepository lanNopRepo;
    @Autowired DbGateway db;
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.persistence.EntityManager em;

    // ---- dữ liệu dùng chung ----

    Ho taoHo(String maCanHo, String maHo, String dienTich) {
        CanHo c = canHoService.tao(CuDanTest.canHo(maCanHo, dienTich));
        return hoService.tao(CuDanTest.ho(maHo, c.getId(), "Nguyễn Văn An"));
    }

    static KhoanThuForm khoanThu(String ma, LoaiKhoanThu loai, CachTinh cachTinh, String donGia) {
        KhoanThuForm f = new KhoanThuForm();
        f.setMaKhoanThu(ma);
        f.setTenKhoanThu("Khoản " + ma);
        f.setLoai(loai);
        f.setCachTinh(cachTinh);
        f.setDonGia(donGia);
        return f;
    }

    KhoanThu phiDichVu(String donGia) {
        return khoanThuService.tao(khoanThu("PDV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, donGia), "canbothu");
    }

    static KyThuForm thang(int thang, int nam) {
        KyThuForm f = new KyThuForm();
        f.setThang(thang);
        f.setNam(nam);
        return f;
    }

    KhoanPhaiThu phaiThuCua(KyThu ky, String maHo) {
        return kyThuService.dsPhaiThu(ky.getId()).stream().filter(p -> p.getHo().getMaHo().equals(maHo)).findFirst().orElseThrow();
    }

    static NopTienForm nop(KhoanPhaiThu p, String soTien) {
        NopTienForm f = new NopTienForm();
        f.setKhoanPhaiThuId(p.getId());
        f.setMaPhien(UUID.randomUUID().toString());
        f.setSoTien(soTien);
        return f;
    }

    /** Hộ H001 ở căn 75.5 m², phí dịch vụ 7.000 đ/m²: phải thu 528.500 đ. */
    KhoanPhaiThu phaiThu528500() {
        taoHo("A1203", "H001", "75.5");
        KyThu ky = kyThuService.lapKy(phiDichVu("7.000").getId(), thang(12, 2026), "canbothu").kyThu();
        return phaiThuCua(ky, "H001");
    }

    @Nested
    class US008_KhoanThu {

        @Test
        void AC1_luuDungLoaiBatBuocHoacTuNguyen() {
            KhoanThu bb = phiDichVu("7.000");
            KhoanThu tn = khoanThuService.tao(khoanThu("qkh", LoaiKhoanThu.TU_NGUYEN, null, null), "canbothu");
            assertThat(bb.getLoai()).isEqualTo(LoaiKhoanThu.BAT_BUOC);
            assertThat(bb.getDonGia()).isEqualByComparingTo("7000");
            assertThat(tn.getLoai()).isEqualTo(LoaiKhoanThu.TU_NGUYEN);
            assertThat(tn.getMaKhoanThu()).isEqualTo("QKH");
            assertThat(tn.getCachTinh()).isNull();
        }

        @Test
        void AC2_donGiaAmThiTuChoi() {
            assertThatThrownBy(() -> phiDichVu("-7.000"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("không được âm");
            assertThatThrownBy(() -> khoanThuService.tao(khoanThu("QKH", LoaiKhoanThu.TU_NGUYEN, null, "-1"), "canbothu"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("không được âm");
            assertThat(khoanThuService.danhSach()).isEmpty();
        }

        @Test
        void AC3_maTrungThiTuChoi() {
            phiDichVu("7.000");
            assertThatThrownBy(() -> khoanThuService.tao(khoanThu("pdv", LoaiKhoanThu.TU_NGUYEN, null, null), "canbothu"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("Mã khoản thu đã tồn tại");
        }

        @Test
        void AC4_dotNhanDongGopTrongKhoangThoiGian() {
            KhoanThu tn = khoanThuService.tao(khoanThu("QKH", LoaiKhoanThu.TU_NGUYEN, null, null), "canbothu");
            DotDongGopForm f = new DotDongGopForm();
            f.setTenDot("Khuyến học 2026");
            f.setNgayBatDau("2026-12-01");
            f.setNgayKetThuc("2026-12-31");
            DotDongGop d = khoanThuService.moDot(tn.getId(), f, "canbothu");
            assertThat(d.nhanDongGop(LocalDate.of(2026, 12, 1))).isTrue();
            assertThat(d.nhanDongGop(LocalDate.of(2026, 12, 31))).isTrue();
            assertThat(d.nhanDongGop(LocalDate.of(2026, 11, 30))).isFalse();
            assertThat(d.nhanDongGop(LocalDate.of(2027, 1, 1))).isFalse();
            assertThat(khoanThuService.chiTiet(tn.getId()).dsDot()).hasSize(1);
        }

        @Test
        void AC4_dotCoNgayKetThucTruocNgayBatDauThiTuChoi() {
            KhoanThu tn = khoanThuService.tao(khoanThu("QKH", LoaiKhoanThu.TU_NGUYEN, null, null), "canbothu");
            DotDongGopForm f = new DotDongGopForm();
            f.setTenDot("Sai ngày");
            f.setNgayBatDau("2026-12-31");
            f.setNgayKetThuc("2026-12-01");
            assertThatThrownBy(() -> khoanThuService.moDot(tn.getId(), f, "canbothu"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("Ngày kết thúc");
        }

        @Test
        void khoanBatBuocKhongMoDotVaPhaiCoDonGiaDuong() {
            KhoanThu bb = phiDichVu("7.000");
            DotDongGopForm f = new DotDongGopForm();
            f.setTenDot("x");
            f.setNgayBatDau("2026-12-01");
            f.setNgayKetThuc("2026-12-31");
            assertThatThrownBy(() -> khoanThuService.moDot(bb.getId(), f, "canbothu")).isInstanceOf(NghiepVuException.class);
            assertThatThrownBy(() -> khoanThuService.tao(khoanThu("PQL", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "0"), "x"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("lớn hơn 0");
            assertThatThrownBy(() -> khoanThuService.tao(khoanThu("PQL", LoaiKhoanThu.BAT_BUOC, null, null), "x"))
                    .isInstanceOf(NghiepVuException.class)
                    .satisfies(e -> assertThat(((NghiepVuException) e).getLoi()).containsKeys("cachTinh", "donGia"));
        }

        /** Rủi ro R-02: đơn giá gõ sai định dạng không được hiểu thành số khác. */
        @Test
        void donGiaSaiDinhDangThiTuChoiKhongDoanSo() {
            assertThatThrownBy(() -> phiDichVu("7.5")).isInstanceOf(NghiepVuException.class).hasMessageContaining("số nguyên");
            assertThatThrownBy(() -> phiDichVu("bảy nghìn")).isInstanceOf(NghiepVuException.class);
            assertThat(SoTien.doc("7.000")).isEqualByComparingTo("7000");
            assertThat(SoTien.doc("1,250,000")).isEqualByComparingTo("1250000");
            assertThat(SoTien.doc("500 000 đ")).isEqualByComparingTo("500000");
            assertThat(SoTien.doc("12.34")).isNull();
        }
    }

    @Nested
    class US009_LapKy {

        @Test
        void AC1_soPhaiThuBangDienTichNhanDonGia() {
            KhoanPhaiThu p = phaiThu528500();
            assertThat(p.getTrangThai()).isEqualTo(TrangThaiPhaiThu.DA_LAP);
            assertThat(p.getDienTich()).isEqualByComparingTo("75.5");
            assertThat(p.getSoPhaiThu()).isEqualByComparingTo("528500");
            assertThat(p.getSoConThieu()).isEqualByComparingTo("528500");
        }

        @Test
        void AC1_lamTronDenDong() {
            taoHo("A1203", "H001", "68.35");
            KyThu ky = kyThuService.lapKy(phiDichVu("7.001").getId(), thang(12, 2026), "canbothu").kyThu();
            // 68,35 × 7.001 = 478.518,35 → 478.518 đ
            assertThat(phaiThuCua(ky, "H001").getSoPhaiThu()).isEqualByComparingTo("478518");
        }

        @Test
        void AC1_khoanCoDinhTheoHo() {
            taoHo("A1203", "H001", "75.5");
            taoHo("A1204", "H002", "120");
            KhoanThu vs = khoanThuService.tao(khoanThu("PVS", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "30.000"), "canbothu");
            KyThu ky = kyThuService.lapKy(vs.getId(), thang(12, 2026), "canbothu").kyThu();
            assertThat(kyThuService.dsPhaiThu(ky.getId())).extracting(KhoanPhaiThu::getSoPhaiThu)
                    .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                    .containsExactly(new BigDecimal("30000"), new BigDecimal("30000"));
        }

        @Test
        void AC2_lapLaiKhongTaoTrung() {
            taoHo("A1203", "H001", "75.5");
            KhoanThu k = phiDichVu("7.000");
            KetQuaLapKy lan1 = kyThuService.lapKy(k.getId(), thang(12, 2026), "canbothu");
            taoHo("A1204", "H002", "60");
            KetQuaLapKy lapLai = kyThuService.lapLai(lan1.kyThu().getId());
            KetQuaLapKy lapTrungThang = kyThuService.lapKy(k.getId(), thang(12, 2026), "canbothu");

            assertThat(lan1.soLapMoi()).isEqualTo(1);
            assertThat(lapLai.soLapMoi()).isEqualTo(1);
            assertThat(lapLai.soDaCo()).isEqualTo(1);
            assertThat(lapTrungThang.kyMoi()).isFalse();
            assertThat(lapTrungThang.soLapMoi()).isZero();
            assertThat(lapTrungThang.kyThu().getId()).isEqualTo(lan1.kyThu().getId());
            assertThat(khoanThuService.chiTiet(k.getId()).dsKy()).hasSize(1);
            assertThat(kyThuService.dsPhaiThu(lan1.kyThu().getId())).extracting(p -> p.getHo().getMaHo())
                    .containsExactly("H001", "H002");
        }

        @Test
        void AC2_lapLaiKhongDoiSoDaThu() {
            KhoanPhaiThu p = phaiThu528500();
            nopTienService.ghi(nop(p, "100.000"), "thuquy");
            kyThuService.lapLai(p.getKyThu().getId());
            KhoanPhaiThu sau = phaiThuCua(p.getKyThu(), "H001");
            assertThat(sau.getSoDaThu()).isEqualByComparingTo("100000");
            assertThat(sau.getSoPhaiThu()).isEqualByComparingTo("528500");
        }

        /** Căn hộ thiếu diện tích (VD dữ liệu nhập từ danh mục cũ của BQT ghi 0): không ghi 0 đ. */
        @Test
        void AC3_thieuDienTichThiDanhDauChuaLapDuoc() {
            taoHo("A1203", "H001", "75.5");
            Ho h2 = taoHo("A1204", "H002", "60");
            em.flush();
            jdbc.update("update can_ho set dien_tich = 0 where id = ?", h2.getCanHo().getId());
            em.clear();
            KetQuaLapKy kq = kyThuService.lapKy(phiDichVu("7.000").getId(), thang(12, 2026), "canbothu");

            KhoanPhaiThu p2 = phaiThuCua(kq.kyThu(), "H002");
            assertThat(kq.soChuaLapDuoc()).isEqualTo(1);
            assertThat(p2.getTrangThai()).isEqualTo(TrangThaiPhaiThu.CHUA_LAP_DUOC);
            assertThat(p2.getSoPhaiThu()).isNull();
            assertThat(p2.getLyDo()).contains("A1204").contains("chưa có diện tích");
            assertThatThrownBy(() -> nopTienService.ghi(nop(p2, "1.000"), "thuquy"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("chưa lập được");

            // bổ sung diện tích rồi lập lại: hộ đó được tính, hộ đã lập giữ nguyên
            canHoService.capNhat(h2.getCanHo().getId(), CuDanTest.canHo("A1204", "60"));
            KetQuaLapKy lai = kyThuService.lapLai(kq.kyThu().getId());
            assertThat(lai.soLapMoi()).isEqualTo(1);
            assertThat(lai.soDaCo()).isEqualTo(1);
            assertThat(phaiThuCua(kq.kyThu(), "H002").getSoPhaiThu()).isEqualByComparingTo("420000");
            assertThat(phaiThuCua(kq.kyThu(), "H001").getSoPhaiThu()).isEqualByComparingTo("528500");
        }

        @Test
        void khoanTuNguyenKhongLapKyVaThangPhaiHopLe() {
            KhoanThu tn = khoanThuService.tao(khoanThu("QKH", LoaiKhoanThu.TU_NGUYEN, null, null), "canbothu");
            assertThatThrownBy(() -> kyThuService.lapKy(tn.getId(), thang(12, 2026), "x")).isInstanceOf(NghiepVuException.class);
            KhoanThu bb = phiDichVu("7.000");
            assertThatThrownBy(() -> kyThuService.lapKy(bb.getId(), thang(13, 2026), "x"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("Tháng");
        }
    }

    @Nested
    class US001_AC3_KyDaLapKhongDoi {

        @Test
        void suaDienTichThiKyDaLapGiuNguyenKyLapSauDungDienTichMoi() {
            Ho h = taoHo("A1203", "H001", "75.5");
            KhoanThu k = phiDichVu("7.000");
            KyThu ky12 = kyThuService.lapKy(k.getId(), thang(12, 2026), "canbothu").kyThu();

            canHoService.capNhat(h.getCanHo().getId(), CuDanTest.canHo("A1203", "80"));
            kyThuService.lapLai(ky12.getId());
            KyThu ky1 = kyThuService.lapKy(k.getId(), thang(1, 2027), "canbothu").kyThu();

            assertThat(phaiThuCua(ky12, "H001").getSoPhaiThu()).isEqualByComparingTo("528500");
            assertThat(phaiThuCua(ky12, "H001").getDienTich()).isEqualByComparingTo("75.5");
            assertThat(phaiThuCua(ky1, "H001").getSoPhaiThu()).isEqualByComparingTo("560000");
        }
    }

    @Nested
    class US010_GhiNop {

        @Test
        void AC1_soConThieuGiamDungBangSoVuaNop() {
            KhoanPhaiThu p = phaiThu528500();
            nopTienService.ghi(nop(p, "200.000"), "thuquy");
            assertThat(phaiThuCua(p.getKyThu(), "H001").getSoConThieu()).isEqualByComparingTo("328500");
            nopTienService.ghi(nop(p, "328500"), "thuquy");
            KhoanPhaiThu sau = phaiThuCua(p.getKyThu(), "H001");
            assertThat(sau.getSoConThieu()).isEqualByComparingTo("0");
            assertThat(sau.isDaNopDu()).isTrue();
        }

        @Test
        void AC2_soTienKhongDuongHoacKhongPhaiSoThiTuChoi() {
            KhoanPhaiThu p = phaiThu528500();
            for (String sai : new String[]{"0", "-50.000", "abc", "12.5", "", "  "}) {
                assertThatThrownBy(() -> nopTienService.ghi(nop(p, sai), "thuquy"))
                        .as("số tiền \"%s\"", sai).isInstanceOf(NghiepVuException.class)
                        .satisfies(e -> assertThat(((NghiepVuException) e).getLoi()).containsKey("soTien"));
            }
            assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isZero();
            assertThat(phaiThuCua(p.getKyThu(), "H001").getSoDaThu()).isEqualByComparingTo("0");
        }

        @Test
        void AC3_lichSuCoHoKhoanKyTienNguoiThuThoiDiem() {
            KhoanPhaiThu p = phaiThu528500();
            nopTienService.ghi(nop(p, "100.000"), "thuquy1");
            LanNopDto l = db.doc(LanNop.class, () -> lanNopRepo.cuaHoDto(p.getHo().getId())).getFirst();
            assertThat(l.maHo()).isEqualTo("H001");
            assertThat(l.chuHo()).isEqualTo("Nguyễn Văn An");
            assertThat(l.maKhoanThu()).isEqualTo("PDV");
            assertThat(l.thang()).isEqualTo(12);
            assertThat(l.nam()).isEqualTo(2026);
            assertThat(l.soTien()).isEqualByComparingTo("100000");
            assertThat(l.nguoiThu()).isEqualTo("thuquy1");
            assertThat(l.thoiDiem()).isNotNull();
            assertThat(db.doc(LanNop.class, () -> lanNopRepo.lichSuDto(PageRequest.of(0, 200)))).hasSize(1);
        }

        @Test
        void AC5_vuotSoConThieuThiTuChoi() {
            KhoanPhaiThu p = phaiThu528500();
            assertThatThrownBy(() -> nopTienService.ghi(nop(p, "528.501"), "thuquy"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("vượt số còn thiếu (528.500 đ)");
            nopTienService.ghi(nop(p, "528.500"), "thuquy");
            assertThatThrownBy(() -> nopTienService.ghi(nop(p, "1"), "thuquy"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining("đã nộp đủ");
            assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isEqualTo(1);
        }
    }

    @Nested
    class US011_ChongGhiTrung {

        @Test
        void AC1_luuLaiCungLanNopKhongGhiThem() {
            KhoanPhaiThu p = phaiThu528500();
            NopTienForm f = nop(p, "528.500");
            KetQuaGhiNop lan1 = nopTienService.ghi(f, "thuquy");
            KetQuaGhiNop lan2 = nopTienService.ghi(f, "thuquy");
            KetQuaGhiNop lan3 = nopTienService.ghi(f, "thuquy");
            assertThat(lan1.ghiTrung()).isFalse();
            assertThat(lan2.ghiTrung()).isTrue();
            assertThat(lan3.lanNop().getId()).isEqualTo(lan1.lanNop().getId());
            assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isEqualTo(1);
            assertThat(phaiThuCua(p.getKyThu(), "H001").getSoDaThu()).isEqualByComparingTo("528500");
        }

        @Test
        void AC2_haiLanNopKhacNhauCungSoTienDeuDuocGhi() {
            KhoanPhaiThu p = phaiThu528500();
            nopTienService.ghi(nop(p, "100.000"), "thuquy");
            nopTienService.ghi(nop(p, "100.000"), "thuquy");
            assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isEqualTo(2);
            assertThat(phaiThuCua(p.getKyThu(), "H001").getSoDaThu()).isEqualByComparingTo("200000");
        }

        @Test
        void thieuMaPhienThiTuChoi() {
            KhoanPhaiThu p = phaiThu528500();
            NopTienForm f = nop(p, "100.000");
            f.setMaPhien(" ");
            assertThatThrownBy(() -> nopTienService.ghi(f, "thuquy")).isInstanceOf(NghiepVuException.class);
            assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isZero();
        }
    }
}
