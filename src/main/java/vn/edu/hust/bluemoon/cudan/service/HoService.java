package vn.edu.hust.bluemoon.cudan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.NhanDong;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.HoXuatDto;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.repo.BienDongRepository;
import vn.edu.hust.bluemoon.cudan.repo.CanHoRepository;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/** US-002: thêm hộ gắn với căn hộ và người đại diện. US-003: tìm, sửa hộ. */
@Service
@Transactional
public class HoService {

    private final HoRepository hoRepo;
    private final CanHoRepository canHoRepo;
    private final NhanKhauRepository nhanKhauRepo;
    private final BienDongRepository bienDongRepo;
    private final DbGateway db;
    private final NhatKyKiemToanService nhatKyService;
    private final Clock clock;

    public HoService(HoRepository hoRepo, CanHoRepository canHoRepo,
                     NhanKhauRepository nhanKhauRepo, BienDongRepository bienDongRepo, DbGateway db,
                     NhatKyKiemToanService nhatKyService, Clock clock) {
        this.hoRepo = hoRepo;
        this.canHoRepo = canHoRepo;
        this.nhanKhauRepo = nhanKhauRepo;
        this.bienDongRepo = bienDongRepo;
        this.db = db;
        this.nhatKyService = nhatKyService;
        this.clock = clock;
    }

    public record ChiTietHo(Ho ho, List<NhanKhau> dangO, List<BienDong> lichSu) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietHo chiTiet(Long id) {
        Ho ho = lay(id);
        List<NhanKhau> dangO = db.doc(NhanKhau.class,
                () -> nhanKhauRepo.findByHoIdAndTrangThaiOrderByMaNhanKhauAsc(id, TrangThaiCuTru.DANG_O));
        List<BienDong> lichSu = db.doc(BienDong.class, () -> bienDongRepo.findByHoIdOrderByNgayHieuLucDescIdDesc(id));
        return new ChiTietHo(ho, dangO, lichSu);
    }

    public enum KieuTim { CHUA, DUNG_MA, DAU_MA }

    @Transactional(readOnly = true)
    public List<HoDto> dsDto(KieuTim kieu, String q, Pageable pageable) {
        String tuKhoa = KiemTra.chuanHoa(q);
        if (tuKhoa == null) return db.doc(Ho.class, () -> hoRepo.dsDto(pageable));
        String ma = tuKhoa.toUpperCase(Locale.ROOT);
        return switch (kieu) {
            case DUNG_MA -> db.doc(Ho.class, () -> hoRepo.dungMaDto(ma, pageable));
            case DAU_MA -> db.doc(Ho.class, () -> hoRepo.dauMaDto(KiemTra.thoatLike(ma) + "%", pageable));
            case CHUA -> db.doc(Ho.class, () -> hoRepo.timKiemDto(KiemTra.mauChua(tuKhoa), pageable));
        };
    }

    /** US-007: duyệt hết theo lô trong một snapshot, cùng điều kiện lọc với {@link #dsDto}. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    @YeuCauQuyen(doc = Ho.class, xuat = NhanKhau.class)
    public <E extends Exception> void duyetXuat(KieuTim kieu, String q, NhanDong<HoXuatDto, E> nhanDong) throws E {
        String tuKhoa = KiemTra.chuanHoa(q);
        String mau = tuKhoa == null ? null : switch (kieu) {
            case DUNG_MA -> KiemTra.thoatLike(tuKhoa.toLowerCase(Locale.ROOT));
            case DAU_MA -> KiemTra.thoatLike(tuKhoa.toLowerCase(Locale.ROOT)) + "%";
            case CHUA -> KiemTra.mauChua(tuKhoa);
        };
        long sauId = 0;
        while (true) {
            Long sau = sauId;
            var lo = db.doc(Ho.class, () -> hoRepo.loXuat(sau, mau, kieu != KieuTim.CHUA, PhanTrang.tao(0, PhanTrang.KICH_THUOC_LO)));
            for (var h : lo) nhanDong.nhan(h);
            if (lo.size() < PhanTrang.KICH_THUOC_LO) return;
            sauId = lo.getLast().id();
        }
    }

    @Transactional(readOnly = true)
    public List<Ho> danhSach() {
        return db.doc(Ho.class, () -> hoRepo.findAllByOrderByMaHoAsc());
    }

    /** US-003 AC1, AC2: chuỗi rỗng thì trả về tất cả; danh sách rỗng nghĩa là không tìm thấy. */
    @Transactional(readOnly = true)
    public List<Ho> timKiem(String tuKhoa) {
        String q = KiemTra.chuanHoa(tuKhoa);
        if (q == null) return danhSach();
        return db.doc(Ho.class, () -> hoRepo.timKiem(KiemTra.mauChua(q)));
    }

    @Transactional(readOnly = true)
    public Ho lay(Long id) {
        return db.doc(Ho.class, () -> hoRepo.findById(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
    }

    @YeuCauQuyen(ghi = Ho.class)
    public Ho tao(HoForm f) {
        return tao(f, LocalDate.now(clock));
    }

    /** Tách hộ dùng lại đúng các bước kiểm tra này, chỉ khác ngày lập. */
    @YeuCauQuyen(ghi = Ho.class)
    public Ho tao(HoForm f, LocalDate ngayLap) {
        String ma = KiemTra.chuanHoa(f.getMaHo());
        KiemTra kt = KiemTra.tu(f, KiemTra.TaoMoi.class);
        if (!kt.coLoi("maHo")) kt.neu(db.doc(Ho.class, () -> hoRepo.existsByMaHoIgnoreCase(ma)), "maHo", "Mã hộ đã tồn tại");
        CanHo canHo = null;
        if (!kt.coLoi("canHoId")) {
            canHo = db.doc(CanHo.class, () -> canHoRepo.findById(f.getCanHoId())).orElse(null);
            Long canHoId = canHo == null ? null : canHo.getId();
            kt.neu(canHo == null, "canHoId", "Căn hộ không có trong danh mục")
              // mỗi căn hộ một hộ, để phí theo diện tích không bị tính hai lần
              .neu(canHo != null && db.doc(Ho.class, () -> hoRepo.existsByCanHoDangOId(canHoId)), "canHoId", "Căn hộ này đã có hộ");
        }
        kt.nemNeuCoLoi();
        CanHo ch = canHo;
        return db.ghi(Ho.class, () -> hoRepo.save(new Ho(ma.toUpperCase(java.util.Locale.ROOT), ch,
                KiemTra.chuanHoa(f.getNguoiDaiDien()), KiemTra.chuanHoa(f.getSoDienThoai()), ngayLap)));
    }

    /** Khóa đọc hộ trước khi thêm người; đổi chủ, tách và đóng hộ phải chờ thao tác này xong. */
    public Ho khoaDocDangO(Long id) {
        return kiemTraChuaDong(db.khoaDoc(Ho.class, id)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ")));
    }

    /**
     * Người thường đi thì chỉ cần khóa đọc hộ. Chủ hộ đi thì hộ cũng bị sửa, nên khóa ghi ngay từ đầu:
     * nâng từ khóa đọc lên thì hai yêu cầu cùng lúc sẽ chờ nhau.
     */
    public Ho khoaChoNguoiDi(Long id, Long nhanKhauId) {
        boolean laChuHo = db.doc(Ho.class, () -> hoRepo.existsByIdAndChuHo_Id(id, nhanKhauId));
        Ho ho = (laChuHo ? db.khoaDeGhi(Ho.class, id) : db.khoaDoc(Ho.class, id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
        if (!laChuHo && nhanKhauId.equals(ho.getChuHoId())) {
            throw new NghiepVuException("chung", "Hộ vừa đổi chủ hộ, hãy tải lại trang");
        }
        return ho;
    }

    /** Khóa ghi hộ, đối chiếu phiên bản người dùng đang xem và chặn hộ đã đóng. */
    @YeuCauQuyen(ghi = Ho.class)
    public Ho khoaDeSua(Long id, Long phienBan) {
        lay(id); // nạp kèm căn hộ để trả ra ngoài giao dịch
        Ho ho = db.khoaDeGhi(Ho.class, id)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
        if (phienBan != null && !Objects.equals(ho.getPhienBan(), phienBan)) {
            throw new NghiepVuException("chung", "Dữ liệu hộ đã được người khác cập nhật, hãy tải lại trang trước khi lưu");
        }
        return kiemTraChuaDong(ho);
    }

    private static Ho kiemTraChuaDong(Ho ho) {
        if (ho.getNgayDong() != null) {
            throw new NghiepVuException("chung", "Hộ " + ho.getMaHo() + " đã đóng từ "
                    + ho.getNgayDong().format(NgayThang.HIEN_THI) + ", không sửa được nữa");
        }
        return ho;
    }

    /** US-003 AC3, AC4: kiểm tra trước khi đổi, nên bị từ chối thì dữ liệu cũ giữ nguyên. */
    @YeuCauQuyen(ghi = Ho.class)
    public Ho capNhat(Long id, HoForm f) {
        Ho ho = khoaDeSua(id, f.getPhienBan());
        KiemTra.tu(f).nemNeuCoLoi();
        String chuHoCu = ho.getNguoiDaiDien();
        String chuHoMoi = KiemTra.chuanHoa(f.getNguoiDaiDien());
        if (ho.getChuHoId() != null && !Objects.equals(chuHoCu, chuHoMoi)) {
            throw new NghiepVuException("nguoiDaiDien", "Chủ hộ là một nhân khẩu trong hộ, hãy dùng Đổi chủ hộ");
        }
        ho.capNhat(chuHoMoi, KiemTra.chuanHoa(f.getSoDienThoai()));
        if (!Objects.equals(chuHoCu, chuHoMoi)) {
            nhatKyService.ghi("DOI_CHU_HO", ho.getMaHo(), "Đổi chủ hộ: " + chuHoCu + " -> " + chuHoMoi);
        }
        return ho;
    }
}
