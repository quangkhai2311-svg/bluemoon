package vn.edu.hust.bluemoon.cauhinh.baomat;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Danh tính của chính máy chủ khi khởi động, lúc chưa có ai đăng nhập. DbGateway từ chối mọi lời gọi không rõ là của ai,
 * nên việc khởi tạo cũng phải khai đúng những quyền nó cần.
 */
public final class PhienHeThong {

    public static final String TEN = "he-thong";

    private PhienHeThong() {}

    /** Từ chối nếu luồng đang phục vụ một yêu cầu: mọi yêu cầu HTTP đều có danh tính, ít nhất là khách. */
    public static void chay(String quyenChuoi, Runnable viec) {
        var truoc = SecurityContextHolder.getContext();
        if (truoc.getAuthentication() != null) {
            throw new AccessDeniedException("Phiên hệ thống chỉ dùng khi khởi động, không dùng khi đang phục vụ người dùng");
        }
        var phien = SecurityContextHolder.createEmptyContext();
        phien.setAuthentication(new UsernamePasswordAuthenticationToken(TEN, null,
                QuyenChuoi.moRongAuthorities(quyenChuoi).stream().map(SimpleGrantedAuthority::new).toList()));
        SecurityContextHolder.setContext(phien);
        try {
            viec.run();
        } finally {
            SecurityContextHolder.setContext(truoc);
            BoKiemTraQuyen.donDepLuong();
        }
    }
}
