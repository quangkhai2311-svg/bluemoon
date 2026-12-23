package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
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
import org.springframework.dao.CannotAcquireLockException;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/** Điểm khai trên hàm service đi tới hàng đợi, và người bị rollback giữ nguyên thời gian đã chờ khi chạy lại. */
class UuTienTest {

    private static void gapMotDeadlock(String ham, int uuTien) throws Throwable {
        var dieuTiet = mock(DieuTietDeadlock.class);
        when(dieuTiet.xepHang(any(), anyInt(), anyLong())).thenReturn(DieuTietDeadlock.KHONG_XEP_HANG);
        var chuKy = mock(MethodSignature.class);
        when(chuKy.getMethod()).thenReturn(Arrays.stream(NopTienService.class.getDeclaredMethods())
                .filter(m -> m.getName().equals(ham)).findFirst().orElseThrow());
        var jp = mock(ProceedingJoinPoint.class);
        when(jp.getSignature()).thenReturn(chuKy);
        when(jp.proceed()).thenThrow(new CannotAcquireLockException("giả lập", new SQLException("giả lập", "40001", 1213)))
                .thenReturn("xong");

        assertThat(new ThuLaiKhiDeadlockAspect(dieuTiet).chay(jp)).isEqualTo("xong");

        var diem = ArgumentCaptor.forClass(Integer.class);
        var tuLuc = ArgumentCaptor.forClass(Long.class);
        verify(dieuTiet, times(2)).xepHang(any(), diem.capture(), tuLuc.capture());
        assertThat(diem.getAllValues()).containsExactly(uuTien, uuTien);
        assertThat(tuLuc.getAllValues().get(0)).isEqualTo(tuLuc.getAllValues().get(1));
        verify(dieuTiet).ghiNhan(List.of("khoan_phai_thu", "lan_nop"));
    }

    @Test
    void nopTienCoDiemHuyPhieuKhongKhaiThiBang0() throws Throwable {
        gapMotDeadlock("ghi", 10);
        gapMotDeadlock("huy", 0);
    }
}
