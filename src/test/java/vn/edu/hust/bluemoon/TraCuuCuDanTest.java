package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuForm;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiCuTru;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.cudan.service.TraCuuService;

/** Kiểm thử theo AC của US-007 (tra cứu nhân khẩu, tạm trú, tạm vắng). */
@SpringBootTest
@Transactional
@VoiQuyenQuanTri
class TraCuuCuDanTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired TamTruService tamTruService;
    @Autowired TraCuuService traCuuService;
    @Autowired EntityManager em;

    static final LocalDate HOM_NAY = LocalDate.now();

    @BeforeEach
    void chuanBi() {
        Ho h1 = hoService.tao(CuDanTest.ho("H001", canHoService.tao(CuDanTest.canHo("A1203", "75.5")).getId(), "Nguyễn Văn An"));
        Ho h2 = hoService.tao(CuDanTest.ho("H002", canHoService.tao(CuDanTest.canHo("A1204", "60")).getId(), "Lê Văn Cường"));
        nhanKhauService.them(h1.getId(), CuDanTest.nhanKhau("NK001", "Nguyễn Văn An", "1980-01-01"), "canbo");
        NhanKhau binh = nhanKhauService.them(h1.getId(), CuDanTest.nhanKhau("NK002", "Trần Thị Bình", "1982-02-02"), "canbo");
        NhanKhau cuong = nhanKhauService.them(h2.getId(), CuDanTest.nhanKhau("NK003", "Lê Văn Cường", "1990-03-03"), "canbo");
        NhanKhau dung = nhanKhauService.them(h2.getId(), CuDanTest.nhanKhau("NK004", "Phạm Văn Dũng", "1995-04-04"), "canbo");
        tamTruService.ghi(h1.getId(), tamTru(binh, LoaiTamTru.TAM_VANG, "TP Hồ Chí Minh"), "canbo");
        tamTruService.ghi(h2.getId(), tamTru(cuong, LoaiTamTru.TAM_TRU, "Nam Định"), "canbo");
        nhanKhauService.chuyenDi(h2.getId(), dung.getId(), CuDanTest.chuyenDi(CuDanTest.HOM_NAY), "canbo");
    }

    static TamTruForm tamTru(NhanKhau n, LoaiTamTru loai, String diaDiem) {
        TamTruForm f = new TamTruForm();
        f.setNhanKhauId(n.getId());
        f.setLoai(loai);
        f.setTuNgay(HOM_NAY.minusDays(1).toString());
        f.setDenNgay(HOM_NAY.plusDays(30).toString());
        f.setDiaDiem(diaDiem);
        return f;
    }

    static TraCuuForm tieuChi(String maHo, String maCanHo, String hoTen, LoaiCuTru loai) {
        TraCuuForm f = new TraCuuForm();
        f.setMaHo(maHo);
        f.setMaCanHo(maCanHo);
        f.setHoTen(hoTen);
        f.setLoai(loai);
        return f;
    }

    List<String> ma(TraCuuForm f) {
        return traCuuService.traCuu(f.getMaHo(), f.getMaCanHo(), f.getHoTen(), f.getLoai(), 0, 200)
                .stream().map(TraCuuNhanKhauDto::maNhanKhau).toList();
    }

    @Test
    void chuyenHoKetThucTamTruVaKhongMangTheoDiaDiemCu() {
        var nk = traCuuService.traCuu(null, null, null, LoaiCuTru.TAM_TRU, 0, 10).getFirst();
        Long moi = traCuuService.traCuu("H001", null, null, null, 0, 10).getFirst().hoId();
        nhanKhauService.chuyenDi(nk.hoId(), nk.id(), CuDanTest.chuyenDi(CuDanTest.HOM_NAY), "canbo");
        var f = CuDanTest.nhanKhau(nk.maNhanKhau(), nk.hoTen(), nk.ngaySinh().toString());
        f.setNgayChuyenDen(CuDanTest.HOM_NAY);
        var den = nhanKhauService.chuyenDen(moi, f, "canbo");
        assertThat(traCuuService.traCuu("H001", null, nk.hoTen(), null, 0, 10).getFirst().loai())
                .isEqualTo("THUONG_TRU");
        var tepXuat = new java.util.ArrayList<TraCuuNhanKhauDto>();
        traCuuService.duyet("H001", null, nk.hoTen(), null, tepXuat::add);
        assertThat(tepXuat.getFirst().diaDiem()).isNull();
        em.flush();
        em.clear(); // lượt xem sau là một phiên khác, phải đọc từ CSDL
        assertThat(tamTruService.cuaHo(nk.hoId())).extracting(TamTruTamVang::getNgayNgungHieuLuc).containsExactly(HOM_NAY);
        var dot = tamTru(den, LoaiTamTru.TAM_VANG, "Hà Nội");
        dot.setTuNgay(CuDanTest.HOM_NAY);
        tamTruService.ghi(moi, dot, "canbo");
        assertThat(traCuuService.traCuu("H001", null, nk.hoTen(), null, 0, 10))
                .extracting(TraCuuNhanKhauDto::diaDiem).containsExactly("Hà Nội");
    }

    @Nested
    class US007_TraCuuXuatDanhSach {

        @Test
        void AC1_hienDungNhanKhauKhopTieuChi() {
            assertThat(ma(tieuChi(null, null, null, null))).containsExactly("NK001", "NK002", "NK003");
            assertThat(ma(tieuChi(null, null, "bình", null))).containsExactly("NK002");
            assertThat(ma(tieuChi("h001", null, null, null))).containsExactly("NK001", "NK002");
            assertThat(ma(tieuChi(null, "A1204", null, null))).containsExactly("NK003");
            assertThat(ma(tieuChi("H001", null, null, LoaiCuTru.TAM_VANG))).containsExactly("NK002");
            assertThat(ma(tieuChi(null, null, null, LoaiCuTru.TAM_TRU))).containsExactly("NK003");
            assertThat(ma(tieuChi(null, null, null, LoaiCuTru.THUONG_TRU))).containsExactly("NK001");
            assertThat(ma(tieuChi(null, null, null, LoaiCuTru.DA_CHUYEN_DI))).containsExactly("NK004");
            assertThat(traCuuService.traCuu(null, null, null, LoaiCuTru.DA_CHUYEN_DI, 0, 10))
                    .extracting(TraCuuNhanKhauDto::diaDiem).containsExactly("Quận Cầu Giấy");
            assertThat(ma(tieuChi("H002", null, "nguyễn", null))).isEmpty();
        }

        @Test
        void AC1_dongTamTruCoThoiHanVaNoiThuongTru() {
            TraCuuNhanKhauDto d = traCuuService.traCuu(null, null, null, LoaiCuTru.TAM_TRU, 0, 200).getFirst();
            assertThat(d.tenLoai()).isEqualTo("Tạm trú");
            assertThat(d.thoiHan()).contains(" – ");
            assertThat(d.diaDiem()).isEqualTo("Nam Định");
        }

        @Test
        void AC3_khongAiKhopThiTraDanhSachRong() {
            assertThat(ma(tieuChi(null, null, "Không có ai", null))).isEmpty();
        }

        @Test
        void kyTuDacBietKhongThanhKyTuDaiDien() {
            assertThat(ma(tieuChi(null, null, "%", null))).isEmpty();
            assertThat(ma(tieuChi(null, null, "_", null))).isEmpty();
        }
    }
}
