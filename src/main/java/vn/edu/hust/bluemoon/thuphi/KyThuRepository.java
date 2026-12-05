package vn.edu.hust.bluemoon.thuphi;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KyThuRepository extends JpaRepository<KyThu, Long> {

    Optional<KyThu> findByKhoanThuIdAndNamAndThang(Long khoanThuId, int nam, int thang);

    List<KyThu> findByKhoanThuIdOrderByNamDescThangDesc(Long khoanThuId);
}
