package vn.edu.hust.bluemoon.thuphi;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DotDongGopRepository extends JpaRepository<DotDongGop, Long> {

    List<DotDongGop> findByKhoanThuIdOrderByNgayBatDauDescIdDesc(Long khoanThuId);
}
