package vn.edu.hust.bluemoon.thuphi;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface KhoanThuRepository extends JpaRepository<KhoanThu, Long> {

    boolean existsByMaKhoanThuIgnoreCase(String maKhoanThu);

    List<KhoanThu> findAllByOrderByLoaiAscMaKhoanThuAsc();

    List<KhoanThu> findByLoaiOrderByMaKhoanThuAsc(LoaiKhoanThu loai);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select k from KhoanThu k where k.id = :id")
    Optional<KhoanThu> khoaDeGhi(Long id);
}
