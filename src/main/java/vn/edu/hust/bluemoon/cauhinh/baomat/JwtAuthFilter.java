package vn.edu.hust.bluemoon.cauhinh.baomat;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Xác thực Bearer JWT cho /api/** (hỗ trợ thêm query ?token=... cho SSE EventSource),
 * gắn MDC (reqId, user) để truy vết log, cảnh báo slow request (> 500ms),
 * và luôn dọn sạch ThreadLocal + MDC trong finally sau MỌI HTTP request để tránh rò rỉ trên Tomcat pool.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);
    private static final long NGUONG_CHAM_MS = 500;

    private final JwtService jwtService;
    private final NguonXacThuc taiKhoanCache;

    // Tomcat khởi tạo filter trước khi JPA sẵn sàng. Chỉ cần dữ liệu phiên khi nhận request.
    public JwtAuthFilter(JwtService jwtService, @Lazy NguonXacThuc taiKhoanCache) {
        this.jwtService = jwtService;
        this.taiKhoanCache = taiKhoanCache;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String reqId = request.getHeader("X-Request-Id");
        if (reqId == null || reqId.isBlank() || reqId.length() > 36) {
            reqId = UUID.randomUUID().toString().substring(0, 8);
        }
        MDC.put("reqId", reqId);
        response.setHeader("X-Request-Id", reqId);
        long batDauNs = System.nanoTime();
        String uri = request.getRequestURI();
        try {
            if (uri.startsWith("/api/")
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                String token = layToken(request);
                jwtService.xacThuc(token).ifPresent(info -> {
                    var tk = taiKhoanCache.lay(info.tenDangNhap()).orElse(null);
                    // Khớp cả hoatDong lẫn phienBan để đổi mật khẩu / khóa / đổi vai trò tự thu hồi mọi JWT cũ
                    if (tk != null && tk.hoatDong() && info.phienBan() == tk.phienBan()) {
                        List<SimpleGrantedAuthority> authorities = tk.quyen().stream()
                                .map(SimpleGrantedAuthority::new)
                                .toList();
                        var auth = new UsernamePasswordAuthenticationToken(tk.tenDangNhap(), null, authorities);
                        auth.setDetails(new BoKiemTraQuyen.ThongTinPhienJwt(info.hetHanGiay()));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                        MDC.put("user", tk.tenDangNhap());
                    }
                });
            }
            chain.doFilter(request, response);
        } finally {
            long thoiGianMs = (System.nanoTime() - batDauNs) / 1_000_000L;
            if (thoiGianMs >= NGUONG_CHAM_MS && !"/api/live".equals(uri)) {
                log.warn("Slow request: {} {} -> status={} ({} ms)", request.getMethod(), uri, response.getStatus(), thoiGianMs);
            }
            BoKiemTraQuyen.donDepLuong();
            MDC.clear();
        }
    }

    private static String layToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        if ("/api/live".equals(request.getRequestURI())) {
            return request.getParameter("token");
        }
        return null;
    }
}
