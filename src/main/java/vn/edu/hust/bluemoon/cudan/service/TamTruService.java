package vn.edu.hust.bluemoon.cudan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.DungTamTruForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.repo.TamTruTamVangRepository;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/** US-006: ghi tạm trú, tạm vắng có thời hạn và cho biết trạng thái cư trú tại một ngày. */
@Service
@Transactional
public class TamTruService {

    public static final String THUONG_TRU = "Thường trú";

    private final TamTruTamVangRepository tamTruTamVangRepo;
    private final DbGateway db;
    private final NhatKyKiemToanService nhatKy;
    private final Clock clock;

    public TamTruService(TamTruTamVangRepository tamTruTamVangRepo, DbGateway db, NhatKyKiemToanService nhatKy, Clock clock) {
        this.tamTruTamVangRepo = tamTruTamVangRepo;
        this.db = db;
        this.nhatKy = nhatKy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TamTruTamVang> cuaHo(Long hoId) {
        return db.doc(TamTruTamVang.class, () -> tamTruTamVangRepo.findByHoIdOrderByTuNgayDescIdDesc(hoId));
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
            db.doc(TamTruTamVang.class, () -> tamTruTamVangRepo.giaoNhau(nkId, hoId, tu, den))
                    .stream().findFirst().ifPresent(t -> kt.neu(true, "tuNgay",
                    "Trùng thời gian với đợt " + t.getLoai().getTen().toLowerCase() + " từ "
                            + t.getTuNgay().format(NgayThang.HIEN_THI) + " đến " + t.getDenNgay().format(NgayThang.HIEN_THI)));
        }
        kt.nemNeuCoLoi();
        NhanKhau nkLuu = nk;
        return db.ghi(TamTruTamVang.class, () -> tamTruTamVangRepo.save(new TamTruTamVang(nkLuu, f.getLoai(), tu, den,
                KiemTra.chuanHoa(f.getDiaDiem()), KiemTra.chuanHoa(f.getLyDo()), nguoiGhi, LocalDateTime.now(clock))));
    }

    /**
     * Người tạm vắng về sớm, người tạm trú đi sớm, hoặc đợt ghi nhầm. Đợt chưa bắt đầu thì chỉ hủy được cả đợt.
     * Khóa nhân khẩu trước như khi ghi đợt mới và khi chuyển đi.
     */
    @YeuCauQuyen(ghi = {NhanKhau.class, TamTruTamVang.class})
    public TamTruTamVang ketThuc(Long hoId, Long id, DungTamTruForm f) {
        KiemTra kt = KiemTra.tu(f).batBuoc("ngayDung", f.ngayDung(), "ngày dừng");
        kt.nemNeuCoLoi();
        TamTruTamVang dot = db.doc(TamTruTamVang.class, () -> tamTruTamVangRepo.findById(id)).filter(t -> t.getHo().getId().equals(hoId))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy đợt tạm trú, tạm vắng của hộ này"));
        db.khoaDeGhi(NhanKhau.class, dot.getNhanKhau().getId());
        dot = db.khoaDeGhi(TamTruTamVang.class, id).orElseThrow();
        if (dot.getNgayDung() != null) throw new NghiepVuException("chung", "Đợt này đã dừng trước đó");
        LocalDate ngay = NgayThang.doc(f.ngayDung());
        LocalDate nay = LocalDate.now(clock);
        LocalDate treNhat = dot.getTuNgay().isAfter(nay) ? dot.getTuNgay()
                : dot.getDenNgay().isBefore(nay) ? dot.getDenNgay() : nay;
        kt.neu(ngay.isBefore(dot.getTuNgay()) || ngay.isAfter(treNhat), "ngayDung", "Ngày dừng phải từ "
                + dot.getTuNgay().format(NgayThang.HIEN_THI) + " đến " + treNhat.format(NgayThang.HIEN_THI)).nemNeuCoLoi();
        dot.dung(ngay);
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
        List<TamTruTamVang> ds = db.doc(TamTruTamVang.class, () -> tamTruTamVangRepo.lichSuHieuLuc(nhanKhauId, ngay));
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
        return db.doc(TamTruTamVang.class, () -> tamTruTamVangRepo.sapHetHan(homNay, homNay.plusDays(ngay)));
    }
}
