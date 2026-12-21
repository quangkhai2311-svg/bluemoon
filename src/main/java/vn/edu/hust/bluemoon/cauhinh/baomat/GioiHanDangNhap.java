package vn.edu.hust.bluemoon.cauhinh.baomat;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Giới hạn tần suất đăng nhập thất bại theo khóa (IP + tên đăng nhập) để chống brute-force mật khẩu:
 * dùng Caffeine cache có giới hạn 10.000 khóa và tự hết hạn sau 1 phút (O(1), không rò rỉ RAM).
 */
@Component
public class GioiHanDangNhap {

    private final int toiDaMoiPhut;
    private final Cache<String, AtomicInteger> boDem = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofMinutes(1))
            .build();

    public GioiHanDangNhap(@Value("${bluemoon.bao-mat.gioi-han-dang-nhap-phut:20}") int toiDaMoiPhut) {
        this.toiDaMoiPhut = Math.max(1, toiDaMoiPhut);
    }

    public boolean biChan(String khoa) {
        AtomicInteger dem = boDem.getIfPresent(khoa);
        return dem != null && dem.get() >= toiDaMoiPhut;
    }

    public void ghiThatBai(String khoa) {
        boDem.get(khoa, k -> new AtomicInteger(0)).incrementAndGet();
    }

    public void xoa(String khoa) {
        boDem.invalidate(khoa);
    }
}
