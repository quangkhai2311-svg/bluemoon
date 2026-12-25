package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PessimisticLockException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.hibernate.JDBCException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.VoiQuyenQuanTri;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.MoiCanHo;
import vn.edu.hust.bluemoon.chung.LoiCsdl;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.MoiKhoanThu;

/**
 * Sinh ngẫu nhiên vài giao dịch trên hai bảng, cho chạy cùng lúc, rồi thử mọi thứ tự chạy lần lượt trên một mô hình thuần Java.
 * Không thứ tự nào cho ra đúng những gì các giao dịch đã đọc và trạng thái cuối cùng thì chạy song song đã làm sai dữ liệu.
 * Chỉ xét những gì có thể làm sai dữ liệu: mọi thứ đã đọc trước lần ghi cuối của giao dịch.
 * Test không biết gì về cổng, khóa hay thứ tự khóa. Sai thì in hạt giống để chạy lại: -Dtuantu.hat=...
 */
@SpringBootTest
@VoiQuyenQuanTri
class TuanTuHoaTest {

    private static final int SO_GIAO_DICH = 4;

    enum Viec { HOI, XEM, GIU_XEM, SUA, THEM }

    /** Bảng 0 là căn hộ (tầng), bảng 1 là khoản thu (đơn giá). */
    record Buoc(Viec viec, int bang, String ma, int nghi) {}

    record KetQua(List<Buoc> buoc, List<Object> daDoc) {}

    @Autowired DbGateway db;
    @Autowired TransactionTemplate giaoDich;
    @Autowired JdbcTemplate jdbc;

    private final Map<String, Long> id = new TreeMap<>();

    @AfterEach
    void don() {
        jdbc.update("delete from khoan_thu");
        jdbc.update("delete from can_ho");
        id.clear();
    }

    @Test
    void luonCoMotThuTuLanLuotChoCungKetQua() throws Exception {
        long hat = Long.getLong("tuantu.hat", System.nanoTime());
        long het = System.nanoTime() + Integer.getInteger("tuantu.giay", 8) * 1_000_000_000L;
        int luot = 0, xong = 0, bo = 0;
        var ngu = SecurityContextHolder.getContext();
        try (var pool = Executors.newFixedThreadPool(SO_GIAO_DICH)) {
            for (; System.nanoTime() < het; luot++) {
                var ngauNhien = new Random(hat + luot);
                chuanBi();
                Map<String, Integer> dau = trangThai();
                // Cùng kinh nghiệm cho cả lượt; lượt lẻ thì không có, như khi chạy ngoài hàm service.
                KinhNghiem k = luot % 2 == 0 ? new KinhNghiem(new KinhNghiem.DungChung(System::nanoTime)) : null;
                List<Future<KetQua>> cho = new ArrayList<>();
                for (int i = 0; i < SO_GIAO_DICH; i++) {
                    List<Buoc> buoc = sinh(ngauNhien, i);
                    Callable<KetQua> viec = () -> chay(buoc, k);
                    cho.add(pool.submit(() -> {
                        SecurityContextHolder.setContext(ngu);
                        return viec.call();
                    }));
                }
                List<KetQua> kq = new ArrayList<>();
                for (var f : cho) {
                    KetQua r = f.get();
                    if (r == null) bo++;
                    else kq.add(r);
                }
                xong += kq.size();
                Map<String, Integer> cuoi = trangThai();
                assertThat(coThuTu(dau, cuoi, kq, new ArrayList<>()))
                        .as("hạt %d%nđầu  %s%ncuối %s%n%s", hat + luot, dau, cuoi,
                                String.join("\n", kq.stream().map(Object::toString).toList())).isTrue();
            }
        }
        System.out.printf("TUANTU luot=%d xong=%d rollback=%d%n", luot, xong, bo);
        assertThat(xong).as("phần lớn phải đi qua được, nếu không thì chưa thử được gì").isGreaterThan(bo);
    }

    private void chuanBi() {
        don();
        for (String ma : List.of("a", "b")) {
            jdbc.update("insert into can_ho (ma_can_ho, tang, dien_tich, phien_ban) values (?, 1, 50, 0)", ma);
            id.put("0" + ma, jdbc.queryForObject("select id from can_ho where ma_can_ho = ?", Long.class, ma));
            giaoDich.executeWithoutResult(s -> db.them(khoanThu(ma, 1)));
            id.put("1" + ma, jdbc.queryForObject("select id from khoan_thu where ma_khoan_thu = ?", Long.class, ma));
        }
    }

    private static KhoanThu khoanThu(String ma, int gia) {
        return new KhoanThu(ma, ma, LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, BigDecimal.valueOf(gia), null, "x", LocalDateTime.now());
    }

    private Map<String, Integer> trangThai() {
        Map<String, Integer> m = new TreeMap<>();
        jdbc.query("select ma_can_ho, tang from can_ho", r -> { m.put("0" + r.getString(1), r.getInt(2)); });
        jdbc.query("select ma_khoan_thu, don_gia from khoan_thu", r -> { m.put("1" + r.getString(1), r.getInt(2)); });
        return m;
    }

    private static List<Buoc> sinh(Random r, int thu) {
        List<Buoc> kq = new ArrayList<>();
        int soBuoc = 2 + r.nextInt(4);
        boolean daGiu = false;
        for (int i = 0; i < soBuoc; i++) {
            Viec v = Viec.values()[r.nextInt(Viec.values().length)];
            // Quy ước của DbGateway: mỗi bảng chỉ lấy một lần, nên cả thao tác chỉ giữ một dòng.
            if (v == Viec.GIU_XEM || v == Viec.SUA) {
                if (daGiu) v = Viec.XEM;
                daGiu = true;
            }
            kq.add(new Buoc(v, r.nextInt(2), v == Viec.THEM ? "t" + thu + i : r.nextBoolean() ? "a" : "b", r.nextInt(3)));
        }
        return kq;
    }

    /** Giá trị ghi xuống được tính từ mọi thứ đã đọc, nên đọc sai một chỗ là lộ ra ở trạng thái cuối. */
    private static int tuDaDoc(List<Object> daDoc, Buoc b) {
        return Math.floorMod(Objects.hash(daDoc.toString(), b.ma()), 90) + 1;
    }

    /**
     * Chỉ trả về phần tính tới lần ghi cuối có đổi dữ liệu. Phần sau đó (đọc để hiển thị, "sửa" về đúng giá trị cũ) không ghi gì
     * xuống CSDL, và {@link KiemTraCuoi} cố ý không giữ những gì chỉ dùng cho nó.
     */
    private KetQua chay(List<Buoc> buoc, KinhNghiem k) {
        var ghiCuoi = new AtomicInteger();
        List<Object> daDoc = new ArrayList<>();
        try (var thaoTac = ThuTuKhoa.batDau()) {
            if (k != null) thaoTac.theo(List.of("can_ho", "khoan_thu"), k);
            giaoDich.executeWithoutResult(s -> {
                for (int i = 0; i < buoc.size(); i++) {
                    Buoc b = buoc.get(i);
                    if (motBuoc(b, daDoc)) ghiCuoi.set(i + 1);
                    nghi(b.nghi());
                }
            });
            int het = ghiCuoi.get();
            long soLanDoc = buoc.subList(0, het).stream().filter(b -> b.viec() != Viec.THEM).count();
            return new KetQua(buoc.subList(0, het), daDoc.subList(0, (int) soLanDoc));
        } catch (ConcurrencyFailureException | PessimisticLockException | LockTimeoutException | OptimisticLockException e) {
            return null;
        } catch (JDBCException e) {
            if (!LoiCsdl.deadlock(e)) throw e;
            return null;
        }
    }

    /** Trả về true nếu bước này đổi dữ liệu. */
    private boolean motBuoc(Buoc b, List<Object> daDoc) {
        boolean canHo = b.bang() == 0;
        Long dong = id.get(b.bang() + b.ma());
        switch (b.viec()) {
            case HOI -> {
                Map<String, Integer> m = new TreeMap<>();
                if (canHo) db.hoi(new MoiCanHo()).forEach(c -> m.put(c.getMaCanHo(), c.getTang()));
                else db.hoi(new MoiKhoanThu()).forEach(c -> m.put(c.getMaKhoanThu(), c.getDonGia().intValue()));
                daDoc.add(m);
            }
            case XEM -> daDoc.add(canHo ? db.tim(CanHo.class, dong).getTang() : db.tim(KhoanThu.class, dong).getDonGia().intValue());
            case GIU_XEM -> daDoc.add(canHo ? db.lay(CanDong.canDua(CanHo.class, dong)).mot(CanHo.class, dong).getTang()
                    : db.lay(CanDong.canDua(KhoanThu.class, dong)).mot(KhoanThu.class, dong).getDonGia().intValue());
            case SUA -> {
                if (canHo) {
                    CanHo c = db.layDeSua(CanHo.class, dong);
                    int cu = c.getTang();
                    daDoc.add(cu);
                    ReflectionTestUtils.setField(c, "tang", tuDaDoc(daDoc, b));
                    return c.getTang() != cu;
                } else {
                    KhoanThu c = db.layDeSua(KhoanThu.class, dong);
                    int cu = c.getDonGia().intValue();
                    daDoc.add(cu);
                    ReflectionTestUtils.setField(c, "donGia", BigDecimal.valueOf(tuDaDoc(daDoc, b)));
                    return c.getDonGia().intValue() != cu;
                }
            }
            case THEM -> {
                int so = tuDaDoc(daDoc, b);
                if (canHo) db.them(new CanHo(b.ma(), so, BigDecimal.TEN, null));
                else db.them(khoanThu(b.ma(), so));
                return true;
            }
        }
        return false;
    }

    // ---- Mô hình: cùng các bước đó, chạy lần lượt ----

    private static boolean coThuTu(Map<String, Integer> hienTai, Map<String, Integer> cuoi, List<KetQua> con, List<KetQua> da) {
        if (con.isEmpty()) return hienTai.equals(cuoi);
        for (KetQua k : con) {
            Map<String, Integer> m = new TreeMap<>(hienTai);
            if (!moHinh(k.buoc(), m).equals(k.daDoc())) continue;
            List<KetQua> conLai = new ArrayList<>(con);
            conLai.remove(k);
            if (coThuTu(m, cuoi, conLai, da)) return true;
        }
        return false;
    }

    private static List<Object> moHinh(List<Buoc> buoc, Map<String, Integer> m) {
        List<Object> daDoc = new ArrayList<>();
        for (Buoc b : buoc) {
            String khoa = b.bang() + b.ma();
            switch (b.viec()) {
                case HOI -> {
                    Map<String, Integer> bang = new TreeMap<>();
                    m.forEach((ma, so) -> { if (ma.startsWith("" + b.bang())) bang.put(ma.substring(1), so); });
                    daDoc.add(bang);
                }
                case XEM, GIU_XEM -> daDoc.add(m.get(khoa));
                case SUA -> {
                    daDoc.add(m.get(khoa));
                    m.put(khoa, tuDaDoc(daDoc, b));
                }
                case THEM -> m.put(khoa, tuDaDoc(daDoc, b));
            }
        }
        return daDoc;
    }

    private static void nghi(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
