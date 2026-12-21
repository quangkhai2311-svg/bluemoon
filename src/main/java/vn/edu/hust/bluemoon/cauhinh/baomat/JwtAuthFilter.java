package vn.edu.hust.bluemoon.cauhinh.baomat;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;

/**
 * Xác thực Bearer JWT cho /api/** (hỗ trợ thêm query ?token=... cho SSE EventSource)
 * và luôn dọn sạch ThreadLocal của BoKiemTraQuyen trong finally sau MỌI HTTP request để tránh rò rỉ trên Tomcat pool.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final TaiKhoanCacheService taiKhoanCache;

    public JwtAuthFilter(JwtService jwtService, TaiKhoanCacheService taiKhoanCache) {
        this.jwtService = jwtService;
        this.taiKhoanCache = taiKhoanCache;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            if (request.getRequestURI().startsWith("/api/")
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
                    }
                });
            }
            chain.doFilter(request, response);
        } finally {
            BoKiemTraQuyen.donDepLuong();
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
