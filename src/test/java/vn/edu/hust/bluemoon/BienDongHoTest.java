package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.dto.TachHoForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.service.BienDongHoService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/** Đổi chủ hộ, tách hộ, đóng hộ. Không @Transactional để mỗi thao tác commit thật như khi chạy. */
@SpringBootTest
@AutoConfigureMockMvc
@VoiQuyenQuanTri
class BienDongHoTest {

    private static final String NAY = LocalDate.now().toString();

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired BienDongHoService bienDongHoService;
    @Autowired TamTruService tamTruService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate tx;
    @Autowired MockMvc mvc;

    private final ExecutorService luong = Executors.newFixedThreadPool(2);
    private Long can1;
    private Long can2;
    private Ho ho;
    private NhanKhau an;
    private NhanKhau binh;
    private NhanKhau chau;

    @BeforeEach
    void chuanBi() {
        don();
        can1 = canHoService.tao(CuDanTest.canHo("BD1", "80")).getId();
        can2 = canHoService.tao(CuDanTest.canHo("BD2", "60")).getId();
        ho = hoService.tao(CuDanTest.ho("HBD1", can1, "Nguyễn Văn An"));
        an = them("BD01", "Nguyễn Văn An");
        binh = them("BD02", "Trần Thị Bình");
        chau = them("BD03", "Nguyễn Minh Châu");
        bienDongHoService.doiChuHo(ho.getId(), chuHo(an, quanHe(binh, "Vợ"), quanHe(chau, "Con")));
    }

    @AfterEach
    void ketThuc() throws Exception {
        luong.shutdownNow();
        assertThat(luong.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        don();
    }

    private void don() {
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "khoan_thu", "tam_tru_tam_vang", "bien_dong",
                "nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
    }

    private NhanKhau them(String ma, String ten) {
        return nhanKhauService.them(ho.getId(), CuDanTest.nhanKhau(ma, ten, "1990-01-01"), "admin");
    }

    private static QuanHeForm quanHe(NhanKhau n, String ten) {
        QuanHeForm q = new QuanHeForm();
        q.setNhanKhauId(n.getId());
        q.setQuanHe(ten);
        return q;
    }

    private static DoiChuHoForm chuHo(NhanKhau n, QuanHeForm... conLai) {
        DoiChuHoForm f = new DoiChuHoForm();
        f.setNhanKhauId(n.getId());
        f.setThanhVien(Arrays.asList(conLai));
        return f;
    }

    private TachHoForm tach(String ma, Long canHoId, NhanKhau chuHoMoi, QuanHeForm... nguoi) {
        TachHoForm f = new TachHoForm();
        f.setMaHo(ma);
        f.setCanHoId(canHoId);
        f.setNgayTach(NAY);
        f.setChuHoId(chuHoMoi.getId());
        f.setThanhVien(Arrays.asList(nguoi));
        return f;
    }

    private static NgungHoatDongHoForm dong() {
        NgungHoatDongHoForm f = new NgungHoatDongHoForm();
        f.setNgayDong(NAY);
        f.setNoiChuyenDen("Hải Phòng");
        return f;
    }

    private Object cot(String cot, String bang, Long id) {
        return jdbc.queryForMap("select " + cot + " as c from " + bang + " where id = ?", id).get("c");
    }

    private KhoanPhaiThu lapPhi() {
        var phi = khoanThuService.tao(ThuPhiTest.khoanThu("BD_VS", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "30.000"), "admin");
        Long ky = kyThuService.lapKy(phi.getId(), ThuPhiTest.thang(9, 2026), "admin").kyThu().getId();
        return kyThuService.dsPhaiThu(ky).stream().filter(p -> p.getHo().getId().equals(ho.getId())).findFirst().orElseThrow();
    }

    // ----- Lịch sử cư trú -----

    @Test
    void lichSuGhiDungHoLoaiNoiDiNoiDenVaNguoiGhi() {
        jdbc.update("delete from bien_dong");
        nhanKhauService.chuyenDi(ho.getId(), chau.getId(), CuDanTest.chuyenDi(NAY), "canbo");
        var den = CuDanTest.nhanKhau("BD03", "Nguyễn Minh Châu", "1990-01-01");
        den.setNgayChuyenDen(NAY);
        den.setNoiChuyenTu("Huế");
        nhanKhauService.chuyenDen(ho.getId(), den, "canbo");
        bienDongHoService.tachHo(ho.getId(), tach("HBD2", can2, binh, quanHe(binh, null), quanHe(chau, "Con")), "thuky");
        bienDongHoService.ngungHoatDongHo(ho.getId(), dong(), "truongban");
        assertThat(lichSu(jdbc)).containsExactly(
                "BD03 HBD1 CHUYEN_DI " + CuDanTest.chuyenDi(NAY).getNoiChuyenDen() + " canbo",
                "BD03 HBD1 CHUYEN_DEN Huế canbo",
                "BD02 HBD1 CHUYEN_DI Tách sang hộ HBD2 thuky", "BD02 HBD2 CHUYEN_DEN Tách từ hộ HBD1 thuky",
                "BD03 HBD1 CHUYEN_DI Tách sang hộ HBD2 thuky", "BD03 HBD2 CHUYEN_DEN Tách từ hộ HBD1 thuky",
                "BD01 HBD1 CHUYEN_DI Hải Phòng truongban");
    }

    /** Mỗi dòng: mã nhân khẩu, mã hộ, loại, địa điểm, người ghi; theo thứ tự ghi. */
    static List<String> lichSu(JdbcTemplate jdbc) {
        return jdbc.query("""
                select n.ma_nhan_khau, h.ma_ho, b.loai, b.dia_diem, b.nguoi_ghi from bien_dong b
                join nhan_khau n on n.id = b.nhan_khau_id join ho h on h.id = b.ho_id order by b.id""",
                (r, i) -> String.join(" ", r.getString(1), r.getString(2), r.getString(3), r.getString(4), r.getString(5)));
    }

    // ----- Chủ hộ -----

    @Test
    void chuHoLaNhanKhauVaTenDiTheoNguoiDo() {
        assertThat(cot("chu_ho_id", "ho", ho.getId())).isEqualTo(an.getId());
        Ho sau = bienDongHoService.doiChuHo(ho.getId(), chuHo(binh, quanHe(an, "Chồng"), quanHe(chau, null)));
        assertThat(sau.getNguoiDaiDien()).isEqualTo("Trần Thị Bình");
        assertThat(nhanKhauService.dangO(ho.getId())).extracting(NhanKhau::getQuanHeChuHo)
                .as("quan hệ với chủ hộ cũ không được sót lại").containsExactly("Chồng", "Chủ hộ", null);
        assertThat(jdbc.queryForObject("select count(*) from nhat_ky_kiem_toan where hanh_dong = 'DOI_CHU_HO'", Integer.class))
                .isEqualTo(2);
    }

    @Test
    void doiChuHoPhaiDuMoiNguoiConLaiVaDungNguoiDangO() {
        assertThatThrownBy(() -> bienDongHoService.doiChuHo(ho.getId(), chuHo(binh, quanHe(an, "Chồng"))))
                .isInstanceOf(NghiepVuException.class).hasMessageContaining("đã thay đổi");
        nhanKhauService.chuyenDi(ho.getId(), chau.getId(), CuDanTest.chuyenDi(NAY), "admin");
        assertThatThrownBy(() -> bienDongHoService.doiChuHo(ho.getId(), chuHo(chau, quanHe(an, null), quanHe(binh, null))))
                .hasMessageContaining("không còn ở trong hộ");
        DoiChuHoForm cu = chuHo(binh, quanHe(an, "Chồng"));
        cu.setPhienBan(0L);
        assertThatThrownBy(() -> bienDongHoService.doiChuHo(ho.getId(), cu)).hasMessageContaining("người khác cập nhật");
        assertThat(cot("chu_ho_id", "ho", ho.getId())).isEqualTo(an.getId());
    }

    @Test
    void khongSuaTayTenKhiDaGanChuHoNhungVanSuaSoDienThoai() {
        HoForm f = CuDanTest.ho(null, null, "Tên khác");
        assertThatThrownBy(() -> hoService.capNhat(ho.getId(), f)).hasMessageContaining("Đổi chủ hộ");
        f.setNguoiDaiDien("Nguyễn Văn An");
        f.setSoDienThoai("0912345678");
        assertThat(hoService.capNhat(ho.getId(), f).getSoDienThoai()).isEqualTo("0912345678");
    }

    @Test
    void chuHoChiDiDuocKhiLaNguoiCuoiCung() {
        assertThatThrownBy(() -> nhanKhauService.chuyenDi(ho.getId(), an.getId(), CuDanTest.chuyenDi(NAY), "admin"))
                .hasMessageContaining("đang là chủ hộ");
        for (NhanKhau n : List.of(binh, chau, an)) {
            nhanKhauService.chuyenDi(ho.getId(), n.getId(), CuDanTest.chuyenDi(NAY), "admin");
        }
        assertThat(cot("chu_ho_id", "ho", ho.getId())).isNull();
        assertThat(cot("nguoi_dai_dien", "ho", ho.getId())).as("còn tên để liên hệ thu nợ").isEqualTo("Nguyễn Văn An");
    }

    // ----- Tách hộ -----

    @Test
    void tachHoChuyenNguoiGhiLichSuHaiBenVaDungTamTru() {
        TamTruForm tv = new TamTruForm();
        tv.setNhanKhauId(chau.getId());
        tv.setLoai(LoaiTamTru.TAM_VANG);
        tv.setTuNgay(NAY);
        tv.setDenNgay(LocalDate.now().plusMonths(1).toString());
        tamTruService.ghi(ho.getId(), tv, "admin");

        Ho moi = bienDongHoService.tachHo(ho.getId(), tach("hbd2", can2, binh, quanHe(binh, null), quanHe(chau, "Con")), "canbo");

        assertThat(nhanKhauService.dangO(ho.getId())).extracting(NhanKhau::getMaNhanKhau).containsExactly("BD01");
        assertThat(nhanKhauService.dangO(moi.getId())).extracting(NhanKhau::getMaNhanKhau, NhanKhau::getQuanHeChuHo)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("BD02", "Chủ hộ"), org.assertj.core.groups.Tuple.tuple("BD03", "Con"));
        assertThat(cot("chu_ho_id", "ho", moi.getId())).isEqualTo(binh.getId());
        assertThat(cot("nguoi_dai_dien", "ho", moi.getId())).isEqualTo("Trần Thị Bình");
        assertThat(jdbc.queryForObject("select count(*) from bien_dong where ho_id = ? and loai = 'CHUYEN_DI'", Integer.class, ho.getId())).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from bien_dong where ho_id = ? and loai = 'CHUYEN_DEN'", Integer.class, moi.getId())).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from tam_tru_tam_vang where ngay_dung is not null", Integer.class)).isEqualTo(1);
    }

    @Test
    void tachHoSaiThiKhongDoiGi() {
        record Sai(TachHoForm form, String loi) {}
        TachHoForm truocNgay = tach("HBD2", can2, binh, quanHe(binh, null));
        truocNgay.setNgayTach(LocalDate.now().minusDays(1).toString());
        for (Sai s : List.of(
                new Sai(tach("HBD2", can2, an, quanHe(an, null)), "đổi chủ hộ trước"),
                new Sai(tach("HBD2", can2, an, quanHe(an, null), quanHe(binh, null), quanHe(chau, null)), "ít nhất một người"),
                new Sai(tach("HBD2", can2, chau, quanHe(binh, null)), "số người tách đi"),
                new Sai(tach("HBD2", can1, binh, quanHe(binh, null)), "đã có hộ"),
                new Sai(tach("HBD1", can2, binh, quanHe(binh, null)), "Mã hộ đã tồn tại"),
                new Sai(truocNgay, "Trần Thị Bình"))) {
            assertThatThrownBy(() -> bienDongHoService.tachHo(ho.getId(), s.form(), "admin"))
                    .isInstanceOf(NghiepVuException.class).hasMessageContaining(s.loi());
        }
        assertThat(nhanKhauService.dangO(ho.getId())).hasSize(3);
        assertThat(jdbc.queryForObject("select count(*) from ho", Integer.class)).isEqualTo(1);
    }

    // ----- Đóng hộ -----

    @Test
    void conNoThiChuaDongDuocNopDuRoiDongThiTraCanVaGiuLichSu() {
        KhoanPhaiThu p = lapPhi();
        assertThatThrownBy(() -> bienDongHoService.ngungHoatDongHo(ho.getId(), dong(), "admin")).hasMessageContaining("1 khoản chưa nộp đủ");
        assertThat(nhanKhauService.dangO(ho.getId())).hasSize(3);

        nopTienService.ghi(ThuPhiTest.nop(p, "30.000"), "thuquy");
        bienDongHoService.ngungHoatDongHo(ho.getId(), dong(), "canbo");

        assertThat(nhanKhauService.dangO(ho.getId())).isEmpty();
        assertThat(hoService.chiTiet(ho.getId()).lichSu()).hasSize(6);
        assertThat(nopTienService.thuPhiCuaHo(ho.getId(), true).phaiThu()).hasSize(1);
        Ho sau = hoService.tao(CuDanTest.ho("HBD9", can1, "Người đến sau"));
        assertThat(sau.getId()).as("căn hộ đã được trả").isNotNull();
    }

    @Test
    void hoDaDongKhongSuaKhongNhanNguoiKhongBiLapPhi() {
        bienDongHoService.ngungHoatDongHo(ho.getId(), dong(), "admin");
        Long id = ho.getId();
        List<Callable<Object>> cam = List.of(
                () -> nhanKhauService.them(id, CuDanTest.nhanKhau("BD09", "Người mới", "1990-01-01"), "admin"),
                () -> hoService.capNhat(id, CuDanTest.ho(null, null, "Tên khác")),
                () -> bienDongHoService.ngungHoatDongHo(id, dong(), "admin"));
        for (var lenh : cam) assertThatThrownBy(lenh::call).hasMessageContaining("đã đóng");
        hoService.tao(CuDanTest.ho("HBD8", can2, "Hộ khác"));
        var phi = khoanThuService.tao(ThuPhiTest.khoanThu("BD_VS", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "30.000"), "admin");
        assertThat(kyThuService.lapKy(phi.getId(), ThuPhiTest.thang(9, 2026), "admin").soLapMoi()).isEqualTo(1);
        assertThat(nopTienService.thuPhiCuaHo(id, true).phaiThu()).isEmpty();
    }

    @Test
    void csdlChanHaiHoDangOChungMotCan() {
        assertThatThrownBy(() -> jdbc.update("""
                insert into ho (ma_ho, can_ho_id, can_ho_dang_o_id, nguoi_dai_dien, ngay_lap) values ('LACH', ?, ?, 'X', current_date)
                """, can1, can1)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("""
                insert into ho (ma_ho, can_ho_id, nguoi_dai_dien, ngay_lap) values ('LACH', ?, 'X', current_date)
                """, can1)).as("hộ đang ở phải khai căn đang chiếm; MySQL báo CHECK bằng lỗi chưa phân loại")
                .isInstanceOf(DataAccessException.class).hasMessageContaining("ck_ho_dang_o");
    }

    // ----- Hai người làm cùng lúc -----

    private <T> Future<T> chay(Callable<T> lenh) {
        var ctx = SecurityContextHolder.getContext();
        return luong.submit(() -> {
            SecurityContextHolder.setContext(ctx);
            try {
                return lenh.call();
            } finally {
                SecurityContextHolder.clearContext();
            }
        });
    }

    /** Chạy lệnh một rồi giữ giao dịch, cho lệnh hai chen vào; lệnh hai phải chờ và thấy kết quả của lệnh một. */
    private Future<?> chenVao(Runnable mot, Callable<?> hai) throws Exception {
        var xongMot = new CountDownLatch(1);
        var tha = new CountDownLatch(1);
        var a = chay(() -> {
            tx.executeWithoutResult(s -> {
                mot.run();
                s.flush();
                xongMot.countDown();
                try {
                    tha.await(10, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            return null;
        });
        assertThat(xongMot.await(5, TimeUnit.SECONDS)).isTrue();
        var b = chay(hai);
        Thread.sleep(300);
        assertThat(b.isDone()).as("phải chờ người trước xong").isFalse();
        tha.countDown();
        a.get(5, TimeUnit.SECONDS);
        return b;
    }

    @Test
    void dangLapPhiThiDongHoPhaiChoVaThayKhoanNoMoi() throws Exception {
        var b = chenVao(this::lapPhi, () -> bienDongHoService.ngungHoatDongHo(ho.getId(), dong(), "admin"));
        assertThatThrownBy(() -> b.get(5, TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class)
                .hasMessageContaining("chưa nộp đủ");
    }

    @Test
    void dangDongHoThiLapPhiPhaiChoVaBoQuaHoDo() throws Exception {
        hoService.tao(CuDanTest.ho("HBD8", can2, "Hộ khác"));
        var phi = khoanThuService.tao(ThuPhiTest.khoanThu("BD_VS", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "30.000"), "admin");
        var b = chenVao(() -> bienDongHoService.ngungHoatDongHo(ho.getId(), dong(), "admin"),
                () -> kyThuService.lapKy(phi.getId(), ThuPhiTest.thang(9, 2026), "admin"));
        b.get(5, TimeUnit.SECONDS);
        assertThat(nopTienService.thuPhiCuaHo(ho.getId(), true).phaiThu()).as("hộ đã đóng không được có khoản mới").isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from khoan_phai_thu", Integer.class)).isEqualTo(1);
    }

    @Test
    void dangDongHoThiThemNguoiPhaiChoRoiBiTuChoi() throws Exception {
        var b = chenVao(() -> bienDongHoService.ngungHoatDongHo(ho.getId(), dong(), "admin"), () -> them("BD09", "Người mới"));
        assertThatThrownBy(() -> b.get(5, TimeUnit.SECONDS)).hasMessageContaining("đã đóng");
        assertThat(nhanKhauService.dangO(ho.getId())).isEmpty();
    }

    @Test
    void dangThemNguoiThiChuHoCuoiCungKhongDiDuoc() throws Exception {
        for (NhanKhau n : List.of(binh, chau)) nhanKhauService.chuyenDi(ho.getId(), n.getId(), CuDanTest.chuyenDi(NAY), "admin");
        var b = chenVao(() -> them("BD09", "Người mới"),
                () -> nhanKhauService.chuyenDi(ho.getId(), an.getId(), CuDanTest.chuyenDi(NAY), "admin"));
        assertThatThrownBy(() -> b.get(5, TimeUnit.SECONDS)).hasMessageContaining("đang là chủ hộ");
    }

    @Test
    void haiHoCungTachVaoMotCanThiChiMotDuoc() throws Exception {
        var ds = new ArrayList<Future<Ho>>();
        var bat = new CountDownLatch(1);
        for (var x : List.of(tach("HBD2", can2, binh, quanHe(binh, null)), tach("HBD3", can2, chau, quanHe(chau, null)))) {
            ds.add(chay(() -> {
                bat.await();
                return bienDongHoService.tachHo(ho.getId(), x, "admin");
            }));
        }
        bat.countDown();
        int xong = 0;
        for (var d : ds) {
            try {
                d.get(10, TimeUnit.SECONDS);
                xong++;
            } catch (ExecutionException e) {
                assertThat(e).hasMessageContaining("đã có hộ");
            }
        }
        assertThat(xong).isEqualTo(1);
        assertThat(nhanKhauService.dangO(ho.getId())).hasSize(2);
    }

    // ----- HTTP và phân quyền -----

    private static UserRequestPostProcessor quyen(String... ds) {
        return user("canbo").authorities(Arrays.stream(ds).map(q ->
                new org.springframework.security.core.authority.SimpleGrantedAuthority("perm:" + q)).toList());
    }

    private static final String[] CAN_BO_CU_DAN = {"can_ho:r", "can_ho:w", "ho:r", "ho:w", "nhan_khau:r", "nhan_khau:w",
            "nhan_khau:e", "bien_dong:r", "bien_dong:w", "tam_tru_tam_vang:r", "tam_tru_tam_vang:w"};

    @Test
    void canBoCuDanLamDuocCaBaViecQuaApi() throws Exception {
        lapPhi();
        var canBo = quyen(CAN_BO_CU_DAN);
        String url = "/api/ho/" + ho.getId();
        mvc.perform(post(url + "/chu-ho").with(canBo).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"nhanKhauId\":%d,\"thanhVien\":[{\"nhanKhauId\":%d,\"quanHe\":\"Chồng\"},{\"nhanKhauId\":%d,\"quanHe\":\"Con\"}]}"
                                .formatted(binh.getId(), an.getId(), chau.getId())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.chuHoId").value(binh.getId()));
        mvc.perform(put(url).with(canBo).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nguoiDaiDien\":\"Trần Thị Bình\",\"soDienThoai\":\"0912345678\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.chuHoId").value(binh.getId()));
        mvc.perform(get("/api/ho?q=HBD1").with(canBo)).andExpect(jsonPath("$[0].chuHoId").value(binh.getId()));
        mvc.perform(post(url + "/tach").with(canBo).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"maHo\":\"HBD2\",\"canHoId\":%d,\"ngayTach\":\"%s\",\"chuHoId\":%d,\"thanhVien\":[{\"nhanKhauId\":%d}]}"
                                .formatted(can2, NAY, an.getId(), an.getId())))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.maCanHo").value("BD2"))
                .andExpect(jsonPath("$.chuHoId").value(an.getId()));
        mvc.perform(post(url + "/dong").with(canBo).contentType(MediaType.APPLICATION_JSON).content("{\"ngayDong\":\"" + NAY + "\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.chung").isNotEmpty());
        jdbc.update("update khoan_phai_thu set so_da_thu = so_phai_thu");
        mvc.perform(post(url + "/dong").with(canBo).contentType(MediaType.APPLICATION_JSON).content("{\"ngayDong\":\"" + NAY + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ngayDong").value(NAY)).andExpect(jsonPath("$.chuHoId").isEmpty());
    }

    @Test
    void chiXemThiBiTuChoiVaDuLieuRongBaoLoiDung() throws Exception {
        for (String viec : List.of("chu-ho", "tach", "dong")) {
            String url = "/api/ho/" + ho.getId() + "/" + viec;
            String day = "{\"nhanKhauId\":1,\"chuHoId\":1,\"maHo\":\"HBD9\",\"canHoId\":" + can2 + ",\"thanhVien\":[{\"nhanKhauId\":1,\"quanHe\":\"Con\"}],\"ngayDong\":\"" + NAY + "\",\"ngayTach\":\"" + NAY + "\"}";
            mvc.perform(post(url).with(quyen("ho:r", "nhan_khau:r")).contentType(MediaType.APPLICATION_JSON).content(day))
                    .andExpect(status().isForbidden());
            for (String xau : List.of("{}", "{\"nhanKhauId\":1,\"chuHoId\":1,\"thanhVien\":[null]}")) {
                mvc.perform(post(url).with(quyen(CAN_BO_CU_DAN)).contentType(MediaType.APPLICATION_JSON).content(xau))
                        .andExpect(status().isBadRequest());
            }
            mvc.perform(post("/api/ho/999999999/" + viec).with(quyen(CAN_BO_CU_DAN)).contentType(MediaType.APPLICATION_JSON).content(day))
                    .andExpect(status().isNotFound());
        }
    }

    /** Mốc là biến động đầu tiên: người đã đi rồi quay lại vẫn không thể sinh sau lần đến đầu. */
    @Test
    void khongSuaNgaySinhThanhSauBienDongDauTien() {
        LocalDate nay = LocalDate.now();
        jdbc.update("update ho set ngay_lap = ? where id = ?", nay.minusDays(30), ho.getId());
        var f = CuDanTest.nhanKhau("BD09", "Bé Chín", "2020-01-01");
        f.setNgayChuyenDen(nay.minusDays(20).toString());
        Long id = nhanKhauService.chuyenDen(ho.getId(), f, "canbo").getId();
        nhanKhauService.chuyenDi(ho.getId(), id, CuDanTest.chuyenDi(nay.minusDays(10).toString()), "canbo");
        f.setNgayChuyenDen(nay.minusDays(5).toString());
        nhanKhauService.chuyenDen(ho.getId(), f, "canbo");
        var sua = CuDanTest.nhanKhau("BD09", "Bé Chín", nay.minusDays(19).toString());
        assertThatThrownBy(() -> nhanKhauService.sua(ho.getId(), id, sua)).hasMessageContaining("Ngày sinh");
        sua.setNgaySinh(nay.minusDays(20).toString());
        assertThat(nhanKhauService.sua(ho.getId(), id, sua).getNgaySinh()).isEqualTo(nay.minusDays(20));
    }
}
