package vn.edu.hust.bluemoon.thuphi;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.cudan.Ho;
import vn.edu.hust.bluemoon.cudan.HoRepository;

/**
 * US-012: ghi khoản đóng góp tự nguyện theo hộ và đợt. Đóng góp không có "số phải thu",
 * nên không tạo nợ cho hộ không tham gia (AC2) và không có giới hạn trên như phí bắt buộc.
 */
@Service
@Transactional
public class DongGopService {

    private final DongGopRepository dongGopRepo;
    private final DotDongGopRepository dotRepo;
    private final HoRepository hoRepo;
    private final DbGateway db;
    private final Clock clock;

    public DongGopService(DongGopRepository dongGopRepo, DotDongGopRepository dotRepo,
                          HoRepository hoRepo, DbGateway db, Clock clock) {
        this.dongGopRepo = dongGopRepo;
        this.dotRepo = dotRepo;
        this.hoRepo = hoRepo;
        this.db = db;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DotDongGop layDot(Long dotId) {
        return db.doc(BangDb.DOT_DONG_GOP, () -> dotRepo.findById(dotId))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy đợt đóng góp"));
    }

    @Transactional(readOnly = true)
    public BigDecimal tongCuaDot(Long dotId) {
        return db.doc(BangDb.DONG_GOP, () -> dongGopRepo.tongCuaDot(dotId));
    }

    /** Các đợt đang nhận đóng góp hôm nay, để thủ quỹ chọn nhanh ở trang Nộp tiền. */
    @Transactional(readOnly = true)
    public List<DotDongGop> dotDangMo() {
        return db.doc(BangDb.DOT_DONG_GOP, () -> dotRepo.dangMo(LocalDate.now(clock)));
    }

    @PreAuthorize("@quyen.choPhep('dong_gop:w', 'dot_dong_gop:w')")
    public KetQuaDongGop ghi(DongGopForm f, String nguoiThu) {
        String maPhien = KiemTra.chuanHoa(f.getMaPhien());
        if (f.getDotId() == null) throw new KhongTimThayException("Không tìm thấy đợt đóng góp");
        // khóa dòng đợt đóng góp để hai lần bấm Lưu cùng lúc (cùng maPhien) xếp hàng và chỉ ghi một lần
        DotDongGop dot = db.ghi(BangDb.DOT_DONG_GOP, () -> dotRepo.khoaDeGhi(f.getDotId()))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy đợt đóng góp"));
        if (maPhien == null || maPhien.length() > 36) {
            throw new NghiepVuException("soTien", "Phiên ghi đóng góp không hợp lệ, hãy mở lại trang đợt đóng góp");
        }
        // lưu lại cùng một form (bấm Lưu hai lần, bấm Back rồi Lưu) không ghi thêm
        Optional<DongGop> daLuu = db.doc(BangDb.DONG_GOP, () -> dongGopRepo.findByMaPhien(maPhien));
        if (daLuu.isPresent()) return new KetQuaDongGop(daLuu.get(), true);

        LocalDate homNay = LocalDate.now(clock);
        String soTienNhap = KiemTra.chuanHoa(f.getSoTien());
        BigDecimal soTien = SoTien.doc(soTienNhap);
        String nguoiDong = KiemTra.chuanHoa(f.getNguoiDong());
        String ghiChu = KiemTra.chuanHoa(f.getGhiChu());
        Ho ho = f.getHoId() == null ? null : db.doc(BangDb.HO, () -> hoRepo.findById(f.getHoId())).orElse(null);

        KiemTra kt = new KiemTra()
                // AC4: đợt đã kết thúc (hoặc chưa bắt đầu) thì không nhận
                .neu(homNay.isAfter(dot.getNgayKetThuc()), "soTien",
                        "Đợt đã kết thúc ngày " + dot.getNgayKetThuc().format(NgayThang.HIEN_THI) + ", không nhận đóng góp")
                .neu(homNay.isBefore(dot.getNgayBatDau()), "soTien",
                        "Đợt bắt đầu nhận đóng góp từ ngày " + dot.getNgayBatDau().format(NgayThang.HIEN_THI))
                .phaiChon("hoId", f.getHoId(), "hộ");
        if (!kt.coLoi("hoId")) kt.neu(ho == null, "hoId", "Hộ không có trong danh sách");
        kt.batBuoc("soTien", soTienNhap, "số tiền");
        if (!kt.coLoi("soTien")) {
            // AC3: số tiền ≤ 0 hoặc không phải số
            kt.neu(SoTien.laSoAm(soTienNhap), "soTien", "Số tiền phải lớn hơn 0")
              .neu(soTien == null, "soTien", "Số tiền phải là số nguyên (đồng), VD: 200.000")
              .neu(soTien != null && soTien.signum() == 0, "soTien", "Số tiền phải lớn hơn 0")
              .neu(soTien != null && soTien.compareTo(SoTien.TOI_DA) > 0, "soTien", "Số tiền quá lớn, hãy kiểm tra lại");
        }
        kt.neu(nguoiDong != null && nguoiDong.length() > 100, "nguoiDong", "Tên người đóng tối đa 100 ký tự")
          .neu(ghiChu != null && ghiChu.length() > 255, "ghiChu", "Ghi chú tối đa 255 ký tự")
          .nemNeuCoLoi();

        // AC1: lưu theo hộ và đợt
        Ho hoLuu = ho;
        DongGop d = db.ghi(BangDb.DONG_GOP, () -> dongGopRepo.saveAndFlush(new DongGop(maPhien, dot, hoLuu, soTien, nguoiDong, nguoiThu,
                LocalDateTime.now(clock), ghiChu)));
        return new KetQuaDongGop(d, false);
    }
}
