package vn.edu.hust.bluemoon.taikhoan.repo;


import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;

public interface VaiTroRepository extends JpaRepository<VaiTroEntity, Long> {

    Optional<VaiTroEntity> findByMaVaiTroIgnoreCase(String maVaiTro);

    boolean existsByMaVaiTroIgnoreCase(String maVaiTro);

    List<VaiTroEntity> findByOrderByMaVaiTroAsc();
}
