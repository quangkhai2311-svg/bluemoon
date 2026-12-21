package vn.edu.hust.bluemoon.cudan.repo;


import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.cudan.dto.CanHoDto;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;

public interface CanHoRepository extends JpaRepository<CanHo, Long> {

    boolean existsByMaCanHoIgnoreCase(String maCanHo);

    Optional<CanHo> findByMaCanHoIgnoreCase(String maCanHo);

    List<CanHo> findAllByOrderByMaCanHoAsc();

    Page<CanHo> findByOrderByMaCanHoAsc(Pageable pageable);

    @Query("select new vn.edu.hust.bluemoon.cudan.dto.CanHoDto(c.id, c.maCanHo, c.tang, c.dienTich, c.ghiChu, c.phienBan) from CanHo c order by c.maCanHo")
    List<CanHoDto> dsDto(Pageable pageable);

    @Query("select new vn.edu.hust.bluemoon.cudan.dto.CanHoDto(c.id, c.maCanHo, c.tang, c.dienTich, c.ghiChu, c.phienBan) from CanHo c where c.id = :id")
    Optional<CanHoDto> layDto(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CanHo c where c.id = :id")
    Optional<CanHo> khoaDeGhi(Long id);
}
