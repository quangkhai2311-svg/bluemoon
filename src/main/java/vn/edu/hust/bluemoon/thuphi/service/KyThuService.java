package vn.edu.hust.bluemoon.thuphi.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.cudan.dto.SoHoTheoDienTich;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhPhaiThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaLapKy;
import vn.edu.hust.bluemoon.thuphi.dto.KyThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.ThangNam;
import vn.edu.hust.bluemoon.thuphi.dto.TinhHinhKy;
import vn.edu.hust.bluemoon.thuphi.dto.XemTruocKy;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuBatchRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KyThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.LanNopRepository;

/**
 * US-009: lập kỳ thu và tính số phải thu từng hộ.
 * Lập lại một kỳ (hoặc lập trùng tháng) chỉ bổ sung hộ chưa có, không tạo dòng trùng (AC2).
 */
@Service
@Transactional
public class KyThuService {

    private final KyThuRepository kyThuRepo;
    private final KhoanPhaiThuRepository phaiThuRepo;
    private final KhoanPhaiThuBatchRepository phaiThuBatchRepo;
    private final LanNopRepository lanNopRepo;
    private final KhoanThuService khoanThuService;
    private final HoRepository hoRepo;
    private static final int SO_HO_MOI_LO = PhanTrang.KICH_THUOC_LO;
    private final DbGateway db;
    private final NhatKyKiemToanService nhatKyService;
    private final Clock clock;

    public KyThuService(KyThuRepository kyThuRepo, KhoanPhaiThuRepository phaiThuRepo,
                        KhoanPhaiThuBatchRepository phaiThuBatchRepo, LanNopRepository lanNopRepo,
                        KhoanThuService khoanThuService, HoRepository hoRepo,
                        DbGateway db, NhatKyKiemToanService nhatKyService, Clock clock) {
        this.kyThuRepo = kyThuRepo;
        this.phaiThuRepo = phaiThuRepo;
        this.phaiThuBatchRepo = phaiThuBatchRepo;
        this.lanNopRepo = lanNopRepo;
        this.khoanThuService = khoanThuService;
        this.hoRepo = hoRepo;
        this.db = db;
        this.nhatKyService = nhatKyService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public KyThu lay(Long id) {
        return db.doc(KyThu.class, () -> kyThuRepo.findById(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy kỳ thu"));
    }

    @Transactional(readOnly = true)
    public List<KyThu> dsKy(Long khoanThuId) {
        return db.doc(KyThu.class, () -> kyThuRepo.findByKhoanThuIdOrderByNamDescThangDesc(khoanThuId));
    }

    public record ChiTietKy(KyThu kyThu, Slice<PhaiThuDto> trangPhaiThu) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietKy chiTietKy(Long kyThuId, Pageable pageable) {
        return new ChiTietKy(lay(kyThuId), dsPhaiThuDto(kyThuId, pageable));
    }

    @Transactional(readOnly = true)
    public Slice<PhaiThuDto> dsPhaiThuDto(Long kyThuId, Pageable pageable) {
        return db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.dsDtoTheoKy(kyThuId, pageable));
    }

    @Transactional(readOnly = true)
    public List<KhoanPhaiThu> dsPhaiThu(Long kyThuId) {
        return db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.findByKyThuIdOrderByHoMaHoAsc(kyThuId));
    }

    @Transactional(readOnly = true)
    public List<KhoanPhaiThu> phaiThuCuaHo(Long hoId) {
        return db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.cuaHo(hoId));
    }

    @Transactional(readOnly = true)
    public KhoanPhaiThu layPhaiThu(Long id) {
        return db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.findById(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản phải thu"));
    }

    @YeuCauQuyen(ghi = KhoanPhaiThu.class, ghiXuat = KyThu.class)
    public KetQuaLapKy lapKy(Long khoanThuId, KyThuForm f, String nguoiLap) {
        // khóa dòng khoản thu để hai yêu cầu lập cùng kỳ đến cùng lúc xếp hàng, tránh đụng UNIQUE uk_ky_thu
        KhoanThu k = khoanThuService.layDeGhi(khoanThuId);
        LocalDate hanNop = NgayThang.doc(f.getHanNop());
        ThangNam.kiemTra(KiemTra.tu(f), f.getThang(), f.getNam())
                .neu(!k.isBatBuoc(), "thang", "Khoản tự nguyện không lập kỳ; hãy mở đợt đóng góp")
                .nemNeuCoLoi();

        var daCo = db.ghi(KyThu.class, () -> kyThuRepo.timIdDeLapLai(k.getId(), f.getNam(), f.getThang()));
        if (daCo.isPresent()) return lapLaiKyDaCo(daCo.get());
        if (k.isNgungApDung()) throw new NghiepVuException("thang", "Khoản thu đã ngừng áp dụng, không lập kỳ mới được");
        KyThu ky = db.ghi(KyThu.class, () -> kyThuRepo.save(
                new KyThu(k, f.getNam(), f.getThang(), hanNop, nguoiLap, LocalDateTime.now(clock))));
        return tinh(ky, true);
    }

    /** Tính thử bằng đúng công thức lập kỳ để soát trước. Các hộ cùng diện tích có cùng số tiền nên chỉ cần gom nhóm. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    @YeuCauQuyen(doc = {KhoanThu.class, KyThu.class, KhoanPhaiThu.class, Ho.class})
    public XemTruocKy xemTruoc(Long khoanThuId, ThangNam ky) {
        KhoanThu k = khoanThuService.lay(khoanThuId);
        if (!k.isBatBuoc()) throw new NghiepVuException("thang", "Khoản tự nguyện không lập kỳ");
        LocalDate dauThang = LocalDate.of(ky.nam(), ky.thang(), 1);
        BigDecimal donGia = k.donGiaTai(dauThang);
        long lapDuoc = 0, thieu = 0;
        BigDecimal tong = BigDecimal.ZERO;
        for (SoHoTheoDienTich nhom : db.doc(Ho.class, () -> hoRepo.demTheoDienTich())) {
            BigDecimal tien = soTien(k.getCachTinh(), donGia, nhom.dienTich());
            if (tien == null) {
                thieu += nhom.soHo();
            } else {
                lapDuoc += nhom.soHo();
                tong = tong.add(tien.multiply(BigDecimal.valueOf(nhom.soHo())));
            }
        }
        LocalDate truoc = dauThang.minusMonths(1);
        TinhHinhKy kyTruoc = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.tinhHinh(truoc.getYear(), truoc.getMonthValue(), khoanThuId))
                .stream().findFirst().orElse(null);
        return new XemTruocKy(ky.thang(), ky.nam(), donGia, lapDuoc, thieu,
                thieu == 0 ? List.of() : db.doc(Ho.class, () -> hoRepo.canThieuDienTich(PageRequest.of(0, 20))),
                tong, kyTruoc, db.doc(KyThu.class, () -> kyThuRepo.coKy(ky.nam(), ky.thang(), khoanThuId)));
    }

    /**
     * Sửa số phải thu của một hộ (miễn giảm, tính sai diện tích), giữ lại số ban đầu và lý do.
     * Đòi cả quyền ghi kỳ thu để người cầm tiền không tự giảm được số phải thu.
     */
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, KyThu.class})
    public void dieuChinhPhaiThu(Long id, DieuChinhPhaiThuForm f) {
        KiemTra kt = KiemTra.tu(f);
        String nhap = KiemTra.chuanHoa(f.soPhaiThuMoi());
        BigDecimal moi = SoTien.doc(nhap);
        kt.batBuoc("soPhaiThuMoi", nhap, "số phải thu mới")
          .neu(moi == null, "soPhaiThuMoi", "Số phải thu là số nguyên từ 0 trở lên, VD: 500.000")
          .decimal("soPhaiThuMoi", moi, SoTien.TOI_DA, 0, "Số phải thu")
          .nemNeuCoLoi();
        var daKhoa = db.khoaDeGhiKem(KhoanPhaiThu.class, id,
                        () -> phaiThuRepo.khoaDocTrangThaiKy(id), () -> phaiThuRepo.kyDaChot(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản phải thu"));
        KhoanPhaiThu p = daKhoa.dong();
        if (daKhoa.kem()) throw new NghiepVuException("chung", "Kỳ thu đã chốt sổ, không điều chỉnh được");
        if (!p.isDaLap()) {
            throw new NghiepVuException("chung", "Hộ này chưa lập được số phải thu, hãy bổ sung diện tích rồi lập lại kỳ");
        }
        BigDecimal cu = p.getSoPhaiThu();
        kt.neu(moi.compareTo(cu) == 0, "soPhaiThuMoi", "Số mới trùng số đang phải thu")
          .neu(moi.compareTo(p.getSoDaThu()) < 0, "soPhaiThuMoi",
                  "Hộ đã nộp " + SoTien.hienThi(p.getSoDaThu()) + ", số phải thu không thể thấp hơn")
          .nemNeuCoLoi();
        String lyDo = KiemTra.chuanHoa(f.lyDo());
        p.dieuChinh(moi, lyDo);
        nhatKyService.ghi("DIEU_CHINH_PHAI_THU", p.getHo().getMaHo() + " " + maKy(p.getKyThu()),
                SoTien.hienThi(cu) + " -> " + SoTien.hienThi(moi) + ". Lý do: " + lyDo);
    }

    /**
     * Xóa kỳ lập nhầm tháng hoặc nhầm đơn giá để lập lại. Khóa kỳ rồi khóa các khoản, cùng thứ tự với chốt sổ;
     * có khóa rồi mới xem phiếu thu, nên không phiếu nào chen vào được.
     */
    @YeuCauQuyen(ghi = {KyThu.class, KhoanPhaiThu.class}, doc = LanNop.class)
    public void huyKy(Long kyThuId, HuyGiaoDichForm f) {
        String lyDo = KiemTra.chuanHoa(f.getLyDo());
        KiemTra.tu(f).batBuoc("lyDo", lyDo, "lý do hủy").nemNeuCoLoi();
        KyThu ky = db.khoaDeGhi(KyThu.class, kyThuId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy kỳ thu"));
        if (ky.isDaChot()) throw new NghiepVuException("chung", "Kỳ thu đã chốt sổ, không hủy được");
        db.ghi(KhoanPhaiThu.class, () -> phaiThuRepo.khoaCuaKy(kyThuId));
        if (db.doc(LanNop.class, () -> lanNopRepo.coPhieuCuaKy(kyThuId))) {
            throw new NghiepVuException("chung", "Kỳ này đã có phiếu thu, không hủy được. Hãy điều chỉnh từng hộ");
        }
        String ma = maKy(ky);
        int soHo = db.ghi(KhoanPhaiThu.class, () -> phaiThuRepo.xoaCuaKy(kyThuId));
        db.ghi(KyThu.class, () -> kyThuRepo.xoa(kyThuId));
        nhatKyService.ghi("HUY_KY_THU", ma, "Hủy kỳ của " + soHo + " hộ. Lý do: " + lyDo);
    }

    private static String maKy(KyThu ky) {
        return ky.getKhoanThu().getMaKhoanThu() + "-" + ky.getThang() + "/" + ky.getNam();
    }

    /** Bổ sung hộ mới vào kỳ, tính lại các hộ trước đó chưa lập được; hộ đã lập giữ nguyên. */
    @YeuCauQuyen(ghi = KhoanPhaiThu.class, ghiXuat = KyThu.class)
    public KetQuaLapKy lapLai(Long kyThuId) {
        return lapLaiKyDaCo(kyThuId);
    }

    private KetQuaLapKy lapLaiKyDaCo(Long kyThuId) {
        // Nâng khóa trên entity đã đọc có thể giữ nguyên cờ cũ trong persistence context.
        KyThu ky = db.khoaDeGhi(KyThu.class, kyThuId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy kỳ thu"));
        if (ky.isDaChot()) {
            throw new NghiepVuException("chung", "Kỳ thu " + ky.getTenKy() + " đã chốt sổ, không thể lập lại");
        }
        return tinh(ky, false);
    }

    /** Chốt sổ kỳ thu: khóa mọi thao tác lập lại, ghi nộp, điều chỉnh hoặc hủy phiếu của kỳ này. */
    @YeuCauQuyen(ghi = {KyThu.class, KhoanPhaiThu.class})
    public KyThu chotKy(Long kyThuId, String nguoiChot) {
        KyThu ky = db.khoaDeGhi(KyThu.class, kyThuId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy kỳ thu"));
        if (ky.isDaChot()) {
            throw new NghiepVuException("chung", "Kỳ thu này đã được chốt sổ trước đó");
        }
        // Chờ các lần nộp, hủy đang ghi dở xong hẳn, để tổng của kỳ không đổi nữa kể từ lúc chốt.
        db.ghi(KhoanPhaiThu.class, () -> phaiThuRepo.khoaCuaKy(kyThuId));
        ky.chot(nguoiChot, LocalDateTime.now(clock));
        nhatKyService.ghi("CHOT_KY_THU", maKy(ky),
                "Chốt sổ kỳ " + ky.getTen());
        return ky;
    }

    /** Mở lại sổ kỳ thu (chỉ Quản trị viên mới có quyền mở khóa sổ kế toán). */
    @YeuCauQuyen(ghi = {KyThu.class, TaiKhoan.class})
    public KyThu moChotKy(Long kyThuId, String nguoiMo) {
        KyThu ky = db.khoaDeGhi(KyThu.class, kyThuId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy kỳ thu"));
        if (!ky.isDaChot()) {
            throw new NghiepVuException("chung", "Kỳ thu này chưa chốt sổ");
        }
        ky.moChot();
        nhatKyService.ghi("MO_CHOT_KY_THU", maKy(ky),
                "Mở lại sổ kỳ " + ky.getTen() + " bởi " + nguoiMo);
        return ky;
    }

    private KetQuaLapKy tinh(KyThu ky, boolean kyMoi) {
        Long kyId = ky.getId();
        CachTinh cachTinh = ky.getCachTinh();
        BigDecimal donGia = ky.getDonGia();

        int lapMoi = 0, chuaLapDuoc = 0, giuNguyen = 0;
        long sauId = 0;
        while (true) {
            long moc = sauId;
            List<Ho> dsHo = db.doc(Ho.class, () -> hoRepo.khoaDocLoDangO(
                    moc, PageRequest.of(0, SO_HO_MOI_LO)));
            if (dsHo.isEmpty()) break;

            Map<Long, KhoanPhaiThu> daCoLo = Map.of();
            if (!kyMoi) {
                List<Long> hoIds = dsHo.stream().map(Ho::getId).toList();
                daCoLo = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.findByKyThuIdAndHoIdIn(kyId, hoIds))
                        .stream().collect(Collectors.toMap(p -> p.getHo().getId(), Function.identity()));
            }

            List<KhoanPhaiThu> moi = new ArrayList<>(dsHo.size());
            for (Ho ho : dsHo) {
                KhoanPhaiThu p = daCoLo.get(ho.getId());
                if (p != null && p.isDaLap()) {
                    giuNguyen++;
                    continue;
                }
                boolean them = p == null;
                if (them) p = new KhoanPhaiThu(ky, ho);
                if (tinhMotHo(p, cachTinh, donGia, ho.getCanHo())) lapMoi++;
                else chuaLapDuoc++;
                if (them) moi.add(p);
            }
            db.ghi(KhoanPhaiThu.class, () -> phaiThuBatchRepo.ghiLo(moi));
            sauId = dsHo.getLast().getId();
            if (dsHo.size() < SO_HO_MOI_LO) break;
        }

        KyThu kyKetQua = db.doc(KyThu.class, () -> kyThuRepo.findById(kyId)).orElse(ky);
        return new KetQuaLapKy(kyKetQua, kyMoi, lapMoi, chuaLapDuoc, giuNguyen);
    }

    /** AC1: số phải thu = diện tích × đơn giá (làm tròn đến đồng). AC3: thiếu diện tích thì đánh dấu, không ghi 0 đ. */
    private static boolean tinhMotHo(KhoanPhaiThu p, CachTinh cachTinh, BigDecimal donGia, CanHo canHo) {
        BigDecimal dienTich = canHo == null || cachTinh == CachTinh.THEO_HO ? null : canHo.getDienTich();
        BigDecimal tien = soTien(cachTinh, donGia, dienTich);
        if (tien == null) {
            p.chuaLapDuoc("Căn hộ " + (canHo == null ? "" : canHo.getMaCanHo() + " ") + "chưa có diện tích");
            return false;
        }
        if (tien.compareTo(SoTien.TOI_DA_CSDL) > 0) {
            throw new NghiepVuException("donGia", "Số phải thu vượt giới hạn 15 chữ số tại căn " + canHo.getMaCanHo());
        }
        p.daLap(dienTich, tien);
        return true;
    }

    /** Null khi tính theo diện tích mà căn hộ chưa có diện tích. */
    private static BigDecimal soTien(CachTinh cachTinh, BigDecimal donGia, BigDecimal dienTich) {
        if (cachTinh == CachTinh.THEO_HO) return SoTien.lamTron(donGia);
        return dienTich == null || dienTich.signum() <= 0 ? null : SoTien.lamTron(dienTich.multiply(donGia));
    }
}
