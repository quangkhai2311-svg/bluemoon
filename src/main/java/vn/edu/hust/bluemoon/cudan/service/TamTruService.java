package vn.edu.hust.bluemoon.cudan.service;

import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canDua;
import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canSua;

import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.KetThucTamTruForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.TamTruCuaHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.TamTruSapHetHan;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/** US-006: ghi tạm trú, tạm vắng có thời hạn và cho biết trạng thái cư trú tại một ngày. */
@Service
@Transactional
public class TamTruService {

    private final DbGateway db;
    private final NhatKyKiemToanService nhatKy;
    private final Clock clock;

    TamTruService(DbGateway db, NhatKyKiemToanService nhatKy, Clock clock) {
        this.db = db;
        this.nhatKy = nhatKy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TamTruTamVang> cuaHo(Long hoId) {
        return db.hoi(new TamTruCuaHo(hoId));
    }

    @YeuCauQuyen(doc = Ho.class, ghi = {NhanKhau.class, TamTruTamVang.class})
    @TheoLuat(LuatTamTru.GhiTamTru.class)
    public TamTruTamVang ghi(Long hoId, @Valid TamTruForm f, String nguoiGhi) {
        NhanKhau nhanKhau = db.lay(canDua(Ho.class, hoId), canSua(NhanKhau.class, f.getNhanKhauId())).mot(NhanKhau.class, f.getNhanKhauId());
        return db.them(new TamTruTamVang(nhanKhau, f.getLoai(), NgayThang.doc(f.getTuNgay()), NgayThang.doc(f.getDenNgay()),
                f.getDiaDiem(), f.getLyDo(), nguoiGhi, LocalDateTime.now(clock)));
    }

    /** Người tạm vắng về sớm, người tạm trú đi sớm, hoặc đợt ghi nhầm. */
    @YeuCauQuyen(doc = Ho.class, ghi = {NhanKhau.class, TamTruTamVang.class})
    @TheoLuat(LuatTamTru.KetThucTamTru.class)
    public TamTruTamVang ketThuc(Long hoId, Long id, @Valid KetThucTamTruForm f) {
        TamTruTamVang dot = db.lay(canDua(Ho.class, hoId), canSua(TamTruTamVang.class, id)).mot(TamTruTamVang.class, id);
        LocalDate ngay = NgayThang.doc(f.ngayDung());
        dot.ketThuc(ngay, LocalDate.now(clock));
        nhatKy.ghi("DUNG_TAM_TRU", dot.getNhanKhau().getMaNhanKhau(), dot.getLoai().getTen() + " từ "
                + dot.getTuNgay().format(NgayThang.HIEN_THI) + ", dừng từ " + ngay.format(NgayThang.HIEN_THI));
        return dot;
    }

    /**
     * Cư trú của từng người trong hộ vào một ngày, theo id nhân khẩu. Người không có trong kết quả là thường trú.
     * AC1, AC2: trong khoảng của một đợt thì là Tạm trú / Tạm vắng (kèm ngày hết hạn).
     * Đợt tạm trú gần nhất đã hết hạn thì nhắc để gia hạn hoặc ghi chuyển đi.
     */
    @Transactional(readOnly = true)
    @YeuCauQuyen(doc = TamTruTamVang.class)
    public Map<Long, String> cuTru(Long hoId, LocalDate ngay) {
        Map<Long, List<TamTruTamVang>> theoNguoi = db.hoi(new TamTruCuaHo(hoId)).stream()
                .filter(t -> t.getNhanKhau().dangOHo(hoId))
                .collect(Collectors.groupingBy(t -> t.getNhanKhau().getId()));
        Map<Long, String> kq = new HashMap<>();
        theoNguoi.forEach((nguoi, ds) -> moTa(ds, ngay).ifPresent(moTaCuTru -> kq.put(nguoi, moTaCuTru)));
        return kq;
    }

    @Transactional(readOnly = true)
    @YeuCauQuyen(doc = TamTruTamVang.class)
    public Map<Long, String> cuTruHomNay(Long hoId) {
        return cuTru(hoId, LocalDate.now(clock));
    }

    /** @param ds các đợt của một người, đợt bắt đầu sau đứng trước */
    private static Optional<String> moTa(List<TamTruTamVang> ds, LocalDate ngay) {
        for (TamTruTamVang t : ds) {
            if (t.baoGom(ngay)) return Optional.of(t.getLoai().getTen() + " đến " + t.getDenNgay().format(NgayThang.HIEN_THI));
        }
        // Xét đợt gần nhất đã bắt đầu: nếu đã dừng sớm (hoặc là tạm vắng) thì KHÔNG hồi sinh đợt tạm trú cũ hơn đã hết hạn.
        return ds.stream().filter(t -> !t.getTuNgay().isAfter(ngay)).findFirst()
                .filter(t -> t.getNgayNgungHieuLuc() == null || t.getNgayNgungHieuLuc().isAfter(ngay))
                .filter(t -> t.getDenNgay().isBefore(ngay) && t.getLoai() == LoaiTamTru.TAM_TRU)
                .map(t -> "Hết hạn tạm trú từ " + t.getDenNgay().plusDays(1).format(NgayThang.HIEN_THI));
    }

    /** Danh sách đợt tạm trú/tạm vắng sắp hết hạn trong soNgay ngày tới (mặc định 7 ngày) để nhắc gia hạn. */
    @Transactional(readOnly = true)
    @YeuCauQuyen(doc = TamTruTamVang.class)
    public List<TamTruTamVang> sapHetHan(int soNgay) {
        int ngay = Math.max(1, Math.min(soNgay, 90));
        LocalDate homNay = LocalDate.now(clock);
        return db.hoi(new TamTruSapHetHan(homNay, homNay.plusDays(ngay)));
    }
}
