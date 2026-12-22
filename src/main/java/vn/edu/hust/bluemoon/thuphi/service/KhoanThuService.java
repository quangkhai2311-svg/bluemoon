package vn.edu.hust.bluemoon.thuphi.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.dto.DonGiaForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.KhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.SuaKhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.ThangNam;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.MucGia;
import vn.edu.hust.bluemoon.thuphi.repo.DotDongGopRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KyThuRepository;

/** US-008: tạo khoản thu bắt buộc hoặc tự nguyện, mở đợt đóng góp tự nguyện. */
@Service
@Transactional
public class KhoanThuService {

    private final KhoanThuRepository khoanThuRepo;
    private final DotDongGopRepository dotRepo;
    private final KyThuRepository kyThuRepo;
    private final DbGateway db;
    private final NhatKyKiemToanService nhatKy;
    private final Clock clock;

    public KhoanThuService(KhoanThuRepository khoanThuRepo, DotDongGopRepository dotRepo,
                           KyThuRepository kyThuRepo, DbGateway db, NhatKyKiemToanService nhatKy, Clock clock) {
        this.khoanThuRepo = khoanThuRepo;
        this.dotRepo = dotRepo;
        this.kyThuRepo = kyThuRepo;
        this.db = db;
        this.nhatKy = nhatKy;
        this.clock = clock;
    }

    public record ChiTietKhoanThu(KhoanThu khoanThu, List<KyThu> dsKy, List<DotDongGop> dsDot) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietKhoanThu chiTiet(Long id) {
        KhoanThu k = lay(id);
        napBangGia(k);
        List<KyThu> dsKy = k.isBatBuoc()
                ? db.doc(KyThu.class, () -> kyThuRepo.findByKhoanThuIdOrderByNamDescThangDesc(id))
                : List.of();
        List<DotDongGop> dsDot = k.isBatBuoc() ? List.of() : dsDot(id);
        return new ChiTietKhoanThu(k, dsKy, dsDot);
    }

    @Transactional(readOnly = true)
    public List<KhoanThu> danhSach() {
        return db.doc(KhoanThu.class, () -> khoanThuRepo.findAllByOrderByLoaiAscMaKhoanThuAsc());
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
        return db.ghi(KhoanThu.class, () -> khoanThuRepo.save(
                new KhoanThu(ma.toUpperCase(), ten, f.getLoai(), batBuoc ? f.getCachTinh() : null,
                donGia, KiemTra.chuanHoa(f.getGhiChu()), nguoiTao, LocalDateTime.now(clock))));
    }

    /**
     * Đổi đơn giá từ một tháng trở đi. Kỳ đã lập giữ giá cũ, nên không nhận tháng đã có kỳ:
     * nếu nhận, bảng giá và kỳ đó sẽ nói hai con số khác nhau. Khóa khoản thu để không lập kỳ xen giữa.
     */
    @YeuCauQuyen(ghi = KhoanThu.class)
    public KhoanThu doiDonGia(Long id, DonGiaForm f, String nguoiDat) {
        KhoanThu k = layDeGhi(id);
        String nhap = KiemTra.chuanHoa(f.donGia());
        BigDecimal gia = SoTien.doc(nhap);
        KiemTra kt = ThangNam.kiemTra(KiemTra.tu(f), f.thang(), f.nam())
                .neu(!k.isBatBuoc(), "donGia", "Khoản tự nguyện không có đơn giá theo kỳ")
                .batBuoc("donGia", nhap, "đơn giá")
                .neu(gia == null || gia.signum() == 0, "donGia", "Đơn giá phải là số nguyên lớn hơn 0, VD: 8.000")
                .decimal("donGia", gia, SoTien.TOI_DA, 0, "Đơn giá");
        kt.nemNeuCoLoi();
        LocalDate dauThang = LocalDate.of(f.nam(), f.thang(), 1);
        BigDecimal cu = k.donGiaTai(dauThang);
        kt.neu(gia.compareTo(cu) == 0, "donGia", "Tháng này đang áp dụng đúng đơn giá đó")
          .neu(db.doc(KyThu.class, () -> kyThuRepo.coKyTuThang(id, f.nam(), f.thang())), "thang",
                  "Đã lập kỳ từ tháng này trở đi. Hãy chọn tháng sau kỳ gần nhất, hoặc hủy kỳ lập nhầm trước")
          .nemNeuCoLoi();
        k.datDonGia(dauThang, new MucGia(gia, nguoiDat, LocalDateTime.now(clock)));
        nhatKy.ghi("DOI_DON_GIA", k.getMaKhoanThu(), SoTien.hienThi(cu) + " -> " + SoTien.hienThi(gia)
                + " từ tháng " + f.thang() + "/" + f.nam());
        return k;
    }

    /** Nạp bảng giá khi giao dịch còn mở, vì controller đọc nó sau khi giao dịch đã đóng. */
    private static KhoanThu napBangGia(KhoanThu k) {
        k.getBangGia().size();
        return k;
    }

    /** Tên khoản thu in trên phiếu và báo cáo cũ, nên chỉ sửa được khi chưa dùng. */
    @YeuCauQuyen(ghi = KhoanThu.class)
    public KhoanThu capNhat(Long id, SuaKhoanThuForm f) {
        KhoanThu k = layDeGhi(id);
        KiemTra kt = KiemTra.tu(f);
        String ten = KiemTra.chuanHoa(f.tenKhoanThu());
        if (ten != null && !ten.equals(k.getTenKhoanThu())) {
            kt.neu(db.doc(KyThu.class, () -> kyThuRepo.existsByKhoanThuId(id)) || !dsDot(id).isEmpty(), "tenKhoanThu",
                    "Khoản thu đã có kỳ hoặc đợt, không đổi tên được nữa");
        }
        kt.nemNeuCoLoi();
        if (k.isNgungApDung() != f.ngungApDung()) {
            nhatKy.ghi(f.ngungApDung() ? "NGUNG_KHOAN_THU" : "AP_DUNG_LAI_KHOAN_THU", k.getMaKhoanThu(), ten);
        }
        k.capNhat(ten, KiemTra.chuanHoa(f.ghiChu()), f.ngungApDung());
        return napBangGia(k);
    }

    /** US-008 AC4: chỉ khoản tự nguyện mới mở đợt; ngày kết thúc không trước ngày bắt đầu. */
    @YeuCauQuyen(ghi = DotDongGop.class)
    public DotDongGop moDot(Long khoanThuId, DotDongGopForm f, String nguoiMo) {
        KhoanThu k = layDeGhi(khoanThuId);
        String ten = KiemTra.chuanHoa(f.getTenDot());
        LocalDate bd = NgayThang.doc(f.getNgayBatDau());
        LocalDate kt2 = NgayThang.doc(f.getNgayKetThuc());
        KiemTra kt = KiemTra.tu(f)
                .neu(k.isBatBuoc(), "tenDot", "Khoản bắt buộc thu theo kỳ, không mở đợt đóng góp")
                .neu(k.isNgungApDung(), "tenDot", "Khoản thu đã ngừng áp dụng");
        if (bd != null && kt2 != null) kt.neu(kt2.isBefore(bd), "ngayKetThuc", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        kt.nemNeuCoLoi();
        return db.ghi(DotDongGop.class, () -> dotRepo.save(new DotDongGop(k, ten, bd, kt2, nguoiMo)));
    }
}
