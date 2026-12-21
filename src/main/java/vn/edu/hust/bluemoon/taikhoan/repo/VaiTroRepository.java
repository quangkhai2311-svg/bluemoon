package vn.edu.hust.bluemoon.taikhoan.repo;


import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;

public interface VaiTroRepository extends JpaRepository<VaiTroEntity, Long> {

    Optional<VaiTroEntity> findByMaVaiTroIgnoreCase(String maVaiTro);

    boolean existsByMaVaiTroIgnoreCase(String maVaiTro);

    List<VaiTroEntity> findByOrderByMaVaiTroAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from VaiTroEntity v where v.id = :id")
    Optional<VaiTroEntity> khoaDeGhi(Long id);
}
