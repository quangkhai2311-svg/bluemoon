package vn.edu.hust.bluemoon.cudan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiBienDong;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.repo.BienDongRepository;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;
import vn.edu.hust.bluemoon.cudan.repo.TamTruTamVangRepository;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/** US-004: thêm nhân khẩu; US-005: ghi chuyển đến, chuyển đi và giữ lịch sử biến động. */
@Service
@Transactional
public class NhanKhauService {

    private final NhanKhauRepository nhanKhauRepo;
    private final BienDongRepository bienDongRepo;
    private final TamTruTamVangRepository tamTruRepo;
    private final HoService hoService;
    private final SoBienDong soBienDong;
    private final NhatKyKiemToanService nhatKy;
    private final DbGateway db;
    private final Clock clock;

    public NhanKhauService(NhanKhauRepository nhanKhauRepo, BienDongRepository bienDongRepo,
                           HoService hoService, TamTruTamVangRepository tamTruRepo, SoBienDong soBienDong,
                           NhatKyKiemToanService nhatKy, DbGateway db, Clock clock) {
        this.nhanKhauRepo = nhanKhauRepo;
        this.bienDongRepo = bienDongRepo;
        this.hoService = hoService;
        this.tamTruRepo = tamTruRepo;
        this.soBienDong = soBienDong;
        this.nhatKy = nhatKy;
        this.db = db;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<NhanKhau> dangO(Long hoId) {
        return db.doc(NhanKhau.class, () -> nhanKhauRepo.findByHoIdAndTrangThaiOrderByMaNhanKhauAsc(hoId, TrangThaiCuTru.DANG_O));
    }

    @Transactional(readOnly = true)
    public List<BienDong> lichSu(Long hoId) {
        return db.doc(BienDong.class, () -> bienDongRepo.findByHoIdOrderByNgayHieuLucDescIdDesc(hoId));
    }

    @YeuCauQuyen(ghi = {NhanKhau.class, BienDong.class})
    public NhanKhau them(Long hoId, NhanKhauForm f, String nguoiGhi) {
        Ho ho = hoService.khoaDocDangO(hoId);
        KiemTra kt = KiemTra.tu(f, KiemTra.TaoMoi.class);
        LocalDate ngaySinh = NgayThang.doc(f.getNgaySinh());
        kt.neu(!kt.coLoi("maNhanKhau") && db.doc(NhanKhau.class, () -> nhanKhauRepo.existsByMaNhanKhauIgnoreCase(f.getMaNhanKhau().trim())),
                "maNhanKhau", "Mã nhân khẩu đã tồn tại");
        kiemTraCccd(kt, f, null);
        kt.nemNeuCoLoi();
        NhanKhau nk = db.ghi(NhanKhau.class, () -> nhanKhauRepo.save(moi(f, ngaySinh, ho)));
        soBienDong.ghi(nk, ho, LoaiBienDong.THEM_MOI, LocalDate.now(clock), null, nguoiGhi);
        return nk;
    }

    /** Sửa hồ sơ nhập sai. Người đứng chủ hộ đổi tên thì tên trên hộ đổi theo, nên khóa ghi hộ trước. */
    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class})
    public NhanKhau sua(Long hoId, Long nhanKhauId, NhanKhauForm f) {
        Ho ho = hoService.khoaDeSua(hoId, null);
        NhanKhau nk = db.khoaDeGhi(NhanKhau.class, nhanKhauId)
                .filter(x -> x.getHo().getId().equals(hoId) && x.getTrangThai() == TrangThaiCuTru.DANG_O)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy nhân khẩu đang ở trong hộ"));
        if (f.getPhienBan() != null && !f.getPhienBan().equals(nk.getPhienBan())) {
            throw new NghiepVuException("chung", "Hồ sơ này đã được người khác cập nhật, hãy tải lại trang trước khi lưu");
        }
        KiemTra kt = KiemTra.tu(f);
        boolean laChuHo = nhanKhauId.equals(ho.getChuHoId());
        String quanHe = laChuHo ? BienDongHoService.CHU_HO : KiemTra.chuanHoa(f.getQuanHeChuHo());
        kiemTraCccd(kt, f, nhanKhauId);
        kt.neu(!laChuHo && ho.getChuHoId() != null && BienDongHoService.CHU_HO.equalsIgnoreCase(quanHe), "quanHeChuHo",
                "Hộ đã có chủ hộ, muốn đổi thì dùng Đổi chủ hộ");
        kt.nemNeuCoLoi();

        String hoTen = f.getHoTen().trim();
        LocalDate ngaySinh = NgayThang.doc(f.getNgaySinh());
        String cccd = KiemTra.chuanHoa(f.getSoCccd());
        // Nhật ký chỉ nêu trường nào đổi, không chép số CCCD ra nơi khác.
        List<String> doi = new ArrayList<>();
        if (!hoTen.equals(nk.getHoTen())) doi.add("họ tên " + nk.getHoTen() + " -> " + hoTen);
        if (!ngaySinh.equals(nk.getNgaySinh())) doi.add("ngày sinh");
        if (f.getGioiTinh() != nk.getGioiTinh()) doi.add("giới tính");
        if (!Objects.equals(cccd, nk.getSoCccd())) doi.add("số CCCD");
        if (!Objects.equals(quanHe, nk.getQuanHeChuHo())) doi.add("quan hệ với chủ hộ");
        if (doi.isEmpty()) return nk;
        nk.capNhat(hoTen, ngaySinh, f.getGioiTinh(), cccd, quanHe);
        if (laChuHo) ho.doiChuHo(nk);
        nhatKy.ghi("SUA_NHAN_KHAU", nk.getMaNhanKhau(), "Sửa " + String.join(", ", doi));
        return nk;
    }

    private void kiemTraCccd(KiemTra kt, NhanKhauForm f, Long tru) {
        String so = KiemTra.chuanHoa(f.getSoCccd());
        if (so == null || kt.coLoi("soCccd")) return;
        db.doc(NhanKhau.class, () -> nhanKhauRepo.maTheoCccd(so, tru)).stream().findFirst()
                .ifPresent(ma -> kt.neu(true, "soCccd", "Số CCCD này đã có ở nhân khẩu " + ma));
    }

    /**
     * Người chưa có trong hệ thống thì tạo mới; người đã chuyển đi khỏi một hộ khác (cùng mã nhân khẩu)
     * thì chuyển sang hộ này. Người đang ở một hộ phải ghi chuyển đi trước.
     */
    @YeuCauQuyen(ghi = {NhanKhau.class, BienDong.class})
    public NhanKhau chuyenDen(Long hoId, NhanKhauForm f, String nguoiGhi) {
        Ho ho = hoService.khoaDocDangO(hoId);
        KiemTra kt = KiemTra.tu(f, KiemTra.TaoMoi.class);
        LocalDate ngaySinh = NgayThang.doc(f.getNgaySinh());
        LocalDate ngayDen = soBienDong.docNgayHieuLuc(kt, "ngayChuyenDen", f.getNgayChuyenDen());
        NhanKhau daCo = kt.coLoi("maNhanKhau") ? null
                : db.khoaDeGhi(NhanKhau.class, () -> nhanKhauRepo.timIdTheoMa(f.getMaNhanKhau().trim())).orElse(null);
        kt.neu(daCo != null && daCo.getTrangThai() == TrangThaiCuTru.DANG_O, "maNhanKhau",
                daCo == null ? "" : "Người này đang ở hộ " + daCo.getHo().getMaHo() + ", cần ghi chuyển đi trước");
        if (daCo == null) kiemTraCccd(kt, f, null);
        if (daCo != null && ngayDen != null) soBienDong.kiemTraThuTuNgay(kt, "ngayChuyenDen", daCo, ngayDen);
        kt.nemNeuCoLoi();

        NhanKhau nk;
        if (daCo != null) {
            daCo.chuyenDen(ho, KiemTra.chuanHoa(f.getQuanHeChuHo()));
            nk = daCo;
        } else {
            nk = db.ghi(NhanKhau.class, () -> nhanKhauRepo.save(moi(f, ngaySinh, ho)));
        }
        soBienDong.ghi(nk, ho, LoaiBienDong.CHUYEN_DEN, ngayDen, KiemTra.chuanHoa(f.getNoiChuyenTu()), nguoiGhi);
        return nk;
    }

    @YeuCauQuyen(ghi = {NhanKhau.class, BienDong.class, TamTruTamVang.class})
    public NhanKhau chuyenDi(Long hoId, Long nhanKhauId, ChuyenDiForm f, String nguoiGhi) {
        Ho ho = hoService.khoaDoc(hoId);
        if (nhanKhauId.equals(ho.getChuHoId())) nhuongChuHoTruocKhiDi(hoId, nhanKhauId);
        NhanKhau nk = db.khoaDeGhi(NhanKhau.class, nhanKhauId)
                .filter(x -> x.getHo().getId().equals(hoId))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy nhân khẩu trong hộ"));
        if (nk.getTrangThai() != TrangThaiCuTru.DANG_O) {
            throw new NghiepVuException("maNhanKhau", "Người này không còn ở trong hộ");
        }
        KiemTra kt = KiemTra.tu(f);
        LocalDate ngayDi = soBienDong.docNgayHieuLuc(kt, "ngayChuyenDi", f.getNgayChuyenDi());
        if (ngayDi != null) soBienDong.kiemTraThuTuNgay(kt, "ngayChuyenDi", nk, ngayDi);
        kt.nemNeuCoLoi();
        nk.chuyenDi();
        soBienDong.ghi(nk, nk.getHo(), LoaiBienDong.CHUYEN_DI, ngayDi, KiemTra.chuanHoa(f.getNoiChuyenDen()), nguoiGhi);
        db.ghi(TamTruTamVang.class, () -> tamTruRepo.dungKhiChuyenDi(List.of(nhanKhauId), hoId, ngayDi));
        return nk;
    }

    /** Còn người ở lại thì phải có chủ hộ mới trước; người cuối cùng đi thì hộ trống, chỉ còn chờ đóng. */
    private void nhuongChuHoTruocKhiDi(Long hoId, Long nhanKhauId) {
        Ho ho = db.khoaDeGhi(Ho.class, hoId).orElseThrow();
        if (!nhanKhauId.equals(ho.getChuHoId())) return;
        if (dangO(hoId).size() > 1) {
            throw new NghiepVuException("maNhanKhau",
                    "Người này đang là chủ hộ, hãy đổi chủ hộ trước (cả hộ cùng chuyển đi thì dùng Đóng hộ)");
        }
        ho.boChuHo();
    }

    private static NhanKhau moi(NhanKhauForm f, LocalDate ngaySinh, Ho ho) {
        return new NhanKhau(f.getMaNhanKhau().trim().toUpperCase(), f.getHoTen().trim(), ngaySinh, f.getGioiTinh(),
                KiemTra.chuanHoa(f.getSoCccd()), KiemTra.chuanHoa(f.getQuanHeChuHo()), ho);
    }
}
