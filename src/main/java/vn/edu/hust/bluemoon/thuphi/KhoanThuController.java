package vn.edu.hust.bluemoon.thuphi;

import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.hust.bluemoon.chung.LoiForm;
import vn.edu.hust.bluemoon.chung.NghiepVuException;

@Controller
@RequestMapping("/khoan-thu")
public class KhoanThuController {

    private final KhoanThuService khoanThuService;
    private final KyThuService kyThuService;
    private final Clock clock;

    public KhoanThuController(KhoanThuService khoanThuService, KyThuService kyThuService, Clock clock) {
        this.khoanThuService = khoanThuService;
        this.kyThuService = kyThuService;
        this.clock = clock;
    }

    @GetMapping
    public String danhSach(Model model) {
        model.addAttribute("dsKhoanThu", khoanThuService.danhSach());
        return "khoan-thu/danh-sach";
    }

    @GetMapping("/them")
    public String formThem(Model model) {
        KhoanThuForm f = new KhoanThuForm();
        f.setLoai(LoaiKhoanThu.BAT_BUOC);
        f.setCachTinh(CachTinh.THEO_DIEN_TICH);
        model.addAttribute("form", f);
        return moForm(model);
    }

    /** US-008 */
    @PostMapping
    public String them(@ModelAttribute("form") KhoanThuForm form, BindingResult br, Principal nguoi, Model model,
                       RedirectAttributes ra) {
        if (br.hasErrors()) return moForm(model);
        try {
            KhoanThu k = khoanThuService.tao(form, nguoi.getName());
            ra.addFlashAttribute("thongBao", "Đã tạo khoản thu " + k.getMaKhoanThu() + " (" + k.getLoai().getTen().toLowerCase() + ")");
            return "redirect:/khoan-thu/" + k.getId();
        } catch (NghiepVuException e) {
            LoiForm.ganVao(br, e);
            return moForm(model);
        }
    }

    @GetMapping("/{id}")
    public String chiTiet(@PathVariable Long id, Model model) {
        return trangChiTiet(id, model);
    }

    /** US-009: lập kỳ; lập trùng tháng đã có thì chỉ bổ sung hộ còn thiếu. */
    @PostMapping("/{id}/ky")
    public String lapKy(@PathVariable Long id, @ModelAttribute("kyForm") KyThuForm form, BindingResult br,
                        Principal nguoi, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) return trangChiTiet(id, model);
        try {
            KetQuaLapKy kq = kyThuService.lapKy(id, form, nguoi.getName());
            ra.addFlashAttribute("thongBao", kq.moTa());
            return "redirect:/ky-thu/" + kq.kyThu().getId();
        } catch (NghiepVuException e) {
            LoiForm.ganVao(br, e);
            return trangChiTiet(id, model);
        }
    }

    /** US-008 AC4 */
    @PostMapping("/{id}/dot")
    public String moDot(@PathVariable Long id, @ModelAttribute("dotForm") DotDongGopForm form, BindingResult br,
                        Principal nguoi, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) return trangChiTiet(id, model);
        try {
            DotDongGop d = khoanThuService.moDot(id, form, nguoi.getName());
            ra.addFlashAttribute("thongBao", "Đã mở đợt " + d.getTenDot());
            return "redirect:/khoan-thu/" + id;
        } catch (NghiepVuException e) {
            LoiForm.ganVao(br, e);
            return trangChiTiet(id, model);
        }
    }

    private String moForm(Model model) {
        model.addAttribute("dsLoai", LoaiKhoanThu.values());
        model.addAttribute("dsCachTinh", CachTinh.values());
        return "khoan-thu/form";
    }

    private String trangChiTiet(Long id, Model model) {
        LocalDate homNay = LocalDate.now(clock);
        model.addAttribute("khoanThu", khoanThuService.lay(id));
        model.addAttribute("dsKy", kyThuService.dsKy(id));
        model.addAttribute("dsDot", khoanThuService.dsDot(id));
        model.addAttribute("homNay", homNay);
        if (!model.containsAttribute("kyForm")) {
            KyThuForm f = new KyThuForm();
            f.setThang(homNay.getMonthValue());
            f.setNam(homNay.getYear());
            model.addAttribute("kyForm", f);
        }
        if (!model.containsAttribute("dotForm")) model.addAttribute("dotForm", new DotDongGopForm());
        return "khoan-thu/chi-tiet";
    }
}
