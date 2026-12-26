package vn.edu.hust.bluemoon.cudan.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.*;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;

public interface TamTruTamVangRepository extends JpaRepository<TamTruTamVang, Long> {

    @EntityGraph(attributePaths = "nhanKhau")
    @TraLoi(TamTruCuaHo.class)
    List<TamTruTamVang> findByHoIdOrderByTuNgayDescIdDesc(Long hoId);

    /**
     * Dừng mọi đợt còn hiệu lực của những người này tại hộ. Gọi lúc nào trong thao tác cũng được: không đặt clearAutomatically,
     * vì Hibernate sẽ quên các entity đang sửa và những thay đổi sau lệnh này mất mà không báo lỗi.
     * Đợt nào đã nạp từ trước trong cùng thao tác thì vẫn là bản cũ, đừng đọc hay sửa tiếp.
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            update TamTruTamVang t set t.ngayNgungHieuLuc = :ngay
            where t.nhanKhau.id in :nhanKhauIds and t.ho.id = :ho and t.ngayNgungHieuLuc is null and t.denNgay >= :ngay""")
    @TraLoi(NgungTamTru.class)
    int ngungKhiChuyenDi(Collection<Long> nhanKhauIds, Long ho, LocalDate ngay);

    /** Các đợt của người này giao với khoảng [tu, den]. */
    @Query("select t from TamTruTamVang t where t.nhanKhau.id = :nhanKhauId and t.ho.id = :hoId and (t.ngayNgungHieuLuc is null or (t.ngayNgungHieuLuc > :tu and t.ngayNgungHieuLuc > t.tuNgay)) and t.tuNgay <= :den and t.denNgay >= :tu")
    @TraLoi(TamTruGiaoNhau.class)
    List<TamTruTamVang> giaoNhau(Long nhanKhauId, Long hoId, LocalDate tu, LocalDate den);

    /** Các đợt tạm trú/tạm vắng đang hiệu lực vào tuNgay (hôm nay) và hết hạn không muộn hơn denNgay. */
    @EntityGraph(attributePaths = {"nhanKhau", "ho", "ho.canHo"})
    @Query("""
            select t from TamTruTamVang t
            where t.ngayNgungHieuLuc is null and t.tuNgay <= :tuNgay and t.denNgay >= :tuNgay and t.denNgay <= :denNgay
            order by t.denNgay asc, t.id asc""")
    @TraLoi(TamTruSapHetHan.class)
    List<TamTruTamVang> sapHetHan(LocalDate tuNgay, LocalDate denNgay);
}
