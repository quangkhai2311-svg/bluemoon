package vn.edu.hust.bluemoon.cudan;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TamTruTamVangRepository extends JpaRepository<TamTruTamVang, Long> {

    List<TamTruTamVang> findByHoIdOrderByTuNgayDescIdDesc(Long hoId);

    List<TamTruTamVang> findByNhanKhauIdOrderByTuNgayDescIdDesc(Long nhanKhauId);

    /** Các đợt của người này giao với khoảng [tu, den]. */
    @Query("select t from TamTruTamVang t where t.nhanKhau.id = :nhanKhauId and t.tuNgay <= :den and t.denNgay >= :tu")
    List<TamTruTamVang> giaoNhau(Long nhanKhauId, LocalDate tu, LocalDate den);
}
