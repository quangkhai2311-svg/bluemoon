package vn.edu.hust.bluemoon.thuphi;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.cudan.CanHo;
import vn.edu.hust.bluemoon.cudan.Ho;
import vn.edu.hust.bluemoon.cudan.HoRepository;

/**
 * US-009: lập kỳ thu và tính số phải thu từng hộ.
 * Lập lại một kỳ (hoặc lập trùng tháng) chỉ bổ sung hộ chưa có, không tạo dòng trùng (AC2).
 */
@Service
@Transactional
public class KyThuService {

    private final KyThuRepository kyThuRepo;
    private final KhoanPhaiThuRepository phaiThuRepo;
    private final KhoanThuService khoanThuService;
    private final HoRepository hoRepo;
    private final EntityManager entityManager;
    private final DbGateway db;
    private final Clock clock;

    public KyThuService(KyThuRepository kyThuRepo, KhoanPhaiThuRepository phaiThuRepo,
                        KhoanThuService khoanThuService, HoRepository hoRepo,
                        EntityManager entityManager, DbGateway db, Clock clock) {
        this.kyThuRepo = kyThuRepo;
        this.phaiThuRepo = phaiThuRepo;
        this.khoanThuService = khoanThuService;
        this.hoRepo = hoRepo;
        this.entityManager = entityManager;
        this.db = db;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public KyThu lay(Long id) {
        return db.doc(BangDb.KY_THU, () -> kyThuRepo.findById(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy kỳ thu"));
    }

    @Transactional(readOnly = true)
    public List<KyThu> dsKy(Long khoanThuId) {
        return db.doc(BangDb.KY_THU, () -> kyThuRepo.findByKhoanThuIdOrderByNamDescThangDesc(khoanThuId));
    }

    @Transactional(readOnly = true)
    public List<KhoanPhaiThu> dsPhaiThu(Long kyThuId) {
        return db.doc(BangDb.KHOAN_PHAI_THU, () -> phaiThuRepo.findByKyThuIdOrderByHoMaHoAsc(kyThuId));
    }

    @Transactional(readOnly = true)
    public List<KhoanPhaiThu> phaiThuCuaHo(Long hoId) {
        return db.doc(BangDb.KHOAN_PHAI_THU, () -> phaiThuRepo.cuaHo(hoId));
    }

    @Transactional(readOnly = true)
    public KhoanPhaiThu layPhaiThu(Long id) {
        return db.doc(BangDb.KHOAN_PHAI_THU, () -> phaiThuRepo.findById(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản phải thu"));
    }

    @PreAuthorize("@quyen.choPhep('ky_thu:we', 'khoan_phai_thu:w')")
    public KetQuaLapKy lapKy(Long khoanThuId, KyThuForm f, String nguoiLap) {
        // khóa dòng khoản thu để hai yêu cầu lập cùng kỳ đến cùng lúc xếp hàng, tránh đụng UNIQUE uk_ky_thu
        KhoanThu k = khoanThuService.layDeGhi(khoanThuId);
        LocalDate hanNop = NgayThang.doc(f.getHanNop());
        KiemTra kt = new KiemTra()
                .neu(!k.isBatBuoc(), "thang", "Khoản tự nguyện không lập kỳ; hãy mở đợt đóng góp")
                .batBuoc("thang", f.getThang(), "tháng")
                .batBuoc("nam", f.getNam(), "năm");
        if (!kt.coLoi("thang")) kt.neu(f.getThang() < 1 || f.getThang() > 12, "thang", "Tháng phải từ 1 đến 12");
        if (!kt.coLoi("nam")) kt.neu(f.getNam() < 2000 || f.getNam() > 2100, "nam", "Năm không hợp lệ");
        kt.neu(KiemTra.chuanHoa(f.getHanNop()) != null && hanNop == null, "hanNop", "Ngày không tồn tại");
        kt.nemNeuCoLoi();

        var daCo = db.doc(BangDb.KY_THU, () -> kyThuRepo.findByKhoanThuIdAndNamAndThang(k.getId(), f.getNam(), f.getThang()));
        if (daCo.isPresent()) return tinh(daCo.get(), false);
        KyThu ky = db.ghi(BangDb.KY_THU, () -> kyThuRepo.save(
                new KyThu(k, f.getNam(), f.getThang(), hanNop, nguoiLap, LocalDateTime.now(clock))));
        return tinh(ky, true);
    }

    /** Bổ sung hộ mới vào kỳ, tính lại các hộ trước đó chưa lập được; hộ đã lập giữ nguyên. */
    @PreAuthorize("@quyen.choPhep('ky_thu:we', 'khoan_phai_thu:w')")
    public KetQuaLapKy lapLai(Long kyThuId) {
        KyThu ky = db.ghi(BangDb.KY_THU, () -> kyThuRepo.khoaDeGhi(kyThuId))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy kỳ thu"));
        return tinh(ky, false);
    }

    private KetQuaLapKy tinh(KyThu ky, boolean kyMoi) {
        Long kyId = ky.getId();
        CachTinh cachTinh = ky.getCachTinh();
        BigDecimal donGia = ky.getDonGia();
        // Đẩy KyThu vừa tạo xuống DB trước khi xử lý theo lô và dọn Persistence Context
        db.ghi(BangDb.KY_THU, kyThuRepo::flush);

        int lapMoi = 0, chuaLapDuoc = 0, giuNguyen = 0;
        // Xử lý theo lô (chunk) 200 hộ: chỉ nạp KhoanPhaiThu của đúng 200 hộ trong lô và flush + clear() cuối mỗi lô
        // để giải phóng Hibernate Persistence Context, giữ bộ nhớ O(200) thay vì phình theo tổng số hộ.
        int trang = 0;
        Page<Ho> lo;
        do {
            int pIdx = trang++;
            lo = db.doc(BangDb.HO, () -> hoRepo.findByOrderByMaHoAsc(PageRequest.of(pIdx, 200)));
            List<Ho> dsHo = lo.getContent();
            if (dsHo.isEmpty()) break;

            List<Long> hoIds = dsHo.stream().map(Ho::getId).toList();
            Map<Long, KhoanPhaiThu> daCoLo = db.doc(BangDb.KHOAN_PHAI_THU, () -> phaiThuRepo.findByKyThuIdAndHoIdIn(kyId, hoIds)).stream()
                    .collect(Collectors.toMap(p -> p.getHo().getId(), Function.identity()));
            KyThu kyRef = entityManager.getReference(KyThu.class, kyId);

            for (Ho ho : dsHo) {
                KhoanPhaiThu p = daCoLo.get(ho.getId());
                if (p != null && p.isDaLap()) {
                    giuNguyen++;
                    continue;
                }
                if (p == null) p = new KhoanPhaiThu(kyRef, ho);
                if (tinhMotHo(p, cachTinh, donGia, ho.getCanHo())) lapMoi++;
                else chuaLapDuoc++;
                KhoanPhaiThu pLuu = p;
                db.ghi(BangDb.KHOAN_PHAI_THU, () -> phaiThuRepo.save(pLuu));
            }
            db.ghi(BangDb.KHOAN_PHAI_THU, phaiThuRepo::flush);
            entityManager.clear();
        } while (lo.hasNext());

        KyThu kyKetQua = db.doc(BangDb.KY_THU, () -> kyThuRepo.findById(kyId)).orElse(ky);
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
        p.daLap(dienTich, SoTien.lamTron(dienTich.multiply(donGia)));
        return true;
    }
}
