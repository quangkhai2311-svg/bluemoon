package vn.edu.hust.bluemoon.cudan.gateway;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;

@Component
public class NhanKhauGateway {
    private final DbGateway db;
    private final NhanKhauRepository repo;

    public NhanKhauGateway(DbGateway db, NhanKhauRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public long countByTrangThaiHeThong(TrangThaiCuTru trangThai) {
        return db.docHeThong(NhanKhau.class, () -> repo.countByTrangThai(trangThai));
    }

    public boolean existsByMaNhanKhauIgnoreCase(String maNhanKhau) {
        return db.doc(NhanKhau.class, () -> repo.existsByMaNhanKhauIgnoreCase(maNhanKhau));
    }

    public List<NhanKhau> findByHoIdAndTrangThaiOrderByMaNhanKhauAsc(Long hoId, TrangThaiCuTru trangThai) {
        return db.doc(NhanKhau.class, () -> repo.findByHoIdAndTrangThaiOrderByMaNhanKhauAsc(hoId, trangThai));
    }

    /** Tìm ID không khóa rồi khóa theo khóa chính: lower() không dùng được chỉ mục, khóa trực tiếp sẽ đụng cả bảng. */
    public Optional<NhanKhau> khoaTheoMa(String maNhanKhau) {
        return db.ghi(NhanKhau.class, () -> repo.timIdTheoMa(maNhanKhau))
                .flatMap(id -> db.khoaDeGhi(NhanKhau.class, id));
    }

    public NhanKhau save(NhanKhau dong) {
        return db.ghi(NhanKhau.class, () -> repo.save(dong));
    }

    public List<TraCuuNhanKhauDto> traCuuDto(TrangThaiCuTru trangThai, String maHo, String maCanHo,
                                              String hoTen, LocalDate homNay, String loaiLoc,
                                              boolean theoId, Long sauId, Pageable pageable) {
        return db.doc(NhanKhau.class, () -> theoId
                ? repo.traCuuDtoKeyset(trangThai, maHo, maCanHo, hoTen, homNay, loaiLoc, sauId, pageable)
                : repo.traCuuDto(trangThai, maHo, maCanHo, hoTen, homNay, loaiLoc, pageable));
    }
}
