package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietDeadlock;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.NhapHoForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.NhapHoService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;

/** Nhập hộ A vào hộ B. Không @Transactional để mỗi thao tác commit thật như khi chạy. */
@SpringBootTest
@VoiQuyenQuanTri
class NhapHoTest {

    private static final LocalDate NAY = LocalDate.now();

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired NhapHoService nhapHoService;
    @Autowired TamTruService tamTruService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired DieuTietDeadlock dieuTiet;
    @Autowired JdbcTemplate jdbc;

    private final AtomicInteger so = new AtomicInteger();
    private Long a;
    private Long b;
    private List<Long> nguoiA;
    private List<Long> nguoiB;

    @BeforeEach
    void chuanBi() {
        don();
        haiHoMoi();
    }

    @AfterEach
    void don() {
        deadlock().clear();
        jdbc.update("update ho set chu_ho_id = null");
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "don_gia_khoan_thu", "khoan_thu", "tam_tru_tam_vang",
                "bien_dong", "nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
    }

    private Map<?, ?> deadlock() {
        return (Map<?, ?>) ReflectionTestUtils.getField(dieuTiet, "theoBang");
    }

    private void haiHoMoi() {
        a = ho(nguoiA = new ArrayList<>(), 3);
        b = ho(nguoiB = new ArrayList<>(), 2);
    }

    private Long ho(List<Long> nguoi, int soNguoi) {
        String ma = "NH" + so.incrementAndGet();
        Long ho = hoService.tao(CuDanTest.ho(ma, canHoService.tao(CuDanTest.canHo(ma, "70")).getId(), "Chủ")).getId();
        for (int i = 0; i < soNguoi; i++) nguoi.add(themNguoi(ho));
        jdbc.update("update ho set chu_ho_id = ? where id = ?", nguoi.getFirst(), ho);
        return ho;
    }

    private Long themNguoi(Long ho) {
        return nhanKhauService.them(ho, CuDanTest.nhanKhau("NH" + so.incrementAndGet(), "Người", "1990-01-01"), "admin").getId();
    }

    private static NhapHoForm form(Long hoDich, List<Long> nguoi, LocalDate ngay) {
        NhapHoForm f = new NhapHoForm();
        f.setHoDichId(hoDich);
        f.setNgayNhap(ngay.toString());
        f.setThanhVien(nguoi.stream().map(id -> {
            QuanHeForm q = new QuanHeForm();
            q.setNhanKhauId(id);
            q.setQuanHe("Cháu");
            return q;
        }).toList());
        return f;
    }

    private void tamVang(Long ho, Long nguoi) {
        TamTruForm f = new TamTruForm();
        f.setNhanKhauId(nguoi);
        f.setLoai(LoaiTamTru.TAM_VANG);
        f.setTuNgay(NAY.toString());
        f.setDenNgay(NAY.plusDays(5).toString());
        f.setDiaDiem("Quê");
        f.setLyDo("Thăm nhà");
        tamTruService.ghi(ho, f, "admin");
    }

    private Long lapKy(int thang) {
        Long phi = khoanThuService.tao(ThuPhiTest.khoanThu("NH" + so.incrementAndGet(), LoaiKhoanThu.BAT_BUOC,
                CachTinh.THEO_DIEN_TICH, "7.000"), "admin").getId();
        return kyThuService.lapKy(phi, ThuPhiTest.thang(thang, 2026), "admin").kyThu().getId();
    }

    private long dem(String sql, Object... thamSo) {
        return jdbc.queryForObject("select count(*) from " + sql, Long.class, thamSo);
    }

    private void tuChoi(String truong, Long ho, NhapHoForm f) {
        assertThatThrownBy(() -> nhapHoService.nhap(ho, f, "admin")).isInstanceOf(NghiepVuException.class)
                .extracting(e -> ((NghiepVuException) e).getLoi(), InstanceOfAssertFactories.MAP).containsKey(truong);
        assertThat(dem("nhan_khau where ho_id = ?", a)).as("bị từ chối thì không ai bị chuyển").isEqualTo(nguoiA.size());
        assertThat(dem("bien_dong where loai <> 'THEM_MOI'")).isZero();
        assertThat(dem("nhat_ky_kiem_toan where hanh_dong = 'NHAP_HO'")).isZero();
    }

    @Test
    void lichSuGhiMotDongDiMotDongDenChoTungNguoi() {
        jdbc.update("delete from bien_dong");
        nhapHoService.nhap(a, form(b, nguoiA, NAY), "canbo");
        String maA = ma("ho", "ma_ho", a), maB = ma("ho", "ma_ho", b);
        assertThat(BienDongHoTest.lichSu(jdbc)).containsExactlyElementsOf(nguoiA.stream()
                .map(id -> ma("nhan_khau", "ma_nhan_khau", id))
                .flatMap(nk -> java.util.stream.Stream.of(nk + " " + maA + " CHUYEN_DI Hộ " + maB + " canbo",
                        nk + " " + maB + " CHUYEN_DEN Hộ " + maA + " canbo")).toList());
    }

    private String ma(String bang, String cot, Long id) {
        return jdbc.queryForObject("select " + cot + " from " + bang + " where id = ?", String.class, id);
    }

    @Test
    void chuyenMoiNguoiRoiDongHoCu() {
        tamVang(a, nguoiA.get(1));
        tamVang(b, nguoiB.get(1));

        Ho nhan = nhapHoService.nhap(a, form(b, nguoiA, NAY), "admin");

        assertThat(nhan.getId()).isEqualTo(b);
        assertThat(nhan.getChuHoId()).isEqualTo(nguoiB.getFirst());
        assertThat(nhan.getCanHo().getMaCanHo()).as("controller còn đọc được sau khi giao dịch đóng").isNotBlank();
        assertThat(dem("nhan_khau where ho_id = ? and trang_thai = 'DANG_O'", b)).isEqualTo(5);
        assertThat(dem("nhan_khau where ho_id = ? and quan_he_chu_ho = 'Cháu'", b)).isEqualTo(3);
        assertThat(dem("ho where id = ? and ngay_dong = ? and chu_ho_id is null and can_ho_dang_o_id is null", a, NAY)).isEqualTo(1);
        assertThat(dem("bien_dong where ho_id = ? and loai = 'CHUYEN_DI'", a)).isEqualTo(3);
        assertThat(dem("bien_dong where ho_id = ? and loai = 'CHUYEN_DEN'", b)).isEqualTo(3);
        assertThat(dem("tam_tru_tam_vang where ho_id = ? and ngay_dung = ?", a, NAY)).isEqualTo(1);
        assertThat(dem("tam_tru_tam_vang where ho_id = ? and ngay_dung is null", b)).as("đợt của hộ nhận giữ nguyên").isEqualTo(1);
        assertThat(dem("nhat_ky_kiem_toan where hanh_dong = 'NHAP_HO'")).isEqualTo(1);
    }

    @Test
    void hoNhanPhaiKhacVaDangHoatDongVaCoChuHo() {
        tuChoi("hoDichId", a, form(null, nguoiA, NAY));
        tuChoi("hoDichId", a, form(a, nguoiA, NAY));
        assertThatThrownBy(() -> nhapHoService.nhap(a, form(-1L, nguoiA, NAY), "admin")).isInstanceOf(KhongTimThayException.class);
        jdbc.update("update ho set chu_ho_id = null where id = ?", b);
        tuChoi("hoDichId", a, form(b, nguoiA, NAY));
        jdbc.update("update ho set ngay_dong = ?, can_ho_dang_o_id = null where id = ?", NAY, b);
        tuChoi("chung", a, form(b, nguoiA, NAY));
    }

    @Test
    void phaiKhaiDungMoiNguoiDangO() {
        tuChoi("thanhVien", a, form(b, nguoiA.subList(0, 2), NAY));
        tuChoi("thanhVien", a, form(b, List.of(), NAY));
        List<Long> thua = new ArrayList<>(nguoiA);
        thua.add(nguoiB.get(1));
        tuChoi("thanhVien", a, form(b, thua, NAY));
        NhapHoForm haiChuHo = form(b, nguoiA, NAY);
        haiChuHo.getThanhVien().getFirst().setQuanHe("chủ hộ");
        tuChoi("thanhVien", a, haiChuHo);
        NhapHoForm banCu = form(b, nguoiA, NAY);
        banCu.setPhienBan(-1L);
        tuChoi("chung", a, banCu);
    }

    @Test
    void conNoThiChuaChoNhap() {
        lapKy(1);
        tuChoi("chung", a, form(b, nguoiA, NAY));
    }

    @Test
    void ngayNhapKhongTruocNgayLapVaBienDongGanNhat() {
        LocalDate giua = NAY.minusDays(50);
        tuChoi("ngayNhap", a, form(b, nguoiA, NAY.plusDays(1)));
        jdbc.update("update bien_dong set ngay_hieu_luc = ?", NAY.minusDays(100));
        for (Long ho : List.of(a, b)) {
            jdbc.update("update ho set ngay_lap = ?", NAY.minusDays(100));
            jdbc.update("update ho set ngay_lap = ? where id = ?", NAY, ho);
            tuChoi("ngayNhap", a, form(b, nguoiA, giua));
        }
        jdbc.update("update ho set ngay_lap = ?", NAY.minusDays(100));
        jdbc.update("update bien_dong set ngay_hieu_luc = ? where nhan_khau_id = ?", NAY, nguoiA.get(2));
        tuChoi("ngayNhap", a, form(b, nguoiA, giua));
    }

    @Test
    void thieuQuyenGhiNhanKhauThiTuChoi() {
        var quanTri = SecurityContextHolder.getContext();
        var canBo = SecurityContextHolder.createEmptyContext();
        canBo.setAuthentication(new TestingAuthenticationToken("canbo", null, "perm:*:r", "perm:ho:w"));
        SecurityContextHolder.setContext(canBo);
        try {
            assertThatThrownBy(() -> nhapHoService.nhap(a, form(b, nguoiA, NAY), "canbo")).isInstanceOf(AccessDeniedException.class);
        } finally {
            SecurityContextHolder.setContext(quanTri);
        }
        assertThat(dem("nhan_khau where ho_id = ?", a)).isEqualTo(3);
    }

    /** A vào B và B vào A cùng lúc: đúng một bên thành công, bên kia thấy hộ đã đóng. */
    @Test
    void nhapNguocChieuCungLuc() throws Exception {
        for (int i = 0; i < 15; i++) {
            haiHoMoi();
            Long x = a, y = b;
            NhapHoForm xuoi = form(y, nguoiA, NAY), nguoc = form(x, nguoiB, NAY);
            assertThat(cungLuc(() -> nhapHoService.nhap(x, xuoi, "admin"), () -> nhapHoService.nhap(y, nguoc, "admin")))
                    .filteredOn(Ho.class::isInstance).hasSize(1);
        }
    }

    /** Lập kỳ chen vào thì hoặc hộ có nợ và không nhập được, hoặc hộ đã đóng và không có khoản nào. */
    @Test
    void lapKyCungLucKhongDeLaiHoDaDongConNo() throws Exception {
        for (int i = 0; i < 12; i++) {
            haiHoMoi();
            Long x = a;
            int thang = i + 1;
            NhapHoForm f = form(b, nguoiA, NAY);
            cungLuc(() -> nhapHoService.nhap(x, f, "admin"), () -> lapKy(thang));
            assertThat(dem("khoan_phai_thu p join ho h on h.id = p.ho_id where h.ngay_dong is not null")).isZero();
        }
    }

    @Test
    void themNguoiCungLucKhongAiBiBoLaiHoDaDong() throws Exception {
        for (int i = 0; i < 15; i++) {
            haiHoMoi();
            Long x = a;
            NhapHoForm f = form(b, nguoiA, NAY);
            cungLuc(() -> nhapHoService.nhap(x, f, "admin"), () -> themNguoi(x));
            assertThat(dem("nhan_khau n join ho h on h.id = n.ho_id where n.trang_thai = 'DANG_O' and h.ngay_dong is not null")).isZero();
        }
    }

    private List<Object> cungLuc(Callable<?> viec1, Callable<?> viec2) throws Exception {
        long truoc = dieuTiet.soDeadlock();
        AtomicInteger luot = new AtomicInteger();
        List<Object> kq = GiaoDichNopTienTest.chayCungLucBatLoi(2, () -> (luot.getAndIncrement() == 0 ? viec1 : viec2).call());
        assertThat(kq).allSatisfy(o -> {
            if (o instanceof Exception e) assertThat(e).isInstanceOf(NghiepVuException.class);
        });
        assertThat(dieuTiet.soDeadlock() - truoc).as("vướng thì chỉ một lần rồi xong").isLessThanOrEqualTo(1);
        return kq;
    }
}
