package vn.edu.hust.bluemoon.thuphi;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.SoTien;

/** US-008: tạo khoản thu bắt buộc hoặc tự nguyện, mở đợt đóng góp tự nguyện. */
@Service
@Transactional
public class KhoanThuService {

    private final KhoanThuRepository khoanThuRepo;
    private final DotDongGopRepository dotRepo;
    private final DbGateway db;
    private final Clock clock;

    public KhoanThuService(KhoanThuRepository khoanThuRepo, DotDongGopRepository dotRepo, DbGateway db, Clock clock) {
        this.khoanThuRepo = khoanThuRepo;
        this.dotRepo = dotRepo;
        this.db = db;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<KhoanThu> danhSach() {
        return db.doc(BangDb.KHOAN_THU, khoanThuRepo::findAllByOrderByLoaiAscMaKhoanThuAsc);
    }

    @Transactional(readOnly = true)
    public KhoanThu lay(Long id) {
        return db.doc(BangDb.KHOAN_THU, () -> khoanThuRepo.findById(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản thu"));
    }

    @PreAuthorize("@quyen.choPhep('khoan_thu:w')")
    public KhoanThu layDeGhi(Long id) {
        return db.ghi(BangDb.KHOAN_THU, () -> khoanThuRepo.khoaDeGhi(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản thu"));
    }

    @Transactional(readOnly = true)
    public List<DotDongGop> dsDot(Long khoanThuId) {
        return db.doc(BangDb.DOT_DONG_GOP, () -> dotRepo.findByKhoanThuIdOrderByNgayBatDauDescIdDesc(khoanThuId));
    }

    @PreAuthorize("@quyen.choPhep('khoan_thu:w')")
    public KhoanThu tao(KhoanThuForm f, String nguoiTao) {
        String ma = KiemTra.chuanHoa(f.getMaKhoanThu());
        String ten = KiemTra.chuanHoa(f.getTenKhoanThu());
        String donGiaNhap = KiemTra.chuanHoa(f.getDonGia());
        BigDecimal donGia = SoTien.doc(donGiaNhap);
        boolean batBuoc = f.getLoai() == LoaiKhoanThu.BAT_BUOC;

        KiemTra kt = new KiemTra()
                .batBuoc("maKhoanThu", ma, "mã khoản thu")
                .batBuoc("tenKhoanThu", ten, "tên khoản thu")
                .phaiChon("loai", f.getLoai(), "loại khoản thu");
        if (!kt.coLoi("maKhoanThu")) {
            kt.neu(ma.length() > 20, "maKhoanThu", "Mã khoản thu tối đa 20 ký tự")
              .neu(db.doc(BangDb.KHOAN_THU, () -> khoanThuRepo.existsByMaKhoanThuIgnoreCase(ma)), "maKhoanThu", "Mã khoản thu đã tồn tại");
        }
        kt.neu(ten != null && ten.length() > 100, "tenKhoanThu", "Tên khoản thu tối đa 100 ký tự");
        if (batBuoc) {
            kt.phaiChon("cachTinh", f.getCachTinh(), "cách tính").batBuoc("donGia", donGiaNhap, "đơn giá");
        }
        if (donGiaNhap != null) {
            kt.neu(SoTien.laSoAm(donGiaNhap), "donGia", "Đơn giá không được âm")
              .neu(donGia == null, "donGia", "Đơn giá phải là số nguyên (đồng), VD: 7.000")
              .neu(batBuoc && donGia != null && donGia.signum() == 0, "donGia", "Đơn giá khoản bắt buộc phải lớn hơn 0");
        }
        kt.nemNeuCoLoi();
        return db.ghi(BangDb.KHOAN_THU, () -> khoanThuRepo.save(new KhoanThu(ma.toUpperCase(), ten, f.getLoai(), batBuoc ? f.getCachTinh() : null,
                donGia, KiemTra.chuanHoa(f.getGhiChu()), nguoiTao, LocalDateTime.now(clock))));
    }

    /** US-008 AC4: chỉ khoản tự nguyện mới mở đợt; ngày kết thúc không trước ngày bắt đầu. */
    @PreAuthorize("@quyen.choPhep('dot_dong_gop:w')")
    public DotDongGop moDot(Long khoanThuId, DotDongGopForm f, String nguoiMo) {
        KhoanThu k = lay(khoanThuId);
        String ten = KiemTra.chuanHoa(f.getTenDot());
        LocalDate bd = NgayThang.doc(f.getNgayBatDau());
        LocalDate kt2 = NgayThang.doc(f.getNgayKetThuc());
        KiemTra kt = new KiemTra()
                .neu(k.isBatBuoc(), "tenDot", "Khoản bắt buộc thu theo kỳ, không mở đợt đóng góp")
                .batBuoc("tenDot", ten, "tên đợt")
                .batBuoc("ngayBatDau", f.getNgayBatDau(), "ngày bắt đầu")
                .batBuoc("ngayKetThuc", f.getNgayKetThuc(), "ngày kết thúc");
        if (!kt.coLoi("ngayBatDau")) kt.neu(bd == null, "ngayBatDau", "Ngày không tồn tại");
        if (!kt.coLoi("ngayKetThuc")) kt.neu(kt2 == null, "ngayKetThuc", "Ngày không tồn tại");
        if (bd != null && kt2 != null) kt.neu(kt2.isBefore(bd), "ngayKetThuc", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        kt.nemNeuCoLoi();
        return db.ghi(BangDb.DOT_DONG_GOP, () -> dotRepo.save(new DotDongGop(k, ten, bd, kt2, nguoiMo)));
    }
}
