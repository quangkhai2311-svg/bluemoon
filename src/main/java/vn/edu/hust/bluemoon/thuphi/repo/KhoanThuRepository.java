package vn.edu.hust.bluemoon.thuphi.repo;


import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;

public interface KhoanThuRepository extends JpaRepository<KhoanThu, Long> {

    boolean existsByMaKhoanThuIgnoreCase(String maKhoanThu);

    List<KhoanThu> findAllByOrderByLoaiAscMaKhoanThuAsc();

    List<KhoanThu> findByLoaiOrderByMaKhoanThuAsc(LoaiKhoanThu loai);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select k from KhoanThu k where k.id = :id")
    Optional<KhoanThu> khoaDeGhi(Long id);
}
