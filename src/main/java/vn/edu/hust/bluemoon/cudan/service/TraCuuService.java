package vn.edu.hust.bluemoon.cudan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.NhanTungDong;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto;
import vn.edu.hust.bluemoon.cudan.entity.LoaiCuTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.TraCuuNhanKhau;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.TraCuuNhanKhauSauId;

/**
 * US-007: tra cứu nhân khẩu theo hộ, căn hộ, họ tên, loại cư trú hôm nay bằng CQRS DTO Projection.
 * Là nguồn logic duy nhất cho cả REST API, xuất Excel lẫn kiểm thử.
 */
@Service
@Transactional(readOnly = true)
@YeuCauQuyen(doc = {NhanKhau.class, TamTruTamVang.class})
public class TraCuuService {

    private final DbGateway db;
    private final QuyenXemCccd quyenXemCccd;
    private final Clock clock;

    public TraCuuService(DbGateway db, QuyenXemCccd quyenXemCccd, Clock clock) {
        this.db = db;
        this.quyenXemCccd = quyenXemCccd;
        this.clock = clock;
    }

    /** AC1: hiện đúng các nhân khẩu khớp mọi tiêu chí đã nhập (có phân trang). AC3: không ai khớp thì rỗng. */
    public List<TraCuuNhanKhauDto> traCuu(String maHo, String maCanHo, String hoTen, LoaiCuTru loai, int page, int size) {
        return theoQuyen(db.hoi(new TraCuuNhanKhau(trangThai(loai), maHo, maCanHo, hoTen, LocalDate.now(clock), loaiLoc(loai),
                PhanTrang.tao(page, size))));
    }

    /** Duyệt hết theo lô trong một snapshot, để tệp xuất không lẫn dữ liệu trước và sau khi có người sửa. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public <E extends Exception> void duyet(String maHo, String maCanHo, String hoTen, LoaiCuTru loai,
                                            NhanTungDong<TraCuuNhanKhauDto, E> nhanTungDong) throws E {
        LocalDate homNay = LocalDate.now(clock);
        Long sauId = null;
        while (true) {
            var motLo = theoQuyen(db.hoi(new TraCuuNhanKhauSauId(trangThai(loai), maHo, maCanHo, hoTen, homNay, loaiLoc(loai), sauId,
                    PhanTrang.tao(0, PhanTrang.KICH_THUOC_LO))));
            for (var dongDuLieu : motLo) nhanTungDong.nhan(dongDuLieu);
            if (motLo.size() < PhanTrang.KICH_THUOC_LO) return;
            sauId = motLo.getLast().id();
        }
    }

    private static TrangThaiCuTru trangThai(LoaiCuTru loai) {
        return loai == LoaiCuTru.DA_CHUYEN_DI ? TrangThaiCuTru.DA_CHUYEN_DI : TrangThaiCuTru.DANG_O;
    }

    /** Null là mọi loại cư trú. Đã chuyển đi là trạng thái của người, không phải một loại cư trú. */
    private static String loaiLoc(LoaiCuTru loai) {
        return loai == null || loai == LoaiCuTru.DA_CHUYEN_DI ? null : loai.name();
    }

    /** Người không có quyền xem số CCCD thì nhận danh sách đã ẩn cột đó. */
    private List<TraCuuNhanKhauDto> theoQuyen(List<TraCuuNhanKhauDto> ds) {
        return quyenXemCccd.duocXem() ? ds : ds.stream().map(TraCuuNhanKhauDto::anCccd).toList();
    }
}
