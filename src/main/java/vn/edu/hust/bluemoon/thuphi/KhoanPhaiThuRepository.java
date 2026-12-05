package vn.edu.hust.bluemoon.thuphi;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface KhoanPhaiThuRepository extends JpaRepository<KhoanPhaiThu, Long> {

    List<KhoanPhaiThu> findByKyThuIdOrderByHoMaHoAsc(Long kyThuId);

    @Query("select k from KhoanPhaiThu k where k.ho.id = :hoId order by k.kyThu.nam desc, k.kyThu.thang desc, k.kyThu.khoanThu.maKhoanThu")
    List<KhoanPhaiThu> cuaHo(Long hoId);

    /**
     * Khóa dòng số phải thu trong lúc ghi nộp: hai lần lưu cùng lúc vào cùng một khoản phải chờ nhau,
     * nên kiểm tra "đã lưu chưa" và "có vượt số còn thiếu không" luôn đúng (US-010 AC5, US-011).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select k from KhoanPhaiThu k where k.id = :id")
    Optional<KhoanPhaiThu> khoaDeGhi(Long id);
}
