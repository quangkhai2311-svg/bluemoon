package vn.edu.hust.bluemoon.thuphi;

import java.security.Principal;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.LoiForm;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.cudan.HoService;

@Controller
@RequestMapping("/nop-tien")
public class NopTienController {

    static final String DA_LUU_TRUOC = "Lần nộp này đã được lưu trước đó; hệ thống không ghi thêm.";

    private final NopTienService nopTienService;
    private final KyThuService kyThuService;
    private final HoService hoService;

    public NopTienController(NopTienService nopTienService, KyThuService kyThuService, HoService hoService) {
        this.nopTienService = nopTienService;
        this.kyThuService = kyThuService;
        this.hoService = hoService;
    }

    /** US-010 AC3: lịch sử nộp tiền; ô tìm hộ để đi tới trang thu tiền của hộ. */
    @GetMapping
    public String lichSu(@RequestParam(name = "q", required = false) String q, Model model) {
        model.addAttribute("dsLanNop", nopTienService.lichSu());
        model.addAttribute("q", q == null ? "" : q.trim());
        if (q != null && !q.isBlank()) model.addAttribute("dsHo", hoService.timKiem(q));
        return "nop-tien/danh-sach";
    }

    /** Các khoản phải thu, số còn thiếu và lịch sử nộp của một hộ. */
    @GetMapping("/ho/{hoId}")
    public String cuaHo(@PathVariable Long hoId, Model model) {
        model.addAttribute("ho", hoService.lay(hoId));
        model.addAttribute("dsPhaiThu", kyThuService.phaiThuCuaHo(hoId));
        model.addAttribute("dsLanNop", nopTienService.lichSuCuaHo(hoId));
        return "nop-tien/ho";
    }

    /** Mỗi lần mở form là một lần nộp mới, mang một mã phiên mới. */
    @GetMapping("/moi")
    public String formMoi(@RequestParam("phaiThu") Long phaiThuId, Model model) {
        NopTienForm f = new NopTienForm();
        f.setKhoanPhaiThuId(phaiThuId);
        f.setMaPhien(UUID.randomUUID().toString());
        KhoanPhaiThu p = kyThuService.layPhaiThu(phaiThuId);
        if (p.isDaLap() && p.getSoConThieu().signum() > 0) f.setSoTien(SoTien.hienThi(p.getSoConThieu()).replace(" đ", ""));
        f.setNguoiNop(p.getHo().getNguoiDaiDien());
        model.addAttribute("form", f);
        return moForm(phaiThuId, model);
    }

    @PostMapping
    public String ghi(@ModelAttribute("form") NopTienForm form, BindingResult br, Principal nguoi, Model model,
                      RedirectAttributes ra) {
        if (form.getKhoanPhaiThuId() == null) throw new KhongTimThayException("Không tìm thấy khoản phải thu");
        if (br.hasErrors()) return moForm(form.getKhoanPhaiThuId(), model);
        KetQuaGhiNop kq;
        try {
            kq = nopTienService.ghi(form, nguoi.getName());
        } catch (NghiepVuException e) {
            LoiForm.ganVao(br, e);
            return moForm(form.getKhoanPhaiThuId(), model);
        } catch (DataIntegrityViolationException e) {
            // hai lần lưu cùng một mã phiên đến gần như cùng lúc: lần sau vướng ràng buộc duy nhất, coi như đã lưu
            LanNop daLuu = nopTienService.timTheoMaPhien(form.getMaPhien()).orElseThrow(() -> e);
            kq = new KetQuaGhiNop(daLuu, true);
        }
        ra.addFlashAttribute(kq.ghiTrung() ? "canhBao" : "thongBao", kq.ghiTrung() ? DA_LUU_TRUOC
                : "Đã ghi " + SoTien.hienThi(kq.lanNop().getSoTien()) + " cho hộ " + kq.lanNop().getKhoanPhaiThu().getHo().getMaHo());
        return "redirect:/nop-tien/" + kq.lanNop().getId();
    }

    @GetMapping("/{id}")
    public String chiTiet(@PathVariable Long id, Model model) {
        LanNop lan = nopTienService.lay(id);
        model.addAttribute("lan", lan);
        model.addAttribute("phaiThu", kyThuService.layPhaiThu(lan.getKhoanPhaiThu().getId()));
        return "nop-tien/chi-tiet";
    }

    private String moForm(Long phaiThuId, Model model) {
        KhoanPhaiThu p = kyThuService.layPhaiThu(phaiThuId);
        model.addAttribute("phaiThu", p);
        model.addAttribute("dsLanNop", nopTienService.lichSuCuaKhoan(phaiThuId));
        return "nop-tien/form";
    }
}
