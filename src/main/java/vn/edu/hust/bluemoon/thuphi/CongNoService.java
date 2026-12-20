package vn.edu.hust.bluemoon.thuphi;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;

/** US-014: lọc hộ còn thiếu theo kỳ (tháng) bằng CQRS DTO Projection, là nguồn duy nhất cho cả API lẫn kiểm thử. */
@Service
@Transactional(readOnly = true)
@PreAuthorize("@quyen.choPhep('khoan_phai_thu:r', 'ky_thu:r')")
public class CongNoService {

    private final KhoanPhaiThuRepository phaiThuRepo;
    private final KyThuRepository kyThuRepo;
    private final DbGateway db;

    public CongNoService(KhoanPhaiThuRepository phaiThuRepo, KyThuRepository kyThuRepo, DbGateway db) {
        this.phaiThuRepo = phaiThuRepo;
        this.kyThuRepo = kyThuRepo;
        this.db = db;
    }

    /**
     * AC1: hộ mới nộp một phần hiện với số còn thiếu = phải thu − đã thu.
     * AC2: hộ đã nộp đủ không hiện. AC3: không hộ nào thiếu thì danh sách rỗng.
     */
    public KetQuaCongNo locConThieu(int thang, int nam, Long khoanThuId) {
        new KiemTra()
                .neu(thang < 1 || thang > 12, "thang", "Tháng phải từ 1 đến 12")
                .neu(nam < 2000 || nam > 2100, "nam", "Năm không hợp lệ")
                .nemNeuCoLoi();
        List<PhaiThuDto> ds = db.doc(BangDb.KHOAN_PHAI_THU, () -> phaiThuRepo.conThieuDto(nam, thang, khoanThuId));
        BigDecimal tong = ds.stream().map(PhaiThuDto::soConThieu).reduce(BigDecimal.ZERO, BigDecimal::add);
        long soHo = ds.stream().map(PhaiThuDto::hoId).distinct().count();
        boolean coKy = db.doc(BangDb.KY_THU, () -> kyThuRepo.coKy(nam, thang, khoanThuId));
        long chuaLap = db.doc(BangDb.KHOAN_PHAI_THU, () -> phaiThuRepo.demChuaLapDuoc(nam, thang, khoanThuId));
        return new KetQuaCongNo(thang, nam, ds, tong, soHo, coKy, chuaLap);
    }

    /** coKy = false: tháng này chưa lập kỳ thu nào (khác với "đã lập và mọi hộ đã nộp đủ"). */
    public record KetQuaCongNo(int thang, int nam, List<PhaiThuDto> ds, BigDecimal tongConThieu,
                               long soHo, boolean coKy, long soChuaLapDuoc) {
    }
}
