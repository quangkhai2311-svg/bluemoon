package vn.edu.hust.bluemoon.thuphi;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LanNopRepository extends JpaRepository<LanNop, Long> {

    Optional<LanNop> findByMaPhien(String maPhien);

    List<LanNop> findTop200ByOrderByThoiDiemDescIdDesc();

    @Query("select l from LanNop l where l.khoanPhaiThu.ho.id = :hoId order by l.thoiDiem desc, l.id desc")
    List<LanNop> cuaHo(Long hoId);

    List<LanNop> findByKhoanPhaiThuIdOrderByThoiDiemDescIdDesc(Long khoanPhaiThuId);

    long countByKhoanPhaiThuId(Long khoanPhaiThuId);
}
