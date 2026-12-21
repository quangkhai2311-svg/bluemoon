package vn.edu.hust.bluemoon.cudan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.gateway.BienDongGateway;
import vn.edu.hust.bluemoon.cudan.gateway.CanHoGateway;
import vn.edu.hust.bluemoon.cudan.gateway.HoGateway;
import vn.edu.hust.bluemoon.cudan.gateway.NhanKhauGateway;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/** US-002: thêm hộ gắn với căn hộ và người đại diện. US-003: tìm, sửa hộ. */
@Service
@Transactional
public class HoService {

    private final HoGateway hoGateway;
    private final CanHoGateway canHoGateway;
    private final NhanKhauGateway nhanKhauGateway;
    private final BienDongGateway bienDongGateway;
    private final NhatKyKiemToanService nhatKyService;
    private final Clock clock;

    public HoService(HoGateway hoGateway, CanHoGateway canHoGateway,
                     NhanKhauGateway nhanKhauGateway, BienDongGateway bienDongGateway,
                     NhatKyKiemToanService nhatKyService, Clock clock) {
        this.hoGateway = hoGateway;
        this.canHoGateway = canHoGateway;
        this.nhanKhauGateway = nhanKhauGateway;
        this.bienDongGateway = bienDongGateway;
        this.nhatKyService = nhatKyService;
        this.clock = clock;
    }

    public record ChiTietHo(Ho ho, List<NhanKhau> dangO, List<BienDong> lichSu) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietHo chiTiet(Long id) {
        Ho ho = lay(id);
        List<NhanKhau> dangO = nhanKhauGateway.findByHoIdAndTrangThaiOrderByMaNhanKhauAsc(id, TrangThaiCuTru.DANG_O);
        List<BienDong> lichSu = bienDongGateway.findByHoIdOrderByNgayHieuLucDescIdDesc(id);
        return new ChiTietHo(ho, dangO, lichSu);
    }

    public enum KieuTim { CHUA, DUNG_MA, DAU_MA }

    @Transactional(readOnly = true)
    public List<HoDto> dsDto(KieuTim kieu, String q, Pageable pageable) {
        String tuKhoa = KiemTra.chuanHoa(q);
        if (tuKhoa == null) return hoGateway.dsDto(pageable);
        String ma = tuKhoa.toUpperCase(Locale.ROOT);
        return switch (kieu) {
            case DUNG_MA -> hoGateway.dungMaDto(ma, pageable);
            case DAU_MA -> hoGateway.dauMaDto(KiemTra.thoatLike(ma) + "%", pageable);
            case CHUA -> hoGateway.timKiemDto(KiemTra.mauChua(tuKhoa), pageable);
        };
    }

    @Transactional(readOnly = true)
    public List<Ho> danhSach() {
        return hoGateway.findAllByOrderByMaHoAsc();
    }

    /** US-003 AC1, AC2: chuỗi rỗng thì trả về tất cả; danh sách rỗng nghĩa là không tìm thấy. */
    @Transactional(readOnly = true)
    public List<Ho> timKiem(String tuKhoa) {
        String q = KiemTra.chuanHoa(tuKhoa);
        if (q == null) return danhSach();
        return hoGateway.timKiem(KiemTra.mauChua(q));
    }

    @Transactional(readOnly = true)
    public Ho lay(Long id) {
        return hoGateway.findById(id)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
    }

    @YeuCauQuyen(ghi = Ho.class)
    public Ho tao(HoForm f) {
        String ma = KiemTra.chuanHoa(f.getMaHo());
        KiemTra kt = KiemTra.tu(f, KiemTra.TaoMoi.class);
        if (!kt.coLoi("maHo")) kt.neu(hoGateway.existsByMaHoIgnoreCase(ma), "maHo", "Mã hộ đã tồn tại");
        CanHo canHo = null;
        if (!kt.coLoi("canHoId")) {
            canHo = canHoGateway.findById(f.getCanHoId()).orElse(null);
            Long canHoId = canHo == null ? null : canHo.getId();
            kt.neu(canHo == null, "canHoId", "Căn hộ không có trong danh mục")
              // mỗi căn hộ một hộ, để phí theo diện tích không bị tính hai lần
              .neu(canHo != null && hoGateway.existsByCanHoId(canHoId), "canHoId", "Căn hộ này đã có hộ");
        }
        kt.nemNeuCoLoi();
        CanHo ch = canHo;
        return hoGateway.save(new Ho(ma.toUpperCase(java.util.Locale.ROOT), ch,
                KiemTra.chuanHoa(f.getNguoiDaiDien()), KiemTra.chuanHoa(f.getSoDienThoai()), LocalDate.now(clock)));
    }

    /** US-003 AC3, AC4: kiểm tra trước khi đổi, nên bị từ chối thì dữ liệu cũ giữ nguyên. */
    @YeuCauQuyen(ghi = Ho.class)
    public Ho capNhat(Long id, HoForm f) {
        Ho ho = hoGateway.khoaDeGhi(id)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
        if (f.getPhienBan() != null && !Objects.equals(ho.getPhienBan(), f.getPhienBan())) {
            throw new NghiepVuException("chung", "Dữ liệu hộ đã được người khác cập nhật, hãy tải lại trang trước khi lưu");
        }
        KiemTra.tu(f).nemNeuCoLoi();
        String chuHoCu = ho.getNguoiDaiDien();
        String chuHoMoi = KiemTra.chuanHoa(f.getNguoiDaiDien());
        ho.capNhat(chuHoMoi, KiemTra.chuanHoa(f.getSoDienThoai()));
        if (!Objects.equals(chuHoCu, chuHoMoi)) {
            nhatKyService.ghi("DOI_CHU_HO", ho.getMaHo(), "Đổi chủ hộ: " + chuHoCu + " -> " + chuHoMoi);
        }
        return ho;
    }
}
