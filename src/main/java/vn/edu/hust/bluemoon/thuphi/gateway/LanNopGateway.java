package vn.edu.hust.bluemoon.thuphi.gateway;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;
import vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.repo.LanNopRepository;

@Component
public class LanNopGateway {
    private final DbGateway db;
    private final LanNopRepository repo;

    public LanNopGateway(DbGateway db, LanNopRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public List<LanNopDto> cuaHoDto(Long hoId) {
        return db.doc(LanNop.class, () -> repo.cuaHoDto(hoId));
    }

    public Optional<LanNop> findByMaPhien(String maPhien) {
        return db.doc(LanNop.class, () -> repo.findByMaPhien(maPhien));
    }

    public Optional<LanNopDto> layDto(Long id) {
        return db.doc(LanNop.class, () -> repo.layDto(id));
    }

    public List<LanNopDto> lichSuDto(Pageable pageable) {
        return db.doc(LanNop.class, () -> repo.lichSuDto(pageable));
    }

    public LanNop saveAndFlush(LanNop dong) {
        return db.ghi(LanNop.class, () -> repo.saveAndFlush(dong));
    }

    public List<DongThongKe> thongKe(LocalDateTime tu, LocalDateTime den) {
        return db.doc(LanNop.class, () -> repo.thongKe(tu, den));
    }

    public List<TongHinhThuc> thongKeHinhThuc(LocalDateTime tu, LocalDateTime den) {
        return db.doc(LanNop.class, () -> repo.thongKeHinhThuc(tu, den));
    }
}
