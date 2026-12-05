package vn.edu.hust.bluemoon.cudan;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;

/** US-002: thêm hộ gắn với căn hộ và người đại diện. US-003: tìm, sửa hộ. */
@Service
@Transactional
public class HoService {

    private final HoRepository hoRepo;
    private final CanHoRepository canHoRepo;
    private final Clock clock;

    public HoService(HoRepository hoRepo, CanHoRepository canHoRepo, Clock clock) {
        this.hoRepo = hoRepo;
        this.canHoRepo = canHoRepo;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Ho> danhSach() {
        return hoRepo.findAllByOrderByMaHoAsc();
    }

    /** US-003 AC1, AC2: chuỗi rỗng thì trả về tất cả; danh sách rỗng nghĩa là không tìm thấy. */
    @Transactional(readOnly = true)
    public List<Ho> timKiem(String tuKhoa) {
        String q = KiemTra.chuanHoa(tuKhoa);
        if (q == null) return danhSach();
        // thoát ký tự đặc biệt của LIKE bằng '!' (không dùng '\\' vì MySQL coi '\\' là ký tự thoát của chuỗi)
        String thoat = q.toLowerCase().replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return hoRepo.timKiem("%" + thoat + "%");
    }

    @Transactional(readOnly = true)
    public Ho lay(Long id) {
        return hoRepo.findById(id).orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
    }

    public Ho tao(HoForm f) {
        String ma = KiemTra.chuanHoa(f.getMaHo());
        String daiDien = KiemTra.chuanHoa(f.getNguoiDaiDien());
        KiemTra kt = new KiemTra()
                .batBuoc("maHo", ma, "mã hộ")
                .phaiChon("canHoId", f.getCanHoId(), "căn hộ")
                .batBuoc("nguoiDaiDien", daiDien, "người đại diện");
        if (!kt.coLoi("maHo")) kt.neu(hoRepo.existsByMaHoIgnoreCase(ma), "maHo", "Mã hộ đã tồn tại");
        CanHo canHo = null;
        if (!kt.coLoi("canHoId")) {
            canHo = canHoRepo.findById(f.getCanHoId()).orElse(null);
            kt.neu(canHo == null, "canHoId", "Căn hộ không có trong danh mục")
              // mỗi căn hộ một hộ, để phí theo diện tích không bị tính hai lần
              .neu(canHo != null && hoRepo.existsByCanHoId(canHo.getId()), "canHoId", "Căn hộ này đã có hộ");
        }
        kt.nemNeuCoLoi();
        return hoRepo.save(new Ho(ma.toUpperCase(), canHo, daiDien, KiemTra.chuanHoa(f.getSoDienThoai()), LocalDate.now(clock)));
    }

    /** US-003 AC3, AC4: kiểm tra trước khi đổi, nên bị từ chối thì dữ liệu cũ giữ nguyên. */
    public Ho capNhat(Long id, HoForm f) {
        Ho ho = lay(id);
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
