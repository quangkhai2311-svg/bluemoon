package vn.edu.hust.bluemoon.chung;

/**
 * Marker interface đánh dấu các JPA Entity ({@code @Table}) trong hệ thống.
 * Dùng để khóa kiểu lúc biên dịch ({@code Class<? extends ThucThe>}) trên {@code DbGateway}, {@code BangEntity},
 * {@code @YeuCauQuyen}, {@code @ToiDaTrim}, {@code KiemTra.toiDa}, {@code LiveService} — 0 chi phí runtime.
 */
public interface ThucThe {
}
