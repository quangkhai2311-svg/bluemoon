package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import org.springframework.util.ReflectionUtils;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** Lập sẵn getter và ước lượng số dòng liên quan đến một ID qua @KhoaCung khi dựng service. */
record KeHoachTranhChap(String bang, Method getter, int coSo, boolean themMotCha) {
    static KeHoachTranhChap lap(Method ham, ThuTuKhoa thuTu) {
        DieuTietTheo nhom = ham.getAnnotation(DieuTietTheo.class);
        if (ham.getParameterCount() == 0) throw new IllegalStateException("Thiếu ID: " + ham);
        Class<?> kieuThamSoDau = ham.getParameterTypes()[0];
        Method getter = null;
        if (!nhom.getter().isEmpty()) {
            try {
                getter = kieuThamSoDau.getMethod(nhom.getter());
            } catch (NoSuchMethodException e) {
                throw new IllegalStateException("Không đọc được ID: " + ham, e);
            }
        }
        if ((getter == null ? kieuThamSoDau : getter.getReturnType()) != Long.class) {
            throw new IllegalStateException("ID cần là Long: " + ham);
        }
        Set<Class<?>> bangKhoaGhi = new HashSet<>();
        Set<Class<?>> bangKhoaDoc = new HashSet<>();
        themCha(nhom.value(), thuTu, bangKhoaGhi, bangKhoaDoc);
        return new KeHoachTranhChap(BangEntity.tenBang(nhom.value()), getter, bangKhoaGhi.size() + bangKhoaDoc.size(),
                bangKhoaDoc.size() == 1 && bangKhoaGhi.size() <= 2);
    }

    private static void themCha(Class<? extends ThucThe> loai, ThuTuKhoa thuTu, Set<Class<?>> bangKhoaGhi, Set<Class<?>> bangKhoaDoc) {
        if (!bangKhoaGhi.add(loai)) return;
        for (var cha : thuTu.khoaCung(loai)) {
            if (cha.ghi()) themCha(cha.loai(), thuTu, bangKhoaGhi, bangKhoaDoc);
            else bangKhoaDoc.add(cha.loai());
        }
    }

    String nhom(Object[] args) {
        if (args == null || args.length == 0 || args[0] == null) return null;
        Long id = (Long) (getter == null ? args[0] : ReflectionUtils.invokeMethod(getter, args[0]));
        return id == null ? null : bang + "#" + id;
    }
}
