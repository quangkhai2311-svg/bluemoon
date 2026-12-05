package vn.edu.hust.bluemoon.cudan;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface HoRepository extends JpaRepository<Ho, Long> {

    boolean existsByMaHoIgnoreCase(String maHo);

    boolean existsByCanHoId(Long canHoId);

    List<Ho> findAllByOrderByMaHoAsc();

    /** US-003: tìm theo mã hộ, mã căn hộ hoặc tên người đại diện; mau là chuỗi LIKE đã thoát ký tự đặc biệt. */
    @Query("""
            select h from Ho h join fetch h.canHo c
            where lower(h.maHo) like :mau escape '!'
               or lower(c.maCanHo) like :mau escape '!'
               or lower(h.nguoiDaiDien) like :mau escape '!'
            order by h.maHo""")
    List<Ho> timKiem(String mau);
}
