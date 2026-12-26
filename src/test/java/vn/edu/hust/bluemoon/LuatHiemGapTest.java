package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.KetThucTamTruForm;
import vn.edu.hust.bluemoon.cudan.dto.NhapHoForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.dto.TachHoForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.service.BienDongHoService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.NhapHoService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.taikhoan.dto.CapLaiMatKhauRequest;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanService;

/**
 * Những luật mà trước đây tắt đi vẫn không test nào đỏ. Mỗi luật được thử với đúng một chỗ sai, và phải là chính nó từ chối.
 */
@SpringBootTest
@VoiQuyenQuanTri
class LuatHiemGapTest {

    private static final String NAY = LocalDate.now().toString();

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired BienDongHoService bienDongHoService;
    @Autowired NhapHoService nhapHoService;
    @Autowired TamTruService tamTruService;
    @Autowired TaiKhoanService taiKhoanService;
    @Autowired JdbcTemplate jdbc;

    private Long hoA, hoB, chuA, conA, chuB;

    @BeforeEach
    void chuanBi() {
        don();
        hoA = ho("LA");
        hoB = ho("LB");
        chuA = nguoi(hoA, "LA1");
        conA = nguoi(hoA, "LA2");
        chuB = nguoi(hoB, "LB1");
        doiChu(hoA, chuA, conA);
        doiChu(hoB, chuB);
    }

    @AfterEach
    void don() {
        jdbc.update("update ho set chu_ho_id = null");
        for (String bang : List.of("tam_tru_tam_vang", "bien_dong", "nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) jdbc.update("delete from " + bang);
        jdbc.update("delete from tai_khoan where ten_dang_nhap = 'luathiem'");
    }

    private Long ho(String ma) {
        return hoService.tao(CuDanTest.ho(ma, canHoService.tao(CuDanTest.canHo(ma, "70")).getId(), "Chủ")).getId();
    }

    private Long nguoi(Long ho, String ma) {
        return nhanKhauService.them(ho, CuDanTest.nhanKhau(ma, "Người " + ma, "1990-01-01"), "admin").getId();
    }

    private void doiChu(Long ho, Long chu, Long... conLai) {
        var f = new DoiChuHoForm();
        f.setNhanKhauId(chu);
        f.setThanhVien(quanHe(conLai));
        bienDongHoService.doiChuHo(ho, f);
    }

    private static List<QuanHeForm> quanHe(Long... ids) {
        return Stream.of(ids).map(id -> {
            var q = new QuanHeForm();
            q.setNhanKhauId(id);
            q.setQuanHe("Con");
            return q;
        }).toList();
    }

    private static void tuChoi(String truong, String cau, ThrowingCallable viec) {
        var e = catchThrowableOfType(NghiepVuException.class, viec);
        assertThat(e).as("phải bị từ chối: " + cau).isNotNull();
        assertThat(e.getLoi()).as("đúng một lỗi").isEqualTo(Map.of(truong, cau));
    }

    private static void khongThay(String cau, ThrowingCallable viec) {
        assertThat(catchThrowableOfType(KhongTimThayException.class, viec)).hasMessage(cau);
    }

    @Test
    void chuHoKhongDoiSangChinhMinh() {
        tuChoi("nhanKhauId", "Người này đang là chủ hộ rồi", () -> doiChu(hoA, chuA, conA));
    }

    @Test
    void khongTachNguoiCuaHoKhac() {
        var f = new TachHoForm();
        f.setMaHo("LM");
        f.setCanHoId(canHoService.tao(CuDanTest.canHo("LM", "70")).getId());
        f.setNgayTach(NAY);
        f.setChuHoId(chuB);
        f.setThanhVien(quanHe(chuB));
        tuChoi("thanhVien", "Có người không còn ở trong hộ, hãy tải lại trang", () -> bienDongHoService.tachHo(hoA, f, "admin"));
    }

    @Test
    void khongDongHoTruocNgayLap() {
        jdbc.update("delete from bien_dong");
        var f = new NgungHoatDongHoForm();
        f.setNgayDong(LocalDate.now().minusDays(1).toString());
        var e = catchThrowableOfType(NghiepVuException.class, () -> bienDongHoService.ngungHoatDongHo(hoA, f, "admin"));
        assertThat(e.getLoi()).containsOnlyKeys("ngayDong");
        assertThat(e.getMessage()).startsWith("Ngày đóng phải từ ngày lập hộ");
    }

    /** Hộ lập đã lâu nhưng có người mới tới hôm nay: đóng lùi về hôm qua thì người đó đi trước khi đến. */
    @Test
    void khongDongHoTruocBienDongGanNhat() {
        jdbc.update("update ho set ngay_lap = ?", LocalDate.now().minusYears(1));
        var f = new NgungHoatDongHoForm();
        f.setNgayDong(LocalDate.now().minusDays(1).toString());
        var g = CuDanTest.nhanKhau("LA3", "Người mới", "1990-01-01");
        g.setNgayChuyenDen(NAY);
        nhanKhauService.chuyenDen(hoA, g, "admin");
        var e = catchThrowableOfType(NghiepVuException.class, () -> bienDongHoService.ngungHoatDongHo(hoA, f, "admin"));
        assertThat(e).isNotNull();
        assertThat(e.getLoi()).containsOnlyKeys("ngayDong");
        assertThat(jdbc.queryForObject("select count(*) from ho where ngay_dong is not null", Integer.class)).isZero();
    }

    private NhapHoForm nhap(Long dich, Long... ai) {
        var f = new NhapHoForm();
        f.setHoDichId(dich);
        f.setNgayNhap(NAY);
        f.setThanhVien(quanHe(ai));
        return f;
    }

    @Test
    void nhapHoKhongKhaiMotNguoiHaiLan() {
        tuChoi("thanhVien", "Có người được khai nhiều lần", () -> nhapHoService.nhap(hoA, nhap(hoB, chuA, conA, conA), "admin"));
    }

    @Test
    void hoTrongKhongNhapDuoc() {
        Long trong = ho("LT");
        var e = catchThrowableOfType(NghiepVuException.class, () -> nhapHoService.nhap(trong, nhap(hoB, chuB), "admin"));
        assertThat(e).isNotNull();
        assertThat(e.getLoi()).containsEntry("thanhVien", "Hộ được nhập không còn ai đang ở");
    }

    @Test
    void nguoiMoiDenKhongDungCccdCuaNguoiKhac() {
        jdbc.update("update nhan_khau set so_cccd = '001090000001' where id = ?", chuB);
        var g = CuDanTest.nhanKhau("LA3", "Người mới", "1990-01-01");
        g.setNgayChuyenDen(NAY);
        g.setSoCccd("001090000001");
        var e = catchThrowableOfType(NghiepVuException.class, () -> nhanKhauService.chuyenDen(hoA, g, "admin"));
        assertThat(e).isNotNull();
        assertThat(e.getLoi()).containsOnlyKeys("soCccd");
    }

    @Test
    void khongChuyenDiNguoiCuaHoKhac() {
        var f = new ChuyenDiForm();
        f.setNgayChuyenDi(NAY);
        khongThay("Không tìm thấy nhân khẩu trong hộ", () -> nhanKhauService.chuyenDi(hoA, chuB, f, "admin"));
    }

    @Test
    void khongKetThucTamTruCuaHoKhac() {
        var f = new TamTruForm();
        f.setNhanKhauId(conA);
        f.setLoai(LoaiTamTru.TAM_VANG);
        f.setTuNgay(NAY);
        f.setDenNgay(LocalDate.now().plusDays(3).toString());
        f.setDiaDiem("Quê");
        f.setLyDo("Thăm nhà");
        Long dot = tamTruService.ghi(hoA, f, "admin").getId();
        khongThay("Không tìm thấy đợt tạm trú, tạm vắng của hộ này", () -> tamTruService.ketThuc(hoB, dot, new KetThucTamTruForm(NAY)));
    }

    // ---------- Một hộ một chủ hộ, dù khai qua đường nào ----------

    private String quanHeCua(Long nguoi) {
        return jdbc.queryForObject("select quan_he_chu_ho from nhan_khau where id = ?", String.class, nguoi);
    }

    @Test
    void hoDaCoChuHoThiKhongDuongNaoThemDuocChuHoNua() {
        String mot = "Hộ đã có chủ hộ, muốn đổi thì dùng Đổi chủ hộ", hai = "Hộ chỉ có một chủ hộ, không khai thêm chủ hộ";
        var f = CuDanTest.nhanKhau("LA3", "Người mới", "1990-01-01");
        f.setQuanHeChuHo("chủ hộ");
        tuChoi("quanHeChuHo", mot, () -> nhanKhauService.them(hoA, f, "admin"));
        f.setNgayChuyenDen(NAY);
        tuChoi("quanHeChuHo", mot, () -> nhanKhauService.chuyenDen(hoA, f, "admin"));

        var doi = new DoiChuHoForm();
        doi.setNhanKhauId(conA);
        doi.setThanhVien(quanHe(chuA));
        doi.getThanhVien().getFirst().setQuanHe("CHỦ HỘ");
        tuChoi("thanhVien", hai, () -> bienDongHoService.doiChuHo(hoA, doi));

        Long conA2 = nguoi(hoA, "LA4");
        var tach = new TachHoForm();
        tach.setMaHo("LM");
        tach.setCanHoId(canHoService.tao(CuDanTest.canHo("LM", "70")).getId());
        tach.setNgayTach(NAY);
        tach.setChuHoId(conA);
        tach.setThanhVien(quanHe(conA, conA2));
        tach.getThanhVien().getLast().setQuanHe("Chủ hộ");
        tuChoi("thanhVien", hai, () -> bienDongHoService.tachHo(hoA, tach, "admin"));

        tach.getThanhVien().getFirst().setQuanHe("Chủ hộ");
        tach.getThanhVien().getLast().setQuanHe("Em");
        Long moi = bienDongHoService.tachHo(hoA, tach, "admin").getId();
        assertThat(jdbc.queryForObject("select chu_ho_id from ho where id = ?", Long.class, moi)).as("ghi Chủ hộ cho đúng người đã chọn thì được").isEqualTo(conA);
        assertThat(BatBien.viPham(jdbc)).isEmpty();
    }

    @Test
    void hoChuaCoChuHoThiNguoiKhaiChuHoLaChuHo() {
        Long ho = ho("LT");
        nguoi(ho, "LT1");
        var f = CuDanTest.nhanKhau("LT2", "Ông Chủ", "1990-01-01");
        f.setQuanHeChuHo(" chủ hộ ");
        Long chu = nhanKhauService.them(ho, f, "admin").getId();
        var h = jdbc.queryForMap("select chu_ho_id, nguoi_dai_dien from ho where id = ?", ho);
        assertThat(((Number) h.get("chu_ho_id")).longValue()).isEqualTo(chu);
        assertThat(h.get("nguoi_dai_dien")).isEqualTo("Ông Chủ");
        assertThat(quanHeCua(chu)).isEqualTo("Chủ hộ");
        assertThat(BatBien.viPham(jdbc)).isEmpty();
    }

    @Test
    void doiChuHoKhongKhaiMotNguoiHaiLan() {
        Long conA2 = nguoi(hoA, "LA4");
        tuChoi("thanhVien", "Có người được khai nhiều lần", () -> doiChu(hoA, conA, chuA, conA2, conA2));
    }

    @Test
    void chuHoCuaHoMoiPhaiLaNguoiTachDi() {
        Long conA2 = nguoi(hoA, "LA4");
        var f = new TachHoForm();
        f.setMaHo("LM");
        f.setCanHoId(canHoService.tao(CuDanTest.canHo("LM", "70")).getId());
        f.setNgayTach(NAY);
        f.setChuHoId(conA2);
        f.setThanhVien(quanHe(conA));
        tuChoi("chuHoId", "Chủ hộ mới phải nằm trong số người tách đi", () -> bienDongHoService.tachHo(hoA, f, "admin"));
    }

    /** Người của hộ cũ ở đây cả năm rồi, nhưng hộ nhận hôm nay mới lập. */
    @Test
    void khongNhapVaoHoTruocNgayHoDoLap() {
        jdbc.update("update ho set ngay_lap = ? where id = ?", LocalDate.now().minusYears(1), hoA);
        jdbc.update("update bien_dong set ngay_hieu_luc = ?", LocalDate.now().minusYears(1));
        var f = nhap(hoB, chuA, conA);
        f.setNgayNhap(LocalDate.now().minusDays(1).toString());
        var e = catchThrowableOfType(NghiepVuException.class, () -> nhapHoService.nhap(hoA, f, "admin"));
        assertThat(e).isNotNull();
        assertThat(e.getLoi()).containsOnlyKeys("ngayNhap");
        f.setNgayNhap(NAY);
        assertThat(nhapHoService.nhap(hoA, f, "admin").getId()).isEqualTo(hoB);
    }

    @Test
    void dotChuaBatDauThiChuaCanhBaoSapHetHan() {
        var f = new TamTruForm();
        f.setNhanKhauId(conA);
        f.setLoai(LoaiTamTru.TAM_VANG);
        f.setTuNgay(LocalDate.now().plusDays(1).toString());
        f.setDenNgay(LocalDate.now().plusDays(3).toString());
        tamTruService.ghi(hoA, f, "admin");
        assertThat(tamTruService.sapHetHan(7)).isEmpty();
        jdbc.update("update tam_tru_tam_vang set tu_ngay = ?", LocalDate.now());
        assertThat(tamTruService.sapHetHan(7)).hasSize(1);
    }

    // ---------- Tài khoản: có hai lớp chặn riêng, "tài khoản gốc" và "chính mình" ----------

    private Long taiKhoan(String ten) {
        return jdbc.queryForObject("select id from tai_khoan where ten_dang_nhap = ?", Long.class, ten);
    }

    private Long quanTriThuHai() {
        jdbc.update("insert into tai_khoan (ten_dang_nhap, mat_khau, ho_ten, vai_tro, hoat_dong) select 'luathiem', mat_khau, 'Quản trị hai', 'QUAN_TRI', true"
                + " from tai_khoan where ten_dang_nhap = 'admin'");
        return taiKhoan("luathiem");
    }

    @Test
    void quanTriKhacKhongDungDuocTaiKhoanGoc() {
        quanTriThuHai();
        Long goc = taiKhoan("admin");
        tuChoi("vaiTro", "Tài khoản quản trị tối cao luôn giữ vai trò QUAN_TRI (*:rwe)", () -> taiKhoanService.doiMaVaiTro(goc, "CHI_XEM", "luathiem"));
        tuChoi("hoatDong", "Không thể khóa tài khoản quản trị tối cao", () -> taiKhoanService.khoa(goc, "luathiem"));
        tuChoi("chung", "Không cấp lại mật khẩu cho tài khoản quản trị tối cao",
                () -> taiKhoanService.capLaiMatKhau(goc, new CapLaiMatKhauRequest("mat-khau-moi"), "luathiem"));
    }

    @Test
    void khongTuTuocQuyenCuaMinh() {
        Long toi = quanTriThuHai();
        tuChoi("vaiTro", "Không thể tự bỏ quyền quản trị của chính mình", () -> taiKhoanService.doiMaVaiTro(toi, "CHI_XEM", "luathiem"));
        tuChoi("hoatDong", "Không thể tự khóa tài khoản đang dùng", () -> taiKhoanService.khoa(toi, "luathiem"));
        tuChoi("chung", "Tài khoản của mình thì đổi ở trang Cá nhân",
                () -> taiKhoanService.capLaiMatKhau(toi, new CapLaiMatKhauRequest("mat-khau-moi"), "luathiem"));
        assertThat(jdbc.queryForObject("select vai_tro from tai_khoan where id = ?", String.class, toi)).isEqualTo("QUAN_TRI");
    }
}
