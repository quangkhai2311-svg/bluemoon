package vn.edu.hust.bluemoon.taikhoan.repo;


import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;

public interface TaiKhoanRepository extends JpaRepository<TaiKhoan, Long> {

    Optional<TaiKhoan> findByTenDangNhapIgnoreCase(String tenDangNhap);

    boolean existsByTenDangNhapIgnoreCase(String tenDangNhap);

    List<TaiKhoan> findAllByOrderByTenDangNhapAsc();

    Page<TaiKhoan> findByOrderByTenDangNhapAsc(Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto(
                t.id, t.tenDangNhap, t.hoTen, t.maVaiTro, coalesce(v.tenVaiTro, t.maVaiTro), t.hoatDong, t.soDienThoai)
            from TaiKhoan t left join VaiTroEntity v on v.maVaiTro = t.maVaiTro
            order by t.tenDangNhap""")
    List<TaiKhoanDto> dsDto(Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto(
                t.id, t.tenDangNhap, t.hoTen, t.maVaiTro, coalesce(v.tenVaiTro, t.maVaiTro), t.hoatDong, t.soDienThoai)
            from TaiKhoan t left join VaiTroEntity v on v.maVaiTro = t.maVaiTro
            where lower(t.tenDangNhap) = lower(:tenDangNhap)""")
    Optional<TaiKhoanDto> layDtoTheoTenDangNhap(String tenDangNhap);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TaiKhoan t where t.id = :id")
    Optional<TaiKhoan> khoaDeGhi(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TaiKhoan t where lower(t.tenDangNhap) = lower(:tenDangNhap)")
    Optional<TaiKhoan> khoaTheoTenDangNhap(String tenDangNhap);
}
