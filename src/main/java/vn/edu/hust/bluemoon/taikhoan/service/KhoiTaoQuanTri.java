package vn.edu.hust.bluemoon.taikhoan.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
import vn.edu.hust.bluemoon.taikhoan.gateway.TaiKhoanGateway;

/** Lần chạy đầu (chưa có tài khoản nào) tạo một tài khoản quản trị để đăng nhập và cấp tài khoản cho người khác. */
@Component
@Order(1)
public class KhoiTaoQuanTri implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(KhoiTaoQuanTri.class);

    private final TaiKhoanGateway taiKhoanGateway;
    private final PasswordEncoder encoder;
    private final String tenDangNhap;
    private final String matKhau;

    public KhoiTaoQuanTri(TaiKhoanGateway taiKhoanGateway, PasswordEncoder encoder,
                          @Value("${bluemoon.quan-tri.ten-dang-nhap}") String tenDangNhap,
                          @Value("${bluemoon.quan-tri.mat-khau}") String matKhau) {
        this.taiKhoanGateway = taiKhoanGateway;
        this.encoder = encoder;
        this.tenDangNhap = tenDangNhap;
        this.matKhau = matKhau;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (taiKhoanGateway.count() > 0) return;
        taiKhoanGateway.save(new TaiKhoan(tenDangNhap, encoder.encode(matKhau), "Quản trị viên", VaiTro.QUAN_TRI));
        log.warn("Đã tạo tài khoản quản trị '{}'. Hãy đổi mật khẩu mặc định trước khi bàn giao.", tenDangNhap);
    }
}
