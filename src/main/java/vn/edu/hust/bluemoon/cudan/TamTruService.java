package vn.edu.hust.bluemoon.cudan;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;

/** US-006: ghi tạm trú, tạm vắng có thời hạn và cho biết trạng thái cư trú tại một ngày. */
@Service
@Transactional
public class TamTruService {

    public static final String THUONG_TRU = "Thường trú";

    private final TamTruTamVangRepository repo;
    private final NhanKhauRepository nhanKhauRepo;
    private final Clock clock;

    public TamTruService(TamTruTamVangRepository repo, NhanKhauRepository nhanKhauRepo, Clock clock) {
        this.repo = repo;
        this.nhanKhauRepo = nhanKhauRepo;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TamTruTamVang> cuaHo(Long hoId) {
        return repo.findByHoIdOrderByTuNgayDescIdDesc(hoId);
    }

    public TamTruTamVang ghi(Long hoId, TamTruForm f, String nguoiGhi) {
        KiemTra kt = new KiemTra()
                .phaiChon("nhanKhauId", f.getNhanKhauId(), "nhân khẩu")
                .phaiChon("loai", f.getLoai(), "tạm trú hay tạm vắng")
                .batBuoc("tuNgay", f.getTuNgay(), "ngày bắt đầu")
                .batBuoc("denNgay", f.getDenNgay(), "ngày kết thúc");
        NhanKhau nk = f.getNhanKhauId() == null ? null : nhanKhauRepo.findById(f.getNhanKhauId())
                .filter(n -> n.getHo().getId().equals(hoId) && n.getTrangThai() == TrangThaiCuTru.DANG_O).orElse(null);
        if (!kt.coLoi("nhanKhauId")) kt.neu(nk == null, "nhanKhauId", "Nhân khẩu không còn ở trong hộ này");
        LocalDate tu = NgayThang.doc(f.getTuNgay());
        LocalDate den = NgayThang.doc(f.getDenNgay());
        if (!kt.coLoi("tuNgay")) kt.neu(tu == null, "tuNgay", "Ngày không tồn tại");
        if (!kt.coLoi("denNgay")) kt.neu(den == null, "denNgay", "Ngày không tồn tại");
        // AC3
        if (tu != null && den != null) kt.neu(den.isBefore(tu), "denNgay", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        if (nk != null && tu != null && den != null && !kt.coLoi("denNgay")) {
            repo.giaoNhau(nk.getId(), tu, den).stream().findFirst().ifPresent(t -> kt.neu(true, "tuNgay",
                    "Trùng thời gian với đợt " + t.getLoai().getTen().toLowerCase() + " từ "
                            + t.getTuNgay().format(NgayThang.HIEN_THI) + " đến " + t.getDenNgay().format(NgayThang.HIEN_THI)));
        }
        String diaDiem = KiemTra.chuanHoa(f.getDiaDiem());
        String lyDo = KiemTra.chuanHoa(f.getLyDo());
        kt.neu(diaDiem != null && diaDiem.length() > 255, "diaDiem", "Tối đa 255 ký tự")
          .neu(lyDo != null && lyDo.length() > 255, "lyDo", "Tối đa 255 ký tự")
          .nemNeuCoLoi();
        return repo.save(new TamTruTamVang(nk, f.getLoai(), tu, den, diaDiem, lyDo, nguoiGhi, LocalDateTime.now(clock)));
    }

    /**
     * AC1, AC2: trong khoảng của một đợt thì hiện Tạm trú / Tạm vắng (kèm ngày hết hạn).
     * Đợt tạm trú gần nhất đã hết hạn thì nhắc để gia hạn hoặc ghi chuyển đi.
     */
    @Transactional(readOnly = true)
    public String trangThai(Long nhanKhauId, LocalDate ngay) {
        List<TamTruTamVang> ds = repo.findByNhanKhauIdOrderByTuNgayDescIdDesc(nhanKhauId);
        for (TamTruTamVang t : ds) {
            if (t.baoGom(ngay)) return t.getLoai().getTen() + " đến " + t.getDenNgay().format(NgayThang.HIEN_THI);
        }
        return ds.stream().filter(t -> t.getDenNgay().isBefore(ngay)).findFirst()
                .filter(t -> t.getLoai() == LoaiTamTru.TAM_TRU)
                .map(t -> "Hết hạn tạm trú từ " + t.getDenNgay().plusDays(1).format(NgayThang.HIEN_THI))
                .orElse(THUONG_TRU);
    }

    /** Trạng thái hôm nay của từng người đang ở trong hộ. */
    @Transactional(readOnly = true)
    public Map<Long, String> trangThaiHomNay(List<NhanKhau> dangO) {
        LocalDate homNay = LocalDate.now(clock);
        Map<Long, String> kq = new HashMap<>();
        dangO.forEach(n -> kq.put(n.getId(), trangThai(n.getId(), homNay)));
        return kq;
    }
}
