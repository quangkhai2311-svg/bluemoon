package vn.edu.hust.bluemoon.taikhoan.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;

public interface TaiKhoanRepository extends JpaRepository<TaiKhoan, Long> {

    @TraLoi(TaiKhoanTheoTen.class)
    Optional<TaiKhoan> findByTenDangNhapIgnoreCase(String tenDangNhap);

    @TraLoi(TenDangNhapDaCo.class)
    boolean existsByTenDangNhapIgnoreCase(String tenDangNhap);

    @Query("""
            select new vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto(
                t.id, t.tenDangNhap, t.hoTen, t.maVaiTro, coalesce(v.tenVaiTro, t.maVaiTro), t.hoatDong, t.soDienThoai)
            from TaiKhoan t left join VaiTroEntity v on v.maVaiTro = t.maVaiTro
            order by t.tenDangNhap""")
    @TraLoi(DanhSachTaiKhoan.class)
    List<TaiKhoanDto> dsDto(Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto(
                t.id, t.tenDangNhap, t.hoTen, t.maVaiTro, coalesce(v.tenVaiTro, t.maVaiTro), t.hoatDong, t.soDienThoai)
            from TaiKhoan t left join VaiTroEntity v on v.maVaiTro = t.maVaiTro
            where lower(t.tenDangNhap) = lower(:tenDangNhap)""")
    @TraLoi(ThongTinTaiKhoan.class)
    Optional<TaiKhoanDto> layDtoTheoTenDangNhap(String tenDangNhap);
    @Query("select t.id from TaiKhoan t where lower(t.tenDangNhap) = lower(:tenDangNhap)")
    @TraLoi(IdTaiKhoan.class)
    List<Long> timIdTheoTenDangNhap(String tenDangNhap);

    @TraLoi(SoTaiKhoan.class)
    @Override
    long count();
}
