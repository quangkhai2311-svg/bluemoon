package vn.edu.hust.bluemoon.cudan;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface HoRepository extends JpaRepository<Ho, Long> {

    boolean existsByMaHoIgnoreCase(String maHo);

    boolean existsByCanHoId(Long canHoId);

    @EntityGraph(attributePaths = "canHo")
    @Override
    Optional<Ho> findById(Long id);

    @EntityGraph(attributePaths = "canHo")
    List<Ho> findAllByOrderByMaHoAsc();

    @EntityGraph(attributePaths = "canHo")
    Page<Ho> findByOrderByMaHoAsc(Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.HoDto(h.id, h.maHo, c.id, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai, h.ngayLap, h.phienBan)
            from Ho h join h.canHo c order by h.maHo""")
    List<HoDto> dsDto(Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.HoDto(h.id, h.maHo, c.id, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai, h.ngayLap, h.phienBan)
            from Ho h join h.canHo c
            where lower(h.maHo) like :mau escape '!'
               or lower(c.maCanHo) like :mau escape '!'
               or lower(h.nguoiDaiDien) like :mau escape '!'
            order by h.maHo""")
    List<HoDto> timKiemDto(String mau, Pageable pageable);

    @EntityGraph(attributePaths = "canHo")
    @Query("""
            select h from Ho h join h.canHo c
            where lower(h.maHo) like :mau escape '!'
               or lower(c.maCanHo) like :mau escape '!'
               or lower(h.nguoiDaiDien) like :mau escape '!'
            order by h.maHo""")
    Page<Ho> timKiemTrang(String mau, Pageable pageable);

    @EntityGraph(attributePaths = "canHo")
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Ho h where h.id = :id")
    Optional<Ho> khoaDeGhi(Long id);

    /** US-003: tìm theo mã hộ, mã căn hộ hoặc tên người đại diện; mau là chuỗi LIKE đã thoát ký tự đặc biệt. */
    @Query("""
            select h from Ho h join fetch h.canHo c
            where lower(h.maHo) like :mau escape '!'
               or lower(c.maCanHo) like :mau escape '!'
               or lower(h.nguoiDaiDien) like :mau escape '!'
            order by h.maHo""")
    List<Ho> timKiem(String mau);
}
