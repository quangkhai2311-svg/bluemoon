package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;
import vn.edu.hust.bluemoon.taikhoan.service.KhoiTaoQuanTri;

@ExtendWith(OutputCaptureExtension.class)
class KhoiTaoQuanTriTest {

    private final TaiKhoanRepository kho = mock(TaiKhoanRepository.class);
    /** Cổng giả chỉ chạy thẳng lệnh được đưa vào; quyền và phạm vi đã có test riêng. */
    private final DbGateway db = mock(DbGateway.class, goi -> goi.getArguments().length == 2
            && goi.getArgument(1) instanceof Supplier<?> lenh ? lenh.get() : null);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private void chay(String matKhau, boolean nhieuMay) {
        new KhoiTaoQuanTri(kho, db, encoder, "admin", matKhau, nhieuMay, false).run(null);
    }

    private String matKhauDaLuu() {
        var tk = ArgumentCaptor.forClass(TaiKhoan.class);
        verify(kho).save(tk.capture());
        return tk.getValue().getMatKhau();
    }

    @Test
    void khongDatMatKhauThiSinhNgauNhienVaInMotLan(CapturedOutput log) {
        chay("", false);
        String dong = log.getOut().lines().filter(d -> d.contains("mật khẩu: ")).findFirst().orElseThrow();
        String matKhau = dong.replaceAll(".*mật khẩu: (\\S+).*", "$1");
        assertThat(matKhau).hasSizeGreaterThanOrEqualTo(16).isNotEqualTo("admin12345");
        assertThat(encoder.matches(matKhau, matKhauDaLuu())).isTrue();
    }

    @Test
    void datMatKhauThiDungDungMatKhauDoVaKhongInRa(CapturedOutput log) {
        chay("mat-khau-rieng", true);
        assertThat(encoder.matches("mat-khau-rieng", matKhauDaLuu())).isTrue();
        assertThat(log.getAll()).doesNotContain("mat-khau-rieng");
    }

    @Test
    void nhieuMayMaThieuMatKhauHoacQuaNganThiKhongChay() {
        assertThatThrownBy(() -> chay("", true)).hasMessageContaining("BLUEMOON_ADMIN_PASSWORD");
        assertThatThrownBy(() -> chay("ngan", false)).hasMessageContaining("BLUEMOON_ADMIN_PASSWORD");
        verify(kho, never()).save(any());
    }

    @Test
    void haiMayCungTaoThiMayThuaBoQua() {
        when(kho.save(any())).thenThrow(new DataIntegrityViolationException("trùng"));
        chay("mat-khau-rieng", true);
    }

    @Test
    void banCuConMatKhauMacDinhThiCanhBao(CapturedOutput log) {
        when(kho.count()).thenReturn(1L);
        when(kho.findByTenDangNhapIgnoreCase("admin"))
                .thenReturn(Optional.of(new TaiKhoan("admin", encoder.encode("admin12345"), "Quản trị viên", VaiTro.QUAN_TRI)));
        chay("", false);
        assertThat(log.getAll()).contains("vẫn dùng mật khẩu mặc định");
        verify(kho, never()).save(any());
    }
}
