package vn.edu.hust.bluemoon.cudan;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;

/** US-006: ghi tạm trú, tạm vắng có thời hạn và cho biết trạng thái cư trú tại một ngày. */
@Service
@Transactional
public class TamTruService {

    public static final String THUONG_TRU = "Thường trú";

    private final TamTruTamVangRepository repo;
    private final NhanKhauRepository nhanKhauRepo;
    private final DbGateway db;
    private final Clock clock;

    public TamTruService(TamTruTamVangRepository repo, NhanKhauRepository nhanKhauRepo, DbGateway db, Clock clock) {
        this.repo = repo;
        this.nhanKhauRepo = nhanKhauRepo;
        this.db = db;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TamTruTamVang> cuaHo(Long hoId) {
        return db.doc(BangDb.TAM_TRU_TAM_VANG, () -> repo.findByHoIdOrderByTuNgayDescIdDesc(hoId));
    }

    @PreAuthorize("@quyen.choPhep('tam_tru_tam_vang:w')")
    public TamTruTamVang ghi(Long hoId, TamTruForm f, String nguoiGhi) {
        KiemTra kt = new KiemTra()
                .phaiChon("nhanKhauId", f.getNhanKhauId(), "nhân khẩu")
                .phaiChon("loai", f.getLoai(), "tạm trú hay tạm vắng")
                .batBuoc("tuNgay", f.getTuNgay(), "ngày bắt đầu")
                .batBuoc("denNgay", f.getDenNgay(), "ngày kết thúc");
        NhanKhau nk = f.getNhanKhauId() == null ? null : db.ghi(BangDb.NHAN_KHAU, () -> nhanKhauRepo.khoaDeGhi(f.getNhanKhauId()))
                .filter(n -> n.getHo().getId().equals(hoId) && n.getTrangThai() == TrangThaiCuTru.DANG_O).orElse(null);
        if (!kt.coLoi("nhanKhauId")) kt.neu(nk == null, "nhanKhauId", "Nhân khẩu không còn ở trong hộ này");
        LocalDate tu = NgayThang.doc(f.getTuNgay());
        LocalDate den = NgayThang.doc(f.getDenNgay());
        if (!kt.coLoi("tuNgay")) kt.neu(tu == null, "tuNgay", "Ngày không tồn tại");
        if (!kt.coLoi("denNgay")) kt.neu(den == null, "denNgay", "Ngày không tồn tại");
        // AC3
        if (tu != null && den != null) kt.neu(den.isBefore(tu), "denNgay", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        if (nk != null && tu != null && den != null && !kt.coLoi("denNgay")) {
            Long nkId = nk.getId();
            db.doc(BangDb.TAM_TRU_TAM_VANG, () -> repo.giaoNhau(nkId, tu, den)).stream().findFirst().ifPresent(t -> kt.neu(true, "tuNgay",
                    "Trùng thời gian với đợt " + t.getLoai().getTen().toLowerCase() + " từ "
                            + t.getTuNgay().format(NgayThang.HIEN_THI) + " đến " + t.getDenNgay().format(NgayThang.HIEN_THI)));
        }
        String diaDiem = KiemTra.chuanHoa(f.getDiaDiem());
        String lyDo = KiemTra.chuanHoa(f.getLyDo());
        kt.neu(diaDiem != null && diaDiem.length() > 255, "diaDiem", "Tối đa 255 ký tự")
          .neu(lyDo != null && lyDo.length() > 255, "lyDo", "Tối đa 255 ký tự")
          .nemNeuCoLoi();
        NhanKhau nkLuu = nk;
        return db.ghi(BangDb.TAM_TRU_TAM_VANG, () -> repo.save(new TamTruTamVang(nkLuu, f.getLoai(), tu, den, diaDiem, lyDo, nguoiGhi, LocalDateTime.now(clock))));
    }

    /**
     * AC1, AC2: trong khoảng của một đợt thì hiện Tạm trú / Tạm vắng (kèm ngày hết hạn).
     * Đợt tạm trú gần nhất đã hết hạn thì nhắc để gia hạn hoặc ghi chuyển đi.
     */
    @Transactional(readOnly = true)
    @PreAuthorize("@quyen.choPhep('tam_tru_tam_vang:r')")
    public String trangThai(Long nhanKhauId, LocalDate ngay) {
        List<TamTruTamVang> ds = db.doc(BangDb.TAM_TRU_TAM_VANG, () -> repo.findByNhanKhauIdOrderByTuNgayDescIdDesc(nhanKhauId));
        for (TamTruTamVang t : ds) {
            if (t.baoGom(ngay)) return t.getLoai().getTen() + " đến " + t.getDenNgay().format(NgayThang.HIEN_THI);
        }
        return ds.stream().filter(t -> t.getDenNgay().isBefore(ngay)).findFirst()
                .filter(t -> t.getLoai() == LoaiTamTru.TAM_TRU)
                .map(t -> "Hết hạn tạm trú từ " + t.getDenNgay().plusDays(1).format(NgayThang.HIEN_THI))
                .orElse(THUONG_TRU);
    }
}
