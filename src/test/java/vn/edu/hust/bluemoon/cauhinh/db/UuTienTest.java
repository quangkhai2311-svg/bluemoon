package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.stereotype.Service;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/** Kiểm tra đường đi qua aspect thật, cả retry khi chưa đủ mẫu và khi ID đã nóng. */
class UuTienTest {
    private static void gapMotDeadlock(String ham, Object dau, String nhom, int uuTien, boolean nong) throws Throwable {
        var dieuTiet = mock(DieuTietDeadlock.class);
        var ls = new LichSuTranhChap();
        if (nong) {
            ls.ghi(true, 1);
            ls.ghi(true, 1);
        }
        when(dieuTiet.lichSu(nhom)).thenReturn(ls);
        when(dieuTiet.xepTheoId(any(), anyInt(), anyLong())).thenReturn(DieuTietDeadlock.KHONG_XEP_HANG);
        var chuKy = mock(MethodSignature.class);
        when(chuKy.getMethod()).thenReturn(Arrays.stream(NopTienService.class.getDeclaredMethods())
                .filter(m -> m.getName().equals(ham)).findFirst().orElseThrow());
        var jp = mock(ProceedingJoinPoint.class);
        when(jp.getSignature()).thenReturn(chuKy);
        when(jp.getArgs()).thenReturn(new Object[]{dau});
        when(jp.proceed()).thenAnswer(i -> {
            assertThat(ThuTuKhoa.khoaBoSung()).isFalse();
            throw new CannotAcquireLockException("giả lập", new SQLException("giả lập", "40001", 1213));
        }).thenAnswer(i -> {
            assertThat(ThuTuKhoa.khoaBoSung()).isTrue();
            return "xong";
        });

        var ctx = mock(ApplicationContext.class);
        when(ctx.getBeanNamesForAnnotation(Service.class)).thenReturn(new String[]{"nop"});
        org.mockito.Mockito.doReturn(NopTienService.class).when(ctx).getType("nop");
        var thuTu = mock(ThuTuKhoa.class);
        when(thuTu.khoaCung(LanNop.class)).thenReturn(List.of(ThuTuKhoa.docKhoaCung(LanNop.class.getDeclaredField("khoanPhaiThu"))));
        when(thuTu.khoaCung(KhoanPhaiThu.class)).thenReturn(List.of(ThuTuKhoa.docKhoaCung(KhoanPhaiThu.class.getDeclaredField("kyThu"))));
        var aspect = new ThuLaiKhiDeadlockAspect(dieuTiet, ctx, thuTu);
        aspect.afterSingletonsInstantiated();
        assertThat(aspect.chay(jp)).isEqualTo("xong");
        assertThat(ThuTuKhoa.khoaBoSung()).isFalse();
        var tuLuc = ArgumentCaptor.forClass(Long.class);
        verify(dieuTiet, times(nong ? 2 : 1)).xepTheoId(eq(nhom), eq(uuTien), tuLuc.capture());
        assertThat(tuLuc.getAllValues()).containsOnly(tuLuc.getValue());
        verify(dieuTiet, never()).xepHang(any(), anyInt(), anyLong());
        verify(dieuTiet).biHuy(nhom, List.of("khoan_phai_thu", "lan_nop"), false);
    }

    @Test
    void nopTienCoDiemHuyPhieuKhongKhaiThiBang0() throws Throwable {
        var f = new NopTienForm();
        f.setKhoanPhaiThuId(41L);
        gapMotDeadlock("ghi", f, "khoan_phai_thu#41", 10, true);
        gapMotDeadlock("huy", 42L, "lan_nop#42", 0, true);
        gapMotDeadlock("ghi", f, "khoan_phai_thu#41", 10, false);
    }
}
