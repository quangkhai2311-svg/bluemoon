package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.cauhinh.cache.RedisCacheConfig;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.taikhoan.dto.DangKyRequest;
import vn.edu.hust.bluemoon.taikhoan.service.CacheXacThuc;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanService;
import vn.edu.hust.bluemoon.tongquan.service.CacheTongQuan;
import vn.edu.hust.bluemoon.tongquan.service.TongQuanService;

/**
 * Kiểm thử Caffeine Cache (W-TinyLFU) + TuDongXoaCacheAspect:
 * - Cache hit giảm tải DB.
 * - Tầng Service KHÔNG gọi xóa cache thủ công; AOP tự động xóa SAU KHI DB COMMIT (afterCommit)
 *   và không xóa nếu giao dịch bị ROLLBACK.
 */
@SpringBootTest
@VoiQuyenQuanTri
class CacheCaffeineTest {

    @Autowired CacheManager cacheManager;
    @Autowired TaiKhoanCacheService taiKhoanCache;
    @Autowired TaiKhoanService taiKhoanService;
    @Autowired TongQuanService tongQuanCache;
    @Autowired CanHoService canHoService;
    @Autowired TransactionTemplate txTemplate;
    @Autowired JdbcTemplate jdbc;

    @Autowired(required = false) @Qualifier("redisCacheEvictListenerContainer") RedisMessageListenerContainer kenh;
    @Autowired(required = false) StringRedisTemplate redis;

    @BeforeEach
    void xoaCacheCu() throws InterruptedException {
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
        choNhanXongLenhXoa();
    }

    // Kênh xóa dùng một executor FIFO. Đợi tin đánh dấu để lệnh xóa cũ không chen vào giữa hai lần đọc.
    private void choNhanXongLenhXoa() throws InterruptedException {
        if (kenh == null) return;
        var chuDe = new ChannelTopic(RedisCacheConfig.KENH_XOA_CACHE);
        String moc = "@test|" + UUID.randomUUID();
        var daNhan = new CountDownLatch(1);
        MessageListener nghe = (tin, mau) -> {
            if (moc.equals(new String(tin.getBody(), StandardCharsets.UTF_8))) daNhan.countDown();
        };
        kenh.addMessageListener(nghe, chuDe);
        try {
            redis.convertAndSend(chuDe.getTopic(), moc);
            assertThat(daNhan.await(3, TimeUnit.SECONDS)).as("Redis đã xử lý các lệnh xóa trước đó").isTrue();
        } finally {
            kenh.removeMessageListener(nghe, chuDe);
        }
    }

    @AfterEach
    void donDep() {
        jdbc.update("delete from can_ho");
        jdbc.update("delete from tai_khoan where ten_dang_nhap <> 'admin'");
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
    }

    @SuppressWarnings("unchecked")
    private static com.github.benmanes.caffeine.cache.Cache<Object, Object> nativeL1(Cache cache) {
        return (com.github.benmanes.caffeine.cache.Cache<Object, Object>) cache.getNativeCache();
    }

    @Test
    void xacThucJwtHitCacheVaAopChiXoaSauKhiCommit() throws InterruptedException {
        Cache authCache = cacheManager.getCache(CacheXacThuc.TEN);
        long hitTruoc = nativeL1(authCache).stats().hitCount();

        var tk = taiKhoanService.dangKy(new DangKyRequest("cache_user", "Người dùng Cache", "matkhau123", "CHI_XEM"));

        choNhanXongLenhXoa();
        // Lần 1 miss (nạp từ DB), lần 2 & 3 hit thẳng RAM
        assertThat(taiKhoanCache.lay("cache_user")).isPresent().get().extracting("hoatDong").isEqualTo(true);
        assertThat(taiKhoanCache.lay("cache_user")).isPresent();
        assertThat(taiKhoanCache.lay("CACHE_USER")).isPresent();
        assertThat(nativeL1(authCache).stats().hitCount()).isGreaterThanOrEqualTo(hitTruoc + 2);

        // Nếu giao dịch bị ROLLBACK giữa chừng -> AOP KHÔNG xóa cache trước commit!
        assertThatThrownBy(() -> txTemplate.executeWithoutResult(status -> {
            taiKhoanService.khoa(tk.id(), "admin");
            assertThat(nativeL1(authCache).asMap()).as("chưa xóa trước commit").containsKey("cache_user");
            assertThat(authCache.get("cache_user")).as("nhưng không ai lấy được, kể từ lúc bắt đầu ghi").isNull();
            throw new IllegalStateException("Giả lập lỗi gây rollback");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(authCache.get("cache_user")).isNotNull();

        // Nạp thêm cache của 'admin' để chứng minh khóa 'cache_user' KHÔNG xóa oan cache của 'admin'
        assertThat(taiKhoanCache.lay("admin")).isPresent();

        // Admin khóa tài khoản và COMMIT thật -> AOP afterCommit chỉ evict đúng key 'cache_user', giữ nguyên 'admin'
        taiKhoanService.khoa(tk.id(), "admin");
        assertThat(authCache.get("cache_user")).isNull();
        assertThat(authCache.get("admin")).isNotNull();
        assertThat(taiKhoanCache.lay("cache_user")).isPresent().get().extracting("hoatDong").isEqualTo(false);
    }

    @Test
    void tongQuanDashboardHitCacheVaAopTuXoaSauCommitKhiGhiCanHo() {
        Cache tqCache = cacheManager.getCache(CacheTongQuan.TEN);
        long hitTruoc = nativeL1(tqCache).stats().hitCount();

        tongQuanCache.lay();
        tongQuanCache.lay();
        assertThat(nativeL1(tqCache).stats().hitCount()).isGreaterThanOrEqualTo(hitTruoc + 1);

        // Rollback trong transaction -> AOP không xóa cache tổng quan
        assertThatThrownBy(() -> txTemplate.executeWithoutResult(status -> {
            canHoService.tao(CuDanTest.canHo("CH_RB", "70"));
            assertThat(nativeL1(tqCache).asMap()).as("chưa xóa trước commit").containsKey("mac-dinh");
            assertThat(tqCache.get("mac-dinh")).as("nhưng không ai lấy được, kể từ lúc bắt đầu ghi").isNull();
            throw new IllegalStateException("Rollback");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(tqCache.get("mac-dinh")).isNotNull();

        // Ghi thành công và COMMIT -> CanHoService không hề gọi cache, nhưng AOP tự động xóa TONG_QUAN sau commit
        var canHo = canHoService.tao(CuDanTest.canHo("CH_OK", "75"));
        assertThat(tqCache.get("mac-dinh")).isNull();
        assertThat(tongQuanCache.lay().soCanHo()).isEqualTo(1);

        // UPDATE thuộc tính thường (không đổi tổng số căn hộ) -> giữ nguyên cache TONG_QUAN (0 miss thừa)
        canHoService.capNhat(canHo.getId(), CuDanTest.canHo("CH_OK", "80"));
        assertThat(tqCache.get("mac-dinh")).isNotNull();
    }

    @Test
    void chongBaoCacheSingleFlightKhiNhieuLuongMissCungLuc() throws Exception {
        Cache tqCache = cacheManager.getCache(CacheTongQuan.TEN);

        var kq = GiaoDichNopTienTest.chayCungLuc(20, () -> tongQuanCache.lay());
        assertThat(kq).hasSize(20);
        // Mỗi lượt xuống CSDL tạo ra một đối tượng mới, nên cùng một đối tượng nghĩa là đúng một luồng đã đi nạp.
        var khac = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Object, Boolean>());
        khac.addAll(kq);
        assertThat(khac).hasSize(1);
    }
}
