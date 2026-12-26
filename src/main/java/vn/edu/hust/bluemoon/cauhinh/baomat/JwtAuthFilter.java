package vn.edu.hust.bluemoon.cauhinh.baomat;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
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
 * Xác thực Bearer JWT cho /api/** và /actuator/** (hỗ trợ vé dùng một lần ?ticket=... cho SSE EventSource),
 * gắn MDC (reqId, user) để truy vết log, cảnh báo slow request (> 500ms),
 * và luôn dọn sạch ThreadLocal + MDC trong finally sau MỌI HTTP request để tránh rò rỉ trên Tomcat pool.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);
    private static final long NGUONG_CHAM_MS = 500;
    private static final Pattern MA_YEU_CAU_HOP_LE = Pattern.compile("[A-Za-z0-9._-]{1,36}");

    private final JwtService jwtService;
    private final NguonXacThuc taiKhoanCache;
    private final VeSse veSse;

    // Tomcat khởi tạo filter trước khi JPA sẵn sàng. Chỉ cần dữ liệu phiên khi nhận request.
    public JwtAuthFilter(JwtService jwtService, @Lazy NguonXacThuc taiKhoanCache, VeSse veSse) {
        this.jwtService = jwtService;
        this.taiKhoanCache = taiKhoanCache;
        this.veSse = veSse;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String reqId = request.getHeader("X-Request-Id");
        if (reqId == null || !MA_YEU_CAU_HOP_LE.matcher(reqId).matches()) {
            reqId = UUID.randomUUID().toString().substring(0, 8);
        }
        MDC.put("reqId", reqId);
        response.setHeader("X-Request-Id", reqId);
        long batDauNs = System.nanoTime();
        String uri = request.getRequestURI();
        try {
            if ((uri.startsWith("/api/") || uri.equals("/actuator") || uri.startsWith("/actuator/"))
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                xacThucYeuCau(request).ifPresent(info -> {
                    var taiKhoan = taiKhoanCache.lay(info.tenDangNhap()).orElse(null);
                    // Khớp cả hoatDong lẫn phiên bản xác thực để đổi mật khẩu / khóa / đổi vai trò tự thu hồi mọi JWT cũ
                    if (taiKhoan != null && taiKhoan.hoatDong() && info.phienBan() == taiKhoan.phienBan()) {
                        List<SimpleGrantedAuthority> authorities = taiKhoan.quyen().stream()
                                .map(SimpleGrantedAuthority::new)
                                .toList();
                        var auth = new UsernamePasswordAuthenticationToken(taiKhoan.tenDangNhap(), null, authorities);
                        auth.setDetails(new BoKiemTraQuyen.ThongTinPhienJwt(info.hetHanGiay(), info.phienBan()));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                        MDC.put("user", taiKhoan.tenDangNhap());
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

    private Optional<JwtService.ThongTinToken> xacThucYeuCau(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return jwtService.xacThuc(header.substring(7).trim());
        }
        if ("/api/live".equals(request.getRequestURI())) {
            String ticket = request.getParameter("ticket");
            if (ticket != null && !ticket.isBlank()) {
                return veSse.doiVe(ticket);
            }
        }
        return Optional.empty();
    }
}
