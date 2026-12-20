package vn.edu.hust.bluemoon.thuphi;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DotDongGopRepository extends JpaRepository<DotDongGop, Long> {

    @EntityGraph(attributePaths = "khoanThu")
    @Override
    Optional<DotDongGop> findById(Long id);

    @EntityGraph(attributePaths = "khoanThu")
    List<DotDongGop> findByKhoanThuIdOrderByNgayBatDauDescIdDesc(Long khoanThuId);

    @EntityGraph(attributePaths = "khoanThu")
    @Query("select d from DotDongGop d where :ngay between d.ngayBatDau and d.ngayKetThuc order by d.ngayBatDau desc, d.id desc")
    List<DotDongGop> dangMo(LocalDate ngay);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DotDongGop d where d.id = :id")
    Optional<DotDongGop> khoaDeGhi(Long id);
}
