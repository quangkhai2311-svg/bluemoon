package vn.edu.hust.bluemoon.thuphi.gateway;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.TongHopConThieu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;

@Component
public class KhoanPhaiThuGateway {
    private final DbGateway db;
    private final KhoanPhaiThuRepository repo;

    public KhoanPhaiThuGateway(DbGateway db, KhoanPhaiThuRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public List<PhaiThuDto> conThieuDto(int nam, int thang, Long khoanThuId, LocalDate hanTruoc) {
        return db.doc(KhoanPhaiThu.class, () -> repo.conThieuDto(nam, thang, khoanThuId, hanTruoc));
    }

    public Slice<PhaiThuDto> conThieuDto(int nam, int thang, Long khoanThuId, LocalDate hanTruoc, Pageable pageable) {
        return db.doc(KhoanPhaiThu.class, () -> repo.conThieuDto(nam, thang, khoanThuId, hanTruoc, pageable));
    }

    public List<KhoanPhaiThu> cuaHo(Long hoId) {
        return db.doc(KhoanPhaiThu.class, () -> repo.cuaHo(hoId));
    }

    public List<KhoanPhaiThu> cuaHoTrongKy(Long hoId, int nam, int thang) {
        return db.doc(KhoanPhaiThu.class, () -> repo.cuaHoTrongKy(hoId, nam, thang));
    }

    public long demChuaLapDuoc(int nam, int thang, Long khoanThuId) {
        return db.doc(KhoanPhaiThu.class, () -> repo.demChuaLapDuoc(nam, thang, khoanThuId));
    }

    public List<PhaiThuDto> dsDtoCuaHo(Long hoId) {
        return db.doc(KhoanPhaiThu.class, () -> repo.dsDtoCuaHo(hoId));
    }

    public Slice<PhaiThuDto> dsDtoTheoKy(Long kyThuId, Pageable pageable) {
        return db.doc(KhoanPhaiThu.class, () -> repo.dsDtoTheoKy(kyThuId, pageable));
    }

    public Optional<KhoanPhaiThu> findById(Long id) {
        return db.doc(KhoanPhaiThu.class, () -> repo.findById(id));
    }

    public List<KhoanPhaiThu> findByKyThuIdAndHoIdIn(Long kyThuId, Collection<Long> hoIds) {
        return db.doc(KhoanPhaiThu.class, () -> repo.findByKyThuIdAndHoIdIn(kyThuId, hoIds));
    }

    public record KhoanDaKhoa(KhoanPhaiThu khoan, boolean kyDaChot) {}

    /**
     * Đọc cờ vô hướng để không dùng lại KyThu cũ trong bộ nhớ cấp 1.
     * Với snapshot MySQL, khóa chia sẻ kỳ trước khoản, cùng thứ tự với chốt sổ.
     * Ở READ_COMMITTED, khóa khoản đã ngăn chốt sổ, chỉ cần đọc cờ sau khi chờ xong.
     */
    public Optional<KhoanDaKhoa> khoaDeThu(Long id) {
        if (db.dungSnapshotGiaoDich()) {
            return db.ghi(KhoanPhaiThu.class, () -> repo.khoaDocTrangThaiKy(id))
                    .flatMap(chot -> db.khoaDeGhi(KhoanPhaiThu.class, id)
                            .map(khoan -> new KhoanDaKhoa(khoan, chot)));
        }
        return db.khoaDeGhi(KhoanPhaiThu.class, id)
                .flatMap(khoan -> db.ghi(KhoanPhaiThu.class, () -> repo.kyDaChot(id))
                        .map(chot -> new KhoanDaKhoa(khoan, chot)));
    }

    public List<KhoanPhaiThu> khoaCuaKy(Long kyThuId) {
        return db.ghi(KhoanPhaiThu.class, () -> repo.khoaCuaKy(kyThuId));
    }

    public List<KhoanPhaiThu> findByKyThuIdOrderByHoMaHoAsc(Long kyThuId) {
        return db.doc(KhoanPhaiThu.class, () -> repo.findByKyThuIdOrderByHoMaHoAsc(kyThuId));
    }

    public TongHopConThieu tongHopConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc) {
        return db.doc(KhoanPhaiThu.class, () -> repo.tongHopConThieu(nam, thang, khoanThuId, hanTruoc));
    }

    public List<PhaiThuDto> loConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc, PhaiThuDto sau) {
        return db.doc(KhoanPhaiThu.class, () -> repo.loConThieu(nam, thang, khoanThuId, hanTruoc,
                sau == null ? null : sau.maHo(), sau == null ? null : sau.maKhoanThu(),
                PhanTrang.tao(0, PhanTrang.KICH_THUOC_LO)));
    }
}
