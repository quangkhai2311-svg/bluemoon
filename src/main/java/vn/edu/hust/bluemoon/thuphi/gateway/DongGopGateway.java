package vn.edu.hust.bluemoon.thuphi.gateway;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.repo.DongGopRepository;

@Component
public class DongGopGateway {
    private final DbGateway db;
    private final DongGopRepository repo;

    public DongGopGateway(DbGateway db, DongGopRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public List<DongGopDto> cuaDotDto(Long dotId) {
        return db.doc(DongGop.class, () -> repo.cuaDotDto(dotId));
    }

    public List<DongGopDto> loCuaDot(Long dotId, DongGopDto sau) {
        return db.doc(DongGop.class, () -> repo.loCuaDot(dotId,
                sau == null ? null : sau.thoiDiem(), sau == null ? null : sau.id(),
                PhanTrang.tao(0, PhanTrang.KICH_THUOC_LO)));
    }

    public List<DongGopDto> cuaHoDto(Long hoId) {
        return db.doc(DongGop.class, () -> repo.cuaHoDto(hoId));
    }

    public Optional<DongGop> findByMaPhien(String maPhien) {
        return db.doc(DongGop.class, () -> repo.findByMaPhien(maPhien));
    }

    public Optional<DongGopDto> layDto(Long id) {
        return db.doc(DongGop.class, () -> repo.layDto(id));
    }

    public DongGop saveAndFlush(DongGop dong) {
        return db.ghi(DongGop.class, () -> repo.saveAndFlush(dong));
    }

    public List<DongThongKe> thongKe(LocalDateTime tu, LocalDateTime den) {
        return db.doc(DongGop.class, () -> repo.thongKe(tu, den));
    }

    public List<TongHinhThuc> thongKeHinhThuc(LocalDateTime tu, LocalDateTime den) {
        return db.doc(DongGop.class, () -> repo.thongKeHinhThuc(tu, den));
    }

    public BigDecimal tongCuaDot(Long dotId) {
        return db.doc(DongGop.class, () -> repo.tongCuaDot(dotId));
    }
}
