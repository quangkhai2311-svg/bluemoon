package vn.edu.hust.bluemoon.thuphi;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/ky-thu")
public class KyThuController {

    private final KyThuService kyThuService;

    public KyThuController(KyThuService kyThuService) {
        this.kyThuService = kyThuService;
    }

    @GetMapping("/{id}")
    public String chiTiet(@PathVariable Long id, Model model) {
        List<KhoanPhaiThu> ds = kyThuService.dsPhaiThu(id);
        model.addAttribute("ky", kyThuService.lay(id));
        model.addAttribute("dsPhaiThu", ds);
        model.addAttribute("tongPhaiThu", tong(ds.stream().filter(KhoanPhaiThu::isDaLap).map(KhoanPhaiThu::getSoPhaiThu).toList()));
        model.addAttribute("tongDaThu", tong(ds.stream().map(KhoanPhaiThu::getSoDaThu).toList()));
        model.addAttribute("soChuaLapDuoc", ds.stream().filter(p -> !p.isDaLap()).count());
        model.addAttribute("soDaNopDu", ds.stream().filter(KhoanPhaiThu::isDaNopDu).count());
        return "ky-thu/chi-tiet";
    }

    /** US-009 AC2: lập lại không tạo trùng. */
    @PostMapping("/{id}/lap-lai")
    public String lapLai(@PathVariable Long id, RedirectAttributes ra) {
        ra.addFlashAttribute("thongBao", kyThuService.lapLai(id).moTa());
        return "redirect:/ky-thu/" + id;
    }

    private static BigDecimal tong(List<BigDecimal> ds) {
        return ds.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
