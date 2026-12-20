package vn.edu.hust.bluemoon.cudan;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;

/**
 * US-007: tra cứu nhân khẩu theo hộ, căn hộ, họ tên, loại cư trú hôm nay bằng CQRS DTO Projection.
 * Là nguồn logic duy nhất cho cả REST API, xuất Excel lẫn kiểm thử.
 */
@Service
@Transactional(readOnly = true)
@PreAuthorize("@quyen.choPhep('nhan_khau:r', 'tam_tru_tam_vang:r')")
public class TraCuuService {

    /** Các cột hiển thị và xuất file, theo đúng thứ tự. */
    public static final List<String> COT = List.of("Mã nhân khẩu", "Họ tên", "Ngày sinh", "Giới tính", "Quan hệ với chủ hộ",
            "Mã hộ", "Căn hộ", "Loại cư trú", "Thời hạn", "Nơi thường trú / nơi đến");

    private final NhanKhauRepository nhanKhauRepo;
    private final DbGateway db;
    private final Clock clock;

    public TraCuuService(NhanKhauRepository nhanKhauRepo, DbGateway db, Clock clock) {
        this.nhanKhauRepo = nhanKhauRepo;
        this.db = db;
        this.clock = clock;
    }

    /** AC1: hiện đúng các nhân khẩu khớp mọi tiêu chí đã nhập (có phân trang). AC3: không ai khớp thì rỗng. */
    public List<TraCuuNhanKhauDto> traCuu(String maHo, String maCanHo, String hoTen, LoaiCuTru loai, int page, int size) {
        LocalDate homNay = LocalDate.now(clock);
        boolean daChuyenDi = loai == LoaiCuTru.DA_CHUYEN_DI;
        TrangThaiCuTru trangThai = daChuyenDi ? TrangThaiCuTru.DA_CHUYEN_DI : TrangThaiCuTru.DANG_O;
        String loaiLoc = (loai == null || daChuyenDi) ? null : loai.name();
        var pr = PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 200));
        return db.doc(BangDb.NHAN_KHAU, () -> nhanKhauRepo.traCuuDto(
                trangThai, KiemTra.mauChua(maHo), KiemTra.mauChua(maCanHo), KiemTra.mauChua(hoTen),
                homNay, loaiLoc, pr));
    }
}
