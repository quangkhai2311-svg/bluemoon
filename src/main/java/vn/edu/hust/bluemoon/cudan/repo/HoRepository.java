package vn.edu.hust.bluemoon.cudan.repo;


import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.dto.HoXuatDto;
import vn.edu.hust.bluemoon.cudan.dto.SoHoTheoDienTich;
import vn.edu.hust.bluemoon.cudan.entity.Ho;

public interface HoRepository extends JpaRepository<Ho, Long> {

    boolean existsByMaHoIgnoreCase(String maHo);

    boolean existsByCanHoDangOId(Long canHoId);

    long countByNgayDongIsNull();

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.SoHoTheoDienTich(c.dienTich, count(h))
            from Ho h join h.canHo c where h.ngayDong is null group by c.dienTich""")
    List<SoHoTheoDienTich> demTheoDienTich();

    @Query("""
            select c.maCanHo from Ho h join h.canHo c
            where h.ngayDong is null and (c.dienTich is null or c.dienTich <= 0) order by c.maCanHo""")
    List<String> canThieuDienTich(Pageable pageable);

    /** Danh sách hộ để xuất tệp, duyệt theo ID; chiMaHo thì mẫu chỉ so với mã hộ. */
    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoXuatDto(h.id, h.maHo, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai,
                (select count(n) from NhanKhau n where n.ho.id = h.id
                    and n.trangThai = vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru.DANG_O),
                h.ngayLap, h.ngayDong)
            from Ho h join h.canHo c
            where h.id > :sauId and (:mau is null or lower(h.maHo) like :mau escape '!'
                or (:chiMaHo = false and (lower(c.maCanHo) like :mau escape '!' or lower(h.nguoiDaiDien) like :mau escape '!')))
            order by h.id""")
    List<HoXuatDto> loXuat(Long sauId, String mau, boolean chiMaHo, Pageable pageable);

    @EntityGraph(attributePaths = "canHo")
    @Override
    Optional<Ho> findById(Long id);

    @EntityGraph(attributePaths = "canHo")
    List<Ho> findAllByOrderByMaHoAsc();

    /** Khóa đọc: các thao tác thêm người không chặn nhau, nhưng phải chờ đổi chủ, tách hoặc đóng hộ. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select h from Ho h where h.id = :id")
    Optional<Ho> khoaDoc(Long id);

    /** Lô hộ đang ở để lập kỳ thu; khóa đọc tới hết giao dịch để hộ không bị đóng giữa chừng. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select h from Ho h join fetch h.canHo where h.id > :sauId and h.ngayDong is null order by h.id")
    List<Ho> khoaDocLoDangO(Long sauId, Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoDto(h.id, h.maHo, c.id, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai, h.ngayLap, h.phienBan, h.chuHo.id, h.ngayDong)
            from Ho h join h.canHo c where h.maHo = :ma""")
    List<HoDto> dungMaDto(String ma, Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoDto(h.id, h.maHo, c.id, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai, h.ngayLap, h.phienBan, h.chuHo.id, h.ngayDong)
            from Ho h join h.canHo c where h.maHo like :mau escape '!' order by h.maHo""")
    List<HoDto> dauMaDto(String mau, Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoDto(h.id, h.maHo, c.id, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai, h.ngayLap, h.phienBan, h.chuHo.id, h.ngayDong)
            from Ho h join h.canHo c order by h.maHo""")
    List<HoDto> dsDto(Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoDto(h.id, h.maHo, c.id, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai, h.ngayLap, h.phienBan, h.chuHo.id, h.ngayDong)
            from Ho h join h.canHo c
            where lower(h.maHo) like :mau escape '!'
               or lower(c.maCanHo) like :mau escape '!'
               or lower(h.nguoiDaiDien) like :mau escape '!'
            order by h.maHo""")
    List<HoDto> timKiemDto(String mau, Pageable pageable);

    @EntityGraph(attributePaths = "canHo")
    @Query("""
            select h from Ho h join h.canHo c
            where lower(h.maHo) like :mau escape '!'
               or lower(c.maCanHo) like :mau escape '!'
               or lower(h.nguoiDaiDien) like :mau escape '!'
            order by h.maHo""")
    Page<Ho> timKiemTrang(String mau, Pageable pageable);

    @EntityGraph(attributePaths = "canHo")
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Ho h where h.id = :id")
    Optional<Ho> khoaDeGhi(Long id);

    /** US-003: tìm theo mã hộ, mã căn hộ hoặc tên người đại diện; mau là chuỗi LIKE đã thoát ký tự đặc biệt. */
    @Query("""
            select h from Ho h join fetch h.canHo c
            where lower(h.maHo) like :mau escape '!'
               or lower(c.maCanHo) like :mau escape '!'
               or lower(h.nguoiDaiDien) like :mau escape '!'
            order by h.maHo""")
    List<Ho> timKiem(String mau);
}
