package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.SoTien;

/**
 * Kiểm thử đơn vị cho các lớp tiện ích thuần (không cần Spring, không cần CSDL):
 * đọc số tiền, đọc số tiền bằng chữ (US-013), đọc ngày, gom lỗi form, chuẩn hóa chuỗi quyền (RBAC).
 */
class TienIchThuanTest {

    // ---------- SoTien.doc: phân vùng tương đương + giá trị biên ----------

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            "0|0",
            "7|7",
            "500000|500000",
            "500.000|500000",
            "500,000|500000",
            "500 000|500000",
            "1.000.000|1000000",
            "' 250.000 '|250000",
            "300.000đ|300000",
            "300.000 Đ|300000",
            "999999999999|999999999999",
    })
    void soTienHopLe(String nhap, String mongDoi) {
        assertThat(SoTien.doc(nhap)).isEqualByComparingTo(mongDoi);
    }

    @ParameterizedTest(name = "\"{0}\" -> null")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "abc", "-5", "7.5", "1,5", "1.00", "12.34", "1.0000", "1..000", ".500", "500.", "1e6", "5 0"})
    void soTienKhongHopLeTraVeNull(String nhap) {
        assertThat(SoTien.doc(nhap)).isNull();
    }

    @Test
    void phanBietSoAmVoiChuoiKhongPhaiSo() {
        assertThat(SoTien.laSoAm("-500.000")).isTrue();
        assertThat(SoTien.laSoAm(" -1 ")).isTrue();
        assertThat(SoTien.laSoAm("-abc")).isFalse();
        assertThat(SoTien.laSoAm("500")).isFalse();
        assertThat(SoTien.laSoAm(null)).isFalse();
    }

    @Test
    void hienThiSoTienKieuViet() {
        assertThat(SoTien.hienThi(new BigDecimal("528500"))).isEqualTo("528.500 đ");
        assertThat(SoTien.hienThi(BigDecimal.ZERO)).isEqualTo("0 đ");
        assertThat(SoTien.hienThi(null)).isEqualTo("–");
    }

    @Test
    void lamTronDenDong() {
        assertThat(SoTien.lamTron(new BigDecimal("1000.5"))).isEqualByComparingTo("1001");
        assertThat(SoTien.lamTron(new BigDecimal("1000.49"))).isEqualByComparingTo("1000");
    }

    // ---------- SoTien.bangChu (US-013: giấy xác nhận) ----------

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', value = {
            "0|Không đồng",
            "5|Năm đồng",
            "10|Mười đồng",
            "11|Mười một đồng",
            "15|Mười lăm đồng",
            "21|Hai mươi mốt đồng",
            "25|Hai mươi lăm đồng",
            "105|Một trăm linh năm đồng",
            "110|Một trăm mười đồng",
            "1000|Một nghìn đồng",
            "200000|Hai trăm nghìn đồng",
            "597100|Năm trăm chín mươi bảy nghìn một trăm đồng",
            "1005000|Một triệu không trăm linh năm nghìn đồng",
            "2000005|Hai triệu không trăm linh năm đồng",
            "1000000000|Một tỷ đồng",
    })
    void docSoTienBangChu(String so, String mongDoi) {
        assertThat(SoTien.bangChu(new BigDecimal(so))).isEqualTo(mongDoi);
    }

    @Test
    void bangChuTuChoiNgoaiKhoang() {
        assertThatThrownBy(() -> SoTien.bangChu(new BigDecimal("-1"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SoTien.bangChu(SoTien.TOI_DA.add(BigDecimal.ONE))).isInstanceOf(IllegalArgumentException.class);
        assertThat(SoTien.bangChu(SoTien.TOI_DA)).startsWith("Chín trăm chín mươi chín tỷ").endsWith(" đồng");
    }

    // ---------- NgayThang.doc: đọc nghiêm ngặt ----------

    @Test
    void docNgayHaiDinhDang() {
        assertThat(NgayThang.doc("2026-12-01")).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(NgayThang.doc("01/12/2026")).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(NgayThang.doc(" 2024-02-29 ")).isEqualTo(LocalDate.of(2024, 2, 29));
    }

    @ParameterizedTest(name = "\"{0}\" -> null")
    @NullAndEmptySource
    @ValueSource(strings = {"2023-02-29", "31/04/2026", "2026-13-01", "2026/12/01", "1/12/2026", "hôm nay"})
    void ngayKhongTonTaiHoacSaiDinhDangTraVeNull(String nhap) {
        assertThat(NgayThang.doc(nhap)).isNull();
    }

    // ---------- KiemTra: gom lỗi form, chuẩn hóa, mẫu LIKE ----------

    @Test
    void gomMoiLoiRoiNemMotLan() {
        KiemTra kt = new KiemTra()
                .batBuoc("maHo", "  ", "mã hộ")
                .phaiChon("canHoId", null, "căn hộ")
                .batBuoc("nguoiDaiDien", "Nguyễn Văn An", "người đại diện");
        assertThat(kt.coLoi("maHo")).isTrue();
        assertThat(kt.coLoi("nguoiDaiDien")).isFalse();
        assertThatThrownBy(kt::nemNeuCoLoi)
                .isInstanceOfSatisfying(NghiepVuException.class, e -> assertThat(e.getLoi())
                        .containsEntry("maHo", "Chưa nhập mã hộ")
                        .containsEntry("canHoId", "Chưa chọn căn hộ")
                        .hasSize(2));
    }

    @Test
    void moiTruongChiGiuLoiDauTien() {
        KiemTra kt = new KiemTra()
                .batBuoc("soTien", (String) null, "số tiền")
                .neu(true, "soTien", "Số tiền phải lớn hơn 0");
        assertThatThrownBy(kt::nemNeuCoLoi)
                .isInstanceOfSatisfying(NghiepVuException.class,
                        e -> assertThat(e.getLoi()).containsExactlyEntriesOf(java.util.Map.of("soTien", "Chưa nhập số tiền")));
    }

    @Test
    void khongCoLoiThiKhongNem() {
        new KiemTra().batBuoc("a", "x", "a").neu(false, "b", "lỗi").nemNeuCoLoi();
    }

    @Test
    void chuanHoaChuoi() {
        assertThat(KiemTra.chuanHoa(null)).isNull();
        assertThat(KiemTra.chuanHoa("   ")).isNull();
        assertThat(KiemTra.chuanHoa("  A101 ")).isEqualTo("A101");
    }

    @Test
    void mauLikeThoatKyTuDacBiet() {
        assertThat(KiemTra.mauChua(" ")).isNull();
        assertThat(KiemTra.mauChua("Nguyễn")).isEqualTo("%nguyễn%");
        // %, _ và chính ký tự thoát ! phải được thoát, để "50%" không khớp mọi chuỗi bắt đầu bằng 50
        assertThat(KiemTra.mauChua("50%_a!")).isEqualTo("%50!%!_a!!%");
    }

    // ---------- QuyenChuoi: chuẩn hóa chuỗi quyền của vai trò động ----------

    @Test
    void chuanHoaGopTrungVaSapXepQuyen() {
        assertThat(QuyenChuoi.chuanHoaVaKiemTra("HO:R, ho:w ,can_ho:ew")).isEqualTo("ho:rw,can_ho:we");
        assertThat(QuyenChuoi.chuanHoaVaKiemTra("*:*")).isEqualTo("*:rwe");
        assertThat(QuyenChuoi.chuanHoaVaKiemTra("lan_nop:r,,")).isEqualTo("lan_nop:r");
    }

    @ParameterizedTest(name = "\"{0}\" bị từ chối")
    @NullAndEmptySource
    @ValueSource(strings = {" ", ",,", "ho", "ho:", "ho:x", "ho:rwx", "bảng:r", "ho:r:w", "ho r"})
    void chuoiQuyenSaiBiTuChoi(String chuoi) {
        assertThatThrownBy(() -> QuyenChuoi.chuanHoaVaKiemTra(chuoi))
                .isInstanceOfSatisfying(NghiepVuException.class, e -> assertThat(e.getLoi()).containsKey("quyenChuoi"));
    }

    @Test
    void moRongAuthoritiesBoQuaPhanSai() {
        assertThat(QuyenChuoi.moRongAuthorities(null)).isEmpty();
        assertThat(QuyenChuoi.moRongAuthorities("ho:rw,sai"))
                .contains("perm:ho:r", "perm:ho:w")
                .noneMatch(a -> a.contains("sai"));
    }

    @Test
    void tongNhieuKhoanKhongBiGioiHanBoiKieuLong() {
        BigDecimal tong = new BigDecimal("10000000000000000001");
        assertThat(SoTien.bangChuTong(tong)).isEqualTo("Mười tỷ tỷ không trăm linh một đồng");
        assertThatThrownBy(() -> SoTien.bangChuTrenPhieu(tong)).isInstanceOf(IllegalArgumentException.class);
    }
}
