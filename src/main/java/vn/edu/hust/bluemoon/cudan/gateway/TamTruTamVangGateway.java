package vn.edu.hust.bluemoon.cudan.gateway;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.repo.TamTruTamVangRepository;

@Component
public class TamTruTamVangGateway {
    private final DbGateway db;
    private final TamTruTamVangRepository repo;

    public TamTruTamVangGateway(DbGateway db, TamTruTamVangRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public int dungKhiChuyenDi(Long nk, Long ho, LocalDate ngay) {
        return db.ghi(TamTruTamVang.class, () -> repo.dungKhiChuyenDi(nk, ho, ngay));
    }

    public List<TamTruTamVang> findByHoIdOrderByTuNgayDescIdDesc(Long hoId) {
        return db.doc(TamTruTamVang.class, () -> repo.findByHoIdOrderByTuNgayDescIdDesc(hoId));
    }

    public List<TamTruTamVang> giaoNhau(Long nhanKhauId, Long hoId, LocalDate tu, LocalDate den) {
        return db.doc(TamTruTamVang.class, () -> repo.giaoNhau(nhanKhauId, hoId, tu, den));
    }

    public List<TamTruTamVang> lichSuHieuLuc(Long nhanKhauId, LocalDate ngay) {
        return db.doc(TamTruTamVang.class, () -> repo.lichSuHieuLuc(nhanKhauId, ngay));
    }

    public List<TamTruTamVang> sapHetHan(LocalDate tuNgay, LocalDate denNgay) {
        return db.doc(TamTruTamVang.class, () -> repo.sapHetHan(tuNgay, denNgay));
    }

    public TamTruTamVang save(TamTruTamVang dong) {
        return db.ghi(TamTruTamVang.class, () -> repo.save(dong));
    }
}
