package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.service.BienDongHoService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhPhaiThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.DonGiaForm;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.dto.SuaKhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.ThangNam;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.CongNoService;
import vn.edu.hust.bluemoon.thuphi.service.DongGopService;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;
import vn.edu.hust.bluemoon.thuphi.service.ThongKeService;

/**
 * Một cuốn sổ thu phí viết lại bằng vài record trong RAM, theo tài liệu chứ không theo code. Mỗi bước chọn ngẫu nhiên một thao tác, làm
 * trên cả hai rồi so: được hay bị từ chối, từng dòng trong CSDL, và mọi báo cáo. Đồng hồ chỉnh được nên qua ngày, qua hạn nộp cũng được thử.
 */
@SpringBootTest
@VoiQuyenQuanTri
class MoHinhThuPhiTest extends MoHinhNgauNhien {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired BienDongHoService bienDongHoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired DongGopService dongGopService;
    @Autowired CongNoService congNoService;
    @Autowired ThongKeService thongKeService;
    @Autowired NhatKyKiemToanService nhatKyService;

    // ---------- Cuốn sổ ----------

    /** Diện tích tính bằng phần trăm m², 0 là chưa có. Tiền tính bằng đồng. */
    private static final class Ho { long id, canHoId, dienTich; String ma; boolean dong; }
    private static final class Khoan { long id, gia; String ma; boolean batBuoc, theoHo, ngung; TreeMap<YearMonth, Long> bangGia = new TreeMap<>(); }
    /** Có cả tháng cùng số ở năm khác nhau và tháng hai bên giao thừa: so theo tháng mà quên năm thì phải lộ ra. */
    private static final List<YearMonth> CAC_THANG = Stream.of("2025-02", "2025-12", "2026-01", "2026-02", "2026-12", "2027-01").map(YearMonth::parse).toList();

    private static final class Ky { long id, gia; Khoan khoan; YearMonth thang; LocalDate han; boolean chot; }
    private static final class No { long id; Ky ky; Ho ho; Long phaiThu; long daThu; Long conThieu() { return phaiThu == null ? null : phaiThu - daThu; } }
    private static final class Phieu { long id, tien; No no; Dot dot; Ho ho; String phien, hinhThuc, nguoi; LocalDateTime luc; boolean huy; Object form; }
    private static final class Dot { long id; Khoan khoan; LocalDate tu, den; }

    private final List<Ho> cacHo = new ArrayList<>();
    private final List<Khoan> cacKhoan = new ArrayList<>();
    private final List<Ky> cacKy = new ArrayList<>();
    private final List<No> cacNo = new ArrayList<>();
    private final List<Phieu> cacPhieu = new ArrayList<>();
    private final List<Dot> cacDot = new ArrayList<>();

    private boolean laAdmin() { return toi.equals("admin"); }
    private static long gia(Khoan k, YearMonth t) { var e = k.bangGia.floorEntry(t); return e == null ? k.gia : e.getValue(); }

    private static Long tinh(Ky k, Ho h) {
        if (k.khoan.theoHo) return k.gia;
        return h.dienTich == 0 ? null : (h.dienTich * k.gia + 50) / 100;
    }

    private static String tien(long x) { return String.valueOf(x); }
    private static long dong(BigDecimal x) { return x.longValueExact(); }

    private void vaoVai(String ten) {
        toi = ten;
        String quyen = ten.equals("admin") ? "*:rwe" : jdbc.queryForObject("select quyen_chuoi from vai_tro where ma_vai_tro = ?", String.class,
                ten.equals("thuphi") ? "CAN_BO_THU_PHI" : "THU_QUY");
        var ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(new UsernamePasswordAuthenticationToken(ten, "x", AuthorityUtils.createAuthorityList(QuyenChuoi.moRongAuthorities(quyen))));
        SecurityContextHolder.setContext(ctx);
    }

    // ---------- Các thao tác ----------

    private void lapKy() {
        Khoan k = chon(cacKhoan, x -> x.batBuoc && !x.ngung);
        YearMonth t = chon(CAC_THANG);
        Ky cu = cacKy.stream().filter(x -> x.khoan == k && x.thang.equals(t)).findFirst().orElse(null);
        String vi = !k.batBuoc ? "khoản tự nguyện" : cu != null ? cu.chot ? "đã chốt" : null : k.ngung ? "đã ngừng" : null; // kỳ đã có thì là lập bổ sung
        LocalDate han = r.nextInt(4) == 0 ? null : t.atDay(1 + r.nextInt(28));
        var f = ThuPhiTest.thang(t.getMonthValue(), t.getYear());
        f.setHanNop(han == null ? null : han.toString());
        if (han != null && cu == null && vi == null && han.isBefore(nay())) f.setHanNop((han = nay().plusDays(r.nextInt(5))).toString());
        LocalDate hanCuoi = han;
        var kq = buoc("lapKy", k.ma + " " + t + " hạn " + han, vi, () -> kyThuService.lapKy(k.id, f, toi));
        if (kq == null) return;
        Ky ky = cu;
        if (ky == null) {
            ky = new Ky();
            ky.khoan = k; ky.thang = t; ky.gia = gia(k, t); ky.han = hanCuoi;
            ky.id = jdbc.queryForObject("select id from ky_thu where khoan_thu_id = ? and nam = ? and thang = ?", Long.class, k.id, t.getYear(), t.getMonthValue());
            cacKy.add(ky);
        }
        boSung(ky);
    }

    private void lapLai() {
        Ky ky = chon(cacKy, x -> !x.chot);
        if (ky == null) return;
        String vi = ky.chot ? "đã chốt" : null;
        if (buoc("lapLai", ten(ky), vi, () -> kyThuService.lapLai(ky.id)) != null) boSung(ky);
    }

    /** Hộ đang ở mà chưa có dòng thì thêm; dòng trước đây chưa tính được thì tính lại. Dòng đã tính giữ nguyên. */
    private void boSung(Ky ky) {
        for (Ho h : cacHo) {
            No n = cacNo.stream().filter(x -> x.ky == ky && x.ho == h).findFirst().orElse(null);
            if (h.dong) continue;
            if (n == null) {
                n = new No();
                n.ky = ky; n.ho = h;
                n.id = jdbc.queryForList("select id from khoan_phai_thu where ky_thu_id = ? and ho_id = ?", Long.class, ky.id, h.id).stream().findFirst().orElse(-1L);
                cacNo.add(n);
            }
            if (n.phaiThu == null) n.phaiThu = tinh(ky, h);
        }
    }

    private static String ten(Ky k) { return k.khoan.ma + "/" + k.thang; }
    private static String ten(No n) { return ten(n.ky) + "/" + n.ho.ma + " (" + n.daThu + "/" + n.phaiThu + ")"; }

    private String hinhThuc() { return r.nextBoolean() ? "TIEN_MAT" : "CHUYEN_KHOAN"; }

    /** Hay chọn đúng biên: vừa đủ, thừa một đồng, một đồng. */
    private long soTien(long con) {
        return switch (r.nextInt(6)) {
            case 0 -> con;
            case 1 -> con + 1;
            case 2 -> 1;
            case 3 -> 0;
            default -> 1 + (long) (r.nextDouble() * Math.max(1, con));
        };
    }

    private void nop() {
        No n = chon(cacNo, x -> !x.ky.chot && x.phaiThu != null && x.conThieu() > 0);
        if (n == null) return;
        long t = soTien(n.phaiThu == null ? 1000 : n.conThieu());
        String vi = t <= 0 ? "tiền phải dương" : n.ky.chot ? "đã chốt" : n.phaiThu == null ? "chưa tính được" : t > n.conThieu() ? "vượt còn thiếu" : null;
        var f = ThuPhiTest.nop(kyThuService.dsPhaiThu(n.ky.id).stream().filter(p -> p.getId() == n.id).findFirst().orElseThrow(), tien(t));
        f.setHinhThuc(hinhThuc());
        if (buoc("nop", ten(n) + " " + t, vi, () -> nopTienService.ghi(f, toi)) == null) return;
        n.daThu += t;
        Phieu p = new Phieu();
        p.no = n; p.ho = n.ho; p.tien = t; p.phien = f.getMaPhien(); p.hinhThuc = f.getHinhThuc(); p.nguoi = toi; p.luc = dongHo.gio; p.form = f;
        p.id = jdbc.queryForObject("select id from lan_nop where ma_phien = ?", Long.class, p.phien);
        cacPhieu.add(p);
    }

    /** Bấm Lưu lần nữa với đúng phiếu cũ: không được thu thêm đồng nào, dù kỳ đã chốt hay đã nộp đủ. */
    private void guiLai() {
        Phieu p = chon(cacPhieu, x -> x.form != null && !x.huy);
        if (p == null || p.form == null) return;
        boolean khac = r.nextInt(3) == 0;
        String vi = p.huy ? "phiếu đã hủy" : khac ? "cùng mã phiên mà khác số tiền" : null;
        String t = tien(khac ? p.tien + 1 : p.tien);
        if (p.form instanceof NopTienForm f) {
            f.setSoTien(t);
            var kq = buoc("guiLai", ten(p.no) + " " + t, vi, () -> nopTienService.ghi(f, p.nguoi));
            if (kq != null) bang("gửi lại phải trả đúng phiếu cũ", p.id, ((vn.edu.hust.bluemoon.thuphi.dto.KetQuaGhiNop) kq).lanNop().getId());
        } else if (p.form instanceof DongGopForm f) {
            f.setSoTien(t);
            buoc("guiLaiDongGop", p.ho.ma + " " + t, vi, () -> dongGopService.ghi(f, p.nguoi));
        }
    }

    private String khongDuocSua(Phieu p) {
        if (p.no != null && p.no.ky.chot) return "đã chốt";
        if (p.huy) return "đã hủy";
        if (laAdmin()) return null;
        if (p.no != null && p.ho.dong) return "hộ đã đóng";
        return !p.nguoi.equals(toi) ? "không phải người lập" : !p.luc.toLocalDate().equals(nay()) ? "khác ngày" : null;
    }

    private void huyPhieu() {
        Phieu p = chon(cacPhieu, x -> khongDuocSua(x) == null);
        if (p == null) return;
        String ten = p.no != null ? "huy" : "huyDongGop";
        if (buoc(ten, p.id + " của " + p.nguoi + " lúc " + p.luc + " " + p.ho.ma + " " + p.tien, khongDuocSua(p), () -> p.no != null
                ? nopTienService.huy(p.id, new HuyGiaoDichForm("nhầm"), toi) : dongGopService.huy(p.id, new HuyGiaoDichForm("nhầm"), toi)) == null) return;
        p.huy = true;
        if (p.no != null) p.no.daThu -= p.tien;
    }

    private void dieuChinhPhieu() {
        Phieu p = chon(cacPhieu.stream().filter(x -> x.no != null).toList(), x -> khongDuocSua(x) == null);
        if (p == null) return;
        long toiDa = p.huy ? p.tien : p.no.conThieu() + p.tien, t = soTien(toiDa);
        String ht = hinhThuc();
        String vi = t <= 0 ? "tiền phải dương" : khongDuocSua(p) != null ? khongDuocSua(p) : t > toiDa ? "vượt còn thiếu"
                : t == p.tien && ht.equals(p.hinhThuc) ? "không có gì thay đổi" : null;
        var f = new DieuChinhGiaoDichForm(tien(t), "sửa");
        f.setHinhThuc(ht);
        if (buoc("dieuChinh", p.id + " của " + p.nguoi + " " + ten(p.no) + " " + p.tien + "→" + t + " " + p.hinhThuc + "→" + ht, vi,
                () -> nopTienService.dieuChinh(p.id, f, toi)) == null) return;
        p.huy = true;
        p.no.daThu += t - p.tien;
        Phieu moi = new Phieu();
        moi.no = p.no; moi.ho = p.ho; moi.tien = t; moi.hinhThuc = ht; moi.nguoi = p.nguoi; moi.luc = p.luc;
        moi.id = jdbc.queryForObject("select max(id) from lan_nop", Long.class);
        cacPhieu.add(moi);
    }

    private void dieuChinhPhaiThu() {
        if (!laAdmin()) vaoVai("thuphi");
        boolean hoDong = r.nextInt(3) == 0;
        No n = chon(cacNo, x -> !x.ky.chot && x.phaiThu != null && (!hoDong || x.ho.dong));
        if (n == null) return;
        long t = switch (r.nextInt(5)) { case 0 -> n.daThu; case 1 -> n.daThu - 1; case 2 -> 0; default -> r.nextInt(900_000); };
        String vi = t < 0 ? "tiền âm" : n.ky.chot ? "đã chốt" : n.phaiThu == null ? "chưa tính được" : n.ho.dong && !laAdmin() ? "hộ đã đóng"
                : t < n.daThu ? "thấp hơn đã thu" : t == n.phaiThu ? "không có gì thay đổi" : null;
        if (buoc("dieuChinhPhaiThu", ten(n) + " → " + t, vi, () -> { kyThuService.dieuChinhPhaiThu(n.id, new DieuChinhPhaiThuForm(tien(t), "sửa", null)); return null; }) != null) n.phaiThu = t;
    }

    private void chot() {
        Ky k = chon(cacKy);
        if (k == null) return;
        boolean moLai = k.chot ^ r.nextInt(6) == 0;
        String vi = moLai ? !k.chot ? "chưa chốt" : null : k.chot ? "đã chốt" : null;
        if (buoc(moLai ? "moChot" : "chot", ten(k), vi, () -> moLai ? kyThuService.moChotKy(k.id, toi) : kyThuService.chotKy(k.id, toi)) != null) k.chot = !moLai;
    }

    private void huyKy() {
        Ky k = chon(cacKy, x -> cacPhieu.stream().noneMatch(p -> p.no != null && p.no.ky == x));
        if (k == null) return;
        String vi = k.chot ? "đã chốt" : cacPhieu.stream().anyMatch(p -> p.no != null && p.no.ky == k) ? "đã có phiếu" : null;
        if (buoc("huyKy", ten(k), vi, () -> { kyThuService.huyKy(k.id, new HuyGiaoDichForm("nhầm")); return null; }) == null) return;
        cacKy.remove(k);
        cacNo.removeIf(n -> n.ky == k);
    }

    private void doiGia() {
        Khoan k = chon(cacKhoan, x -> x.batBuoc);
        YearMonth t = chon(CAC_THANG).plusMonths(r.nextInt(3));
        long g = r.nextInt(8) == 0 ? gia(k, t) : 1 + r.nextInt(20_000);
        String vi = !k.batBuoc ? "khoản tự nguyện" : cacKy.stream().anyMatch(x -> x.khoan == k && !x.thang.isBefore(t)) ? "đã lập kỳ từ tháng đó"
                : g == gia(k, t) ? "không đổi" : null;
        if (buoc("doiGia", k.ma + " từ " + t + " " + g, vi, () -> khoanThuService.doiDonGia(k.id, new DonGiaForm(t.getMonthValue(), t.getYear(), tien(g), null), toi)) != null) k.bangGia.put(t, g);
    }

    private void ngungApDung() {
        Khoan k = chon(cacKhoan);
        boolean ngung = !k.ngung && r.nextBoolean();
        if (buoc("ngung", k.ma + " " + ngung, null, () -> khoanThuService.capNhat(k.id, new SuaKhoanThuForm("Khoản " + k.ma, "g" + so++, ngung, null))) != null) k.ngung = ngung;
    }

    private void themHo() {
        if (cacHo.stream().filter(h -> !h.dong).count() > 7) return;
        Ho h = new Ho();
        h.ma = "MH" + so++;
        h.dienTich = r.nextInt(4) == 0 ? 0 : 1 + r.nextInt(20_000);
        buoc("themHo", h.ma + " " + h.dienTich, null, () -> {
            h.canHoId = canHoService.tao(CuDanTest.canHo(h.ma, "70")).getId();
            jdbc.update("update can_ho set dien_tich = ? where id = ?", BigDecimal.valueOf(h.dienTich, 2), h.canHoId);
            return h.id = hoService.tao(CuDanTest.ho(h.ma, h.canHoId, "Chủ " + h.ma)).getId();
        });
        cacHo.add(h);
    }

    private void doiDienTich() {
        Ho h = chon(cacHo, x -> !x.dong);
        h.dienTich = r.nextInt(3) == 0 ? 0 : 1 + r.nextInt(20_000);
        nhatKy.add(nhatKy.size() + " diện tích " + h.ma + " = " + h.dienTich);
        jdbc.update("update can_ho set dien_tich = ? where id = ?", BigDecimal.valueOf(h.dienTich, 2), h.canHoId);
    }

    private void dongHo() {
        Ho h = chon(cacHo, x -> !x.dong && cacNo.stream().noneMatch(n -> n.ho == x && (n.phaiThu == null || n.conThieu() > 0)));
        String vi = h.dong ? "đã đóng" : cacNo.stream().anyMatch(n -> n.ho == h && (n.phaiThu == null || n.conThieu() > 0)) ? "còn nợ" : null;
        var f = new NgungHoatDongHoForm();
        f.setNgayDong(nay().toString());
        if (buoc("dongHo", h.ma, vi, () -> bienDongHoService.ngungHoatDongHo(h.id, f, toi)) != null) h.dong = true;
    }

    private void moDot() {
        Khoan k = chon(cacKhoan, x -> !x.batBuoc);
        Dot d = new Dot();
        d.khoan = k;
        d.tu = nay().plusDays(r.nextInt(5) - 2);
        d.den = d.tu.plusDays(r.nextInt(6) - 1);
        var f = new DotDongGopForm();
        f.setTenDot("Đợt " + so++);
        f.setNgayBatDau(d.tu.toString());
        f.setNgayKetThuc(d.den.toString());
        String vi = k.batBuoc ? "khoản bắt buộc" : k.ngung ? "đã ngừng" : d.den.isBefore(d.tu) ? "ngược ngày" : null;
        if (buoc("moDot", k.ma + " " + d.tu + ".." + d.den, vi, () -> d.id = khoanThuService.moDot(k.id, f, toi).getId()) != null) cacDot.add(d);
    }

    private void dongGop() {
        Dot d = chon(cacDot, x -> !nay().isBefore(x.tu) && !nay().isAfter(x.den));
        Ho h = chon(cacHo, x -> !x.dong);
        if (d == null) return;
        var f = new DongGopForm();
        f.setDotId(d.id);
        f.setHoId(h.id);
        f.setMaPhien(UUID.randomUUID().toString());
        long t = r.nextInt(100_000);
        f.setSoTien(tien(t));
        f.setHinhThuc(hinhThuc());
        String vi = t == 0 ? "tiền phải dương" : nay().isBefore(d.tu) || nay().isAfter(d.den) ? "ngoài đợt" : h.dong ? "hộ đã đóng" : null;
        if (buoc("dongGop", d.tu + ".." + d.den + " " + h.ma + " " + t, vi, () -> dongGopService.ghi(f, toi)) == null) return;
        Phieu p = new Phieu();
        p.dot = d; p.ho = h; p.tien = t; p.phien = f.getMaPhien(); p.hinhThuc = f.getHinhThuc(); p.nguoi = toi; p.luc = dongHo.gio; p.form = f;
        p.id = jdbc.queryForObject("select id from dong_gop where ma_phien = ?", Long.class, p.phien);
        cacPhieu.add(p);
    }

    @Override
    void motBuoc() {
        // Thủ quỹ chỉ có quyền trên phiếu; số phải thu do cán bộ thu phí sửa; việc còn lại của admin.
        vaoVai(r.nextInt(3) == 0 ? "admin" : r.nextBoolean() ? "quy1" : "quy2");
        switch (r.nextInt(24)) {
            case 0, 1, 2, 3, 4 -> nop();
            case 5, 6 -> huyPhieu();
            case 7, 8 -> dieuChinhPhieu();
            case 9 -> dieuChinhPhaiThu();
            case 10 -> guiLai();
            case 11, 12 -> dongGop();
            case 13 -> quaGio();
            case 14 -> doiDienTich();
            default -> {
                vaoVai("admin");
                switch (r.nextInt(11)) {
                    case 0, 1, 2 -> lapKy();
                    case 3 -> lapLai();
                    case 4 -> chot();
                    case 5 -> huyKy();
                    case 6 -> doiGia();
                    case 7 -> ngungApDung();
                    case 8 -> themHo();
                    case 9 -> dongHo();
                    default -> moDot();
                }
            }
        }
    }

    // ---------- So ----------

    @Override
    void soTungDong() {
        bang("khoản phải thu", cacNo.stream().collect(Collectors.toMap(n -> ten(n.ky) + "/" + n.ho.ma, n -> n.phaiThu + "|" + n.daThu, (a, b) -> a + b, TreeMap::new)),
                jdbc.query("select k.ma_khoan_thu, y.nam, y.thang, h.ma_ho, p.so_phai_thu, p.so_da_thu, p.trang_thai from khoan_phai_thu p join ky_thu y on y.id = p.ky_thu_id"
                        + " join khoan_thu k on k.id = y.khoan_thu_id join ho h on h.id = p.ho_id", (rs, i) -> Map.entry(
                        rs.getString(1) + "/" + YearMonth.of(rs.getInt(2), rs.getInt(3)) + "/" + rs.getString(4),
                        (rs.getString(7).equals("DA_LAP") ? dong(rs.getBigDecimal(5)) : null) + "|" + dong(rs.getBigDecimal(6)))).stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a + b, TreeMap::new)));
        for (String b : List.of("lan_nop", "dong_gop")) {
            bang(b, cacPhieu.stream().filter(p -> (p.no != null) == b.equals("lan_nop")).collect(Collectors.toMap(p -> p.id,
                            p -> p.tien + " " + p.hinhThuc + " " + p.nguoi + " " + p.luc.toLocalDate() + " " + p.huy, (x, y) -> x + y, TreeMap::new)),
                    jdbc.query("select id, so_tien, hinh_thuc, nguoi_thu, thoi_diem, trang_thai from " + b, (rs, i) -> Map.entry(rs.getLong(1),
                            dong(rs.getBigDecimal(2)) + " " + rs.getString(3) + " " + rs.getString(4) + " " + rs.getTimestamp(5).toLocalDateTime().toLocalDate()
                                    + " " + rs.getString(6).equals("DA_HUY"))).stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (x, y) -> x + y, TreeMap::new)));
        }
    }

    @Override
    void soBaoCao() {
        vaoVai("admin");
        // Tình hình thu cả năm
        bang("tình hình năm", cacKy.stream().collect(Collectors.toMap(k -> k.id, k -> {
            var ds = cacNo.stream().filter(n -> n.ky == k).toList();
            var lap = ds.stream().filter(n -> n.phaiThu != null).toList();
            return k.gia + " " + k.chot + " hộ=" + ds.size() + " đủ=" + lap.stream().filter(n -> n.conThieu() == 0).count() + " chưa lập=" + (ds.size() - lap.size())
                    + " " + lap.stream().mapToLong(n -> n.phaiThu).sum() + "/" + lap.stream().mapToLong(n -> n.daThu).sum();
        }, (a, b) -> a, TreeMap::new)), CAC_THANG.stream().map(YearMonth::getYear).distinct().flatMap(nam -> congNoService.tinhHinh(nam).stream()).collect(Collectors.toMap(k -> k.kyThuId(), k -> dong(k.donGia()) + " " + k.daChot()
                + " hộ=" + k.soHo() + " đủ=" + k.soHoNopDu() + " chưa lập=" + k.soHoChuaLap() + " " + dong(k.phaiThu()) + "/" + dong(k.daThu()), (a, b) -> a + " HIỆN HAI LẦN", TreeMap::new)));

        // Công nợ của một tháng, có hoặc không chọn khoản
        YearMonth t = chon(CAC_THANG);
        Khoan k = r.nextBoolean() ? null : chon(cacKhoan, x -> x.batBuoc);
        boolean chiQuaHan = r.nextBoolean();
        var trongThang = cacNo.stream().filter(n -> n.ky.thang.equals(t) && (k == null || n.ky.khoan == k)).toList();
        var no = trongThang.stream().filter(n -> n.phaiThu != null && n.conThieu() > 0).toList();
        var quaHan = no.stream().filter(n -> quaHan(n.ky)).toList();
        var hien = chiQuaHan ? quaHan : no;
        var cn = congNoService.locConThieu(t.getMonthValue(), t.getYear(), k == null ? null : k.id, chiQuaHan, PageRequest.of(0, 200));
        String cho = "công nợ " + t + " khoản " + (k == null ? "mọi" : k.ma) + " chỉ quá hạn " + chiQuaHan;
        bang(cho, hien.stream().map(n -> n.id + ":" + n.conThieu()).sorted().toList(), cn.ds().stream().map(d -> d.id() + ":" + dong(d.soConThieu())).sorted().toList());
        bang(cho + " (tổng, chưa lập, quá hạn)", tong(hien) + " " + hien.stream().map(n -> n.ho).distinct().count() + " " + trongThang.stream().filter(n -> n.phaiThu == null).map(n -> n.ho).distinct().count()
                        + " " + quaHan.stream().map(n -> n.ho).distinct().count() + " " + tong(quaHan),
                dong(cn.tongConThieu()) + " " + cn.soHo() + " " + cn.soChuaLapDuoc() + " " + cn.soHoQuaHan() + " " + dong(cn.tongQuaHan()));
        var ghep = new ArrayList<Long>();
        for (int trang = 0, co = 1 + r.nextInt(4); ; trang++) {
            var mot = congNoService.locConThieu(t.getMonthValue(), t.getYear(), k == null ? null : k.id, chiQuaHan, PageRequest.of(trang, co));
            mot.ds().forEach(d -> ghep.add(d.id()));
            bang(cho + " (tổng ở trang " + trang + " cỡ " + co + ")", dong(cn.tongConThieu()) + " " + cn.soHo(), dong(mot.tongConThieu()) + " " + mot.soHo());
            if (!mot.coTrangSau()) break;
        }
        bang(cho + " (ghép các trang)", cn.ds().stream().map(d -> d.id()).toList(), ghep);
        var xuat = new ArrayList<String>();
        long tongXuat = dong(congNoService.duyetCongNo(ThangNam.tu(t.getMonthValue(), t.getYear(), dongHo), k == null ? null : k.id, chiQuaHan,
                (d, qua) -> xuat.add(d.id() + ":" + dong(d.soConThieu()) + ":" + qua)));
        bang(cho + " (tệp xuất)", hien.stream().map(n -> n.id + ":" + n.conThieu() + ":" + quaHan(n.ky)).sorted().toList(), xuat.stream().sorted().toList());
        bang(cho + " (tổng tệp xuất)", tong(hien), tongXuat);

        // Thông báo phí của một hộ
        Ho h = chon(cacHo);
        var tb = congNoService.thongBaoPhi(h.id, t.getMonthValue(), t.getYear());
        var cuaHo = cacNo.stream().filter(n -> n.ho == h && n.phaiThu != null).toList();
        var thangNay = cuaHo.stream().filter(n -> n.ky.thang.equals(t)).toList();
        var truoc = cuaHo.stream().filter(n -> n.ky.thang.isBefore(t) && n.conThieu() > 0).toList();
        bang("thông báo phí " + h.ma + " " + t, thangNay.stream().mapToLong(n -> n.phaiThu).sum() + " " + thangNay.stream().mapToLong(n -> n.daThu).sum() + " " + tong(thangNay)
                        + " nợ trước " + truoc.size() + ":" + tong(truoc) + " cần nộp " + (tong(thangNay) + tong(truoc)),
                dong(tb.tongPhaiThu()) + " " + dong(tb.tongDaThu()) + " " + dong(tb.tongConThieu()) + " nợ trước " + tb.noKyTruoc().size() + ":" + dong(tb.tongNoKyTruoc()) + " cần nộp " + dong(tb.tongCanNop()));
        bang("thông báo phí: quá hạn", thangNay.stream().map(n -> n.id + ":" + (n.conThieu() > 0 && quaHan(n.ky))).sorted().toList(),
                tb.khoanBatBuoc().stream().filter(x -> x.soPhaiThu() != null).map(x -> x.khoanPhaiThuId() + ":" + x.quaHan()).sorted().toList());
        bang("thông báo phí: đợt đang mở, mới nhất trước", cacDot.stream().filter(d -> !nay().isBefore(d.tu) && !nay().isAfter(d.den))
                        .sorted(Comparator.comparing((Dot d) -> d.tu).thenComparing(d -> d.id).reversed()).map(d -> d.id).toList(),
                tb.dotTuNguyen().stream().map(d -> d.dotId()).toList());
        var nhatKy = nhatKyService.dsDto(PageRequest.of(0, 50));
        bang("nhật ký, mới nhất trước", jdbc.query("select id, thoi_diem from nhat_ky_kiem_toan", (rs, i) -> Map.entry(rs.getTimestamp(2).toLocalDateTime(), rs.getLong(1))).stream()
                        .sorted(Map.Entry.<LocalDateTime, Long>comparingByKey().thenComparing(Map.Entry.comparingByValue()).reversed()).limit(50).map(Map.Entry::getValue).toList(),
                nhatKy.stream().map(n -> n.id()).toList());

        // Thực thu theo khoảng ngày
        // Mép khoảng rơi đúng vào hôm trước, hôm đó hoặc hôm sau của một phiếu có thật
        LocalDate den = cacPhieu.isEmpty() ? nay() : chon(cacPhieu).luc.toLocalDate().plusDays(r.nextInt(3) - 1);
        LocalDate tu = cacPhieu.isEmpty() ? nay() : chon(cacPhieu).luc.toLocalDate().plusDays(r.nextInt(3) - 1);
        if (tu.isAfter(den)) tu = den;
        thongKe(tu, den);
        xemTruoc(t);
    }

    private void thongKe(LocalDate tu, LocalDate den) {
        var tk = thongKeService.thongKe(tu.toString(), den.toString());
        var trong = cacPhieu.stream().filter(p -> !p.huy && !p.luc.toLocalDate().isBefore(tu) && !p.luc.toLocalDate().isAfter(den)).toList();
        bang("thống kê " + tu + ".." + den, trong.stream().filter(p -> p.no != null).mapToLong(p -> p.tien).sum() + " " + trong.stream().filter(p -> p.dot != null).mapToLong(p -> p.tien).sum()
                        + " " + trong.stream().filter(p -> p.hinhThuc.equals("TIEN_MAT")).mapToLong(p -> p.tien).sum() + " " + trong.stream().filter(p -> p.hinhThuc.equals("TIEN_MAT")).count()
                        + " " + trong.stream().filter(p -> p.hinhThuc.equals("CHUYEN_KHOAN")).mapToLong(p -> p.tien).sum() + " " + trong.stream().filter(p -> p.hinhThuc.equals("CHUYEN_KHOAN")).count(),
                dong(tk.tongBatBuoc()) + " " + dong(tk.tongTuNguyen()) + " " + dong(tk.tongTienMat()) + " " + tk.soGiaoDichTienMat() + " " + dong(tk.tongChuyenKhoan()) + " " + tk.soGiaoDichChuyenKhoan());
        for (Khoan x : cacKhoan) {
            bang("thống kê " + x.ma + " " + tu + ".." + den, trong.stream().filter(p -> (p.no != null ? p.no.ky.khoan : p.dot.khoan) == x).mapToLong(p -> p.tien).sum(),
                    java.util.stream.Stream.concat(tk.batBuoc().stream(), tk.tuNguyen().stream()).filter(d -> d.maKhoanThu().equals(x.ma)).mapToLong(d -> dong(d.tong())).sum());
        }

    }

    private void xemTruoc(YearMonth t) {
        // Mô phỏng kết quả lập hoặc lập lại. Kỳ chốt chỉ phản ánh sổ hiện có.
        Khoan kx = chon(cacKhoan.stream().filter(x -> x.batBuoc).toList());
        var xt = kyThuService.xemTruoc(kx.id, ThangNam.tu(t.getMonthValue(), t.getYear(), dongHo));
        Ky thu = cacKy.stream().filter(y -> y.khoan == kx && y.thang.equals(t)).findFirst().orElseGet(Ky::new);
        if (thu.khoan == null) {
            thu.khoan = kx;
            thu.gia = gia(kx, t);
        }
        Map<Ho, Long> duKien = new java.util.HashMap<>();
        for (No n : cacNo) if (n.ky == thu) duKien.put(n.ho, n.phaiThu);
        if (!thu.chot) {
            for (Ho h : cacHo) if (!h.dong && duKien.get(h) == null) duKien.put(h, tinh(thu, h));
        }
        var se = duKien.values();
        bang("xem trước " + kx.ma + " " + t, se.stream().filter(Objects::nonNull).count() + " " + se.stream().filter(Objects::isNull).count() + " " + se.stream().filter(Objects::nonNull).mapToLong(x -> x).sum()
                        + " " + cacKy.stream().anyMatch(y -> y.khoan == kx && y.thang.equals(t)),
                xt.soHoLapDuoc() + " " + xt.soHoThieuDienTich() + " " + dong(xt.tongDuKien()) + " " + xt.daLap());
    }

    private boolean quaHan(Ky k) { return k.han != null && nay().isAfter(k.han); }
    private static long tong(List<No> ds) { return ds.stream().mapToLong(No::conThieu).sum(); }

    // ---------- Chạy ----------

    @Override
    void khoiDau() {
        don();
        vaoVai("admin");
        for (List<?> ds : List.of(cacHo, cacKhoan, cacKy, cacNo, cacPhieu, cacDot)) ds.clear();
        for (int i = 0; i < 4; i++) themHo();
        for (int i = 0; i < 4; i++) {
            Khoan k = new Khoan();
            k.ma = "KM" + i; k.batBuoc = i < 3; k.theoHo = i == 2; k.gia = 1 + r.nextInt(20_000);
            k.id = khoanThuService.tao(ThuPhiTest.khoanThu(k.ma, k.batBuoc ? LoaiKhoanThu.BAT_BUOC : LoaiKhoanThu.TU_NGUYEN,
                    k.batBuoc ? k.theoHo ? CachTinh.THEO_HO : CachTinh.THEO_DIEN_TICH : null, k.batBuoc ? tien(k.gia) : null), "admin").getId();
            cacKhoan.add(k);
        }
    }

    @Test
    void giongCuonSo() {
        chay(250);
    }

    /** Do bài trên tìm ra: lập kỳ khi chưa có hộ nào thì kỳ có thật nhưng mất khỏi bảng tình hình thu. */
    @Test
    void kyChuaCoHoVanHienTrongTinhHinhThu() {
        dongHo.gio = LocalDateTime.of(2026, 3, 1, 8, 0);
        Long k = khoanThuService.tao(ThuPhiTest.khoanThu("KR", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "7.000"), "admin").getId();
        kyThuService.lapKy(k, ThuPhiTest.thang(3, 2026), "admin");
        assertThat(congNoService.tinhHinh(2026)).singleElement().satisfies(x -> {
            assertThat(x.soHo() + x.soHoNopDu() + x.soHoChuaLap()).isZero();
            assertThat(x.phaiThu()).isEqualByComparingTo("0");
            assertThat(x.daThu()).isEqualByComparingTo("0");
        });
    }

    @Test
    void khoanTuNguyenDaNgungThiKhongMoDotMoi() {
        dongHo.gio = LocalDateTime.of(2026, 3, 1, 8, 0);
        Long k = khoanThuService.tao(ThuPhiTest.khoanThu("KN", LoaiKhoanThu.TU_NGUYEN, null, null), "admin").getId();
        khoanThuService.capNhat(k, new SuaKhoanThuForm("Khoản KN", null, true, null));
        var f = new DotDongGopForm();
        f.setTenDot("Đợt");
        f.setNgayBatDau("2026-03-01");
        f.setNgayKetThuc("2026-03-31");
        assertThatThrownBy(() -> khoanThuService.moDot(k, f, "admin")).isInstanceOf(NghiepVuException.class).hasMessageContaining("đã ngừng áp dụng");
    }

    @BeforeEach
    @AfterEach
    void don() {
        jdbc.update("update ho set chu_ho_id = null");
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "dong_gop", "dot_dong_gop", "don_gia_khoan_thu", "khoan_thu",
                "tam_tru_tam_vang", "bien_dong", "nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
    }
}
