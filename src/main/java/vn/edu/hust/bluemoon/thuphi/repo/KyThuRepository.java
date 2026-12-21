package vn.edu.hust.bluemoon.thuphi.repo;


import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;

public interface KyThuRepository extends JpaRepository<KyThu, Long> {

    @EntityGraph(attributePaths = "khoanThu")
    @Override
    Optional<KyThu> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<KyThu> findByKhoanThuIdAndNamAndThang(Long khoanThuId, int nam, int thang);

    @EntityGraph(attributePaths = "khoanThu")
    List<KyThu> findByKhoanThuIdOrderByNamDescThangDesc(Long khoanThuId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select k from KyThu k where k.id = :id")
    Optional<KyThu> khoaDeGhi(Long id);

    @Query("select count(k) > 0 from KyThu k where k.nam = :nam and k.thang = :thang and (:khoanThuId is null or k.khoanThu.id = :khoanThuId)")
    boolean coKy(int nam, int thang, Long khoanThuId);
}
