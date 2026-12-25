package vn.edu.hust.bluemoon.cudan.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;

public interface BienDongRepository extends JpaRepository<BienDong, Long> {

    @EntityGraph(attributePaths = {"nhanKhau", "ho"})
    @TraLoi(LichSuBienDong.class)
    List<BienDong> findByHoIdOrderByNgayHieuLucDescIdDesc(Long hoId);

    @TraLoi(BienDongGanNhat.class)
    Optional<BienDong> findFirstByNhanKhauIdOrderByNgayHieuLucDescIdDesc(Long nhanKhauId);

    @TraLoi(BienDongDauTien.class)
    Optional<BienDong> findFirstByNhanKhauIdOrderByNgayHieuLucAscIdAsc(Long nhanKhauId);
}
