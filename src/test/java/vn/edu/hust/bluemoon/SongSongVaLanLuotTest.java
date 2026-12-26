package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietDeadlock;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.CanHoForm;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.KetThucTamTruForm;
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
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhPhaiThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.DonGiaForm;
import vn.edu.hust.bluemoon.thuphi.entity.XungDotMaPhienException;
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
 * Lấy vài thao tác thật của tầng service, chạy cùng lúc trên một CSDL nhỏ, rồi trả CSDL về lúc đầu và chạy lần lượt theo mọi thứ tự.
 * Kết quả chạy cùng lúc (mọi ô của mọi bảng, và thao tác nào được, thao tác nào bị từ chối vì sao) phải trùng với một thứ tự nào đó.
 * Không cần biết thao tác nào xung đột với thao tác nào, nên cũng tìm được lỗi giữa những cặp chưa ai nghĩ tới.
 * Tham số: -Dsongsong.hat, -Dsongsong.giay, -Dsongsong.cung (số thao tác chạy cùng lúc), -Dsongsong.lap=true (lặp đúng một hạt, để tái hiện lỗi
 * phụ thuộc thời điểm).
 */
@SpringBootTest
@Import(ChamNgauNhien.class)
@VoiQuyenQuanTri
class SongSongVaLanLuotTest {

    private static final String NAY = LocalDate.now().toString();
    /** Bảng cha đứng trước, để chèn lại không vướng khóa ngoại. */
    private static final List<String> BANG = List.of("can_ho", "ho", "nhan_khau", "bien_dong", "tam_tru_tam_vang", "khoan_thu", "don_gia_khoan_thu",
            "dot_dong_gop", "ky_thu", "khoan_phai_thu", "lan_nop", "dong_gop", "nhat_ky_kiem_toan");
    private static final java.util.regex.Pattern MA_PHIEU = java.util.regex.Pattern.compile("(NT|DG)-(\\d+)");
    private static final String TU_CHOI = "từ chối: ";
    private static final Map<String, String> TRO_TOI = Map.of("chu_ho_id", "nhan_khau", "can_ho_dang_o_id", "can_ho");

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
    @Autowired JdbcTemplate jdbc;

    private record Viec(String ten, Runnable lam) {}
    private record KetQua(Map<String, List<String>> csdl, List<String> traLoi) {}

    private Random r;
    private Map<String, List<Map<String, Object>>> goc;
    private long tam;

    @AfterEach
    void don() {
        ChamNgauNhien.bat = false;
        jdbc.update("update ho set chu_ho_id = null");
        for (String b : BANG.reversed()) jdbc.update("delete from " + b);
    }

    private void dungGoc() {
        don();
        List<Long> ho = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            long h = hoService.tao(CuDanTest.ho("H" + i, canHoService.tao(CuDanTest.canHo("C" + i, "70")).getId(), "Chủ")).getId();
            ho.add(h);
            for (int j = 0; j < 1 + i; j++) {
                var f = CuDanTest.nhanKhau("N" + i + j, "Người " + i + j, "1990-01-01");
                f.setQuanHeChuHo(j == 0 ? "Chủ hộ" : "Con");
                nhanKhauService.them(h, f, "admin");
            }
        }
        canHoService.tao(CuDanTest.canHo("C3", "50"));
        long phi = khoanThuService.tao(ThuPhiTest.khoanThu("P", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "admin").getId();
        kyThuService.lapKy(phi, ThuPhiTest.thang(1, 2026), "admin");
        kyThuService.lapKy(phi, ThuPhiTest.thang(2, 2026), "admin");
        long quy = khoanThuService.tao(ThuPhiTest.khoanThu("Q", LoaiKhoanThu.TU_NGUYEN, null, null), "admin").getId();
        var d = new DotDongGopForm();
        d.setTenDot("Đợt");
        d.setNgayBatDau(NAY);
        d.setNgayKetThuc(NAY);
        khoanThuService.moDot(quy, d, "admin");
        for (long p : jdbc.queryForList("select p.id from khoan_phai_thu p join ky_thu k on k.id = p.ky_thu_id where k.thang = 1 order by p.id limit 2", Long.class)) {
            nopTienService.ghi(nop(p, "goc" + p, "490.000"), "admin");
        }
        // Hai hộ đầu hết nợ: còn nợ thì đóng hộ, nhập hộ lúc nào cũng bị từ chối và không thử được gì.
        for (long p : jdbc.queryForList("select p.id from khoan_phai_thu p join ky_thu k on k.id = p.ky_thu_id where k.thang = 2 order by p.id limit 2", Long.class)) {
            kyThuService.dieuChinhPhaiThu(p, dieuChinh("0"));
        }
        tamTruService.ghi(ho.get(2), tamTru(mot("nhan_khau", "ma_nhan_khau = 'N21'"), LoaiTamTru.TAM_VANG), "admin");
        goc = new LinkedHashMap<>();
        for (String b : BANG) goc.put(b, jdbc.queryForList("select * from " + b));
    }

    /** Trả lại đúng từng ô của lúc đầu, giữ nguyên id. */
    private void traVeGoc() {
        don();
        goc.forEach((bang, dong) -> {
            for (var d : dong) {
                var cot = d.keySet().stream().filter(c -> !c.equals("chu_ho_id")).toList();
                jdbc.update("insert into " + bang + " (" + String.join(", ", cot) + ") values (" + cot.stream().map(c -> "?").collect(Collectors.joining(", ")) + ")",
                        cot.stream().map(d::get).toArray());
            }
        });
        for (var h : goc.get("ho")) jdbc.update("update ho set chu_ho_id = ? where id = ?", h.get("chu_ho_id"), h.get("id"));
    }

    private Long mot(String bang, String dieuKien) {
        var ds = jdbc.queryForList("select id from " + bang + " where " + dieuKien + " order by id", Long.class);
        return ds.isEmpty() ? -1L : r == null ? ds.getFirst() : ds.get(r.nextInt(ds.size()));
    }

    private static NopTienForm nop(Long phaiThu, String maPhien, String tien) {
        var f = new NopTienForm();
        f.setKhoanPhaiThuId(phaiThu);
        f.setMaPhien(maPhien);
        f.setSoTien(tien);
        return f;
    }

    private static TamTruForm tamTru(Long nguoi, LoaiTamTru loai) {
        var f = new TamTruForm();
        f.setNhanKhauId(nguoi);
        f.setLoai(loai);
        f.setTuNgay(NAY);
        f.setDenNgay(LocalDate.now().plusDays(3).toString());
        f.setDiaDiem("Quê");
        f.setLyDo("Thăm nhà");
        return f;
    }

    private static List<QuanHeForm> quanHe(List<Long> ids) {
        return ids.stream().map(id -> {
            var q = new QuanHeForm();
            q.setNhanKhauId(id);
            q.setQuanHe("Con");
            return q;
        }).toList();
    }

    /** Chọn trước mọi tham số từ CSDL gốc; chạy bao nhiêu lần cũng cùng một việc. */
    private Viec sinh(int thu) {
        // Ba thao tác phần lớn cùng xoáy vào một hộ: rải đều thì hầu như không va vào nhau.
        long ho = r.nextInt(4) > 0 ? tam : mot("ho", "1 = 1"), ho2 = mot("ho", "id <> " + ho);
        List<Long> trongHo = jdbc.queryForList("select id from nhan_khau where ho_id = ? order by id", Long.class, ho);
        long nguoi = trongHo.get(r.nextInt(trongHo.size()));
        long can = r.nextInt(3) > 0 ? mot("can_ho", "id = (select can_ho_id from ho where id = " + ho + ")") : mot("can_ho", "1 = 1"), ky = mot("ky_thu", "1 = 1"), phi = mot("khoan_thu", "ma_khoan_thu = 'P'");
        long phaiThu = mot("khoan_phai_thu", "ho_id = " + ho), phieu = mot("lan_nop", "1 = 1"), dot = mot("dot_dong_gop", "1 = 1");
        String ma = "M" + r.nextInt(2), phien = "phien" + r.nextInt(2);
        String dienTich = List.of("0.5", "61", "70", "82").get(r.nextInt(4)), tien = List.of("1.000", "487.000", "490.000").get(r.nextInt(3));
        int thang = 1 + r.nextInt(3);
        String thamSo = " ho=" + ho + " ho2=" + ho2 + " nguoi=" + nguoi + " can=" + can + " ky=" + ky + " pt=" + phaiThu + " phieu=" + phieu + " ma=" + ma + " " + dienTich + " " + tien + " thang=" + thang;
        return switch (r.nextInt(28)) {
            case 0 -> new Viec("them" + thamSo, () -> {
                var f = CuDanTest.nhanKhau(ma, "Mới", "1990-01-01");
                f.setQuanHeChuHo(thang == 1 ? "Chủ hộ" : "Con");
                nhanKhauService.them(ho, f, "admin");
            });
            case 1, 2 -> new Viec("chuyenDi" + thamSo, () -> {
                var f = new ChuyenDiForm();
                f.setNgayChuyenDi(NAY);
                nhanKhauService.chuyenDi(ho, nguoi, f, "admin");
            });
            case 3 -> new Viec("chuyenDen" + thamSo, () -> {
                var f = CuDanTest.nhanKhau("N10", "Người 10", "1990-01-01");
                f.setNgayChuyenDen(NAY);
                nhanKhauService.chuyenDen(ho2, f, "admin");
            });
            case 4 -> new Viec("doiChuHo" + thamSo, () -> {
                var f = new DoiChuHoForm();
                f.setNhanKhauId(nguoi);
                f.setThanhVien(quanHe(trongHo.stream().filter(id -> id != nguoi).toList()));
                bienDongHoService.doiChuHo(ho, f);
            });
            case 5 -> new Viec("tachHo" + thamSo, () -> {
                var f = new TachHoForm();
                f.setMaHo(ma);
                f.setCanHoId(can);
                f.setNgayTach(NAY);
                f.setChuHoId(nguoi);
                f.setThanhVien(quanHe(List.of(nguoi)));
                bienDongHoService.tachHo(ho, f, "admin");
            });
            case 6, 7, 24, 25 -> new Viec("dongHo" + thamSo, () -> {
                var f = new NgungHoatDongHoForm();
                f.setNgayDong(NAY);
                bienDongHoService.ngungHoatDongHo(ho, f, "admin");
            });
            case 8 -> new Viec("nhapHo" + thamSo, () -> {
                var f = new NhapHoForm();
                f.setHoDichId(ho2);
                f.setNgayNhap(NAY);
                f.setThanhVien(quanHe(trongHo));
                nhapHoService.nhap(ho, f, "admin");
            });
            case 9 -> new Viec("tamTru" + thamSo, () -> tamTruService.ghi(ho, tamTru(nguoi, thang == 1 ? LoaiTamTru.TAM_TRU : LoaiTamTru.TAM_VANG), "admin"));
            case 10 -> new Viec("suaNguoi" + thamSo, () -> {
                var f = CuDanTest.nhanKhau("bỏ qua", "Tên " + ma, "1991-02-03");
                f.setSoCccd("00109000000" + thang);
                nhanKhauService.sua(ho, nguoi, f);
            });
            case 11 -> new Viec("taoHo" + thamSo, () -> hoService.tao(CuDanTest.ho(ma, can, "Chủ mới")));
            case 12, 13 -> new Viec("suaCan" + thamSo, () -> canHoService.capNhat(can, CuDanTest.canHo("bỏ qua", dienTich)));
            case 14, 26, 27 -> new Viec("lapKy" + thamSo, () -> kyThuService.lapKy(phi, ThuPhiTest.thang(thang, 2026), "admin"));
            case 15 -> new Viec("lapLai" + thamSo, () -> kyThuService.lapLai(ky));
            case 16, 17 -> new Viec("nop" + phien + thamSo, () -> nopTienService.ghi(nop(phaiThu, phien, tien), "admin"));
            case 18 -> new Viec("huyPhieu" + thamSo, () -> nopTienService.huy(phieu, new HuyGiaoDichForm("nhầm"), "admin"));
            case 19 -> new Viec("suaPhieu" + thamSo, () -> nopTienService.dieuChinh(phieu, new DieuChinhGiaoDichForm(tien, "sửa"), "admin"));
            case 20 -> thang == 1 ? new Viec("chot" + thamSo, () -> kyThuService.chotKy(ky, "admin"))
                    : new Viec("huyKy" + thamSo, () -> kyThuService.huyKy(ky, new HuyGiaoDichForm("nhầm")));
            case 21 -> new Viec("doiGia" + thamSo, () -> khoanThuService.doiDonGia(phi, donGia(thang == 1 ? "8.000" : "9.000"), "admin"));
            case 22 -> new Viec("dieuChinhPhaiThu" + thamSo, () -> kyThuService.dieuChinhPhaiThu(phaiThu, dieuChinh(tien)));
            default -> new Viec("dongGop" + phien + thamSo, () -> {
                var f = new DongGopForm();
                f.setDotId(dot);
                f.setHoId(ho);
                f.setMaPhien(phien);
                f.setSoTien(tien);
                dongGopService.ghi(f, "admin");
            });
        };
    }

    private static DonGiaForm donGia(String tien) {
        return new DonGiaForm(3, 2026, tien, null);
    }

    private static DieuChinhPhaiThuForm dieuChinh(String tien) {
        return new DieuChinhPhaiThuForm(tien, "thỏa thuận", null);
    }

    private static String chay(Viec v) {
        try {
            v.lam().run();
            return "được";
        } catch (NghiepVuException | KhongTimThayException | XungDotMaPhienException e) {
            return TU_CHOI + Stream.of(e.getMessage().split("; ")).sorted().collect(Collectors.joining("; ")); // nhiều lỗi nhập thì thứ tự ghép tùy ý
        } catch (RuntimeException e) {
            return "LỖI LẠ " + e; // không thứ tự lần lượt nào có, nên bài sẽ đỏ kèm đủ tình huống
        }
    }

    /** Mọi ô của mọi bảng, trừ giờ và số phiên bản. Id của dòng mới được thay bằng nội dung của dòng đó. */
    private Map<String, List<String>> chup() {
        Map<String, Map<Long, Map<String, Object>>> tatCa = new LinkedHashMap<>();
        for (String b : BANG) {
            Map<Long, Map<String, Object>> m = new TreeMap<>();
            for (var d : jdbc.queryForList("select * from " + b)) m.put(so(d, m.size()), d);
            tatCa.put(b, m);
        }
        Map<String, Set<Long>> cu = new LinkedHashMap<>();
        goc.forEach((b, ds) -> cu.put(b, ds.stream().map(d -> so(d, 0)).collect(Collectors.toSet())));
        Map<String, List<String>> kq = new TreeMap<>();
        tatCa.forEach((b, m) -> kq.put(b, m.entrySet().stream()
                .map(e -> (e.getKey() > 0 && cu.get(b).contains(e.getKey()) ? "#" + e.getKey() + " " : "mới ") + noiDung(tatCa, cu, e.getValue(), 0)).sorted().toList()));
        return kq;
    }

    /** Bảng có khóa ghép (đơn giá theo tháng) thì không ai trỏ tới, đánh số âm và luôn so theo nội dung. */
    private static Long so(Map<String, Object> dong, int thu) {
        return dong.get("id") instanceof Number n ? n.longValue() : -1L - thu;
    }

    private static String noiDung(Map<String, Map<Long, Map<String, Object>>> tatCa, Map<String, Set<Long>> cu, Map<String, Object> dong, int sau) {
        var m = new TreeMap<String, String>();
        dong.forEach((cot, v) -> {
            if (cot.equals("id") || cot.equals("phien_ban") || v instanceof java.sql.Timestamp || v instanceof java.time.LocalDateTime) return;
            String bang = TRO_TOI.getOrDefault(cot, cot.endsWith("_id") ? cot.substring(0, cot.length() - 3) : null);
            if (bang == null || v == null) {
                m.put(cot, boMaSinhRa(String.valueOf(v), cu));
            } else if (tatCa.containsKey(bang)) {
                long so = ((Number) v).longValue();
                m.put(cot, cu.get(bang).contains(so) ? "#" + so : sau == 2 ? "mới" : "mới " + noiDung(tatCa, cu, tatCa.get(bang).get(so), sau + 1));
            } else {
                throw new IllegalStateException("Cột " + cot + " trỏ tới bảng nào?");
            }
        });
        return m.toString();
    }

    /** Mã phiên hệ thống tự sinh và số của phiếu mới thì mỗi lần chạy một khác. */
    private static String boMaSinhRa(String v, Map<String, Set<Long>> cu) {
        String s = v.replaceAll("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}", "<uuid>");
        return MA_PHIEU.matcher(s).replaceAll(m -> cu.get(m.group(1).equals("NT") ? "lan_nop" : "dong_gop").contains(Long.valueOf(m.group(2))) ? m.group() : m.group(1) + "-mới");
    }

    private static List<List<Integer>> hoanVi(List<Integer> con) {
        if (con.isEmpty()) return List.of(List.of());
        return con.stream().flatMap(x -> hoanVi(con.stream().filter(y -> !y.equals(x)).toList()).stream()
                .map(duoi -> Stream.concat(Stream.of(x), duoi.stream()).toList())).toList();
    }

    @Test
    void songSongPhaiGiongMotThuTuLanLuot() throws Exception {
        long hat = Long.getLong("songsong.hat", System.nanoTime());
        long het = System.nanoTime() + Integer.getInteger("songsong.giay", 12) * 1_000_000_000L;
        int cung = Integer.getInteger("songsong.cung", 3), ca = 0, coGhi = 0;
        boolean lap = Boolean.getBoolean("songsong.lap");
        var ngu = SecurityContextHolder.getContext();
        dungGoc();
        try (var pool = Executors.newFixedThreadPool(cung)) {
            for (; System.nanoTime() < het; ca++) {
                long hatCuaCa = lap ? hat : hat + ca;
                r = new Random(hatCuaCa);
                traVeGoc();
                tam = mot("ho", "1 = 1");
                var viec = new ArrayList<Viec>();
                for (int i = 0; i < cung; i++) viec.add(sinh(i));
                var vach = new CyclicBarrier(cung);
                List<Future<String>> cho = new ArrayList<>();
                ChamNgauNhien.bat = true;
                for (Viec v : viec) {
                    int tre = r.nextInt(3);
                    cho.add(pool.submit(() -> {
                        SecurityContextHolder.setContext(ngu);
                        vach.await();
                        Thread.sleep(tre);
                        return chay(v);
                    }));
                }
                List<String> traLoi = new ArrayList<>();
                for (var f : cho) traLoi.add(f.get());
                ChamNgauNhien.bat = false;
                var songSong = new KetQua(chup(), traLoi);
                if (traLoi.stream().filter("được"::equals).count() > 1) coGhi++;

                var lanLuot = new LinkedHashMap<List<Integer>, KetQua>();
                boolean khop = false;
                for (var thuTu : hoanVi(Stream.iterate(0, i -> i + 1).limit(cung).toList())) {
                    traVeGoc();
                    String[] tl = new String[cung];
                    for (int i : thuTu) tl[i] = chay(viec.get(i));
                    var kq = new KetQua(chup(), List.of(tl));
                    lanLuot.put(thuTu, kq);
                    if (giong(songSong, kq, thuTu, viec)) {
                        khop = true;
                        break;
                    }
                }
                if (!khop) org.junit.jupiter.api.Assertions.fail(moTa(hatCuaCa, viec, songSong, lanLuot));
            }
        }
        System.out.printf("SONGSONG hat=%d ca=%d haiViecTroLenDuoc=%d%n", hat, ca, coGhi);
        assertThat(coGhi).as("phải có nhiều ca mà các thao tác thật sự cùng ghi").isGreaterThan(ca / 5);
    }

    /**
     * CSDL phải trùng từng ô, việc nào được và việc nào bị từ chối cũng phải trùng. Riêng lý do từ chối có thể khác, vì biểu mẫu được kiểm
     * trước rồi mới tới luật cần dữ liệu đang giữ: việc khác ghi xong giữa hai chặng thì mỗi chặng thấy một lúc khác nhau.
     * Khi đó lý do vẫn phải có thật: chính việc này gặp đúng lý do ấy khi chạy sau một phần các việc đứng trước nó trong cùng thứ tự.
     */
    private boolean giong(KetQua cungLuc, KetQua lanLuot, List<Integer> thuTu, List<Viec> viec) {
        if (!cungLuc.csdl().equals(lanLuot.csdl())) return false;
        for (int i = 0; i < viec.size(); i++) {
            String a = cungLuc.traLoi().get(i), b = lanLuot.traLoi().get(i);
            if (a.equals(b)) continue;
            if (!a.startsWith(TU_CHOI) || !b.startsWith(TU_CHOI)) return false;
            if (!nam(a, b) && !gapLyDo(a, i, thuTu.subList(0, thuTu.indexOf(i)), viec)) return false;
        }
        return true;
    }

    /** Các ô của biểu mẫu được kiểm lần lượt nên có thể chỉ kịp thấy một phần lý do. */
    private static boolean nam(String a, String b) {
        return b.startsWith(TU_CHOI) && Set.of(b.substring(TU_CHOI.length()).split("; ")).containsAll(List.of(a.substring(TU_CHOI.length()).split("; ")));
    }

    private boolean gapLyDo(String lyDo, int viecNay, List<Integer> dungTruoc, List<Viec> viec) {
        for (int chon = 0; chon < 1 << dungTruoc.size(); chon++) {
            traVeGoc();
            for (int k = 0; k < dungTruoc.size(); k++) if ((chon >> k & 1) == 1) chay(viec.get(dungTruoc.get(k)));
            if (nam(lyDo, chay(viec.get(viecNay)))) return true;
        }
        return false;
    }

    private static String moTa(long hat, List<Viec> viec, KetQua ss, Map<List<Integer>, KetQua> lanLuot) {
        var b = new StringBuilder("[hạt " + hat + "] không thứ tự lần lượt nào cho kết quả như chạy cùng lúc\n");
        for (int i = 0; i < viec.size(); i++) b.append(i).append(' ').append(viec.get(i).ten()).append(" → ").append(ss.traLoi().get(i)).append('\n');
        lanLuot.forEach((thuTu, kq) -> {
            b.append("thứ tự ").append(thuTu).append(kq.traLoi().equals(ss.traLoi()) ? "" : " trả lời " + kq.traLoi()).append('\n');
            for (String bang : BANG) {
                var a = new ArrayList<>(ss.csdl().get(bang));
                var c = new ArrayList<>(kq.csdl().get(bang));
                kq.csdl().get(bang).forEach(a::remove);
                ss.csdl().get(bang).forEach(c::remove);
                a.stream().limit(2).forEach(x -> b.append("   cùng lúc ").append(bang).append(": ").append(x).append('\n'));
                c.stream().limit(2).forEach(x -> b.append("   lần lượt ").append(bang).append(": ").append(x).append('\n'));
            }
        });
        return b.toString();
    }
}
