package vn.edu.hust.bluemoon.cudan.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.dto.HoLapKy;
import vn.edu.hust.bluemoon.cudan.dto.HoXuatDto;
import vn.edu.hust.bluemoon.cudan.dto.SoHoTheoDienTich;
import vn.edu.hust.bluemoon.cudan.entity.Ho;

public interface HoRepository extends JpaRepository<Ho, Long> {

    @TraLoi(MaHoDaCo.class)
    boolean existsByMaHoIgnoreCase(String maHo);

    @TraLoi(CanHoDangCoHo.class)
    boolean existsByCanHoDangOId(Long canHoId);

    @TraLoi(LaChuHo.class)
    boolean existsByIdAndChuHo_Id(Long id, Long chuHoId);

    @TraLoi(SoHoDangO.class)
    long countByNgayNgungHoatDongIsNull();

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.SoHoTheoDienTich(c.dienTich, count(h))
            from Ho h join h.canHo c where h.ngayNgungHoatDong is null group by c.dienTich""")
    @TraLoi(SoHoTheoTungDienTich.class)
    List<SoHoTheoDienTich> demTheoDienTich();

    @Query("""
            select c.maCanHo from Ho h join h.canHo c
            where h.ngayNgungHoatDong is null and (c.dienTich is null or c.dienTich <= 0) order by c.maCanHo""")
    @TraLoi(CanThieuDienTich.class)
    List<String> canThieuDienTich(Pageable pageable);

    /** Danh sách hộ để xuất tệp, duyệt theo ID; chiMaHo thì mẫu chỉ so với mã hộ. */
    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoXuatDto(h.id, h.maHo, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai,
                (select count(n) from NhanKhau n where n.ho.id = h.id
                    and n.trangThai = vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru.DANG_O),
                h.ngayLap, h.ngayNgungHoatDong)
            from Ho h join h.canHo c
            where h.id > :sauId and (:mau is null or lower(h.maHo) like :mau escape '!'
                or (:chiMaHo = false and (lower(c.maCanHo) like :mau escape '!' or lower(h.nguoiDaiDien) like :mau escape '!')))
            order by h.id""")
    @TraLoi(LoHoDeXuat.class)
    List<HoXuatDto> loXuat(Long sauId, String mau, boolean chiMaHo, Pageable pageable);

    @EntityGraph(attributePaths = "canHo")
    @Override
    Optional<Ho> findById(Long id);

    @EntityGraph(attributePaths = "canHo")
    @TraLoi(MoiHo.class)
    List<Ho> findAllByOrderByMaHoAsc();

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoLapKy(h.id, c.maCanHo, c.dienTich)
            from Ho h join h.canHo c where h.id > :sauId and h.ngayNgungHoatDong is null order by h.id""")
    @TraLoi(LoHoDangO.class)
    List<HoLapKy> loDangO(Long sauId, Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoDto(h.id, h.maHo, c.id, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai, h.ngayLap, h.phienBan, h.chuHo.id, h.ngayNgungHoatDong)
            from Ho h join h.canHo c where h.maHo = :ma""")
    @TraLoi(HoDungMa.class)
    List<HoDto> dungMaDto(String ma, Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoDto(h.id, h.maHo, c.id, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai, h.ngayLap, h.phienBan, h.chuHo.id, h.ngayNgungHoatDong)
            from Ho h join h.canHo c where h.maHo like :mau escape '!' order by h.maHo""")
    @TraLoi(HoDauMa.class)
    List<HoDto> dauMaDto(String mau, Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoDto(h.id, h.maHo, c.id, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai, h.ngayLap, h.phienBan, h.chuHo.id, h.ngayNgungHoatDong)
            from Ho h join h.canHo c order by h.maHo""")
    @TraLoi(DanhSachHo.class)
    List<HoDto> dsDto(Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.HoDto(h.id, h.maHo, c.id, c.maCanHo, c.dienTich, h.nguoiDaiDien, h.soDienThoai, h.ngayLap, h.phienBan, h.chuHo.id, h.ngayNgungHoatDong)
            from Ho h join h.canHo c
            where lower(h.maHo) like :mau escape '!'
               or lower(c.maCanHo) like :mau escape '!'
               or lower(h.nguoiDaiDien) like :mau escape '!'
            order by h.maHo""")
    @TraLoi(HoChua.class)
    List<HoDto> timKiemDto(String mau, Pageable pageable);

    @TraLoi(HoCoThat.class)
    @Override
    boolean existsById(Long id);
}
