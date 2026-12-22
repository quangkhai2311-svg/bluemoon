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
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.gateway.HoGateway;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaLapKy;
import vn.edu.hust.bluemoon.thuphi.dto.KyThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.ThangNam;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.gateway.KhoanPhaiThuBatchGateway;
import vn.edu.hust.bluemoon.thuphi.gateway.KhoanPhaiThuGateway;
import vn.edu.hust.bluemoon.thuphi.gateway.KyThuGateway;

/**
 * US-009: lập kỳ thu và tính số phải thu từng hộ.
 * Lập lại một kỳ (hoặc lập trùng tháng) chỉ bổ sung hộ chưa có, không tạo dòng trùng (AC2).
 */
@Service
@Transactional
public class KyThuService {

    private final KyThuGateway kyThuGateway;
    private final KhoanPhaiThuGateway phaiThuGateway;
    private final KhoanPhaiThuBatchGateway phaiThuBatchGateway;
    private final KhoanThuService khoanThuService;
    private final HoGateway hoGateway;
    private static final int SO_HO_MOI_LO = PhanTrang.KICH_THUOC_LO;
    private final DbGateway db;
    private final NhatKyKiemToanService nhatKyService;
    private final Clock clock;

    public KyThuService(KyThuGateway kyThuGateway, KhoanPhaiThuGateway phaiThuGateway,
                        KhoanPhaiThuBatchGateway phaiThuBatchGateway,
                        KhoanThuService khoanThuService, HoGateway hoGateway,
                        DbGateway db, NhatKyKiemToanService nhatKyService, Clock clock) {
        this.kyThuGateway = kyThuGateway;
        this.phaiThuGateway = phaiThuGateway;
        this.phaiThuBatchGateway = phaiThuBatchGateway;
        this.khoanThuService = khoanThuService;
        this.hoGateway = hoGateway;
        this.db = db;
        this.nhatKyService = nhatKyService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public KyThu lay(Long id) {
        return kyThuGateway.findById(id)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy kỳ thu"));
    }

    @Transactional(readOnly = true)
    public List<KyThu> dsKy(Long khoanThuId) {
        return kyThuGateway.findByKhoanThuIdOrderByNamDescThangDesc(khoanThuId);
    }

    public record ChiTietKy(KyThu kyThu, Slice<PhaiThuDto> trangPhaiThu) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietKy chiTietKy(Long kyThuId, Pageable pageable) {
        return new ChiTietKy(lay(kyThuId), dsPhaiThuDto(kyThuId, pageable));
    }

    @Transactional(readOnly = true)
    public Slice<PhaiThuDto> dsPhaiThuDto(Long kyThuId, Pageable pageable) {
        return phaiThuGateway.dsDtoTheoKy(kyThuId, pageable);
    }

    @Transactional(readOnly = true)
    public List<KhoanPhaiThu> dsPhaiThu(Long kyThuId) {
        return phaiThuGateway.findByKyThuIdOrderByHoMaHoAsc(kyThuId);
    }

    @Transactional(readOnly = true)
    public List<KhoanPhaiThu> phaiThuCuaHo(Long hoId) {
        return phaiThuGateway.cuaHo(hoId);
    }

    @Transactional(readOnly = true)
    public KhoanPhaiThu layPhaiThu(Long id) {
        return phaiThuGateway.findById(id)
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

        var daCo = kyThuGateway.timIdDeLapLai(k.getId(), f.getNam(), f.getThang());
        if (daCo.isPresent()) return lapLaiKyDaCo(daCo.get());
        KyThu ky = kyThuGateway.save(
                new KyThu(k, f.getNam(), f.getThang(), hanNop, nguoiLap, LocalDateTime.now(clock)));
        return tinh(ky, true);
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
        phaiThuGateway.khoaCuaKy(kyThuId);
        ky.chot(nguoiChot, LocalDateTime.now(clock));
        nhatKyService.ghi("CHOT_KY_THU", ky.getKhoanThu().getMaKhoanThu() + "-" + ky.getThang() + "/" + ky.getNam(),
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
        nhatKyService.ghi("MO_CHOT_KY_THU", ky.getKhoanThu().getMaKhoanThu() + "-" + ky.getThang() + "/" + ky.getNam(),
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
            List<Ho> dsHo = hoGateway.findByIdGreaterThanOrderByIdAsc(
                    moc, PageRequest.of(0, SO_HO_MOI_LO));
            if (dsHo.isEmpty()) break;

            Map<Long, KhoanPhaiThu> daCoLo = Map.of();
            if (!kyMoi) {
                List<Long> hoIds = dsHo.stream().map(Ho::getId).toList();
                daCoLo = phaiThuGateway.findByKyThuIdAndHoIdIn(kyId, hoIds)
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
            phaiThuBatchGateway.ghiLo(moi);
            sauId = dsHo.getLast().getId();
            if (dsHo.size() < SO_HO_MOI_LO) break;
        }

        KyThu kyKetQua = kyThuGateway.findById(kyId).orElse(ky);
        return new KetQuaLapKy(kyKetQua, kyMoi, lapMoi, chuaLapDuoc, giuNguyen);
    }

    /** AC1: số phải thu = diện tích × đơn giá (làm tròn đến đồng). AC3: thiếu diện tích thì đánh dấu, không ghi 0 đ. */
    private static boolean tinhMotHo(KhoanPhaiThu p, CachTinh cachTinh, BigDecimal donGia, CanHo canHo) {
        if (cachTinh == CachTinh.THEO_HO) {
            p.daLap(null, SoTien.lamTron(donGia));
            return true;
        }
        BigDecimal dienTich = canHo == null ? null : canHo.getDienTich();
        if (dienTich == null || dienTich.signum() <= 0) {
            p.chuaLapDuoc("Căn hộ " + (canHo == null ? "" : canHo.getMaCanHo() + " ") + "chưa có diện tích");
            return false;
        }
        BigDecimal tien = SoTien.lamTron(dienTich.multiply(donGia));
        if (tien.compareTo(SoTien.TOI_DA_CSDL) > 0) {
            throw new NghiepVuException("donGia", "Số phải thu vượt giới hạn 15 chữ số tại căn " + canHo.getMaCanHo());
        }
        p.daLap(dienTich, tien);
        return true;
    }
}
