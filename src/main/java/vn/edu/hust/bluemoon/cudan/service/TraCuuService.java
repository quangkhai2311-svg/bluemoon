package vn.edu.hust.bluemoon.cudan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NhanDong;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto;
import vn.edu.hust.bluemoon.cudan.entity.LoaiCuTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;

/**
 * US-007: tra cứu nhân khẩu theo hộ, căn hộ, họ tên, loại cư trú hôm nay bằng CQRS DTO Projection.
 * Là nguồn logic duy nhất cho cả REST API, xuất Excel lẫn kiểm thử.
 */
@Service
@Transactional(readOnly = true)
@YeuCauQuyen(doc = {NhanKhau.class, TamTruTamVang.class})
public class TraCuuService {

    private final NhanKhauRepository nhanKhauRepo;
    private final DbGateway db;
    private final QuyenXemCccd quyenXemCccd;
    private final Clock clock;

    public TraCuuService(NhanKhauRepository nhanKhauRepo, DbGateway db, QuyenXemCccd quyenXemCccd, Clock clock) {
        this.nhanKhauRepo = nhanKhauRepo;
        this.db = db;
        this.quyenXemCccd = quyenXemCccd;
        this.clock = clock;
    }

    /** AC1: hiện đúng các nhân khẩu khớp mọi tiêu chí đã nhập (có phân trang). AC3: không ai khớp thì rỗng. */
    public List<TraCuuNhanKhauDto> traCuu(String maHo, String maCanHo, String hoTen, LoaiCuTru loai, int page, int size) {
        return tim(maHo, maCanHo, hoTen, loai, page, size, false, null);
    }

    public List<TraCuuNhanKhauDto> traCuuKeyset(String maHo, String maCanHo, String hoTen, LoaiCuTru loai,
                                                Long sauId, int size) {
        return tim(maHo, maCanHo, hoTen, loai, 0, size, true, sauId);
    }

    /** Duyệt hết theo lô trong một snapshot, để tệp xuất không lẫn dữ liệu trước và sau khi có người sửa. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public <E extends Exception> void duyet(String maHo, String maCanHo, String hoTen, LoaiCuTru loai,
                                            NhanDong<TraCuuNhanKhauDto, E> nhanDong) throws E {
        Long sauId = null;
        while (true) {
            var lo = traCuuKeyset(maHo, maCanHo, hoTen, loai, sauId, PhanTrang.KICH_THUOC_LO);
            for (var dong : lo) nhanDong.nhan(dong);
            if (lo.size() < PhanTrang.KICH_THUOC_LO) return;
            sauId = lo.getLast().id();
        }
    }

    private List<TraCuuNhanKhauDto> tim(String maHo, String maCanHo, String hoTen, LoaiCuTru loai,
                                        int page, int size, boolean theoId, Long sauId) {
        LocalDate homNay = LocalDate.now(clock);
        boolean daChuyenDi = loai == LoaiCuTru.DA_CHUYEN_DI;
        TrangThaiCuTru trangThai = daChuyenDi ? TrangThaiCuTru.DA_CHUYEN_DI : TrangThaiCuTru.DANG_O;
        String loaiLoc = (loai == null || daChuyenDi) ? null : loai.name();
        String mauHo = KiemTra.mauChua(maHo);
        String mauCanHo = KiemTra.mauChua(maCanHo);
        String mauTen = KiemTra.mauChua(hoTen);
        var trang = PhanTrang.tao(page, size);
        List<TraCuuNhanKhauDto> ds = db.doc(NhanKhau.class, () -> theoId
                ? nhanKhauRepo.traCuuDtoKeyset(trangThai, mauHo, mauCanHo, mauTen, homNay, loaiLoc, sauId, trang)
                : nhanKhauRepo.traCuuDto(trangThai, mauHo, mauCanHo, mauTen, homNay, loaiLoc, trang));
        return quyenXemCccd.duoc() ? ds : ds.stream().map(TraCuuNhanKhauDto::anCccd).toList();
    }
}
