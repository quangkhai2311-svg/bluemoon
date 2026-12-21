package vn.edu.hust.bluemoon.cudan.gateway;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cudan.dto.CanHoDto;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.repo.CanHoRepository;

@Component
public class CanHoGateway {
    private final DbGateway db;
    private final CanHoRepository repo;

    public CanHoGateway(DbGateway db, CanHoRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public long countHeThong() {
        return db.docHeThong(CanHo.class, () -> repo.count());
    }

    public List<CanHoDto> dsDto(Pageable pageable) {
        return db.doc(CanHo.class, () -> repo.dsDto(pageable));
    }

    public boolean existsByMaCanHoIgnoreCase(String maCanHo) {
        return db.doc(CanHo.class, () -> repo.existsByMaCanHoIgnoreCase(maCanHo));
    }

    public List<CanHo> findAllByOrderByMaCanHoAsc() {
        return db.doc(CanHo.class, () -> repo.findAllByOrderByMaCanHoAsc());
    }

    public Optional<CanHo> findById(Long id) {
        return db.doc(CanHo.class, () -> repo.findById(id));
    }

    public Optional<CanHoDto> layDto(Long id) {
        return db.doc(CanHo.class, () -> repo.layDto(id));
    }

    public CanHo save(CanHo dong) {
        return db.ghi(CanHo.class, () -> repo.save(dong));
    }
}
