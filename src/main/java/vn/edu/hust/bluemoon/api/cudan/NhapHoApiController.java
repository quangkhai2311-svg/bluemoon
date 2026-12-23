package vn.edu.hust.bluemoon.api.cudan;

import java.security.Principal;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hust.bluemoon.api.live.HanhDongLive;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.dto.NhapHoForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.service.NhapHoService;

@RestController
@RequestMapping("/api/ho")
public class NhapHoApiController {

    private final NhapHoService nhapHoService;
    private final LiveService live;

    public NhapHoApiController(NhapHoService nhapHoService, LiveService live) {
        this.nhapHoService = nhapHoService;
        this.live = live;
    }

    /** Nhập hộ {id} vào hộ khác; trả về hộ nhận. */
    @PostMapping("/{id}/nhap")
    public HoDto nhap(@PathVariable("id") Long id, @RequestBody NhapHoForm f, Principal p) {
        Ho hoNhan = nhapHoService.nhap(id, f, p.getName());
        live.phat(Ho.class, HanhDongLive.SUA);
        live.phat(NhanKhau.class, HanhDongLive.CHUYEN_DEN);
        live.phat(TamTruTamVang.class, HanhDongLive.SUA);
        return HoDto.tu(hoNhan);
    }
}
