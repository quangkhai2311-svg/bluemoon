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
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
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
                     NhanKhauRepository nhanKhauRepo, BienDongRepository bienDongRepo,
                     DbGateway db, NhatKyKiemToanService nhatKyService, Clock clock) {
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
        List<BienDong> lichSu = db.doc(BienDong.class,
                () -> bienDongRepo.findByHoIdOrderByNgayHieuLucDescIdDesc(id));
        return new ChiTietHo(ho, dangO, lichSu);
    }

    public enum KieuTim { CHUA, DUNG_MA, DAU_MA }

    @Transactional(readOnly = true)
    public List<HoDto> dsDto(KieuTim kieu, String q, Pageable pageable) {
        String tuKhoa = KiemTra.chuanHoa(q);
        if (tuKhoa == null) return db.doc(Ho.class, () -> hoRepo.dsDto(pageable));
        String ma = tuKhoa.toUpperCase(Locale.ROOT);
        return db.doc(Ho.class, () -> switch (kieu) {
            case DUNG_MA -> hoRepo.dungMaDto(ma, pageable);
            case DAU_MA -> hoRepo.dauMaDto(KiemTra.thoatLike(ma) + "%", pageable);
            case CHUA -> hoRepo.timKiemDto(KiemTra.mauChua(tuKhoa), pageable);
        });
    }

    @Transactional(readOnly = true)
    public List<Ho> danhSach() {
        return db.doc(Ho.class, hoRepo::findAllByOrderByMaHoAsc);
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
        String ma = KiemTra.chuanHoa(f.getMaHo());
        KiemTra kt = KiemTra.tu(f, KiemTra.TaoMoi.class);
        if (!kt.coLoi("maHo")) kt.neu(db.doc(Ho.class, () -> hoRepo.existsByMaHoIgnoreCase(ma)), "maHo", "Mã hộ đã tồn tại");
        CanHo canHo = null;
        if (!kt.coLoi("canHoId")) {
            canHo = db.doc(CanHo.class, () -> canHoRepo.findById(f.getCanHoId())).orElse(null);
            Long canHoId = canHo == null ? null : canHo.getId();
            kt.neu(canHo == null, "canHoId", "Căn hộ không có trong danh mục")
              // mỗi căn hộ một hộ, để phí theo diện tích không bị tính hai lần
              .neu(canHo != null && db.doc(Ho.class, () -> hoRepo.existsByCanHoId(canHoId)), "canHoId", "Căn hộ này đã có hộ");
        }
        kt.nemNeuCoLoi();
        CanHo ch = canHo;
        return db.ghi(Ho.class, () -> hoRepo.save(new Ho(ma.toUpperCase(java.util.Locale.ROOT), ch,
                KiemTra.chuanHoa(f.getNguoiDaiDien()), KiemTra.chuanHoa(f.getSoDienThoai()), LocalDate.now(clock))));
    }

    /** US-003 AC3, AC4: kiểm tra trước khi đổi, nên bị từ chối thì dữ liệu cũ giữ nguyên. */
    @YeuCauQuyen(ghi = Ho.class)
    public Ho capNhat(Long id, HoForm f) {
        Ho ho = db.ghi(Ho.class, () -> hoRepo.khoaDeGhi(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
        if (f.getPhienBan() != null && !Objects.equals(ho.getPhienBan(), f.getPhienBan())) {
            throw new NghiepVuException("chung", "Dữ liệu hộ đã được người khác cập nhật, hãy tải lại trang trước khi lưu");
        }
        KiemTra.tu(f).nemNeuCoLoi();
        String chuHoCu = ho.getNguoiDaiDien();
        String chuHoMoi = KiemTra.chuanHoa(f.getNguoiDaiDien());
        ho.capNhat(chuHoMoi, KiemTra.chuanHoa(f.getSoDienThoai()));
        if (!Objects.equals(chuHoCu, chuHoMoi)) {
            nhatKyService.ghi("DOI_CHU_HO", ho.getMaHo(), "Đổi chủ hộ: " + chuHoCu + " -> " + chuHoMoi);
        }
        return ho;
    }
}
