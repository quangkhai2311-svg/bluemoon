package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanForm;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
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

    @BeforeEach
    void xoaCacheCu() {
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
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
    void xacThucJwtHitCacheVaAopChiXoaSauKhiCommit() {
        Cache authCache = cacheManager.getCache(CacheXacThuc.TEN);
        long hitTruoc = nativeL1(authCache).stats().hitCount();

        TaiKhoanForm f = new TaiKhoanForm();
        f.setTenDangNhap("cache_user");
        f.setHoTen("Người dùng Cache");
        f.setMatKhau("matkhau123");
        f.setVaiTro(VaiTro.CHI_XEM);
        TaiKhoan tk = taiKhoanService.dangKy(f);

        // Lần 1 miss (nạp từ DB), lần 2 & 3 hit thẳng RAM
        assertThat(taiKhoanCache.lay("cache_user")).isPresent().get().extracting("hoatDong").isEqualTo(true);
        assertThat(taiKhoanCache.lay("cache_user")).isPresent();
        assertThat(taiKhoanCache.lay("CACHE_USER")).isPresent();
        assertThat(nativeL1(authCache).stats().hitCount()).isGreaterThanOrEqualTo(hitTruoc + 2);

        // Nếu giao dịch bị ROLLBACK giữa chừng -> AOP KHÔNG xóa cache trước commit!
        assertThatThrownBy(() -> txTemplate.executeWithoutResult(status -> {
            taiKhoanService.khoa(tk.getId(), "admin");
            assertThat(authCache.get("cache_user")).isNotNull();
            throw new IllegalStateException("Giả lập lỗi gây rollback");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(authCache.get("cache_user")).isNotNull();

        // Nạp thêm cache của 'admin' để chứng minh khóa 'cache_user' KHÔNG xóa oan cache của 'admin'
        assertThat(taiKhoanCache.lay("admin")).isPresent();

        // Admin khóa tài khoản và COMMIT thật -> AOP afterCommit chỉ evict đúng key 'cache_user', giữ nguyên 'admin'
        taiKhoanService.khoa(tk.getId(), "admin");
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
            assertThat(tqCache.get("mac-dinh")).isNotNull();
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
        tqCache.clear();
        long missTruoc = nativeL1(tqCache).stats().missCount();
        long hitTruoc = nativeL1(tqCache).stats().hitCount();

        var kq = GiaoDichNopTienTest.chayCungLuc(20, () -> tongQuanCache.lay());
        assertThat(kq).hasSize(20);
        // Nhờ @Cacheable(sync = true), 20 luồng cùng miss chỉ có đúng 1 luồng xuống DB tải dữ liệu
        if (tqCache instanceof CaffeineCache) {
            assertThat(nativeL1(tqCache).stats().missCount() - missTruoc).isEqualTo(1L);
        } else {
            // Chế độ 2 tầng L1+L2: các luồng đến sau hit L1 bên trong khóa single-flight
            assertThat(nativeL1(tqCache).stats().hitCount() - hitTruoc).isGreaterThanOrEqualTo(19L);
        }
    }
}
