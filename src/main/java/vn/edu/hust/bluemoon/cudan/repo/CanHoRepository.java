package vn.edu.hust.bluemoon.cudan.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.cudan.dto.CanHoDto;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;

public interface CanHoRepository extends JpaRepository<CanHo, Long> {

    @TraLoi(MaCanHoDaCo.class)
    boolean existsByMaCanHoIgnoreCase(String maCanHo);

    @TraLoi(MoiCanHo.class)
    List<CanHo> findAllByOrderByMaCanHoAsc();

    @Query("select new vn.edu.hust.bluemoon.cudan.dto.CanHoDto(c.id, c.maCanHo, c.tang, c.dienTich, c.ghiChu, c.phienBan) from CanHo c order by c.maCanHo")
    @TraLoi(DanhSachCanHo.class)
    List<CanHoDto> dsDto(Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.CanHoDto(c.id, c.maCanHo, c.tang, c.dienTich, c.ghiChu, c.phienBan) from CanHo c
            where not exists (select h.id from Ho h where h.canHoDangOId = c.id) and (:tuKhoa is null or lower(c.maCanHo) like :tuKhoa escape '!')
            order by c.maCanHo""")
    @TraLoi(CanHoTrong.class)
    List<CanHoDto> dsTrongDto(String tuKhoa, Pageable pageable);

    @Query("select new vn.edu.hust.bluemoon.cudan.dto.CanHoDto(c.id, c.maCanHo, c.tang, c.dienTich, c.ghiChu, c.phienBan) from CanHo c where c.id = :id")
    @TraLoi(ThongTinCanHo.class)
    Optional<CanHoDto> layDto(Long id);

    @TraLoi(SoCanHo.class)
    @Override
    long count();

    @TraLoi(CanHoCoThat.class)
    @Override
    boolean existsById(Long id);
}
