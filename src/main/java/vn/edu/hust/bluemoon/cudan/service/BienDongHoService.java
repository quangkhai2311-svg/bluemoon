package vn.edu.hust.bluemoon.cudan.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.DongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.dto.TachHoForm;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiBienDong;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;
import vn.edu.hust.bluemoon.cudan.repo.TamTruTamVangRepository;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/**
 * Biến động cấp hộ: đổi chủ hộ, tách hộ, đóng hộ.
 * Thứ tự khóa: hộ trước, nhân khẩu sau theo ID tăng dần. Khóa ghi hộ chặn mọi thao tác thêm bớt người và lập kỳ thu.
 */
@Service
@Transactional
public class BienDongHoService {

    public static final String CHU_HO = "Chủ hộ";

    private final HoService hoService;
    private final NhanKhauRepository nhanKhauRepo;
    private final TamTruTamVangRepository tamTruRepo;
    private final SoBienDong soBienDong;
    private final DieuKienDongHo dieuKienDongHo;
    private final NhatKyKiemToanService nhatKyService;
    private final DbGateway db;

    public BienDongHoService(HoService hoService, NhanKhauRepository nhanKhauRepo, TamTruTamVangRepository tamTruRepo,
                             SoBienDong soBienDong, DieuKienDongHo dieuKienDongHo,
                             NhatKyKiemToanService nhatKyService, DbGateway db) {
        this.hoService = hoService;
        this.nhanKhauRepo = nhanKhauRepo;
        this.tamTruRepo = tamTruRepo;
        this.soBienDong = soBienDong;
        this.dieuKienDongHo = dieuKienDongHo;
        this.nhatKyService = nhatKyService;
        this.db = db;
    }

    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class})
    public Ho doiChuHo(Long hoId, DoiChuHoForm f) {
        KiemTra.tu(f).nemNeuCoLoi();
        Ho ho = hoService.khoaDeSua(hoId, f.getPhienBan());
        Map<Long, NhanKhau> dangO = dangO(hoId);
        NhanKhau moi = dangO.remove(f.getNhanKhauId());
        if (moi == null) throw new NghiepVuException("nhanKhauId", "Người này không còn ở trong hộ");
        if (moi.getId().equals(ho.getChuHoId())) throw new NghiepVuException("nhanKhauId", "Người này đang là chủ hộ rồi");
        Map<Long, String> quanHe = quanHe(f.getThanhVien());
        if (!quanHe.keySet().equals(dangO.keySet())) {
            throw new NghiepVuException("chung", "Danh sách nhân khẩu của hộ đã thay đổi, hãy tải lại trang");
        }
        moi.datQuanHeChuHo(CHU_HO);
        dangO.values().forEach(n -> n.datQuanHeChuHo(quanHe.get(n.getId())));
        String cu = ho.getNguoiDaiDien();
        ho.doiChuHo(moi);
        nhatKyService.ghi("DOI_CHU_HO", ho.getMaHo(),
                "Đổi chủ hộ: " + cu + " -> " + moi.getHoTen() + " (" + moi.getMaNhanKhau() + ")");
        return ho;
    }

    /** Hộ cũ phải còn chủ hộ và ít nhất một người; hộ mới ở căn hộ khác vì phí tính theo căn. */
    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class, BienDong.class, TamTruTamVang.class})
    public Ho tachHo(Long hoId, TachHoForm f, String nguoiGhi) {
        KiemTra kt = KiemTra.tu(f);
        LocalDate ngay = soBienDong.docNgayHieuLuc(kt, "ngayTach", f.getNgayTach());
        kt.nemNeuCoLoi();
        Ho cu = hoService.khoaDeSua(hoId, f.getPhienBan());
        Map<Long, NhanKhau> dangO = dangO(hoId);
        Map<Long, String> quanHe = quanHe(f.getThanhVien());
        kt.neu(!dangO.keySet().containsAll(quanHe.keySet()), "thanhVien", "Có người không còn ở trong hộ, hãy tải lại trang")
          .neu(quanHe.size() >= dangO.size(), "thanhVien",
                  "Phải còn ít nhất một người ở lại; cả hộ cùng chuyển đi thì dùng Đóng hộ")
          .neu(cu.getChuHoId() != null && quanHe.containsKey(cu.getChuHoId()), "thanhVien",
                  "Chủ hộ hiện tại không tách đi được, hãy đổi chủ hộ trước")
          .neu(!quanHe.containsKey(f.getChuHoId()), "chuHoId", "Chủ hộ mới phải nằm trong số người tách đi")
          .nemNeuCoLoi();
        List<NhanKhau> tach = khoaVaKiemTraNgay(kt, "ngayTach", quanHe.keySet().stream().sorted().toList(), ngay);
        kt.nemNeuCoLoi();

        HoForm hf = new HoForm();
        hf.setMaHo(f.getMaHo());
        hf.setCanHoId(f.getCanHoId());
        hf.setSoDienThoai(f.getSoDienThoai());
        NhanKhau chuHoMoi = dangO.get(f.getChuHoId());
        hf.setNguoiDaiDien(chuHoMoi.getHoTen());
        Ho moi = hoService.tao(hf, ngay);
        for (NhanKhau n : tach) {
            soBienDong.ghi(n, cu, LoaiBienDong.CHUYEN_DI, ngay, "Tách sang hộ " + moi.getMaHo(), nguoiGhi);
            n.chuyenDen(moi, n == chuHoMoi ? CHU_HO : quanHe.get(n.getId()));
            soBienDong.ghi(n, moi, LoaiBienDong.CHUYEN_DEN, ngay, "Tách từ hộ " + cu.getMaHo(), nguoiGhi);
        }
        moi.doiChuHo(chuHoMoi);
        nhatKyService.ghi("TACH_HO", cu.getMaHo(), "Tách " + tach.size() + " người sang hộ " + moi.getMaHo()
                + ", chủ hộ " + chuHoMoi.getHoTen());
        db.ghi(TamTruTamVang.class, () -> tamTruRepo.dungKhiChuyenDi(quanHe.keySet(), hoId, ngay));
        return moi;
    }

    /** Giữ lại hộ và lịch sử để tra cứu, trả căn hộ cho hộ sau. Còn nợ thì chưa cho đóng. */
    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class, BienDong.class, TamTruTamVang.class})
    public Ho dongHo(Long hoId, DongHoForm f, String nguoiGhi) {
        KiemTra kt = KiemTra.tu(f);
        LocalDate ngay = soBienDong.docNgayHieuLuc(kt, "ngayDong", f.getNgayDong());
        kt.nemNeuCoLoi();
        Ho ho = hoService.khoaDeSua(hoId, f.getPhienBan());
        long soNo = dieuKienDongHo.soKhoanConNo(hoId);
        List<Long> ids = dangO(hoId).keySet().stream().sorted().toList();
        kt.neu(soNo > 0, "chung", "Hộ còn " + soNo + " khoản chưa nộp đủ, hãy thu hết trước khi đóng hộ")
          .neu(ngay.isBefore(ho.getNgayLap()), "ngayDong",
                  "Ngày đóng phải từ ngày lập hộ " + ho.getNgayLap().format(NgayThang.HIEN_THI) + " trở đi");
        List<NhanKhau> conO = khoaVaKiemTraNgay(kt, "ngayDong", ids, ngay);
        kt.nemNeuCoLoi();
        for (NhanKhau n : conO) {
            n.chuyenDi();
            soBienDong.ghi(n, ho, LoaiBienDong.CHUYEN_DI, ngay, KiemTra.chuanHoa(f.getNoiChuyenDen()), nguoiGhi);
        }
        ho.dong(ngay);
        nhatKyService.ghi("DONG_HO", ho.getMaHo(), "Đóng hộ từ " + ngay.format(NgayThang.HIEN_THI)
                + ", " + conO.size() + " người chuyển đi, trả căn " + ho.getCanHo().getMaCanHo());
        if (!ids.isEmpty()) db.ghi(TamTruTamVang.class, () -> tamTruRepo.dungKhiChuyenDi(ids, hoId, ngay));
        return ho;
    }

    private Map<Long, NhanKhau> dangO(Long hoId) {
        return db.doc(NhanKhau.class, () -> nhanKhauRepo.findByHoIdAndTrangThaiOrderByMaNhanKhauAsc(hoId, TrangThaiCuTru.DANG_O)).stream()
                .collect(Collectors.toMap(NhanKhau::getId, Function.identity()));
    }

    /** Khóa từng người để chờ các lần ghi tạm trú đang dở, vì thao tác đó chỉ khóa nhân khẩu. */
    private List<NhanKhau> khoaVaKiemTraNgay(KiemTra kt, String truong, List<Long> idsTangDan, LocalDate ngay) {
        return idsTangDan.stream().map(id -> {
            NhanKhau n = db.khoaDeGhi(NhanKhau.class, id).orElseThrow();
            soBienDong.kiemTraThuTuNgay(kt, truong, n, ngay);
            return n;
        }).toList();
    }

    private static Map<Long, String> quanHe(List<QuanHeForm> ds) {
        Map<Long, String> kq = new HashMap<>();
        ds.forEach(q -> kq.put(q.getNhanKhauId(), KiemTra.chuanHoa(q.getQuanHe())));
        return kq;
    }
}
