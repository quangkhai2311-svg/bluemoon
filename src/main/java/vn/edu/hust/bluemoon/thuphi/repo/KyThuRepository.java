package vn.edu.hust.bluemoon.thuphi.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;

public interface KyThuRepository extends JpaRepository<KyThu, Long> {

    @EntityGraph(attributePaths = "khoanThu")
    @Override
    Optional<KyThu> findById(Long id);

    @Query("select k.id from KyThu k where k.khoanThu.id = :khoanThuId and k.nam = :nam and k.thang = :thang")
    @TraLoi(IdKy.class)
    List<Long> timId(Long khoanThuId, int nam, int thang);

    @EntityGraph(attributePaths = "khoanThu")
    @TraLoi(KyCuaKhoanThu.class)
    List<KyThu> findByKhoanThuIdOrderByNamDescThangDesc(Long khoanThuId);

    @Query("""
            select count(k) > 0 from KyThu k where k.khoanThu.id = :khoanThuId
            and (k.nam > :nam or (k.nam = :nam and k.thang >= :thang))""")
    @TraLoi(CoKyTuThang.class)
    boolean coKyTuThang(Long khoanThuId, int nam, int thang);

    @TraLoi(KhoanThuCoKy.class)
    boolean existsByKhoanThuId(Long khoanThuId);

    @Modifying
    @Query("delete from KyThu k where k.id = :id")
    @TraLoi(XoaKy.class)
    int xoa(Long id);

    @Query("select count(k) > 0 from KyThu k where k.nam = :nam and k.thang = :thang and (:khoanThuId is null or k.khoanThu.id = :khoanThuId)")
    @TraLoi(CoKyTrongThang.class)
    boolean coKy(int nam, int thang, Long khoanThuId);
}
