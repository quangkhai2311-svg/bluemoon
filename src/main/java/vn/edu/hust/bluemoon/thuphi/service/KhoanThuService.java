package vn.edu.hust.bluemoon.thuphi.service;


import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.KhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.repo.DotDongGopRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KyThuRepository;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;

/** US-008: tạo khoản thu bắt buộc hoặc tự nguyện, mở đợt đóng góp tự nguyện. */
@Service
@Transactional
public class KhoanThuService {

    private final KhoanThuRepository khoanThuRepo;
    private final DotDongGopRepository dotRepo;
    private final KyThuRepository kyThuRepo;
    private final DbGateway db;
    private final Clock clock;

    public KhoanThuService(KhoanThuRepository khoanThuRepo, DotDongGopRepository dotRepo,
                           KyThuRepository kyThuRepo, DbGateway db, Clock clock) {
        this.khoanThuRepo = khoanThuRepo;
        this.dotRepo = dotRepo;
        this.kyThuRepo = kyThuRepo;
        this.db = db;
        this.clock = clock;
    }

    public record ChiTietKhoanThu(KhoanThu khoanThu, List<KyThu> dsKy, List<DotDongGop> dsDot) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietKhoanThu chiTiet(Long id) {
        KhoanThu k = lay(id);
        List<KyThu> dsKy = k.isBatBuoc()
                ? db.doc(KyThu.class, () -> kyThuRepo.findByKhoanThuIdOrderByNamDescThangDesc(id))
                : List.of();
        List<DotDongGop> dsDot = k.isBatBuoc() ? List.of() : dsDot(id);
        return new ChiTietKhoanThu(k, dsKy, dsDot);
    }

    @Transactional(readOnly = true)
    public List<KhoanThu> danhSach() {
        return db.doc(KhoanThu.class, khoanThuRepo::findAllByOrderByLoaiAscMaKhoanThuAsc);
    }

    @Transactional(readOnly = true)
    public KhoanThu lay(Long id) {
        return db.doc(KhoanThu.class, () -> khoanThuRepo.findById(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản thu"));
    }

    @YeuCauQuyen(ghi = KhoanThu.class)
    public KhoanThu layDeGhi(Long id) {
        return db.khoaDeGhi(KhoanThu.class, id)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản thu"));
    }

    @Transactional(readOnly = true)
    public List<DotDongGop> dsDot(Long khoanThuId) {
        return db.doc(DotDongGop.class, () -> dotRepo.findByKhoanThuIdOrderByNgayBatDauDescIdDesc(khoanThuId));
    }

    @YeuCauQuyen(ghi = KhoanThu.class)
    public KhoanThu tao(KhoanThuForm f, String nguoiTao) {
        String ma = KiemTra.chuanHoa(f.getMaKhoanThu());
        String ten = KiemTra.chuanHoa(f.getTenKhoanThu());
        String donGiaNhap = KiemTra.chuanHoa(f.getDonGia());
        BigDecimal donGia = SoTien.doc(donGiaNhap);
        boolean batBuoc = f.getLoai() == LoaiKhoanThu.BAT_BUOC;

        KiemTra kt = KiemTra.tu(f);
        if (!kt.coLoi("maKhoanThu")) {
            kt.neu(db.doc(KhoanThu.class, () -> khoanThuRepo.existsByMaKhoanThuIgnoreCase(ma)), "maKhoanThu", "Mã khoản thu đã tồn tại");
        }
        kt.decimal("donGia", donGia, SoTien.TOI_DA, 0, "Đơn giá");
        if (batBuoc) {
            kt.phaiChon("cachTinh", f.getCachTinh(), "cách tính").batBuoc("donGia", donGiaNhap, "đơn giá");
        }
        if (donGiaNhap != null) {
            kt.neu(SoTien.laSoAm(donGiaNhap), "donGia", "Đơn giá không được âm")
              .neu(donGia == null, "donGia", "Đơn giá phải là số nguyên (đồng), VD: 7.000")
              .neu(batBuoc && donGia != null && donGia.signum() == 0, "donGia", "Đơn giá khoản bắt buộc phải lớn hơn 0");
        }
        kt.nemNeuCoLoi();
        return db.ghi(KhoanThu.class, () -> khoanThuRepo.save(new KhoanThu(ma.toUpperCase(), ten, f.getLoai(), batBuoc ? f.getCachTinh() : null,
                donGia, KiemTra.chuanHoa(f.getGhiChu()), nguoiTao, LocalDateTime.now(clock))));
    }

    /** US-008 AC4: chỉ khoản tự nguyện mới mở đợt; ngày kết thúc không trước ngày bắt đầu. */
    @YeuCauQuyen(ghi = DotDongGop.class)
    public DotDongGop moDot(Long khoanThuId, DotDongGopForm f, String nguoiMo) {
        KhoanThu k = lay(khoanThuId);
        String ten = KiemTra.chuanHoa(f.getTenDot());
        LocalDate bd = NgayThang.doc(f.getNgayBatDau());
        LocalDate kt2 = NgayThang.doc(f.getNgayKetThuc());
        KiemTra kt = KiemTra.tu(f)
                .neu(k.isBatBuoc(), "tenDot", "Khoản bắt buộc thu theo kỳ, không mở đợt đóng góp");
        if (bd != null && kt2 != null) kt.neu(kt2.isBefore(bd), "ngayKetThuc", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        kt.nemNeuCoLoi();
        return db.ghi(DotDongGop.class, () -> dotRepo.save(new DotDongGop(k, ten, bd, kt2, nguoiMo)));
    }
}
