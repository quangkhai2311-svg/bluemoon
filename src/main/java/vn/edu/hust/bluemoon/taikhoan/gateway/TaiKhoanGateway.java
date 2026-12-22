package vn.edu.hust.bluemoon.taikhoan.gateway;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;

@Component
public class TaiKhoanGateway {
    private final DbGateway db;
    private final TaiKhoanRepository repo;

    public TaiKhoanGateway(DbGateway db, TaiKhoanRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public long count() {
        return db.doc(TaiKhoan.class, () -> repo.count());
    }

    public long countHeThong() {
        return db.docHeThong(TaiKhoan.class, () -> repo.count());
    }

    public List<TaiKhoanDto> dsDto(Pageable pageable) {
        return db.doc(TaiKhoan.class, () -> repo.dsDto(pageable));
    }

    public boolean existsByTenDangNhapIgnoreCase(String tenDangNhap) {
        return db.doc(TaiKhoan.class, () -> repo.existsByTenDangNhapIgnoreCase(tenDangNhap));
    }

    public Optional<TaiKhoan> findByTenDangNhapIgnoreCaseHeThong(String tenDangNhap) {
        return db.docHeThong(TaiKhoan.class, () -> repo.findByTenDangNhapIgnoreCase(tenDangNhap));
    }

    public Optional<TaiKhoan> khoaTheoTenDangNhap(String tenDangNhap) {
        return db.ghiCaNhan(tenDangNhap, () -> repo.timIdTheoTenDangNhap(tenDangNhap).flatMap(repo::khoaTheoId));
    }

    public Optional<TaiKhoanDto> layDtoTheoTenDangNhap(String tenDangNhap) {
        return db.docCaNhan(tenDangNhap, () -> repo.layDtoTheoTenDangNhap(tenDangNhap));
    }

    public TaiKhoan save(TaiKhoan dong) {
        return db.ghi(TaiKhoan.class, () -> repo.save(dong));
    }
}
