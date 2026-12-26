package vn.edu.hust.bluemoon;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.KetThucTamTruForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.dto.NhapHoForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.dto.TachHoForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.LoaiCuTru;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.service.BienDongHoService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.NhapHoService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.cudan.service.TraCuuService;
import vn.edu.hust.bluemoon.tongquan.service.TongQuanService;

/** Cuốn sổ cư dân viết lại trong RAM theo tài liệu: ai ở hộ nào, chủ hộ là ai, lịch sử đến đi, tạm trú tạm vắng. */
@SpringBootTest
@VoiQuyenQuanTri
class MoHinhCuDanTest extends MoHinhNgauNhien {

    private static final String CHU = "Chủ hộ";

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired BienDongHoService bienDongHoService;
    @Autowired NhapHoService nhapHoService;
    @Autowired TamTruService tamTruService;
    @Autowired TraCuuService traCuuService;
    @Autowired TongQuanService tongQuanService;
    @Autowired CacheManager cache;

    private static final class Ho { long id, canHoId; String ma, daiDien; Nguoi chu; LocalDate lap, dong; }
    private static final class Nguoi { long id; String ma, ten, cccd, quanHe, noiDen; Ho ho; boolean dangO = true; }
    private record BienDong(Nguoi nguoi, Ho ho, String loai, LocalDate ngay) {}
    private static final class Dot { long id; Nguoi nguoi; Ho ho; LoaiTamTru loai; LocalDate tu, den, dung; }

    private final List<Ho> cacHo = new ArrayList<>();
    private final List<Nguoi> cacNguoi = new ArrayList<>();
    private final List<BienDong> cacBienDong = new ArrayList<>();
    private final List<Dot> cacDot = new ArrayList<>();
    private final List<Long> cacCan = new ArrayList<>();

    private List<Nguoi> trong(Ho h) { return cacNguoi.stream().filter(n -> n.dangO && n.ho == h).toList(); }
    private Ho hoOCan(long can) { return cacHo.stream().filter(h -> h.dong == null && h.canHoId == can).findFirst().orElse(null); }
    private static String ten(Nguoi n) { return n == null ? "-" : n.ma; }
    private static String ten(Collection<Nguoi> ds) { return ds.stream().map(n -> n.ma).toList().toString(); }

    private static boolean gom(Dot d, LocalDate ngay) {
        return !ngay.isBefore(d.tu) && !ngay.isAfter(d.den) && (d.dung == null || ngay.isBefore(d.dung));
    }

    /** Ngày của việc mới không được đứng trước việc gần nhất đã ghi cho người đó. */
    private String lui(LocalDate ngay, Collection<Nguoi> ai) {
        return cacBienDong.stream().anyMatch(b -> ai.contains(b.nguoi) && b.ngay.isAfter(ngay)) ? "trước biến động gần nhất" : null;
    }

    private static String dau(String... vi) { return Stream.of(vi).filter(Objects::nonNull).findFirst().orElse(null); }
    private static String neu(boolean sai, String vi) { return sai ? vi : null; }

    private LocalDate ngay() { return r.nextInt(6) == 0 ? nay().plusDays(1) : r.nextInt(3) == 0 ? nay().minusDays(r.nextInt(6)) : nay(); }
    private String cccd() { return r.nextInt(3) > 0 ? null : String.valueOf(100_000_000_000L + r.nextInt(12)); }
    private boolean cccdTrung(String so, Nguoi tru) { return so != null && cacNguoi.stream().anyMatch(n -> n != tru && so.equals(n.cccd)); }

    private void ghi(Nguoi n, Ho h, String loai, LocalDate ngay) { cacBienDong.add(new BienDong(n, h, loai, ngay)); }

    private void dungTamTru(Nguoi n, Ho h, LocalDate ngay) {
        for (Dot d : cacDot) {
            if (d.nguoi == n && d.ho == h && d.dung == null && !d.den.isBefore(ngay)) d.dung = ngay;
        }
    }

    private void chuyenHo(Nguoi n, Ho moi, String quanHe, LocalDate ngay) {
        ghi(n, n.ho, "CHUYEN_DI", ngay);
        ghi(n, moi, "CHUYEN_DEN", ngay);
        dungTamTru(n, n.ho, ngay);
        n.ho = moi;
        n.quanHe = quanHe;
    }

    private static List<QuanHeForm> khai(Collection<Nguoi> ai, String quanHe) {
        return ai.stream().map(n -> { var q = new QuanHeForm(); q.setNhanKhauId(n.id); q.setQuanHe(quanHe); return q; }).toList();
    }

    /** Thỉnh thoảng khai thiếu, thừa hoặc lặp một người. */
    private List<Nguoi> khaiSai(List<Nguoi> dung) {
        var ds = new ArrayList<>(dung);
        if (r.nextInt(4) > 0 || cacNguoi.isEmpty()) return ds;
        switch (r.nextInt(3)) {
            case 0 -> { if (!ds.isEmpty()) ds.removeLast(); }
            case 1 -> ds.add(chon(cacNguoi));
            default -> { if (!ds.isEmpty()) ds.add(ds.getFirst()); }
        }
        return ds;
    }

    private static boolean dungBo(List<Nguoi> khai, Collection<Nguoi> can) { return khai.size() == can.size() && new java.util.HashSet<>(khai).equals(new java.util.HashSet<>(can)); }

    // ---------- Thao tác ----------

    private void taoHo() {
        long can = chon(cacCan, c -> hoOCan(c) == null);
        Ho h = new Ho();
        h.ma = "H" + so++; h.canHoId = can; h.daiDien = "Đại diện " + h.ma; h.lap = nay();
        if (buoc("taoHo", h.ma + " căn " + can, hoOCan(can) != null ? "căn đã có hộ" : null,
                () -> h.id = hoService.tao(CuDanTest.ho(h.ma, can, h.daiDien)).getId()) != null) cacHo.add(h);
    }

    private Ho ho() { return chon(cacHo, h -> h.dong == null); }

    private void them() {
        Ho h = ho();
        Nguoi n = new Nguoi();
        n.ma = "N" + so++; n.ten = "Người " + n.ma; n.cccd = cccd(); n.ho = h;
        n.quanHe = r.nextInt(3) == 0 ? CHU : "Con";
        var f = CuDanTest.nhanKhau(n.ma, n.ten, "1990-01-01");
        f.setSoCccd(n.cccd);
        f.setQuanHeChuHo(n.quanHe);
        String vi = dau(neu(h.dong != null, "hộ đã đóng"), neu(n.quanHe.equals(CHU) && h.chu != null, "đã có chủ hộ"), neu(cccdTrung(n.cccd, null), "trùng CCCD"));
        if (buoc("them", h.ma + " " + n.ma + " " + n.quanHe + " " + n.cccd, vi, () -> n.id = nhanKhauService.them(h.id, f, "admin").getId()) == null) return;
        cacNguoi.add(n);
        if (n.quanHe.equals(CHU)) { h.chu = n; h.daiDien = n.ten; }
        ghi(n, h, "THEM_MOI", nay());
    }

    private void sua() {
        Nguoi n = chon(cacNguoi, x -> x.dangO);
        if (n == null) return;
        Ho h = r.nextInt(8) == 0 ? ho() : n.ho;
        LocalDate sinh = r.nextInt(4) == 0 ? nay().minusDays(r.nextInt(8)) : LocalDate.of(1990, 1, 1);
        String ten = r.nextBoolean() ? n.ten : "Tên " + so++, cc = r.nextInt(3) == 0 ? cccd() : n.cccd, qh = r.nextInt(4) == 0 ? CHU : r.nextBoolean() ? n.quanHe : "Cháu";
        var f = CuDanTest.nhanKhau(n.ma, ten, sinh.toString());
        f.setSoCccd(cc);
        f.setQuanHeChuHo(qh);
        String vi = dau(neu(h != n.ho || !n.dangO, "không ở hộ này"), neu(CHU.equals(qh) && h.chu != null && h.chu != n, "đã có chủ hộ"), neu(cccdTrung(cc, n), "trùng CCCD"),
                neu(cacBienDong.stream().anyMatch(b -> b.nguoi == n && b.ngay.isBefore(sinh)), "sinh sau biến động"));
        if (buoc("sua", h.ma + " " + n.ma + " sinh " + sinh + " tên " + ten + " " + n.quanHe + "→" + qh + " " + n.cccd + "→" + cc, vi, () -> nhanKhauService.sua(h.id, n.id, f)) == null) return;
        n.ten = ten; n.cccd = cc;
        if (h.chu == n) h.daiDien = ten;
        else if (CHU.equals(qh)) { h.chu = n; h.daiDien = ten; n.quanHe = CHU; }
        else n.quanHe = qh;
    }

    private void chuyenDi() {
        Nguoi n = chon(cacNguoi, x -> x.dangO && (x.ho.chu != x || trong(x.ho).size() == 1));
        if (n == null) return;
        Ho h = r.nextInt(8) == 0 ? ho() : n.ho;
        LocalDate ngay = ngay();
        var f = new ChuyenDiForm();
        f.setNgayChuyenDi(ngay.toString());
        f.setNoiChuyenDen(r.nextInt(4) == 0 ? null : "Nơi " + r.nextInt(1000));
        String vi = dau(neu(h != n.ho || !n.dangO, "không ở hộ này"), neu(ngay.isAfter(nay()), "tương lai"), neu(h.chu == n && trong(h).size() > 1, "đang là chủ hộ"), lui(ngay, List.of(n)));
        if (buoc("chuyenDi", h.ma + " " + n.ma + " " + ngay, vi, () -> nhanKhauService.chuyenDi(h.id, n.id, f, "admin")) == null) return;
        ghi(n, h, "CHUYEN_DI", ngay);
        dungTamTru(n, h, ngay);
        n.dangO = false;
        n.noiDen = f.getNoiChuyenDen();
        if (h.chu == n) h.chu = null;
    }

    private void chuyenDen() {
        Ho h = ho();
        Nguoi cu = r.nextBoolean() ? chon(cacNguoi, x -> !x.dangO) : null;
        Nguoi n = cu != null ? cu : new Nguoi();
        String ma = cu != null ? cu.ma : "N" + so++, ten = cu != null ? cu.ten : "Người " + ma, cc = cu != null ? cu.cccd : cccd(), qh = r.nextInt(3) == 0 ? CHU : "Con";
        LocalDate ngay = ngay();
        var f = CuDanTest.nhanKhau(ma, ten, "1990-01-01");
        f.setSoCccd(cc);
        f.setQuanHeChuHo(qh);
        f.setNgayChuyenDen(ngay.toString());
        String vi = dau(neu(h.dong != null, "hộ đã đóng"), neu(cu != null && cu.dangO, "đang ở hộ khác"), neu(ngay.isAfter(nay()), "tương lai"),
                neu(ngay.isBefore(h.lap), "trước ngày lập hộ"), neu(CHU.equals(qh) && h.chu != null, "đã có chủ hộ"), cu != null ? lui(ngay, List.of(cu)) : neu(cccdTrung(cc, null), "trùng CCCD"));
        var kq = buoc("chuyenDen", h.ma + " " + ma + " " + qh + " " + ngay + (cu != null ? " quay lại" : " mới " + cc), vi, () -> nhanKhauService.chuyenDen(h.id, f, "admin"));
        if (kq == null) return;
        if (cu == null) {
            n.id = ((vn.edu.hust.bluemoon.cudan.entity.NhanKhau) kq).getId();
            n.ma = ma; n.cccd = cc; n.ten = ten;
            cacNguoi.add(n);
        }
        n.dangO = true; n.ho = h; n.quanHe = qh;
        if (qh.equals(CHU)) { h.chu = n; h.daiDien = n.ten; }
        ghi(n, h, "CHUYEN_DEN", ngay);
    }

    private void doiChu() {
        Ho h = chon(cacHo, x -> x.dong == null && trong(x).size() > 1);
        Nguoi moi = r.nextInt(8) == 0 ? chon(cacNguoi) : chon(trong(h), x -> x != h.chu);
        if (moi == null) return;
        var conLai = trong(h).stream().filter(x -> x != moi).toList();
        var khai = khaiSai(conLai);
        var f = new DoiChuHoForm();
        f.setNhanKhauId(moi.id);
        f.setThanhVien(khai(khai, "Họ hàng"));
        String vi = dau(neu(h.dong != null, "hộ đã đóng"), neu(!trong(h).contains(moi), "không ở hộ này"), neu(h.chu == moi, "đang là chủ hộ"), neu(!dungBo(khai, conLai), "khai không đúng người"));
        if (buoc("doiChu", h.ma + " " + ten(h.chu) + "→" + moi.ma + " khai " + ten(khai), vi, () -> bienDongHoService.doiChuHo(h.id, f)) == null) return;
        conLai.forEach(n -> n.quanHe = "Họ hàng");
        moi.quanHe = CHU;
        h.chu = moi; h.daiDien = moi.ten;
    }

    private void tach() {
        Ho h = chon(cacHo, x -> x.dong == null && trong(x).size() > 2);
        var ung = new ArrayList<>(trong(h).stream().filter(x -> x != h.chu || r.nextInt(4) == 0).toList());
        java.util.Collections.shuffle(ung, r);
        if (ung.isEmpty()) return;
        var di = khaiSai(ung.subList(0, 1 + r.nextInt(ung.size())));
        if (di.isEmpty()) return;
        Nguoi chu = r.nextInt(5) == 0 ? chon(trong(h)) : di.getFirst();
        long can = chon(cacCan, c -> hoOCan(c) == null);
        LocalDate ngay = ngay();
        Ho moi = new Ho();
        moi.ma = "H" + so++; moi.canHoId = can;
        var f = new TachHoForm();
        f.setMaHo(moi.ma);
        f.setCanHoId(can);
        f.setNgayTach(ngay.toString());
        f.setChuHoId(chu.id);
        f.setThanhVien(khai(di, "Con"));
        String vi = dau(neu(h.dong != null, "hộ đã đóng"), neu(hoOCan(can) != null, "căn đã có hộ"), neu(ngay.isAfter(nay()), "tương lai"), neu(ngay.isBefore(h.lap), "trước ngày lập hộ"), neu(new java.util.HashSet<>(di).size() != di.size(), "khai lặp"),
                neu(!trong(h).containsAll(di), "có người không ở hộ"), neu(di.contains(h.chu), "chủ hộ cũ tách đi"), neu(!di.contains(chu), "chủ mới không tách đi"),
                neu(di.size() >= trong(h).size(), "không còn ai ở lại"), lui(ngay, di));
        if (buoc("tach", h.ma + " → " + moi.ma + " " + ngay + " chủ " + chu.ma + " gồm " + ten(di), vi, () -> moi.id = bienDongHoService.tachHo(h.id, f, "admin").getId()) == null) return;
        cacHo.add(moi);
        moi.lap = ngay; moi.chu = chu; moi.daiDien = chu.ten;
        di.forEach(n -> chuyenHo(n, moi, n == chu ? CHU : "Con", ngay));
    }

    private void nhap() {
        Ho h = chon(cacHo, x -> x.dong == null && !trong(x).isEmpty()), dich = r.nextInt(10) == 0 ? h : chon(cacHo, x -> x != h && x.dong == null && x.chu != null);
        var ai = trong(h);
        var khai = khaiSai(ai);
        LocalDate ngay = ngay();
        var f = new NhapHoForm();
        f.setHoDichId(dich.id);
        f.setNgayNhap(ngay.toString());
        f.setThanhVien(khai(khai, "Cháu"));
        String vi = dau(neu(khai.isEmpty(), "không khai ai"), neu(h == dich, "cùng hộ"), neu(h.dong != null || dich.dong != null, "hộ đã đóng"), neu(ngay.isAfter(nay()), "tương lai"),
                neu(!dungBo(khai, ai), "khai không đúng người"), neu(dich.chu == null, "hộ nhận chưa có chủ"), neu(ngay.isBefore(h.lap) || ngay.isBefore(dich.lap), "trước ngày lập hộ"), lui(ngay, ai));
        if (buoc("nhap", h.ma + " → " + dich.ma + " " + ngay + " gồm " + ten(khai), vi, () -> nhapHoService.nhap(h.id, f, "admin")) == null) return;
        ai.forEach(n -> chuyenHo(n, dich, "Cháu", ngay));
        h.dong = ngay; h.chu = null;
    }

    private void dong() {
        if (cacHo.stream().filter(x -> x.dong == null).count() < 3) return;
        Ho h = ho();
        LocalDate ngay = ngay();
        var f = new NgungHoatDongHoForm();
        f.setNgayDong(ngay.toString());
        String vi = dau(neu(h.dong != null, "hộ đã đóng"), neu(ngay.isAfter(nay()), "tương lai"), neu(ngay.isBefore(h.lap), "trước ngày lập hộ"), lui(ngay, trong(h)));
        var ai = trong(h);
        if (buoc("dong", h.ma + " " + ngay, vi, () -> bienDongHoService.ngungHoatDongHo(h.id, f, "admin")) == null) return;
        ai.forEach(n -> { ghi(n, h, "CHUYEN_DI", ngay); dungTamTru(n, h, ngay); n.dangO = false; n.noiDen = f.getNoiChuyenDen(); });
        h.dong = ngay; h.chu = null;
    }

    private void tamTru() {
        Nguoi n = chon(cacNguoi, x -> x.dangO);
        if (n == null) return;
        Ho h = r.nextInt(8) == 0 ? ho() : n.ho;
        Dot d = new Dot();
        d.nguoi = n; d.ho = h; d.loai = r.nextBoolean() ? LoaiTamTru.TAM_TRU : LoaiTamTru.TAM_VANG;
        // Hay rơi sát mép một đợt cũ của chính người này, kể cả đợt ở hộ trước
        Dot cu = r.nextBoolean() ? chon(cacDot.stream().filter(x -> x.nguoi == n).toList()) : null;
        d.tu = cu == null ? nay().plusDays(r.nextInt(12) - 5) : (r.nextBoolean() || cu.dung == null ? cu.tu : cu.dung).plusDays(r.nextInt(3) - 1);
        d.den = d.tu.plusDays(r.nextInt(8) - 1);
        var f = new TamTruForm();
        f.setNhanKhauId(n.id);
        f.setLoai(d.loai);
        f.setTuNgay(d.tu.toString());
        f.setDenNgay(d.den.toString());
        boolean trung = cacDot.stream().anyMatch(x -> x.nguoi == n && x.ho == h && Stream.iterate(d.tu, t -> !t.isAfter(d.den), t -> t.plusDays(1)).anyMatch(t -> gom(x, t)));
        String vi = dau(neu(h != n.ho || !n.dangO, "không ở hộ này"), neu(d.den.isBefore(d.tu), "ngược ngày"), neu(trung, "chồng ngày đợt khác"));
        if (buoc("tamTru", h.ma + " " + n.ma + " " + d.loai + " " + d.tu + ".." + d.den, vi, () -> d.id = tamTruService.ghi(h.id, f, "admin").getId()) != null) cacDot.add(d);
    }

    /** Đợt chưa bắt đầu thì chỉ hủy được cả đợt, tức là dừng đúng ngày bắt đầu. */
    private void ketThuc() {
        Dot d = chon(cacDot, x -> x.dung == null && !x.den.isBefore(nay()));
        if (d == null) return;
        LocalDate ngay = r.nextInt(3) == 0 ? d.tu : ngay();
        String vi = dau(neu(d.ho.dong != null, "hộ đã đóng"), neu(!d.nguoi.dangO || d.nguoi.ho != d.ho, "không còn ở hộ"), neu(d.dung != null, "đã dừng"), neu(ngay.isAfter(nay()) && !ngay.equals(d.tu), "tương lai"), neu(ngay.isBefore(d.tu), "trước khi bắt đầu"), neu(ngay.isAfter(d.den), "đã hết hạn"));
        if (buoc("ketThuc", ten(d.nguoi) + " " + d.tu + ".." + d.den + " dừng " + d.dung + " → " + ngay, vi, () -> tamTruService.ketThuc(d.ho.id, d.id, new KetThucTamTruForm(ngay.toString()))) != null) d.dung = ngay;
    }

    @Override
    void motBuoc() {
        switch (r.nextInt(20)) {
            case 0 -> taoHo();
            case 1, 2, 3 -> them();
            case 4, 5 -> sua();
            case 6, 7 -> chuyenDi();
            case 8, 9 -> chuyenDen();
            case 10 -> doiChu();
            case 11, 12 -> tach();
            case 13 -> nhap();
            case 14 -> dong();
            case 15, 16, 17 -> tamTru();
            case 18 -> ketThuc();
            default -> quaGio();
        }
    }

    // ---------- So ----------

    @Override
    void soTungDong() {
        var ho = new TreeMap<String, String>();
        cacHo.forEach(h -> ho.put(h.ma, h.canHoId + " lập " + h.lap + " đóng " + h.dong + " chủ " + ten(h.chu) + " đại diện " + h.daiDien));
        var hoThat = new TreeMap<String, String>();
        jdbc.query("select h.ma_ho, h.can_ho_id, h.ngay_lap, h.ngay_dong, n.ma_nhan_khau, h.nguoi_dai_dien from ho h left join nhan_khau n on n.id = h.chu_ho_id", rs -> {
            hoThat.put(rs.getString(1), rs.getLong(2) + " lập " + rs.getObject(3, LocalDate.class) + " đóng " + rs.getObject(4, LocalDate.class) + " chủ " + (rs.getString(5) == null ? "-" : rs.getString(5)) + " đại diện " + rs.getString(6));
        });
        bang("hộ", ho, hoThat);
        var nguoi = new TreeMap<String, String>();
        cacNguoi.forEach(n -> nguoi.put(n.ma, n.ho.ma + " " + n.dangO + " " + n.ten + " " + n.cccd + (n.dangO ? " " + n.quanHe : "")));
        var nguoiThat = new TreeMap<String, String>();
        jdbc.query("select n.ma_nhan_khau, h.ma_ho, n.trang_thai, n.ho_ten, n.so_cccd, n.quan_he_chu_ho from nhan_khau n join ho h on h.id = n.ho_id", rs -> {
            boolean dangO = rs.getString(3).equals("DANG_O");
            nguoiThat.put(rs.getString(1), rs.getString(2) + " " + dangO + " " + rs.getString(4) + " " + rs.getString(5) + (dangO ? " " + rs.getString(6) : ""));
        });
        bang("nhân khẩu", nguoi, nguoiThat);
        bang("biến động", cacBienDong.stream().map(b -> b.nguoi.ma + " " + b.ho.ma + " " + b.loai + " " + b.ngay).sorted().toList(),
                jdbc.query("select n.ma_nhan_khau, h.ma_ho, b.loai, b.ngay_hieu_luc from bien_dong b join nhan_khau n on n.id = b.nhan_khau_id join ho h on h.id = b.ho_id",
                        (rs, i) -> rs.getString(1) + " " + rs.getString(2) + " " + rs.getString(3) + " " + rs.getObject(4, LocalDate.class)).stream().sorted().toList());
        // Số này lấy từ cache: ghi gì làm nó đổi thì phải xóa cache ngay.
        var tq = tongQuanService.lay();
        bang("trang tổng quan (căn hộ, hộ, người)", cacCan.size() + " " + cacHo.stream().filter(h -> h.dong == null).count() + " " + cacNguoi.stream().filter(n -> n.dangO).count(),
                tq.soCanHo() + " " + tq.soHo() + " " + tq.soNhanKhau());
        bang("tạm trú", cacDot.stream().map(d -> d.nguoi.ma + " " + d.ho.ma + " " + d.loai + " " + d.tu + ".." + d.den + " dừng " + d.dung).sorted().toList(),
                jdbc.query("select n.ma_nhan_khau, h.ma_ho, t.loai, t.tu_ngay, t.den_ngay, t.ngay_dung from tam_tru_tam_vang t join nhan_khau n on n.id = t.nhan_khau_id join ho h on h.id = t.ho_id",
                        (rs, i) -> rs.getString(1) + " " + rs.getString(2) + " " + rs.getString(3) + " " + rs.getObject(4, LocalDate.class) + ".." + rs.getObject(5, LocalDate.class) + " dừng " + rs.getObject(6, LocalDate.class))
                        .stream().sorted().toList());
    }

    private String loai(Nguoi n) {
        if (!n.dangO) return "DA_CHUYEN_DI";
        return cacDot.stream().filter(d -> d.nguoi == n && d.ho == n.ho && gom(d, nay())).map(d -> d.loai.name()).findFirst().orElse("THUONG_TRU");
    }

    /** Đợt đang diễn ra; không có thì xét đợt bắt đầu muộn nhất trong những đợt đã bắt đầu. */
    private String cuTru(Nguoi n, Ho ho) {
        if (!n.dangO || n.ho != ho) return null;
        DateTimeFormatter kieu = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Dot ganNhat = null;
        for (Dot d : cacDot) {
            if (d.nguoi != n || d.ho != ho) continue;
            if (gom(d, nay())) return d.loai.getTen() + " đến " + kieu.format(d.den);
            if (!d.tu.isAfter(nay()) && (ganNhat == null || d.tu.isAfter(ganNhat.tu) || d.tu.equals(ganNhat.tu) && d.id > ganNhat.id)) {
                ganNhat = d;
            }
        }
        return ganNhat != null && (ganNhat.dung == null || ganNhat.dung.isAfter(nay()))
                && ganNhat.den.isBefore(nay()) && ganNhat.loai == LoaiTamTru.TAM_TRU
                ? "Hết hạn tạm trú từ " + kieu.format(ganNhat.den.plusDays(1)) : null;
    }

    @Override
    void soBaoCao() {
        for (LoaiCuTru loai : LoaiCuTru.values()) {
            var can = cacNguoi.stream().filter(n -> loai(n).equals(loai.name())).map(n -> n.ma + (n.dangO ? "" : " đến " + n.noiDen)).sorted().toList();
            var that = new ArrayList<String>();
            int co = 1 + r.nextInt(7);
            for (int trang = 0; ; trang++) {
                var ds = traCuuService.traCuu(null, null, null, loai, trang, co);
                ds.stream().limit(co).forEach(d -> that.add(d.maNhanKhau() + (loai == LoaiCuTru.DA_CHUYEN_DI ? " đến " + d.diaDiem() : "")));
                if (ds.size() < co) break;
            }
            bang("tra cứu " + loai + " trang cỡ " + co, can, that.stream().sorted().toList());
            var xuat = new ArrayList<String>();
            traCuuService.duyet(null, null, null, loai, d -> xuat.add(d.maNhanKhau() + (loai == LoaiCuTru.DA_CHUYEN_DI ? " đến " + d.diaDiem() : "")));
            bang("tệp xuất " + loai, can, xuat.stream().sorted().toList());
        }
        for (Ho ho : cacHo) {
            var can = new TreeMap<Long, String>();
            for (Nguoi n : cacNguoi) {
                String chu = cuTru(n, ho);
                if (chu != null) can.put(n.id, chu);
            }
            bang("cư trú của " + ho.ma, can, new TreeMap<>(tamTruService.cuTruHomNay(ho.id)));
        }
        Ho h = chon(cacHo);
        bang("đang ở " + h.ma, trong(h).stream().map(n -> n.ma).sorted().toList(), nhanKhauService.dangO(h.id).stream().map(n -> n.getMaNhanKhau()).sorted().toList());
        int soNgay = 1 + r.nextInt(6);
        bang("sắp hết hạn trong " + soNgay + " ngày", cacDot.stream().filter(d -> gom(d, nay()) && !d.den.isAfter(nay().plusDays(soNgay))).map(d -> d.id).sorted().toList(),
                tamTruService.sapHetHan(soNgay).stream().map(d -> d.getId()).sorted().toList());
    }

    @Override
    void khoiDau() {
        don();
        cache.getCacheNames().forEach(n -> cache.getCache(n).clear()); // don() xóa thẳng CSDL
        for (List<?> ds : List.of(cacHo, cacNguoi, cacBienDong, cacDot, cacCan)) ds.clear();
        for (int i = 0; i < 6; i++) cacCan.add(canHoService.tao(CuDanTest.canHo("CD" + i, "70")).getId());
        for (int i = 0; i < 3; i++) taoHo();
    }

    @Test
    void giongCuonSo() {
        chay(200);
    }

    @AfterEach
    void don() {
        jdbc.update("update ho set chu_ho_id = null");
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "dong_gop", "tam_tru_tam_vang", "bien_dong", "nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
    }
}
