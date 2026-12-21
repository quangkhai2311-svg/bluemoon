package vn.edu.hust.bluemoon.cudan.gateway;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;

@Component
public class HoGateway {
    private final DbGateway db;
    private final HoRepository repo;

    public HoGateway(DbGateway db, HoRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public long countHeThong() {
        return db.docHeThong(Ho.class, () -> repo.count());
    }

    public List<HoDto> dauMaDto(String mau, Pageable pageable) {
        return db.doc(Ho.class, () -> repo.dauMaDto(mau, pageable));
    }

    public List<HoDto> dsDto(Pageable pageable) {
        return db.doc(Ho.class, () -> repo.dsDto(pageable));
    }

    public List<HoDto> dungMaDto(String ma, Pageable pageable) {
        return db.doc(Ho.class, () -> repo.dungMaDto(ma, pageable));
    }

    public boolean existsByCanHoId(Long canHoId) {
        return db.doc(Ho.class, () -> repo.existsByCanHoId(canHoId));
    }

    public boolean existsByMaHoIgnoreCase(String maHo) {
        return db.doc(Ho.class, () -> repo.existsByMaHoIgnoreCase(maHo));
    }

    public List<Ho> findAllByOrderByMaHoAsc() {
        return db.doc(Ho.class, () -> repo.findAllByOrderByMaHoAsc());
    }

    public Optional<Ho> findById(Long id) {
        return db.doc(Ho.class, () -> repo.findById(id));
    }

    public List<Ho> findByIdGreaterThanOrderByIdAsc(Long id, Pageable pageable) {
        return db.doc(Ho.class, () -> repo.findByIdGreaterThanOrderByIdAsc(id, pageable));
    }

    public Optional<Ho> khoaDeGhi(Long id) {
        return db.ghi(Ho.class, () -> repo.khoaDeGhi(id));
    }

    public Ho save(Ho dong) {
        return db.ghi(Ho.class, () -> repo.save(dong));
    }

    public List<Ho> timKiem(String mau) {
        return db.doc(Ho.class, () -> repo.timKiem(mau));
    }

    public List<HoDto> timKiemDto(String mau, Pageable pageable) {
        return db.doc(Ho.class, () -> repo.timKiemDto(mau, pageable));
    }
}
