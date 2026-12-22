package vn.edu.hust.bluemoon.thuphi.repo;


import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;

public interface KhoanThuRepository extends JpaRepository<KhoanThu, Long> {

    boolean existsByMaKhoanThuIgnoreCase(String maKhoanThu);

    @EntityGraph(attributePaths = "bangGia")
    List<KhoanThu> findAllByOrderByLoaiAscMaKhoanThuAsc();

}
