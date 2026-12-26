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
import java.util.HashMap;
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
import vn.edu.hust.bluemoon.cudan.dto.HoLapKy;
import vn.edu.hust.bluemoon.cudan.dto.SoHoTheoDienTich;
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
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu.KetQuaTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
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
        List<HoLapKy> dsHo = hoDangO();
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
        TinhHinhKy kyTruoc = tinhHinh(dauThang.minusMonths(1), khoanThuId);
        TinhHinhKy daCo = tinhHinh(dauThang, khoanThuId);
        if (daCo != null) return xemTruocLapLai(daCo, kyTruoc);
        BigDecimal donGia = k.donGiaLapKy(dauThang);
        long soHoLapDuoc = 0, soHoThieuDienTich = 0;
        BigDecimal tong = BigDecimal.ZERO;
        for (SoHoTheoDienTich nhom : db.hoi(new SoHoTheoTungDienTich())) {
            BigDecimal tien = soTien(k.getCachTinh(), donGia, nhom.dienTich());
            if (tien == null) {
                soHoThieuDienTich += nhom.soHo();
            } else {
                soHoLapDuoc += nhom.soHo();
                tong = tong.add(tien.multiply(BigDecimal.valueOf(nhom.soHo())));
            }
        }
        return new XemTruocKy(ky.thang(), ky.nam(), donGia, soHoLapDuoc, soHoThieuDienTich,
                soHoThieuDienTich == 0 ? List.of() : db.hoi(new CanThieuDienTich(PageRequest.of(0, 20))),
                tong, kyTruoc, false);
    }

    private TinhHinhKy tinhHinh(LocalDate thang, Long khoanThuId) {
        return db.hoi(new TinhHinhThu(thang.getYear(), thang.getMonthValue(), khoanThuId))
                .stream().findFirst().orElse(null);
    }

    /** Cộng trên số đã lập, kể cả miễn giảm và hộ đã đóng. Chỉ tính thêm hộ mà lập lại sẽ bổ sung. */
    private XemTruocKy xemTruocLapLai(TinhHinhKy so, TinhHinhKy truoc) {
        KyThu ky = lay(so.kyThuId());
        long soHoLapDuoc = so.soHo() - so.soHoChuaLap();
        long soHoThieuDienTich = 0;
        BigDecimal tong = so.phaiThu();
        List<String> canThieuDienTich = new ArrayList<>();
        long sauId = 0;
        while (true) {
            List<HoLapKy> lo = db.hoi(new LoHoDangO(sauId, PageRequest.of(0, SO_HO_MOI_LO)));
            if (lo.isEmpty()) break;
            var daCo = khoanCuaLo(ky.getId(), lo);
            for (HoLapKy ho : lo) {
                KhoanTrongKy cu = daCo.get(ho.id());
                if (cu != null && cu.daLap()) continue;
                if (ky.isDaChot() && cu == null) continue;
                BigDecimal tien = ky.isDaChot() ? null : soTien(ky.getCachTinh(), ky.getDonGia(), ho.dienTich());
                if (tien == null) {
                    soHoThieuDienTich++;
                    if (canThieuDienTich.size() < 20) canThieuDienTich.add(ho.maCanHo());
                } else {
                    soHoLapDuoc++;
                    tong = tong.add(tien);
                }
            }
            if (lo.size() < SO_HO_MOI_LO) break;
            sauId = lo.getLast().id();
        }
        return new XemTruocKy(ky.getThang(), ky.getNam(), ky.getDonGia(), soHoLapDuoc, soHoThieuDienTich, canThieuDienTich, tong, truoc, true);
    }

    private Map<Long, KhoanTrongKy> khoanCuaLo(Long kyId, List<HoLapKy> lo) {
        return db.hoi(new KhoanPhaiThuCuaNhomHo(kyId, lo.stream().map(HoLapKy::id).toList())).stream()
                .collect(Collectors.toMap(KhoanTrongKy::hoId, Function.identity()));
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
     * Mọi hộ đang ở, đọc từng lô và chỉ lấy ba giá trị cần để tính. Đọc hết rồi mới ghi: đọc xen với ghi thì ai sửa diện tích
     * hay đóng hộ trong lúc đó cũng làm cả kỳ phải lập lại từ đầu. Máy tự khóa đọc các hộ này và hỏi lại trước khi ghi.
     */
    private List<HoLapKy> hoDangO() {
        List<HoLapKy> tatCa = new ArrayList<>();
        List<HoLapKy> motLo;
        do {
            motLo = db.hoi(new LoHoDangO(tatCa.isEmpty() ? 0 : tatCa.getLast().id(), PageRequest.of(0, SO_HO_MOI_LO)));
            tatCa.addAll(motLo);
        } while (motLo.size() == SO_HO_MOI_LO);
        return tatCa;
    }

    /** AC1: số phải thu = diện tích × đơn giá (làm tròn đến đồng). AC3: thiếu diện tích thì đánh dấu, không ghi 0 đ. */
    private KetQuaLapKy tinh(KyThu ky, boolean kyMoi, List<HoLapKy> tatCa) {
        Long kyId = ky.getId();
        CachTinh cachTinh = ky.getCachTinh();
        BigDecimal donGia = ky.getDonGia();

        int lapMoi = 0, chuaLapDuoc = 0, giuNguyen = 0;
        Map<Long, KetQuaTinh> tinhLai = new HashMap<>();
        for (int i = 0; i < tatCa.size(); i += SO_HO_MOI_LO) {
            List<HoLapKy> dsHo = tatCa.subList(i, Math.min(tatCa.size(), i + SO_HO_MOI_LO));
            Map<Long, KhoanTrongKy> daCoLo = kyMoi ? Map.of() : khoanCuaLo(kyId, dsHo);

            List<KetQuaTinh> moi = new ArrayList<>(dsHo.size());
            for (HoLapKy ho : dsHo) {
                KhoanTrongKy daCo = daCoLo.get(ho.id());
                if (daCo != null && daCo.daLap()) {
                    giuNguyen++;
                    continue;
                }
                BigDecimal dienTich = cachTinh == CachTinh.THEO_HO ? null : ho.dienTich();
                KetQuaTinh ketQuaTinh = KhoanPhaiThu.tinhChoHo(kyId, ho.id(), ho.maCanHo(), dienTich, soTien(cachTinh, donGia, dienTich));
                if (ketQuaTinh.daLap()) lapMoi++;
                else chuaLapDuoc++;
                if (daCo == null) moi.add(ketQuaTinh);
                else if (ketQuaTinh.daLap()) tinhLai.put(daCo.id(), ketQuaTinh);
            }
            db.chay(new ThemLoKhoan(moi));
        }

        // Các hộ trước đó thiếu diện tích, nay đã có. Khoản phải thu đứng sau hộ nên lấy khi đã duyệt hết các lô hộ.
        for (KhoanPhaiThu p : db.lay(canSua(KhoanPhaiThu.class, tinhLai.keySet())).het(KhoanPhaiThu.class)) {
            p.capNhatKetQuaTinh(tinhLai.get(p.getId()));
        }

        KyThu kyKetQua = db.tim(KyThu.class, kyId);
        return new KetQuaLapKy(kyKetQua, kyMoi, lapMoi, chuaLapDuoc, giuNguyen);
    }

    /** Null khi tính theo diện tích mà căn hộ chưa có diện tích. */
    private static BigDecimal soTien(CachTinh cachTinh, BigDecimal donGia, BigDecimal dienTich) {
        if (cachTinh == CachTinh.THEO_HO) return SoTien.lamTron(donGia);
        return dienTich == null || dienTich.signum() <= 0 ? null : SoTien.lamTron(dienTich.multiply(donGia));
    }
}
