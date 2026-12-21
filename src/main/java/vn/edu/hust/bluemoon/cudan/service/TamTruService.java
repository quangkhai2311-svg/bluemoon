package vn.edu.hust.bluemoon.cudan.service;


import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;
import vn.edu.hust.bluemoon.cudan.repo.TamTruTamVangRepository;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;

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
        return db.doc(TamTruTamVang.class, () -> repo.findByHoIdOrderByTuNgayDescIdDesc(hoId));
    }

    @YeuCauQuyen(ghi = TamTruTamVang.class)
    public TamTruTamVang ghi(Long hoId, TamTruForm f, String nguoiGhi) {
        KiemTra kt = KiemTra.tu(f);
        NhanKhau nk = f.getNhanKhauId() == null ? null : db.khoaDeGhi(NhanKhau.class, f.getNhanKhauId())
                .filter(n -> n.getHo().getId().equals(hoId) && n.getTrangThai() == TrangThaiCuTru.DANG_O).orElse(null);
        if (!kt.coLoi("nhanKhauId")) kt.neu(nk == null, "nhanKhauId", "Nhân khẩu không còn ở trong hộ này");
        LocalDate tu = NgayThang.doc(f.getTuNgay());
        LocalDate den = NgayThang.doc(f.getDenNgay());
        // AC3
        if (tu != null && den != null) kt.neu(den.isBefore(tu), "denNgay", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        if (nk != null && tu != null && den != null && !kt.coLoi("denNgay")) {
            Long nkId = nk.getId();
            db.doc(TamTruTamVang.class, () -> repo.giaoNhau(nkId, hoId, tu, den)).stream().findFirst().ifPresent(t -> kt.neu(true, "tuNgay",
                    "Trùng thời gian với đợt " + t.getLoai().getTen().toLowerCase() + " từ "
                            + t.getTuNgay().format(NgayThang.HIEN_THI) + " đến " + t.getDenNgay().format(NgayThang.HIEN_THI)));
        }
        kt.nemNeuCoLoi();
        NhanKhau nkLuu = nk;
        return db.ghi(TamTruTamVang.class, () -> repo.save(new TamTruTamVang(nkLuu, f.getLoai(), tu, den,
                KiemTra.chuanHoa(f.getDiaDiem()), KiemTra.chuanHoa(f.getLyDo()), nguoiGhi, LocalDateTime.now(clock))));
    }

    /**
     * AC1, AC2: trong khoảng của một đợt thì hiện Tạm trú / Tạm vắng (kèm ngày hết hạn).
     * Đợt tạm trú gần nhất đã hết hạn thì nhắc để gia hạn hoặc ghi chuyển đi.
     */
    @Transactional(readOnly = true)
    @YeuCauQuyen(doc = TamTruTamVang.class)
    public String trangThai(Long nhanKhauId, LocalDate ngay) {
        List<TamTruTamVang> ds = db.doc(TamTruTamVang.class, () -> repo.lichSuHieuLuc(nhanKhauId, ngay));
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
        return db.doc(TamTruTamVang.class, () -> repo.sapHetHan(homNay, homNay.plusDays(ngay)));
    }
}
