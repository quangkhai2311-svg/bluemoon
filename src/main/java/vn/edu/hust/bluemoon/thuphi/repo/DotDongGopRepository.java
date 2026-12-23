package vn.edu.hust.bluemoon.thuphi.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;

public interface DotDongGopRepository extends JpaRepository<DotDongGop, Long> {

    @EntityGraph(attributePaths = "khoanThu")
    @Override
    Optional<DotDongGop> findById(Long id);

    @EntityGraph(attributePaths = "khoanThu")
    @TraLoi(DotCuaKhoanThu.class)
    List<DotDongGop> findByKhoanThuIdOrderByNgayBatDauDescIdDesc(Long khoanThuId);

    @EntityGraph(attributePaths = "khoanThu")
    @Query("select d from DotDongGop d where :ngay between d.ngayBatDau and d.ngayKetThuc order by d.ngayBatDau desc, d.id desc")
    @TraLoi(DotDangMo.class)
    List<DotDongGop> dangMo(LocalDate ngay);
}
