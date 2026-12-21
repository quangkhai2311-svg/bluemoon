package vn.edu.hust.bluemoon.cudan.service;


import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto;
import vn.edu.hust.bluemoon.cudan.entity.LoaiCuTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;

/**
 * US-007: tra cứu nhân khẩu theo hộ, căn hộ, họ tên, loại cư trú hôm nay bằng CQRS DTO Projection.
 * Là nguồn logic duy nhất cho cả REST API, xuất Excel lẫn kiểm thử.
 */
@Service
@Transactional(readOnly = true)
@YeuCauQuyen(doc = {NhanKhau.class, TamTruTamVang.class})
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
        var pr = PhanTrang.tao(page, size);
        return db.doc(NhanKhau.class, () -> nhanKhauRepo.traCuuDto(
                trangThai, KiemTra.mauChua(maHo), KiemTra.mauChua(maCanHo), KiemTra.mauChua(hoTen),
                homNay, loaiLoc, pr));
    }

    /** Keyset Pagination (n.id > sauId, OFFSET 0) phục vụ xuất Excel streaming O(1) RAM. */
    public List<TraCuuNhanKhauDto> traCuuKeyset(String maHo, String maCanHo, String hoTen, LoaiCuTru loai, Long sauId, int size) {
        LocalDate homNay = LocalDate.now(clock);
        boolean daChuyenDi = loai == LoaiCuTru.DA_CHUYEN_DI;
        TrangThaiCuTru trangThai = daChuyenDi ? TrangThaiCuTru.DA_CHUYEN_DI : TrangThaiCuTru.DANG_O;
        String loaiLoc = (loai == null || daChuyenDi) ? null : loai.name();
        var pr = PhanTrang.tao(0, size);
        return db.doc(NhanKhau.class, () -> nhanKhauRepo.traCuuDtoKeyset(
                trangThai, KiemTra.mauChua(maHo), KiemTra.mauChua(maCanHo), KiemTra.mauChua(hoTen),
                homNay, loaiLoc, sauId, pr));
    }
}
