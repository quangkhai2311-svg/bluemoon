package vn.edu.hust.bluemoon.cudan;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;

/** US-002: thêm hộ gắn với căn hộ và người đại diện. US-003: tìm, sửa hộ. */
@Service
@Transactional
public class HoService {

    private final HoRepository hoRepo;
    private final CanHoRepository canHoRepo;
    private final DbGateway db;
    private final Clock clock;

    public HoService(HoRepository hoRepo, CanHoRepository canHoRepo, DbGateway db, Clock clock) {
        this.hoRepo = hoRepo;
        this.canHoRepo = canHoRepo;
        this.db = db;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Ho> danhSach() {
        return db.doc(BangDb.HO, hoRepo::findAllByOrderByMaHoAsc);
    }

    /** US-003 AC1, AC2: chuỗi rỗng thì trả về tất cả; danh sách rỗng nghĩa là không tìm thấy. */
    @Transactional(readOnly = true)
    public List<Ho> timKiem(String tuKhoa) {
        String q = KiemTra.chuanHoa(tuKhoa);
        if (q == null) return danhSach();
        return db.doc(BangDb.HO, () -> hoRepo.timKiem(KiemTra.mauChua(q)));
    }

    @Transactional(readOnly = true)
    public Ho lay(Long id) {
        return db.doc(BangDb.HO, () -> hoRepo.findById(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
    }

    @PreAuthorize("@quyen.choPhep('ho:w')")
    public Ho tao(HoForm f) {
        String ma = KiemTra.chuanHoa(f.getMaHo());
        String daiDien = KiemTra.chuanHoa(f.getNguoiDaiDien());
        KiemTra kt = new KiemTra()
                .batBuoc("maHo", ma, "mã hộ")
                .phaiChon("canHoId", f.getCanHoId(), "căn hộ")
                .batBuoc("nguoiDaiDien", daiDien, "người đại diện");
        if (!kt.coLoi("maHo")) kt.neu(db.doc(BangDb.HO, () -> hoRepo.existsByMaHoIgnoreCase(ma)), "maHo", "Mã hộ đã tồn tại");
        CanHo canHo = null;
        if (!kt.coLoi("canHoId")) {
            canHo = db.doc(BangDb.CAN_HO, () -> canHoRepo.findById(f.getCanHoId())).orElse(null);
            Long canHoId = canHo == null ? null : canHo.getId();
            kt.neu(canHo == null, "canHoId", "Căn hộ không có trong danh mục")
              // mỗi căn hộ một hộ, để phí theo diện tích không bị tính hai lần
              .neu(canHo != null && db.doc(BangDb.HO, () -> hoRepo.existsByCanHoId(canHoId)), "canHoId", "Căn hộ này đã có hộ");
        }
        kt.nemNeuCoLoi();
        CanHo ch = canHo;
        return db.ghi(BangDb.HO, () -> hoRepo.save(new Ho(ma.toUpperCase(), ch, daiDien, KiemTra.chuanHoa(f.getSoDienThoai()), LocalDate.now(clock))));
    }

    /** US-003 AC3, AC4: kiểm tra trước khi đổi, nên bị từ chối thì dữ liệu cũ giữ nguyên. */
    @PreAuthorize("@quyen.choPhep('ho:w')")
    public Ho capNhat(Long id, HoForm f) {
        Ho ho = db.ghi(BangDb.HO, () -> hoRepo.khoaDeGhi(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
        if (f.getPhienBan() != null && !Objects.equals(ho.getPhienBan(), f.getPhienBan())) {
            throw new NghiepVuException("chung", "Dữ liệu hộ đã được người khác cập nhật, hãy tải lại trang trước khi lưu");
        }
        String daiDien = KiemTra.chuanHoa(f.getNguoiDaiDien());
        String sdt = KiemTra.chuanHoa(f.getSoDienThoai());
        new KiemTra()
                .batBuoc("nguoiDaiDien", daiDien, "người đại diện")
                .neu(daiDien != null && daiDien.length() > 100, "nguoiDaiDien", "Tên người đại diện tối đa 100 ký tự")
                .neu(sdt != null && !sdt.matches("[0-9 +().-]{8,20}"), "soDienThoai", "Số điện thoại không hợp lệ")
                .nemNeuCoLoi();
        ho.capNhat(daiDien, sdt);
        return ho;
    }
}
