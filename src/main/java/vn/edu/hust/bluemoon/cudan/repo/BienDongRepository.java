package vn.edu.hust.bluemoon.cudan.repo;


import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;

public interface BienDongRepository extends JpaRepository<BienDong, Long> {

    @EntityGraph(attributePaths = {"nhanKhau", "ho"})
    List<BienDong> findByHoIdOrderByNgayHieuLucDescIdDesc(Long hoId);

    Optional<BienDong> findFirstByNhanKhauIdOrderByNgayHieuLucDescIdDesc(Long nhanKhauId);
}
