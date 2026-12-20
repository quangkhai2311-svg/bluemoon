package vn.edu.hust.bluemoon.cudan;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TamTruTamVangRepository extends JpaRepository<TamTruTamVang, Long> {

    @EntityGraph(attributePaths = "nhanKhau")
    List<TamTruTamVang> findByHoIdOrderByTuNgayDescIdDesc(Long hoId);

    List<TamTruTamVang> findByNhanKhauIdOrderByTuNgayDescIdDesc(Long nhanKhauId);

    List<TamTruTamVang> findByNhanKhauIdInOrderByTuNgayDescIdDesc(Collection<Long> nhanKhauIds);

    /** Các đợt của người này giao với khoảng [tu, den]. */
    @Query("select t from TamTruTamVang t where t.nhanKhau.id = :nhanKhauId and t.tuNgay <= :den and t.denNgay >= :tu")
    List<TamTruTamVang> giaoNhau(Long nhanKhauId, LocalDate tu, LocalDate den);

    /** US-007: các đợt tạm trú, tạm vắng còn hiệu lực vào ngày này. */
    @EntityGraph(attributePaths = "nhanKhau")
    @Query("select t from TamTruTamVang t where t.tuNgay <= :ngay and t.denNgay >= :ngay")
    List<TamTruTamVang> conHieuLuc(LocalDate ngay);
}
