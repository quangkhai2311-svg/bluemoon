package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;

import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.service.BienDongHoService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;

/**
 * Lập kỳ cho nhiều hộ hơn ngưỡng khóa từng dòng, trong lúc một người liên tục sửa diện tích, tạo hộ, đóng hộ.
 * Người đó làm lần lượt nên kỳ nào cũng phải là ảnh chụp ở một thời điểm: thấy trọn một đoạn đầu của chuỗi việc, không lẫn cũ với mới.
 * Tham số: -Dlapky.hat, -Dlapky.ho (số hộ), -Dlapky.giay.
 */
@SpringBootTest
@VoiQuyenQuanTri
class LapKyNhieuHoTest {

    /** Việc thứ {@code thu}: căn hộ này từ nay có diện tích đó; null là không còn hộ nào ở. */
    private record Viec(int can, BigDecimal dienTich) {}

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired BienDongHoService bienDongHoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired JdbcTemplate jdbc;

    private final int soCan = Integer.getInteger("lapky.ho", 620);

    @AfterEach
    void don() {
        for (String b : List.of("khoan_phai_thu", "ky_thu", "don_gia_khoan_thu", "khoan_thu", "ho", "can_ho", "nhat_ky_kiem_toan")) jdbc.update("delete from " + b);
    }

    @Test
    void moiKyLaAnhChupMotThoiDiem() throws Exception {
        don();
        long hat = Long.getLong("lapky.hat", System.nanoTime());
        var r = new Random(hat);
        var cho = new Random(hat);
        List<Object[]> can = new ArrayList<>();
        for (int i = 0; i < soCan; i++) can.add(new Object[]{"C" + i, 1, 50, 0});
        jdbc.batchUpdate("insert into can_ho (ma_can_ho, tang, dien_tich, phien_ban) values (?, ?, ?, ?)", can);
        jdbc.update("insert into ho (ma_ho, can_ho_id, can_ho_dang_o_id, nguoi_dai_dien, ngay_lap, phien_ban) select ma_can_ho, id, id, 'Chủ', ?, 0 from can_ho", LocalDate.now().minusYears(1));
        Map<Integer, Long> idCan = new HashMap<>(), idHo = new HashMap<>();
        jdbc.query("select c.id, c.ma_can_ho, h.id from can_ho c join ho h on h.can_ho_id = c.id", d -> {
            int so = Integer.parseInt(d.getString(2).substring(1));
            idCan.put(so, d.getLong(1));
            idHo.put(so, d.getLong(3));
        });
        long phi = khoanThuService.tao(ThuPhiTest.khoanThu("NH", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "1.000"), "admin").getId();

        List<Viec> viec = new ArrayList<>();
        var ngu = SecurityContextHolder.getContext();
        var dung = new AtomicBoolean();
        var soHoMoi = new AtomicInteger();
        long het = System.nanoTime() + Integer.getInteger("lapky.giay", 5) * 1_000_000_000L;
        int soKy = 0;
        List<Long> thoiGian = new ArrayList<>();
        try (var pool = Executors.newSingleThreadExecutor()) {
            var nguoiSua = pool.submit(() -> {
                SecurityContextHolder.setContext(ngu);
                while (!dung.get()) {
                    int c = r.nextInt(soCan);
                    if (idHo.get(c) == null) {
                        // Ghi vào sổ trước khi làm: kỳ lập xong trong lúc này có thể đã thấy việc đang dở.
                        ghi(viec, new Viec(c, dienTich(viec, c)));
                        idHo.put(c, hoService.tao(CuDanTest.ho("M" + soHoMoi.incrementAndGet(), idCan.get(c), "Chủ")).getId());
                    } else if (r.nextInt(4) == 0) {
                        ghi(viec, new Viec(c, null));
                        var f = new NgungHoatDongHoForm();
                        f.setNgayDong(LocalDate.now().toString());
                        for (boolean xong = false; !xong; ) {
                            jdbc.update("update khoan_phai_thu set so_phai_thu = 0 where ho_id = ?", idHo.get(c)); // coi như đã trả hết để đóng được
                            try {
                                bienDongHoService.ngungHoatDongHo(idHo.get(c), f, "admin");
                                xong = true;
                            } catch (NghiepVuException e) {
                                assertThat(e).as("chỉ có thể vì kỳ mới vừa lập xen vào").hasMessageContaining("chưa nộp đủ");
                            }
                        }
                        idHo.remove(c);
                    } else {
                        BigDecimal moi = new BigDecimal(100 + viec.size());
                        ghi(viec, new Viec(c, moi));
                        canHoService.capNhat(idCan.get(c), CuDanTest.canHo("x", moi.toString()));
                    }
                }
                return null;
            });
            try {
                for (int ky = 0; System.nanoTime() < het; ky++, soKy++) {
                    Thread.sleep(cho.nextInt(60));
                    long tu = System.nanoTime();
                    long id = kyThuService.lapKy(phi, ThuPhiTest.thang(1 + ky % 12, 2027 + ky / 12), "admin").kyThu().getId();
                    thoiGian.add((System.nanoTime() - tu) / 1_000_000);
                    Map<Integer, BigDecimal> thay = new HashMap<>();
                    jdbc.query("select c.ma_can_ho, p.dien_tich from khoan_phai_thu p join ho h on h.id = p.ho_id join can_ho c on c.id = h.can_ho_id where p.ky_thu_id = ?",
                            d -> { thay.put(Integer.parseInt(d.getString(1).substring(1)), d.getBigDecimal(2)); }, id);
                    assertThat(laMotDoanDau(chep(viec), thay)).as("hạt %d, kỳ %d%n%s", hat, ky, moTa(chep(viec), thay)).isTrue();
                }
            } finally {
                dung.set(true);
            }
            nguoiSua.get();
        }
        System.out.printf("LAPKY hat=%d ho=%d ky=%d viec=%d trungVi=%dms lauNhat=%dms%n", hat, soCan, soKy, viec.size(),
                thoiGian.stream().sorted().toList().get(soKy / 2), java.util.Collections.max(thoiGian));
        assertThat(viec.size()).as("người sửa phải chen được vào giữa các kỳ").isGreaterThan(soKy);
    }

    private static void ghi(List<Viec> viec, Viec v) {
        synchronized (viec) {
            viec.add(v);
        }
    }

    private static List<Viec> chep(List<Viec> viec) {
        synchronized (viec) {
            return List.copyOf(viec);
        }
    }

    /** Đóng hộ thì căn vẫn giữ diện tích. */
    private static BigDecimal dienTich(List<Viec> viec, int can) {
        for (Viec v : chep(viec).reversed()) if (v.can() == can && v.dienTich() != null) return v.dienTich();
        return new BigDecimal(50);
    }

    private boolean laMotDoanDau(List<Viec> viec, Map<Integer, BigDecimal> thay) {
        Map<Integer, BigDecimal> so = new HashMap<>();
        for (int i = 0; i < soCan; i++) so.put(i, new BigDecimal(50));
        int lech = 0;
        for (int i = 0; i < soCan; i++) if (!bang(so.get(i), thay.get(i))) lech++;
        if (lech == 0) return true;
        for (Viec v : viec) {
            if (!bang(so.get(v.can()), thay.get(v.can()))) lech--;
            so.put(v.can(), v.dienTich());
            if (!bang(so.get(v.can()), thay.get(v.can()))) lech++;
            if (lech == 0) return true;
        }
        return false;
    }

    /** Từng việc trên những căn bị đụng tới, và kỳ thu thấy căn đó ra sao. */
    private static String moTa(List<Viec> viec, Map<Integer, BigDecimal> thay) {
        var b = new StringBuilder();
        for (int i = 0; i < viec.size(); i++) {
            Viec v = viec.get(i);
            b.append("việc ").append(i).append(": căn ").append(v.can()).append(v.dienTich() == null ? " đóng hộ" : " → " + v.dienTich())
                    .append("; kỳ thấy ").append(thay.containsKey(v.can()) ? thay.get(v.can()) : "không có hộ").append('\n');
        }
        return b.toString();
    }

    private static boolean bang(BigDecimal a, BigDecimal b) {
        return a == null || b == null ? a == b : a.compareTo(b) == 0;
    }
}
