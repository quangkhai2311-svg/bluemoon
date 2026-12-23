package vn.edu.hust.bluemoon.taikhoan.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;

public interface VaiTroRepository extends JpaRepository<VaiTroEntity, Long> {

    @TraLoi(VaiTroTheoMa.class)
    Optional<VaiTroEntity> findByMaVaiTroIgnoreCase(String maVaiTro);

    @TraLoi(MaVaiTroDaCo.class)
    boolean existsByMaVaiTroIgnoreCase(String maVaiTro);

    @TraLoi(MoiVaiTro.class)
    List<VaiTroEntity> findByOrderByMaVaiTroAsc();
}
