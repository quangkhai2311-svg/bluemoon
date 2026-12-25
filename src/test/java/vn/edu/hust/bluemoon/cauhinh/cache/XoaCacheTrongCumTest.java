package vn.edu.hust.bluemoon.cauhinh.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.cache.concurrent.ConcurrentMapCache;

/** Hai máy chủ chung một Redis: máy này xóa đúng lúc máy kia đang lấy giá trị cũ thì giá trị cũ không được nằm lại. */
class XoaCacheTrongCumTest {

    private static final String KHOA = "an";

    /** Redis giả: L2 và mã đợt dùng chung, tin báo xóa chỉ tới nơi khi gọi {@link #chuyenTin()}. */
    private static final class Cum implements RedisCacheConfig.DotChung {
        volatile boolean mat;
        private volatile String dot = UUID.randomUUID().toString();
        private final Queue<Object> tin = new ConcurrentLinkedQueue<>();
        private final List<RedisCacheConfig.CacheHaiTang> may = new ArrayList<>();
        Runnable ngaySauKhiDocL2 = () -> { };
        final Cache l2 = new ConcurrentMapCache("l2") {
            @Override
            protected Object lookup(Object key) {
                Object v = super.lookup(key);
                Runnable chen = ngaySauKhiDocL2;
                ngaySauKhiDocL2 = () -> { };
                chen.run();
                return v;
            }
        };

        RedisCacheConfig.CacheHaiTang themMay() {
            var m = new RedisCacheConfig.CacheHaiTang("quyen", CacheConfig.taoCaffeineCache("quyen", 10,
                    Duration.ofMinutes(5), Duration.ZERO, Duration.ofMinutes(2)), l2, this);
            may.add(m);
            return m;
        }

        @Override
        public String hienTai() {
            if (mat) throw new RedisConnectionFailureException("mất Redis");
            return dot;
        }

        @Override
        public void sangDotMoi(Object key) {
            if (mat) throw new RedisConnectionFailureException("mất Redis");
            dot = UUID.randomUUID().toString();
            tin.add(key);
        }

        void chuyenTin() {
            for (Object key; (key = tin.poll()) != null; ) {
                for (var m : may) {
                    if ("*".equals(key)) m.xoaL1TatCa();
                    else m.xoaL1Key(key);
                }
            }
        }
    }

    private final Cum cum = new Cum();
    private final RedisCacheConfig.CacheHaiTang mayA = cum.themMay();
    private final RedisCacheConfig.CacheHaiTang mayB = cum.themMay();

    private static String doc(Cache may, String trongCsdl) {
        return may.get(KHOA, () -> trongCsdl);
    }

    @Test
    void mayKhacDungLaiGiaTriTrenRedis() {
        assertThat(doc(mayA, "một")).isEqualTo("một");
        assertThat(doc(mayB, "hai")).as("lấy từ Redis, không đọc CSDL").isEqualTo("một");
    }

    @Test
    void xoaNgaySauKhiMayKhacDocGiaTriCuTuRedis() {
        doc(mayA, "quyền cũ");
        cum.ngaySauKhiDocL2 = () -> {
            mayA.evict(KHOA);
            cum.chuyenTin();
        };
        doc(mayB, "không dùng tới");
        assertThat(doc(mayB, "quyền mới")).isEqualTo("quyền mới");
    }

    @Test
    void xoaKhiMayKhacDocCsdlDoMaTinBaoToiMuon() {
        mayB.get(KHOA, () -> {
            mayA.evict(KHOA);
            return "quyền cũ";
        });
        cum.chuyenTin();
        assertThat(doc(mayB, "quyền mới")).isEqualTo("quyền mới");
        assertThat(doc(mayA, "quyền mới")).isEqualTo("quyền mới");
    }

    @Test
    void xoaHetCungVay() {
        mayB.get(KHOA, () -> {
            mayA.clear();
            return "quyền cũ";
        });
        cum.chuyenTin();
        assertThat(doc(mayB, "quyền mới")).isEqualTo("quyền mới");
        assertThat(doc(mayA, "quyền mới")).isEqualTo("quyền mới");
    }

    /** Từng bỏ luôn lệnh xóa: tài khoản bị khóa lúc Redis chập chờn vẫn dùng được ở máy khác tới khi cache hết hạn. */
    @Test
    void xoaLucMatRedisThiGuiBuKhiCoLai() throws Exception {
        doc(mayA, "quyền cũ");
        doc(mayB, "quyền cũ");
        cum.mat = true;
        mayA.evict(KHOA);
        assertThat(doc(mayA, "quyền mới")).as("máy tự xóa thì thấy ngay").isEqualTo("quyền mới");
        Thread.sleep(1500);
        mayA.clear();
        cum.mat = false;
        assertThat(mayA.get("khác", () -> "x")).as("còn nợ lệnh xóa thì chưa tin Redis").isEqualTo("x");
        for (int i = 0; i < 50 && cum.tin.size() < 2; i++) Thread.sleep(100);
        assertThat(cum.tin).containsExactlyInAnyOrder(KHOA, "*");
        cum.chuyenTin();
        assertThat(doc(mayB, "quyền mới")).isEqualTo("quyền mới");
    }

    @Test
    void ngheLaiDuocSauKhiDutThiBoHetMucTrongRam() {
        doc(mayB, "quyền cũ");
        mayA.evict(KHOA);
        cum.tin.clear();
        assertThat(doc(mayB, "quyền mới")).as("tin mất nên còn mục cũ").isEqualTo("quyền cũ");
        new RedisCacheConfig.NgheXoaCache(new RedisCacheConfig.CacheHaiTangManager(Map.of("quyen", mayB)),
                new NhipNghe(tin -> { }, System::nanoTime)).onChannelSubscribed(new byte[0], 1);
        assertThat(doc(mayB, "quyền mới")).isEqualTo("quyền mới");
    }
}
