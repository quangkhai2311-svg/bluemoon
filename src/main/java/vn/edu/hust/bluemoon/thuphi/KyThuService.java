package vn.edu.hust.bluemoon.thuphi;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
    private final Clock clock;

    public KyThuService(KyThuRepository kyThuRepo, KhoanPhaiThuRepository phaiThuRepo,
                        KhoanThuService khoanThuService, HoRepository hoRepo, Clock clock) {
        this.kyThuRepo = kyThuRepo;
        this.phaiThuRepo = phaiThuRepo;
        this.khoanThuService = khoanThuService;
        this.hoRepo = hoRepo;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public KyThu lay(Long id) {
        return kyThuRepo.findById(id).orElseThrow(() -> new KhongTimThayException("Không tìm thấy kỳ thu"));
    }

    @Transactional(readOnly = true)
    public List<KyThu> dsKy(Long khoanThuId) {
        return kyThuRepo.findByKhoanThuIdOrderByNamDescThangDesc(khoanThuId);
    }

    @Transactional(readOnly = true)
    public List<KhoanPhaiThu> dsPhaiThu(Long kyThuId) {
        return phaiThuRepo.findByKyThuIdOrderByHoMaHoAsc(kyThuId);
    }

    @Transactional(readOnly = true)
    public List<KhoanPhaiThu> phaiThuCuaHo(Long hoId) {
        return phaiThuRepo.cuaHo(hoId);
    }

    @Transactional(readOnly = true)
    public KhoanPhaiThu layPhaiThu(Long id) {
        return phaiThuRepo.findById(id).orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản phải thu"));
    }

    public KetQuaLapKy lapKy(Long khoanThuId, KyThuForm f, String nguoiLap) {
        KhoanThu k = khoanThuService.lay(khoanThuId);
        LocalDate hanNop = NgayThang.doc(f.getHanNop());
        KiemTra kt = new KiemTra()
                .neu(!k.isBatBuoc(), "thang", "Khoản tự nguyện không lập kỳ; hãy mở đợt đóng góp")
                .batBuoc("thang", f.getThang(), "tháng")
                .batBuoc("nam", f.getNam(), "năm");
        if (!kt.coLoi("thang")) kt.neu(f.getThang() < 1 || f.getThang() > 12, "thang", "Tháng phải từ 1 đến 12");
        if (!kt.coLoi("nam")) kt.neu(f.getNam() < 2000 || f.getNam() > 2100, "nam", "Năm không hợp lệ");
        kt.neu(KiemTra.chuanHoa(f.getHanNop()) != null && hanNop == null, "hanNop", "Ngày không tồn tại");
        kt.nemNeuCoLoi();

        var daCo = kyThuRepo.findByKhoanThuIdAndNamAndThang(k.getId(), f.getNam(), f.getThang());
        if (daCo.isPresent()) return tinh(daCo.get(), false);
        KyThu ky = kyThuRepo.save(new KyThu(k, f.getNam(), f.getThang(), hanNop, nguoiLap, LocalDateTime.now(clock)));
        return tinh(ky, true);
    }

    /** Bổ sung hộ mới vào kỳ, tính lại các hộ trước đó chưa lập được; hộ đã lập giữ nguyên. */
    public KetQuaLapKy lapLai(Long kyThuId) {
        return tinh(lay(kyThuId), false);
    }

    private KetQuaLapKy tinh(KyThu ky, boolean kyMoi) {
        Map<Long, KhoanPhaiThu> daCo = phaiThuRepo.findByKyThuIdOrderByHoMaHoAsc(ky.getId()).stream()
                .collect(Collectors.toMap(p -> p.getHo().getId(), Function.identity()));
        int lapMoi = 0, chuaLapDuoc = 0, giuNguyen = 0;
        for (Ho ho : hoRepo.findAllByOrderByMaHoAsc()) {
            KhoanPhaiThu p = daCo.get(ho.getId());
            if (p != null && p.isDaLap()) {
                giuNguyen++;
                continue;
            }
            if (p == null) p = new KhoanPhaiThu(ky, ho);
            if (tinhMotHo(p, ky, ho.getCanHo())) lapMoi++;
            else chuaLapDuoc++;
            phaiThuRepo.save(p);
        }
        return new KetQuaLapKy(ky, kyMoi, lapMoi, chuaLapDuoc, giuNguyen);
    }

    /** AC1: số phải thu = diện tích × đơn giá (làm tròn đến đồng). AC3: thiếu diện tích thì đánh dấu, không ghi 0 đ. */
    private static boolean tinhMotHo(KhoanPhaiThu p, KyThu ky, CanHo canHo) {
        if (ky.getCachTinh() == CachTinh.THEO_HO) {
            p.daLap(null, SoTien.lamTron(ky.getDonGia()));
            return true;
        }
        BigDecimal dienTich = canHo == null ? null : canHo.getDienTich();
        if (dienTich == null || dienTich.signum() <= 0) {
            p.chuaLapDuoc("Căn hộ " + (canHo == null ? "" : canHo.getMaCanHo() + " ") + "chưa có diện tích");
            return false;
        }
        p.daLap(dienTich, SoTien.lamTron(dienTich.multiply(ky.getDonGia())));
        return true;
    }
}
