package vn.edu.hust.bluemoon.cauhinh.cache;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Mỗi module khai báo cache của mình bằng một {@code @Bean} kiểu này: thời hạn, và bảng nào đổi thì xóa mục nào.
 * Tầng cauhinh chỉ gom các khai báo lại, không biết tên bảng hay tên cache cụ thể.
 *
 * @param motMay thời hạn khi chạy một máy; {@code motMay.sauKhiGhi} cũng là thời hạn trên Redis khi chạy cụm
 * @param l1     thời hạn trong RAM từng máy khi chạy cụm
 * @param xoaKhi luật xóa theo bảng bị ghi
 */
public record KhaiBaoCache(String ten, long toiDa, ThoiHan motMay, ThoiHan l1,
                           Map<Class<? extends ThucThe>, LuatXoa> xoaKhi) {

    /** Khóa đặc biệt: xóa cả cache. */
    public static final String TAT_CA = "*";

    /** @param sauKhiGhi hạn tính từ lúc ghi, @param lechNgauNhien phần cộng thêm ngẫu nhiên để không hết hạn đồng loạt, @param sauKhiNghi hạn khi không ai đọc */
    public record ThoiHan(Duration sauKhiGhi, Duration lechNgauNhien, Duration sauKhiNghi) {
        public static ThoiHan giay(long sauKhiGhi, long lechNgauNhien, long sauKhiNghi) {
            return new ThoiHan(Duration.ofSeconds(sauKhiGhi), Duration.ofSeconds(lechNgauNhien), Duration.ofSeconds(sauKhiNghi));
        }
    }

    /** Tên mọi bảng mà cache này được phép đọc. */
    Set<String> bang() {
        return xoaKhi.keySet().stream().map(BangEntity::tenBang).collect(Collectors.toUnmodifiableSet());
    }

    @FunctionalInterface
    public interface LuatXoa {
        /**
         * @param dongDuLieu dòng vừa ghi, hoặc giá trị lệnh ghi trả về; có thể null
         * @param capNhat    true khi khóa để sửa dòng có sẵn, false khi ghi mới
         * @return khóa cần xóa, {@link #TAT_CA} để xóa hết, null nếu không cần xóa
         */
        String khoa(Object dongDuLieu, boolean capNhat);
    }
}
