package vn.edu.hust.bluemoon.thuphi.service;


import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KyThuRepository;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;

/** US-014: lọc hộ còn thiếu theo kỳ (tháng) bằng CQRS DTO Projection, là nguồn duy nhất cho cả API lẫn kiểm thử. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
@YeuCauQuyen(doc = {KhoanPhaiThu.class, KyThu.class})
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
        return locConThieu(thang, nam, khoanThuId, null);
    }

    public KetQuaCongNo locConThieu(int thang, int nam, Long khoanThuId, Pageable pageable) {
        new KiemTra()
                .neu(thang < 1 || thang > 12, "thang", "Tháng phải từ 1 đến 12")
                .neu(nam < 2000 || nam > 2100, "nam", "Năm không hợp lệ")
                .nemNeuCoLoi();
        List<PhaiThuDto> ds;
        BigDecimal tong;
        long soHo;
        boolean coTrangSau = false;
        if (pageable == null) {
            ds = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.conThieuDto(nam, thang, khoanThuId));
            tong = ds.stream().map(PhaiThuDto::soConThieu).reduce(BigDecimal.ZERO, BigDecimal::add);
            soHo = ds.stream().map(PhaiThuDto::hoId).distinct().count();
        } else {
            Slice<PhaiThuDto> slice = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.conThieuDto(nam, thang, khoanThuId, pageable));
            ds = slice.getContent();
            coTrangSau = slice.hasNext();
            if (pageable.getPageNumber() == 0 && !coTrangSau) {
                tong = ds.stream().map(PhaiThuDto::soConThieu).reduce(BigDecimal.ZERO, BigDecimal::add);
                soHo = ds.stream().map(PhaiThuDto::hoId).distinct().count();
            } else {
                var tongHop = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.tongHopConThieu(nam, thang, khoanThuId));
                soHo = tongHop.soHo();
                tong = tongHop.tongConThieu() == null ? BigDecimal.ZERO : tongHop.tongConThieu();
            }
        }
        boolean coKy = db.doc(KyThu.class, () -> kyThuRepo.coKy(nam, thang, khoanThuId));
        long chuaLap = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.demChuaLapDuoc(nam, thang, khoanThuId));
        return new KetQuaCongNo(thang, nam, ds, tong, soHo, coKy, chuaLap, coTrangSau);
    }

    /** coKy = false: tháng này chưa lập kỳ thu nào (khác với "đã lập và mọi hộ đã nộp đủ"). */
    public record KetQuaCongNo(int thang, int nam, List<PhaiThuDto> ds, BigDecimal tongConThieu,
                               long soHo, boolean coKy, long soChuaLapDuoc, boolean coTrangSau) {
    }
}
