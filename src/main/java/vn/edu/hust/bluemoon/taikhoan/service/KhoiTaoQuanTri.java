package vn.edu.hust.bluemoon.taikhoan.service;

import java.security.SecureRandom;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.baomat.PhienHeThong;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.taikhoan.dto.MatKhauHopLe;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.SoTaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.TaiKhoanTheoTen;

/** Lần chạy đầu (chưa có tài khoản nào) tạo một tài khoản quản trị để đăng nhập và cấp tài khoản cho người khác. */
@Component
@Order(1)
public class KhoiTaoQuanTri implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(KhoiTaoQuanTri.class);
    private static final String MAT_KHAU_CU = "admin12345";

    private final DbGateway db;
    private final PasswordEncoder encoder;
    private final String tenDangNhap;
    private final String matKhau;
    private final boolean nhieuMay;
    private final boolean banDemo;

    public KhoiTaoQuanTri(DbGateway db, PasswordEncoder encoder,
                          @Value("${bluemoon.quan-tri.ten-dang-nhap}") String tenDangNhap,
                          @Value("${bluemoon.quan-tri.mat-khau:}") String matKhau,
                          @Value("${bluemoon.redis.enabled:false}") boolean nhieuMay,
                          @Value("${bluemoon.du-lieu-mau:false}") boolean banDemo) {
        this.db = db;
        this.encoder = encoder;
        this.tenDangNhap = tenDangNhap;
        this.matKhau = matKhau;
        this.nhieuMay = nhieuMay;
        this.banDemo = banDemo;
    }

    @Override
    @DocHeThong
    public void run(ApplicationArguments args) {
        PhienHeThong.chay("tai_khoan:rw", this::khoiTao);
    }

    private void khoiTao() {
        if (db.hoi(new SoTaiKhoan()) > 0) {
            canhBaoMatKhauCu();
            return;
        }
        boolean tuSinh = matKhau.isBlank();
        if (tuSinh && nhieuMay) {
            throw new IllegalStateException("Bắt buộc đặt BLUEMOON_ADMIN_PASSWORD khi chạy nhiều máy chủ");
        }
        if (!tuSinh && !MatKhauHopLe.BoKiemTra.dungDoDai(matKhau)) {
            throw new IllegalStateException("BLUEMOON_ADMIN_PASSWORD không hợp lệ. " + MatKhauHopLe.THONG_BAO);
        }
        String matKhauDung = tuSinh ? sinhMatKhau() : matKhau;
        try {
            db.them(new TaiKhoan(tenDangNhap, encoder.encode(matKhauDung), "Quản trị viên", VaiTro.QUAN_TRI));
        } catch (DataIntegrityViolationException e) {
            log.info("Máy chủ khác vừa tạo tài khoản quản trị");
            return;
        }
        if (tuSinh) {
            log.warn("Đã tạo tài khoản quản trị '{}', mật khẩu: {}  (chỉ hiện một lần, hãy đăng nhập và đổi ngay)", tenDangNhap, matKhauDung);
        } else {
            log.warn("Đã tạo tài khoản quản trị '{}' với mật khẩu trong cấu hình", tenDangNhap);
        }
    }

    /** Bản cũ tạo sẵn admin với một mật khẩu ghi công khai trong tài liệu. */
    private void canhBaoMatKhauCu() {
        if (banDemo) return;
        db.hoiHeThong(new TaiKhoanTheoTen(tenDangNhap))
                .filter(taiKhoan -> encoder.matches(MAT_KHAU_CU, taiKhoan.getMatKhau()))
                .ifPresent(taiKhoan -> log.warn("Tài khoản '{}' vẫn dùng mật khẩu mặc định của bản cũ. Hãy đổi ngay.", tenDangNhap));
    }

    private static String sinhMatKhau() {
        byte[] b = new byte[12];
        new SecureRandom().nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
