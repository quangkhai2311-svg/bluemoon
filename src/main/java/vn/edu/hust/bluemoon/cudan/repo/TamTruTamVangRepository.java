package vn.edu.hust.bluemoon.cudan.repo;


import java.time.LocalDate;
import java.util.Collection;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;

public interface TamTruTamVangRepository extends JpaRepository<TamTruTamVang, Long> {

    @EntityGraph(attributePaths = "nhanKhau")
    List<TamTruTamVang> findByHoIdOrderByTuNgayDescIdDesc(Long hoId);

    @Query("""
            select t from TamTruTamVang t where t.nhanKhau.id = :nhanKhauId
            and t.ho.id = t.nhanKhau.ho.id and (t.ngayDung is null or t.ngayDung > :ngay)
            order by t.tuNgay desc, t.id desc""")
    List<TamTruTamVang> lichSuHieuLuc(Long nhanKhauId, LocalDate ngay);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update TamTruTamVang t set t.ngayDung = :ngay
            where t.nhanKhau.id in :nk and t.ho.id = :ho and t.ngayDung is null and t.denNgay >= :ngay""")
    int dungKhiChuyenDi(Collection<Long> nk, Long ho, LocalDate ngay);

    List<TamTruTamVang> findByNhanKhauIdInOrderByTuNgayDescIdDesc(Collection<Long> nhanKhauIds);

    /** Các đợt của người này giao với khoảng [tu, den]. */
    @Query("select t from TamTruTamVang t where t.nhanKhau.id = :nhanKhauId and t.ho.id = :hoId and (t.ngayDung is null or (t.ngayDung > :tu and t.ngayDung > t.tuNgay)) and t.tuNgay <= :den and t.denNgay >= :tu")
    List<TamTruTamVang> giaoNhau(Long nhanKhauId, Long hoId, LocalDate tu, LocalDate den);

    /** US-007: các đợt tạm trú, tạm vắng còn hiệu lực vào ngày này. */
    @EntityGraph(attributePaths = "nhanKhau")
    @Query("select t from TamTruTamVang t where (t.ngayDung is null or t.ngayDung > :ngay) and t.tuNgay <= :ngay and t.denNgay >= :ngay")
    List<TamTruTamVang> conHieuLuc(LocalDate ngay);

    /** Các đợt tạm trú/tạm vắng đang hiệu lực và sắp hết hạn trong khoảng [tuNgay, denNgay]. */
    @EntityGraph(attributePaths = {"nhanKhau", "ho", "ho.canHo"})
    @Query("""
            select t from TamTruTamVang t
            where t.ngayDung is null and t.denNgay >= :tuNgay and t.denNgay <= :denNgay
            order by t.denNgay asc, t.id asc""")
    List<TamTruTamVang> sapHetHan(LocalDate tuNgay, LocalDate denNgay);
}
