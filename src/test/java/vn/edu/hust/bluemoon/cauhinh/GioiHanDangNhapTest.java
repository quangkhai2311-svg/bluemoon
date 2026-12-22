package vn.edu.hust.bluemoon.cauhinh;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static vn.edu.hust.bluemoon.cauhinh.baomat.GioiHanDangNhap.KetQua.CHO_PHEP;
import static vn.edu.hust.bluemoon.cauhinh.baomat.GioiHanDangNhap.KetQua.DANG_CHAN;
import static vn.edu.hust.bluemoon.cauhinh.baomat.GioiHanDangNhap.KetQua.VUA_CHAN;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import vn.edu.hust.bluemoon.cauhinh.baomat.GioiHanDangNhap;

class GioiHanDangNhapTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

    @Test
    void motMayDemTrongRamVaChiBaoVuaChanMotLan() {
        var g = new GioiHanDangNhap(2, false, redis);
        assertThat(List.of(g.thu("a"), g.thu("a"), g.thu("a"), g.thu("a"))).containsExactly(CHO_PHEP, CHO_PHEP, VUA_CHAN, DANG_CHAN);
        assertThat(g.thu("b")).as("khóa khác không bị vạ lây").isEqualTo(CHO_PHEP);
        g.xoa("a");
        assertThat(g.thu("a")).isEqualTo(CHO_PHEP);
        verifyNoInteractions(redis);
    }

    @Test
    void guiDonCungLucKhongVuotGioiHan() {
        var g = new GioiHanDangNhap(20, false, redis);
        assertThat(IntStream.range(0, 500).parallel().mapToObj(i -> g.thu("a")).filter(k -> k == CHO_PHEP).count()).isEqualTo(20);
    }

    @Test
    void haiMayDemChungQuaRedis() {
        var dem = new AtomicLong();
        when(redis.execute(any(RedisScript.class), eq(List.of("bluemoon:dang-nhap:a")), eq("60"))).thenAnswer(i -> dem.incrementAndGet());
        var may1 = new GioiHanDangNhap(2, true, redis);
        var may2 = new GioiHanDangNhap(2, true, redis);
        assertThat(List.of(may1.thu("a"), may2.thu("a"), may1.thu("a"), may2.thu("a")))
                .containsExactly(CHO_PHEP, CHO_PHEP, VUA_CHAN, DANG_CHAN);
        may1.xoa("a");
        verify(redis).delete("bluemoon:dang-nhap:a");
    }

    @Test
    void redisLoiThiVanChanBangBoDemTrongRam() {
        when(redis.execute(any(RedisScript.class), any(List.class), any())).thenThrow(new RedisConnectionFailureException("mất kết nối"));
        when(redis.delete("bluemoon:dang-nhap:a")).thenThrow(new RedisConnectionFailureException("mất kết nối"));
        var g = new GioiHanDangNhap(1, true, redis);
        assertThat(g.thu("a")).isEqualTo(CHO_PHEP);
        assertThat(g.thu("a")).isEqualTo(VUA_CHAN);
        g.xoa("a");
        assertThat(g.thu("a")).isEqualTo(CHO_PHEP);
    }
}
