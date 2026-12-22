package vn.edu.hust.bluemoon.thuphi.repo;


import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;

public interface KhoanThuRepository extends JpaRepository<KhoanThu, Long> {

    boolean existsByMaKhoanThuIgnoreCase(String maKhoanThu);

    @EntityGraph(attributePaths = "bangGia")
    List<KhoanThu> findAllByOrderByLoaiAscMaKhoanThuAsc();

    List<KhoanThu> findByLoaiOrderByMaKhoanThuAsc(LoaiKhoanThu loai);
}
