package vn.edu.hust.bluemoon.thuphi;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KhoanThuRepository extends JpaRepository<KhoanThu, Long> {

    boolean existsByMaKhoanThuIgnoreCase(String maKhoanThu);

    List<KhoanThu> findAllByOrderByLoaiAscMaKhoanThuAsc();
}
