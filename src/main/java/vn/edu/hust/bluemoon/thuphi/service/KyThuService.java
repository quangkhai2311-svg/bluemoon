package vn.edu.hust.bluemoon.thuphi.service;

import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canDua;
import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canSua;
import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.khoaHet;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietTheo;
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.cudan.dto.SoHoTheoDienTich;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.CanThieuDienTich;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.LoHoDangO;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.SoHoTheoTungDienTich;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.dto.KhoanTrongKy;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhPhaiThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaLapKy;
import vn.edu.hust.bluemoon.thuphi.dto.KyThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.ThangNam;
import vn.edu.hust.bluemoon.thuphi.dto.TinhHinhKy;
import vn.edu.hust.bluemoon.thuphi.dto.XemTruocKy;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.CoKyTrongThang;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.IdKhoanCuaKy;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.IdKy;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.KhoanPhaiThuCuaKy;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.KhoanPhaiThuCuaNhomHo;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.ThemLoKhoan;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.TinhHinhThu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.TrangPhaiThuCuaKy;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.XoaKhoanCuaKy;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.XoaKy;

/**
 * US-009: lập kỳ thu và tính số phải thu từng hộ.
 * Lập lại một kỳ (hoặc lập trùng tháng) chỉ bổ sung hộ chưa có, không tạo dòng trùng (AC2).
 */
@Service
@Transactional
public class KyThuService {

    private static final int SO_HO_MOI_LO = PhanTrang.KICH_THUOC_LO;

    private final DbGateway db;
    private final KhoanThuService khoanThuService;
    private final NhatKyKiemToanService nhatKy;
    private final Clock clock;

    KyThuService(DbGateway db, KhoanThuService khoanThuService, NhatKyKiemToanService nhatKy, Clock clock) {
        this.db = db;
        this.khoanThuService = khoanThuService;
        this.nhatKy = nhatKy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public KyThu lay(Long id) {
        return db.tim(KyThu.class, id);
    }

    public record ChiTietKy(KyThu kyThu, Slice<PhaiThuDto> trangPhaiThu) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietKy chiTietKy(Long kyThuId, Pageable pageable) {
        return new ChiTietKy(lay(kyThuId),
                db.hoi(new TrangPhaiThuCuaKy(kyThuId, pageable)));
    }

    @Transactional(readOnly = true)
    public List<KhoanPhaiThu> dsPhaiThu(Long kyThuId) {
        return db.hoi(new KhoanPhaiThuCuaKy(kyThuId));
    }

    @YeuCauQuyen(doc = {KhoanThu.class, Ho.class}, ghi = KhoanPhaiThu.class, ghiXuat = KyThu.class)
    @TheoLuat(LuatThuPhi.LapKy.class)
    public KetQuaLapKy lapKy(Long khoanThuId, @Valid KyThuForm f, String nguoiLap) {
        // Giữ đọc khoản thu để chặn đổi giá/ngừng áp dụng xen giữa; nếu 2 yêu cầu lập cùng kỳ mới song song, UNIQUE + retry xử lý người sau.
        DaLay d = db.lay(canDua(KhoanThu.class, khoanThuId), canSua(KyThu.class, new IdKy(khoanThuId, f.getNam(), f.getThang())));
        var daCo = d.het(KyThu.class);
        List<Ho> dsHo = hoDangO();
        if (!daCo.isEmpty()) return tinh(daCo.getFirst(), false, dsHo);
        KyThu ky = db.them(new KyThu(d.mot(KhoanThu.class, khoanThuId), f.getNam(), f.getThang(), NgayThang.doc(f.getHanNop()), nguoiLap, LocalDateTime.now(clock)));
        return tinh(ky, true, dsHo);
    }

    /** Tính thử bằng đúng công thức lập kỳ để soát trước. Các hộ cùng diện tích có cùng số tiền nên chỉ cần gom nhóm. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    @YeuCauQuyen(doc = {KhoanThu.class, KyThu.class, KhoanPhaiThu.class, Ho.class})
    public XemTruocKy xemTruoc(Long khoanThuId, @Valid ThangNam ky) {
        KhoanThu k = khoanThuService.lay(khoanThuId);
        LocalDate dauThang = ky.dauThang();
        BigDecimal donGia = k.donGiaLapKy(dauThang);
        long lapDuoc = 0, thieu = 0;
        BigDecimal tong = BigDecimal.ZERO;
        for (SoHoTheoDienTich nhom : db.hoi(new SoHoTheoTungDienTich())) {
            BigDecimal tien = soTien(k.getCachTinh(), donGia, nhom.dienTich());
            if (tien == null) {
                thieu += nhom.soHo();
            } else {
                lapDuoc += nhom.soHo();
                tong = tong.add(tien.multiply(BigDecimal.valueOf(nhom.soHo())));
            }
        }
        LocalDate truoc = dauThang.minusMonths(1);
        TinhHinhKy kyTruoc = db.hoi(new TinhHinhThu(truoc.getYear(), truoc.getMonthValue(), khoanThuId))
                .stream().findFirst().orElse(null);
        return new XemTruocKy(ky.thang(), ky.nam(), donGia, lapDuoc, thieu,
                thieu == 0 ? List.of() : db.hoi(new CanThieuDienTich(PageRequest.of(0, 20))),
                tong, kyTruoc, db.hoi(new CoKyTrongThang(ky.nam(), ky.thang(), khoanThuId)));
    }

    /**
     * Sửa số phải thu của một hộ (miễn giảm, tính sai diện tích), giữ lại số ban đầu và lý do.
     * Đòi cả quyền ghi kỳ thu để người cầm tiền không tự giảm được số phải thu.
     */
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, KyThu.class})
    @DieuTietTheo(KhoanPhaiThu.class)
    @TheoLuat(LuatThuPhi.DieuChinhPhaiThu.class)
    public void dieuChinhPhaiThu(Long id, @Valid DieuChinhPhaiThuForm f) {
        KhoanPhaiThu p = db.layDeSua(KhoanPhaiThu.class, id, f.phienBan());
        BigDecimal cu = p.getSoPhaiThu();
        p.dieuChinh(SoTien.doc(f.soPhaiThuMoi()), f.lyDo());
        nhatKy.ghi("DIEU_CHINH_PHAI_THU", p.getHo().getMaHo() + " " + maKy(p.getKyThu()),
                SoTien.hienThi(cu) + " -> " + SoTien.hienThi(p.getSoPhaiThu()) + ". Lý do: " + f.lyDo());
    }

    /**
     * Xóa kỳ lập nhầm tháng hoặc nhầm đơn giá để lập lại. Giữ kỳ và mọi khoản rồi mới xem phiếu thu,
     * nên không phiếu nào chen vào được.
     */
    @YeuCauQuyen(ghi = {KyThu.class, KhoanPhaiThu.class}, doc = LanNop.class)
    @TheoLuat(LuatThuPhi.HuyKy.class)
    @DieuTietTheo(KyThu.class)
    public void huyKy(Long kyThuId, @Valid HuyGiaoDichForm f) {
        KyThu ky = layCaKy(kyThuId);
        String ma = maKy(ky);
        int soHo = db.chay(new XoaKhoanCuaKy(kyThuId));
        db.chay(new XoaKy(kyThuId));
        nhatKy.ghi("HUY_KY_THU", ma, "Hủy kỳ của " + soHo + " hộ. Lý do: " + f.getLyDo());
    }

    private static String maKy(KyThu ky) {
        return ky.getKhoanThu().getMaKhoanThu() + "-" + ky.getThang() + "/" + ky.getNam();
    }

    /** Bổ sung hộ mới vào kỳ, tính lại các hộ trước đó chưa lập được; hộ đã lập giữ nguyên. */
    @YeuCauQuyen(doc = Ho.class, ghi = KhoanPhaiThu.class, ghiXuat = KyThu.class)
    @TheoLuat(LuatThuPhi.LapLaiKy.class)
    @DieuTietTheo(KyThu.class)
    public KetQuaLapKy lapLai(Long kyThuId) {
        KyThu ky = db.layDeSua(KyThu.class, kyThuId);
        return tinh(ky, false, hoDangO());
    }

    /** Kỳ cùng mọi khoản phải thu của nó: chờ các lần nộp, hủy đang ghi dở xong hẳn, từ đó tổng của kỳ không đổi nữa. */
    private KyThu layCaKy(Long id) {
        return db.lay(canSua(KyThu.class, id), khoaHet(KhoanPhaiThu.class, new IdKhoanCuaKy(id))).mot(KyThu.class, id);
    }

    /** Chốt sổ kỳ thu: khóa mọi thao tác lập lại, ghi nộp, điều chỉnh hoặc hủy phiếu của kỳ này. */
    @YeuCauQuyen(ghi = {KyThu.class, KhoanPhaiThu.class})
    @DieuTietTheo(KyThu.class)
    public KyThu chotKy(Long kyThuId, String nguoiChot) {
        KyThu ky = db.layDeChot(KyThu.class, kyThuId, KhoanPhaiThu.class, new IdKhoanCuaKy(kyThuId));
        ky.chot(nguoiChot, LocalDateTime.now(clock));
        nhatKy.ghi("CHOT_KY_THU", maKy(ky),
                "Chốt sổ kỳ " + ky.getTen());
        return ky;
    }

    /** Mở lại sổ kỳ thu (chỉ Quản trị viên mới có quyền mở khóa sổ kế toán). */
    @YeuCauQuyen(ghi = {KyThu.class, TaiKhoan.class})
    @DieuTietTheo(KyThu.class)
    public KyThu moChotKy(Long kyThuId, String nguoiMo) {
        KyThu ky = db.layDeSua(KyThu.class, kyThuId);
        ky.moChot();
        nhatKy.ghi("MO_CHOT_KY_THU", maKy(ky),
                "Mở lại sổ kỳ " + ky.getTen() + " bởi " + nguoiMo);
        return ky;
    }

    /**
     * Mọi hộ đang ở kèm căn hộ, nạp từng lô. Đọc hết rồi mới ghi: đọc xen với ghi thì ai sửa diện tích hay đóng hộ trong lúc đó
     * cũng làm cả kỳ phải lập lại từ đầu.
     */
    private List<Ho> hoDangO() {
        List<Ho> tatCa = new ArrayList<>();
        List<Ho> lo;
        do {
            lo = db.hoi(new LoHoDangO(tatCa.isEmpty() ? 0 : tatCa.getLast().getId(), PageRequest.of(0, SO_HO_MOI_LO)));
            tatCa.addAll(lo);
        } while (lo.size() == SO_HO_MOI_LO);
        return tatCa;
    }

    private KetQuaLapKy tinh(KyThu ky, boolean kyMoi, List<Ho> tatCa) {
        Long kyId = ky.getId();
        CachTinh cachTinh = ky.getCachTinh();
        BigDecimal donGia = ky.getDonGia();

        int lapMoi = 0, chuaLapDuoc = 0, giuNguyen = 0;
        List<Long> canTinhLai = new ArrayList<>();
        for (int i = 0; i < tatCa.size(); i += SO_HO_MOI_LO) {
            List<Ho> dsHo = tatCa.subList(i, Math.min(tatCa.size(), i + SO_HO_MOI_LO));
            Map<Long, KhoanTrongKy> daCoLo = kyMoi ? Map.of()
                    : db.hoi(new KhoanPhaiThuCuaNhomHo(kyId, dsHo.stream().map(Ho::getId).toList())).stream()
                            .collect(Collectors.toMap(KhoanTrongKy::hoId, Function.identity()));

            List<KhoanPhaiThu> moi = new ArrayList<>(dsHo.size());
            for (Ho ho : dsHo) {
                KhoanTrongKy daCo = daCoLo.get(ho.getId());
                if (daCo != null && daCo.daLap()) {
                    giuNguyen++;
                    continue;
                }
                if (daCo != null) {
                    if (soTien(cachTinh, donGia, ho.getCanHo().getDienTich()) == null) chuaLapDuoc++;
                    else canTinhLai.add(daCo.id());
                    continue;
                }
                KhoanPhaiThu p = new KhoanPhaiThu(ky, ho);
                if (tinhMotHo(p, cachTinh, donGia, ho.getCanHo())) lapMoi++;
                else chuaLapDuoc++;
                moi.add(p);
            }
            db.chay(new ThemLoKhoan(moi));
        }

        // Các hộ trước đó thiếu diện tích, nay đã có. Khoản phải thu đứng sau hộ nên lấy khi đã duyệt hết các lô hộ.
        for (KhoanPhaiThu p : db.lay(canSua(KhoanPhaiThu.class, canTinhLai)).het(KhoanPhaiThu.class)) {
            tinhMotHo(p, cachTinh, donGia, p.getHo().getCanHo());
            lapMoi++;
        }

        KyThu kyKetQua = db.tim(KyThu.class, kyId);
        return new KetQuaLapKy(kyKetQua, kyMoi, lapMoi, chuaLapDuoc, giuNguyen);
    }

    /** AC1: số phải thu = diện tích × đơn giá (làm tròn đến đồng). AC3: thiếu diện tích thì đánh dấu, không ghi 0 đ. */
    private static boolean tinhMotHo(KhoanPhaiThu p, CachTinh cachTinh, BigDecimal donGia, CanHo canHo) {
        BigDecimal dienTich = canHo == null || cachTinh == CachTinh.THEO_HO ? null : canHo.getDienTich();
        BigDecimal tien = soTien(cachTinh, donGia, dienTich);
        if (tien == null) {
            p.chuaLapDuoc("Căn hộ " + (canHo == null ? "" : canHo.getMaCanHo() + " ") + "chưa có diện tích");
            return false;
        }
        p.daLap(dienTich, tien);
        return true;
    }

    /** Null khi tính theo diện tích mà căn hộ chưa có diện tích. */
    private static BigDecimal soTien(CachTinh cachTinh, BigDecimal donGia, BigDecimal dienTich) {
        if (cachTinh == CachTinh.THEO_HO) return SoTien.lamTron(donGia);
        return dienTich == null || dienTich.signum() <= 0 ? null : SoTien.lamTron(dienTich.multiply(donGia));
    }
}
