package vn.edu.hust.bluemoon.cudan.service;

import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canDua;
import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canSua;

import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.DungTamTruForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.TamTruConHieuLuc;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.TamTruCuaHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.TamTruSapHetHan;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/** US-006: ghi tạm trú, tạm vắng có thời hạn và cho biết trạng thái cư trú tại một ngày. */
@Service
@Transactional
public class TamTruService {

    public static final String THUONG_TRU = "Thường trú";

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

    @YeuCauQuyen(ghi = TamTruTamVang.class)
    @TheoLuat(LuatCuDan.GhiTamTru.class)
    public TamTruTamVang ghi(Long hoId, @Valid TamTruForm f, String nguoiGhi) {
        NhanKhau nk = db.lay(canDua(Ho.class, hoId), canSua(NhanKhau.class, f.getNhanKhauId())).mot(NhanKhau.class, f.getNhanKhauId());
        return db.them(new TamTruTamVang(nk, f.getLoai(), NgayThang.doc(f.getTuNgay()), NgayThang.doc(f.getDenNgay()),
                f.getDiaDiem(), f.getLyDo(), nguoiGhi, LocalDateTime.now(clock)));
    }

    /** Người tạm vắng về sớm, người tạm trú đi sớm, hoặc đợt ghi nhầm. */
    @YeuCauQuyen(ghi = {NhanKhau.class, TamTruTamVang.class})
    @TheoLuat(LuatCuDan.KetThucTamTru.class)
    public TamTruTamVang ketThuc(Long hoId, Long id, @Valid DungTamTruForm f) {
        TamTruTamVang dot = db.layDeSua(TamTruTamVang.class, id);
        LocalDate ngay = NgayThang.doc(f.ngayDung());
        dot.ketThuc(ngay, LocalDate.now(clock));
        nhatKy.ghi("DUNG_TAM_TRU", dot.getNhanKhau().getMaNhanKhau(), dot.getLoai().getTen() + " từ "
                + dot.getTuNgay().format(NgayThang.HIEN_THI) + ", dừng từ " + ngay.format(NgayThang.HIEN_THI));
        return dot;
    }

    /**
     * AC1, AC2: trong khoảng của một đợt thì hiện Tạm trú / Tạm vắng (kèm ngày hết hạn).
     * Đợt tạm trú gần nhất đã hết hạn thì nhắc để gia hạn hoặc ghi chuyển đi.
     */
    @Transactional(readOnly = true)
    @YeuCauQuyen(doc = TamTruTamVang.class)
    public String trangThai(Long nhanKhauId, LocalDate ngay) {
        List<TamTruTamVang> ds = db.hoi(new TamTruConHieuLuc(nhanKhauId, ngay));
        for (TamTruTamVang t : ds) {
            if (t.baoGom(ngay)) return t.getLoai().getTen() + " đến " + t.getDenNgay().format(NgayThang.HIEN_THI);
        }
        return ds.stream().filter(t -> t.getDenNgay().isBefore(ngay)).findFirst()
                .filter(t -> t.getLoai() == LoaiTamTru.TAM_TRU)
                .map(t -> "Hết hạn tạm trú từ " + t.getDenNgay().plusDays(1).format(NgayThang.HIEN_THI))
                .orElse(THUONG_TRU);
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
