package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietDeadlock;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.CanHoForm;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.DongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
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
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.dto.SuaKhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.DongGopService;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/**
 * Tám người bấm ngẫu nhiên mọi thao tác ghi trên cùng vài hộ. Deadlock được tự chạy lại nên các test khác vẫn xanh dù khóa sai;
 * ở đây có một lần deadlock là đỏ. Chạy thêm trên MySQL vì chỉ MySQL có khóa đọc và khóa ngầm qua khóa ngoại.
 */
@SpringBootTest
@VoiQuyenQuanTri
class TronThaoTacTest {

    private static final String NAY = LocalDate.now().toString();

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired BienDongHoService bienDongHoService;
    @Autowired NhapHoService nhapHoService;
    @Autowired TamTruService tamTruService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired DongGopService dongGopService;
    @Autowired DieuTietDeadlock dieuTiet;
    @Autowired JdbcTemplate jdbc;

    private final AtomicLong so = new AtomicLong();
    private long phi;
    private long dot;

    @BeforeEach
    void chuanBi() {
        don();
        for (int i = 0; i < 12; i++) {
            long h = hoService.tao(CuDanTest.ho("TR" + i, canHoService.tao(CuDanTest.canHo("TR" + i, "70")).getId(), "Chủ")).getId();
            for (int j = 0; j < 4; j++) nhanKhauService.them(h, nguoiMoi(), "admin");
        }
        jdbc.update("update can_ho set dien_tich = 0 where id % 3 = 0");
        phi = khoanThuService.tao(ThuPhiTest.khoanThu("TRON", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "admin").getId();
        for (int thang = 1; thang <= 2; thang++) kyThuService.lapKy(phi, ThuPhiTest.thang(thang, 2026), "admin");
        var quy = khoanThuService.tao(ThuPhiTest.khoanThu("TRONQ", LoaiKhoanThu.TU_NGUYEN, null, null), "admin");
        var f = new DotDongGopForm();
        f.setTenDot("Đợt");
        f.setNgayBatDau(NAY);
        f.setNgayKetThuc(NAY);
        dot = khoanThuService.moDot(quy.getId(), f, "admin").getId();
    }

    @AfterEach
    void don() {
        ((Map<?, ?>) ReflectionTestUtils.getField(dieuTiet, "theoBang")).clear();
        jdbc.update("update ho set chu_ho_id = null");
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "dong_gop", "dot_dong_gop", "don_gia_khoan_thu", "khoan_thu",
                "tam_tru_tam_vang", "bien_dong", "nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
    }

    private Long chon(String sql, Object... thamSo) {
        var ds = jdbc.queryForList(sql, Long.class, thamSo);
        return ds.isEmpty() ? -1L : ds.get(ThreadLocalRandom.current().nextInt(ds.size()));
    }

    private static boolean motPhan(int n) {
        return ThreadLocalRandom.current().nextInt(n) == 0;
    }

    private NhanKhauForm nguoiMoi() {
        return CuDanTest.nhanKhau("T" + so.incrementAndGet(), "Người", "1990-01-01");
    }

    private static List<QuanHeForm> quanHe(List<Long> ids) {
        return ids.stream().map(id -> {
            var q = new QuanHeForm();
            q.setNhanKhauId(id);
            q.setQuanHe("Con");
            return q;
        }).toList();
    }

    private boolean lamNgauNhien(int viec) {
        long ho = chon("select id from ho where ngay_dong is null");
        var trongHo = jdbc.queryForList("select id from nhan_khau where ho_id = ? and trang_thai = 'DANG_O'", Long.class, ho);
        long nguoi = trongHo.isEmpty() ? -1 : trongHo.get(ThreadLocalRandom.current().nextInt(trongHo.size()));
        long ky = chon("select id from ky_thu");
        // Chỉ nộp vào hai tháng đầu, để các kỳ sau còn hủy và lập lại được.
        long phaiThu = chon("select p.id from khoan_phai_thu p join ky_thu k on k.id = p.ky_thu_id where p.trang_thai = 'DA_LAP' and k.thang <= 2");
        long phieu = chon("select id from lan_nop where trang_thai = 'HOP_LE'");
        switch (viec) {
            case 0, 1 -> nhanKhauService.them(ho, nguoiMoi(), "admin");
            case 2 -> {
                var f = new ChuyenDiForm();
                f.setNgayChuyenDi(NAY);
                nhanKhauService.chuyenDi(ho, nguoi, f, "admin");
            }
            case 3 -> {
                var f = nguoiMoi();
                jdbc.queryForList("select ma_nhan_khau from nhan_khau where trang_thai <> 'DANG_O' limit 1", String.class).forEach(f::setMaNhanKhau);
                f.setNgayChuyenDen(NAY);
                nhanKhauService.chuyenDen(ho, f, "admin");
            }
            case 4 -> {
                var f = new DoiChuHoForm();
                f.setNhanKhauId(nguoi);
                f.setThanhVien(quanHe(trongHo.stream().filter(id -> id != nguoi).toList()));
                bienDongHoService.doiChuHo(ho, f);
            }
            case 5 -> {
                var f = new TachHoForm();
                f.setMaHo("TH" + so.incrementAndGet());
                f.setCanHoId(canHoService.tao(CuDanTest.canHo("TC" + so.incrementAndGet(), "70")).getId());
                f.setNgayTach(NAY);
                f.setChuHoId(nguoi);
                f.setThanhVien(quanHe(List.of(nguoi)));
                bienDongHoService.tachHo(ho, f, "admin");
            }
            case 6 -> {
                if (!motPhan(4)) return false;
                var f = new DongHoForm();
                f.setNgayDong(NAY);
                bienDongHoService.dongHo(ho, f, "admin");
            }
            case 7 -> {
                var f = new TamTruForm();
                f.setNhanKhauId(nguoi);
                f.setLoai(LoaiTamTru.TAM_VANG);
                f.setTuNgay(NAY);
                f.setDenNgay(LocalDate.now().plusDays(3).toString());
                f.setDiaDiem("Quê");
                f.setLyDo("Thăm nhà");
                tamTruService.ghi(ho, f, "admin");
            }
            case 8 -> {
                var f = nguoiMoi();
                f.setHoTen("Tên " + so.incrementAndGet());
                nhanKhauService.sua(ho, nguoi, f);
            }
            case 9 -> {
                jdbc.update("update can_ho set dien_tich = ? where id = ?", motPhan(2) ? 70 : 0, chon("select id from can_ho"));
                if (motPhan(2)) kyThuService.lapLai(ky);
                else kyThuService.lapKy(phi, ThuPhiTest.thang(1 + ThreadLocalRandom.current().nextInt(12), 2026), "admin");
            }
            case 10, 11 -> {
                var f = new NopTienForm();
                f.setKhoanPhaiThuId(phaiThu);
                f.setMaPhien(UUID.randomUUID().toString());
                f.setSoTien("1.000");
                nopTienService.ghi(f, "admin");
            }
            case 12 -> nopTienService.huy(phieu, new HuyGiaoDichForm("nhầm"), "admin");
            case 13 -> nopTienService.dieuChinh(phieu, new DieuChinhGiaoDichForm("2.000", "sửa"), "admin");
            case 14 -> {
                if (motPhan(3)) kyThuService.chotKy(ky, "admin");
                else kyThuService.moChotKy(ky, "admin");
            }
            case 15 -> kyThuService.huyKy(chon("select k.id from ky_thu k where not exists (select 1 from lan_nop l join khoan_phai_thu p"
                    + " on p.id = l.khoan_phai_thu_id where p.ky_thu_id = k.id)"), new HuyGiaoDichForm("nhầm"));
            case 16 -> {
                var f = new HoForm();
                f.setNguoiDaiDien("Chủ");
                f.setSoDienThoai("0912345678");
                hoService.capNhat(ho, f);
            }
            case 17 -> {
                CanHoForm f = CuDanTest.canHo("X", "71");
                canHoService.capNhat(chon("select id from can_ho"), f);
            }
            case 18 -> khoanThuService.capNhat(phi, new SuaKhoanThuForm(khoanThuService.lay(phi).getTenKhoanThu(), "Ghi chú " + so.incrementAndGet(), false));
            case 19 -> {
                if (!motPhan(4)) return false;
                var f = new NhapHoForm();
                f.setHoDichId(chon("select id from ho where ngay_dong is null"));
                f.setNgayNhap(NAY);
                f.setThanhVien(quanHe(trongHo));
                nhapHoService.nhap(ho, f, "admin");
            }
            default -> {
                var f = new DongGopForm();
                f.setDotId(dot);
                f.setHoId(ho);
                f.setMaPhien(UUID.randomUUID().toString());
                f.setSoTien("5.000");
                dongGopService.ghi(f, "admin");
            }
        }
        return true;
    }

    @Test
    void khongDeadlockKhongLoiLaVaDuLieuVanDung() throws Exception {
        var ctx = SecurityContextHolder.getContext();
        long truoc = dieuTiet.soDeadlock();
        var tuChoi = new LongAdder();
        var daXoa = new LongAdder();
        var loiLa = new ConcurrentSkipListMap<String, LongAdder>();
        var xong = new ConcurrentSkipListMap<Integer, LongAdder>();
        long het = System.nanoTime() + TimeUnit.SECONDS.toNanos(Integer.getInteger("tron.giay", 6));
        try (var pool = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 8; i++) {
                pool.submit(() -> {
                    SecurityContextHolder.setContext(ctx);
                    while (System.nanoTime() < het) {
                        int viec = ThreadLocalRandom.current().nextInt(21);
                        try {
                            if (!lamNgauNhien(viec)) continue;
                            xong.computeIfAbsent(viec, k -> new LongAdder()).increment();
                        } catch (NghiepVuException | KhongTimThayException e) {
                            if (e instanceof NghiepVuException) tuChoi.increment();
                            else daXoa.increment();
                        } catch (Throwable e) {
                            loiLa.computeIfAbsent(viec + " " + e, k -> new LongAdder()).increment();
                        }
                    }
                });
            }
        }
        System.out.println("Số lần xong theo loại thao tác: " + xong);
        System.out.printf("TRON xong=%d tuChoi=%d khongThay=%d deadlock=%d%n",
                xong.values().stream().mapToLong(LongAdder::sum).sum(), tuChoi.sum(), daXoa.sum(), dieuTiet.soDeadlock() - truoc);
        assertThat(dieuTiet.soDeadlock()).as("deadlock kể cả đã chạy lại thành công").isEqualTo(truoc);
        assertThat(loiLa).as("lỗi ngoài nghiệp vụ").isEmpty();
        assertThat((Map<?, ?>) ReflectionTestUtils.getField(dieuTiet, "theoBang")).as("bảng đã gặp deadlock").isEmpty();
        assertThat(jdbc.queryForObject("""
                select count(*) from khoan_phai_thu p where p.so_da_thu > p.so_phai_thu or p.so_da_thu <>
                    (select coalesce(sum(l.so_tien), 0) from lan_nop l where l.khoan_phai_thu_id = p.id and l.trang_thai = 'HOP_LE')""",
                Long.class)).as("khoản lệch tiền").isZero();
        assertThat(jdbc.queryForObject("""
                select count(*) from nhan_khau n join ho h on h.id = n.ho_id
                where n.trang_thai = 'DANG_O' and h.ngay_dong is not null""", Long.class)).as("người còn ở trong hộ đã đóng").isZero();
        assertThat(jdbc.queryForObject("""
                select count(*) from ho h join nhan_khau n on n.id = h.chu_ho_id
                where n.ho_id <> h.id or n.trang_thai <> 'DANG_O'""", Long.class)).as("chủ hộ không ở trong hộ").isZero();
    }
}
