package vn.edu.hust.bluemoon.thuphi.service;

import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canDua;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietTheo;
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.dto.DonGiaForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.KhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.SuaKhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.MucGia;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.DotCuaKhoanThu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.KyCuaKhoanThu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.MoiKhoanThu;

/** US-008: tạo khoản thu bắt buộc hoặc tự nguyện, mở đợt đóng góp tự nguyện. */
@Service
@Transactional
public class KhoanThuService {

    private final DbGateway db;
    private final NhatKyKiemToanService nhatKy;
    private final Clock clock;

    KhoanThuService(DbGateway db, NhatKyKiemToanService nhatKy, Clock clock) {
        this.db = db;
        this.nhatKy = nhatKy;
        this.clock = clock;
    }

    public record ChiTietKhoanThu(KhoanThu khoanThu, List<KyThu> dsKy, List<DotDongGop> dsDot) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietKhoanThu chiTiet(Long id) {
        KhoanThu k = lay(id);
        return k.isBatBuoc() ? new ChiTietKhoanThu(k, db.hoi(new KyCuaKhoanThu(id)), List.of())
                : new ChiTietKhoanThu(k, List.of(), db.hoi(new DotCuaKhoanThu(id)));
    }

    @Transactional(readOnly = true)
    public List<KhoanThu> danhSach() {
        return db.hoi(new MoiKhoanThu());
    }

    @Transactional(readOnly = true)
    public KhoanThu lay(Long id) {
        return db.tim(KhoanThu.class, id);
    }

    @YeuCauQuyen(ghi = KhoanThu.class)
    public KhoanThu tao(@Valid KhoanThuForm f, String nguoiTao) {
        CachTinh cachTinh = f.getLoai() == LoaiKhoanThu.BAT_BUOC ? f.getCachTinh() : null;
        return db.them(new KhoanThu(f.getMaKhoanThu(), f.getTenKhoanThu(), f.getLoai(), cachTinh, SoTien.doc(f.getDonGia()),
                f.getGhiChu(), nguoiTao, LocalDateTime.now(clock)));
    }

    /**
     * Đổi đơn giá từ một tháng trở đi. Kỳ đã lập giữ giá cũ, nên không nhận tháng đã có kỳ:
     * nếu nhận, bảng giá và kỳ đó sẽ nói hai con số khác nhau. Giữ khoản thu để không lập kỳ xen giữa.
     */
    @YeuCauQuyen(doc = KyThu.class, ghi = KhoanThu.class)
    @TheoLuat(LuatThuPhi.DoiDonGia.class)
    @DieuTietTheo(KhoanThu.class)
    public KhoanThu doiDonGia(Long id, @Valid DonGiaForm f, String nguoiDat) {
        KhoanThu k = db.layDeSua(KhoanThu.class, id, f.phienBan());
        LocalDate dauThang = LocalDate.of(f.nam(), f.thang(), 1);
        BigDecimal cu = k.donGiaTai(dauThang);
        BigDecimal donGia = SoTien.doc(f.donGia());
        k.datDonGia(dauThang, new MucGia(donGia, nguoiDat, LocalDateTime.now(clock)));
        nhatKy.ghi("DOI_DON_GIA", k.getMaKhoanThu(), SoTien.hienThi(cu) + " -> " + SoTien.hienThi(donGia)
                + " từ tháng " + f.thang() + "/" + f.nam());
        return k;
    }

    @YeuCauQuyen(ghi = KhoanThu.class)
    @TheoLuat(LuatThuPhi.SuaKhoanThu.class)
    @DieuTietTheo(KhoanThu.class)
    public KhoanThu capNhat(Long id, @Valid SuaKhoanThuForm f) {
        KhoanThu k = db.layDeSua(KhoanThu.class, id, f.phienBan());
        if (k.isNgungApDung() != f.ngungApDung()) {
            nhatKy.ghi(f.ngungApDung() ? "NGUNG_KHOAN_THU" : "AP_DUNG_LAI_KHOAN_THU", k.getMaKhoanThu(), f.tenKhoanThu());
        }
        k.capNhat(f.tenKhoanThu(), f.ghiChu(), f.ngungApDung());
        return k;
    }

    @YeuCauQuyen(doc = KhoanThu.class, ghi = DotDongGop.class)
    @TheoLuat(LuatThuPhi.MoDot.class)
    @DieuTietTheo(KhoanThu.class)
    public DotDongGop moDot(Long khoanThuId, @Valid DotDongGopForm f, String nguoiMo) {
        KhoanThu k = db.lay(canDua(KhoanThu.class, khoanThuId)).mot(KhoanThu.class, khoanThuId);
        return db.them(new DotDongGop(k, f.getTenDot(), NgayThang.doc(f.getNgayBatDau()), NgayThang.doc(f.getNgayKetThuc()), nguoiMo));
    }
}
