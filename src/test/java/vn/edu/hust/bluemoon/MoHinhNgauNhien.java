package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.hust.bluemoon.api.live.LiveEventBus;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.thuphi.entity.XungDotMaPhienException;

/**
 * Khung cho các bài so hệ thống với một cuốn sổ viết lại trong RAM. Lớp con giữ cuốn sổ, chọn thao tác và so; ở đây lo phần chạy, ghi lại các
 * bước gần nhất và chỉnh đồng hồ. Chạy lâu hơn: -Dmohinh.giay=60; chạy lại đúng một chuỗi: -Dmohinh.hat=...
 */
@Import(MoHinhNgauNhien.CauHinh.class)
abstract class MoHinhNgauNhien {

    static final class DongHo extends Clock {
        volatile LocalDateTime gio = LocalDateTime.now();

        @Override public ZoneId getZone() { return ZoneId.systemDefault(); }
        @Override public Clock withZone(ZoneId z) { return this; }
        @Override public Instant instant() { return gio.atZone(getZone()).toInstant(); }
    }

    @TestConfiguration
    static class CauHinh {
        @Bean @Primary DongHo dongHoGia() { return new DongHo(); }
        @Bean @Primary GhiLaiThongBao ghiLaiThongBao() { return new GhiLaiThongBao(); }
    }

    static final class GhiLaiThongBao implements LiveEventBus {
        final Set<String> nhom = new TreeSet<>();
        @Override public void phatTan(LiveService.SuKienLive sk) { nhom.add(sk.nhom()); }
    }

    interface Viec { Object lam() throws Exception; }

    @Autowired DongHo dongHo;
    @Autowired GhiLaiThongBao thongBao;
    @Autowired JdbcTemplate jdbc;

    final List<String> nhatKy = new ArrayList<>();
    final Map<String, int[]> dem = new TreeMap<>();
    Random r;
    int so;
    String toi = "admin";
    private long hat;

    /** Xóa CSDL và cuốn sổ, dựng dữ liệu đầu. */
    abstract void khoiDau();
    abstract void motBuoc();
    abstract void soTungDong();
    abstract void soBaoCao();

    LocalDate nay() { return dongHo.gio.toLocalDate(); }

    <T> T chon(List<T> ds) { return ds.isEmpty() ? null : ds.get(r.nextInt(ds.size())); }

    /** Phần lớn chọn cái hợp lệ, thỉnh thoảng chọn bừa để thử chỗ bị từ chối. */
    <T> T chon(List<T> ds, Predicate<T> uuTien) {
        var loc = ds.stream().filter(uuTien).toList();
        return loc.isEmpty() || r.nextInt(5) == 0 ? chon(ds) : chon(loc);
    }

    /** Bảng nào trong CSDL đổi thật thì các màn hình đang mở phải được báo đúng bảng đó. */
    private void soThongBao(Map<String, Object> truoc) {
        var doi = new TreeSet<String>();
        anhChup().forEach((bang, dong) -> { if (!dong.equals(truoc.get(bang))) doi.add(BANG_PHU.getOrDefault(bang, bang).toUpperCase(Locale.ROOT)); });
        doi.removeAll(thongBao.nhom);
        bang("bảng bị đổi mà không báo màn hình khác", Set.of(), doi);
    }

    /** Bảng phụ nằm trong một entity thì tính là đổi entity đó. */
    private static final Map<String, String> BANG_PHU = Map.of("don_gia_khoan_thu", "khoan_thu");

    private Map<String, Object> anhChup() {
        var kq = new TreeMap<String, Object>();
        for (String b : jdbc.queryForList("select lower(table_name) from information_schema.tables where lower(table_schema) = lower((select schema())) and table_type like '%TABLE%'", String.class)) {
            if (!b.startsWith("flyway") && !b.equals("cong_ghi")) kq.put(b, Set.copyOf(jdbc.query("select * from " + b, (rs, i) -> {
                var o = new ArrayList<String>();
                for (int c = 1; c <= rs.getMetaData().getColumnCount(); c++) o.add(rs.getString(c));
                return o.toString();
            })));
        }
        return kq;
    }

    /** Trả về kết quả thật nếu được, null nếu bị từ chối. {@code vi} khác null nghĩa là cuốn sổ cũng từ chối. */
    Object buoc(String ten, String moTa, String vi, Viec viec) {
        nhatKy.add(nhatKy.size() + " " + dongHo.gio + " " + toi + " " + ten + " " + moTa + " → " + (vi == null ? "được" : "từ chối: " + vi));
        dem.computeIfAbsent(ten, k -> new int[2])[vi == null ? 0 : 1]++;
        Object kq;
        var truoc = r.nextInt(5) == 0 ? anhChup() : null;
        thongBao.nhom.clear();
        try {
            kq = viec.lam();
            if (truoc != null) soThongBao(truoc);
        } catch (NghiepVuException | KhongTimThayException | XungDotMaPhienException e) {
            bang("bị từ chối thì không báo màn hình khác", Set.of(), thongBao.nhom);
            if (vi == null) hong("Sổ cho phép nhưng hệ thống từ chối: " + e.getMessage());
            return null;
        } catch (Exception e) {
            hong("Lỗi ngoài nghiệp vụ: " + e);
            return null;
        }
        if (vi != null) hong("Sổ từ chối nhưng hệ thống vẫn làm");
        return kq == null ? "xong" : kq;
    }

    void hong(String vi) {
        throw new AssertionError("[hạt " + hat + "] " + vi + "\n" + String.join("\n", nhatKy.subList(Math.max(0, nhatKy.size() - 12), nhatKy.size())));
    }

    void bang(String cho, Object soSach, Object that) {
        if (!Objects.equals(soSach, that)) hong(cho + "\n  sổ:       " + soSach + "\n  hệ thống: " + that);
    }

    void chay(int soBuoc) {
        Long coDinh = Long.getLong("mohinh.hat");
        long het = System.nanoTime() + Integer.getInteger("mohinh.giay", 10) * 1_000_000_000L;
        long buoc = 0, chuoi = 0;
        do {
            hat = coDinh != null ? coDinh : System.nanoTime();
            r = new Random(hat);
            nhatKy.clear();
            dongHo.gio = LocalDateTime.of(2026, 1 + r.nextInt(6), 1 + r.nextInt(28), r.nextInt(24), r.nextInt(60));
            khoiDau();
            chuoi++;
            for (int i = 0; i < soBuoc; i++, buoc++) {
                motBuoc();
                soTungDong();
                if (i % 5 == 0) soBaoCao();
            }
            bang("bất biến", Map.of(), BatBien.viPham(jdbc));
            // Máy chậm thì chạy thêm tới khi việc nào cũng có lúc làm được, nhưng không quá một phút.
        } while (coDinh == null && (System.nanoTime() < het || dem.values().stream().anyMatch(d -> d[0] == 0) && System.nanoTime() < het + 60_000_000_000L));
        System.out.println("MOHINH chuoi=" + chuoi + " buoc=" + buoc + " " + dem.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()[0] + "/" + e.getValue()[1]).toList());
        assertThat(dem.values()).as("việc nào cũng phải có lúc được làm").allMatch(d -> d[0] > 0);
    }

    /** Hay dừng đúng hai bên nửa đêm. */
    void quaGio() {
        dongHo.gio = switch (r.nextInt(4)) {
            case 0 -> dongHo.gio.toLocalDate().atTime(23, 59, 59);
            case 1 -> dongHo.gio.toLocalDate().plusDays(1).atStartOfDay();
            default -> dongHo.gio.plusMinutes(r.nextInt(3000));
        };
    }
}
