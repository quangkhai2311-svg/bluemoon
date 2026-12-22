package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.taikhoan.dto.DoiMatKhauForm;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanForm;
import vn.edu.hust.bluemoon.taikhoan.dto.ThongTinCaNhanForm;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;
import vn.edu.hust.bluemoon.taikhoan.service.CaNhanService;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanService;

/** Kiểm thử theo AC của US-018 (đổi mật khẩu, sửa thông tin cá nhân, chống IDOR tại DbGateway). */
@SpringBootTest
@Transactional
@VoiQuyenQuanTri
class CaNhanTest {

    static final String CU = "matkhau123";
    static final String MOI = "matkhaumoi456";

    @Autowired TaiKhoanService taiKhoanService;
    @Autowired TaiKhoanRepository taiKhoanRepo;
    @Autowired DbGateway db;
    @Autowired CaNhanService caNhanService;
    @Autowired PasswordEncoder encoder;

    @BeforeEach
    void chuanBi() {
        TaiKhoanForm f = new TaiKhoanForm();
        f.setTenDangNhap("thuquy1");
        f.setHoTen("Hoàng Thị Em");
        f.setMatKhau(CU);
        f.setVaiTro(VaiTro.THU_QUY);
        taiKhoanService.dangKy(f);
    }

    static DoiMatKhauForm doi(String cu, String moi, String nhapLai) {
        DoiMatKhauForm f = new DoiMatKhauForm();
        f.setMatKhauCu(cu);
        f.setMatKhauMoi(moi);
        f.setNhapLai(nhapLai);
        return f;
    }

    private static void dangNhapGiaLap(String user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of(() -> "perm:khoan_thu:r")));
    }

    String matKhauDaBam() {
        return db.docCaNhan(TaiKhoan.class, "thuquy1", () -> taiKhoanRepo.findByTenDangNhapIgnoreCase("thuquy1")).orElseThrow().getMatKhau();
    }

    @Nested
    class US018_DoiMatKhauThongTinCaNhan {

        @Test
        void AC1_doiThanhCongThiLanSauChiMatKhauMoiKhop() {
            dangNhapGiaLap("thuquy1");
            caNhanService.doiMatKhau("thuquy1", doi(CU, MOI, MOI));
            assertThat(encoder.matches(CU, matKhauDaBam())).isFalse();
            assertThat(encoder.matches(MOI, matKhauDaBam())).isTrue();
        }

        @Test
        void AC1_doDaiBienTam8Va64KyTuDuocNhan() {
            dangNhapGiaLap("thuquy1");
            String tam = "12345678";
            caNhanService.doiMatKhau("thuquy1", doi(CU, tam, tam));
            String sauTu = "a".repeat(64);
            caNhanService.doiMatKhau("thuquy1", doi(tam, sauTu, sauTu));
            assertThat(encoder.matches(sauTu, matKhauDaBam())).isTrue();
        }

        @Test
        void AC2_saiMatKhauCuNhapLaiKhongKhopHoacDoDaiSaiThiTuChoi() {
            dangNhapGiaLap("thuquy1");
            String truoc = matKhauDaBam();
            assertThat(DongGopTest.loiCua(() -> caNhanService.doiMatKhau("thuquy1", doi("sai-mat-khau", MOI, MOI)), "matKhauCu"))
                    .isEqualTo("Mật khẩu hiện tại không đúng");
            assertThat(DongGopTest.loiCua(() -> caNhanService.doiMatKhau("thuquy1", doi(CU, MOI, MOI + "x")), "nhapLai"))
                    .isEqualTo("Nhập lại không khớp với mật khẩu mới");
            assertThat(DongGopTest.loiCua(() -> caNhanService.doiMatKhau("thuquy1", doi(CU, "1234567", "1234567")), "matKhauMoi"))
                    .isEqualTo("Mật khẩu từ 8 đến 64 ký tự");
            String dai = "a".repeat(65);
            assertThat(DongGopTest.loiCua(() -> caNhanService.doiMatKhau("thuquy1", doi(CU, dai, dai)), "matKhauMoi"))
                    .isEqualTo("Mật khẩu từ 8 đến 64 ký tự");
            assertThat(matKhauDaBam()).isEqualTo(truoc);
        }

        @Test
        void AC3_suaHoTenSoDienThoai() {
            dangNhapGiaLap("thuquy1");
            ThongTinCaNhanForm f = new ThongTinCaNhanForm();
            f.setHoTen("Hoàng Thị Em Mới");
            f.setSoDienThoai("0912 345 678");
            caNhanService.capNhatThongTin("thuquy1", f);
            TaiKhoan tk = db.docCaNhan(TaiKhoan.class, "thuquy1", () -> taiKhoanRepo.findByTenDangNhapIgnoreCase("thuquy1")).orElseThrow();
            assertThat(tk.getHoTen()).isEqualTo("Hoàng Thị Em Mới");
            assertThat(tk.getSoDienThoai()).isEqualTo("0912 345 678");
        }

        @Test
        void AC3_hoTenTrongHoacSoDienThoaiSaiThiTuChoiGiuDuLieuCu() {
            dangNhapGiaLap("thuquy1");
            ThongTinCaNhanForm f = new ThongTinCaNhanForm();
            f.setHoTen(" ");
            f.setSoDienThoai("abc");
            assertThat(DongGopTest.loiCua(() -> caNhanService.capNhatThongTin("thuquy1", f), "hoTen"))
                    .isEqualTo("Chưa nhập họ tên");
            assertThat(db.docCaNhan(TaiKhoan.class, "thuquy1", () -> taiKhoanRepo.findByTenDangNhapIgnoreCase("thuquy1")).orElseThrow().getHoTen()).isEqualTo("Hoàng Thị Em");
        }

        @Test
        void khongDuocSuaTaiKhoanNguoiKhacChongIdor() {
            dangNhapGiaLap("nguoi_khac");
            assertThatThrownBy(() -> caNhanService.doiMatKhau("thuquy1", doi(CU, MOI, MOI)))
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void dangKyMatKhauQua64KyTuThiTuChoi() {
        TaiKhoanForm f = new TaiKhoanForm();
        f.setTenDangNhap("dai");
        f.setHoTen("Dài");
        f.setMatKhau("a".repeat(65));
        f.setVaiTro(VaiTro.CHI_XEM);
        assertThat(DongGopTest.loiCua(() -> taiKhoanService.dangKy(f), "matKhau")).isEqualTo("Mật khẩu từ 8 đến 64 ký tự");
    }
}
