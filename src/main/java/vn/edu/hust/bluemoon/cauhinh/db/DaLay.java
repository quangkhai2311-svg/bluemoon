package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.TenGoi;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** Các dòng đã khóa và mang dữ liệu mới nhất, trả về từ {@link DbGateway#lay}. */
public final class DaLay {

    private final Map<Class<?>, TreeMap<Long, ThucThe>> dongTheoBang = new HashMap<>();
    private final Set<ThucThe> suaDuoc = Collections.newSetFromMap(new IdentityHashMap<>());

    void themBang(Class<?> loai) {
        dongTheoBang.computeIfAbsent(loai, k -> new TreeMap<>());
    }

    void them(Class<?> loai, Long id, ThucThe d, boolean deSua) {
        dongTheoBang.get(loai).put(id, d);
        if (deSua) suaDuoc.add(d);
    }

    /** Dòng này lấy bằng {@code canSua}, nên được phép sửa. */
    public boolean duocSua(ThucThe d) {
        return suaDuoc.contains(d);
    }

    /** Dòng này; không có trong CSDL thì báo 404 theo {@link TenGoi} của bảng. */
    public <T extends ThucThe> T mot(Class<T> loai, Long id) {
        ThucThe d = id == null ? null : cua(loai).get(id);
        if (d == null) throw khongTimThay(loai);
        return loai.cast(d);
    }

    static KhongTimThayException khongTimThay(Class<? extends ThucThe> loai) {
        return new KhongTimThayException("Không tìm thấy " + BangEntity.tenGoi(loai));
    }

    /** Mọi dòng của bảng đã lấy, ID tăng dần. */
    public <T extends ThucThe> List<T> het(Class<T> loai) {
        return cua(loai).values().stream().map(loai::cast).toList();
    }

    private TreeMap<Long, ThucThe> cua(Class<?> loai) {
        TreeMap<Long, ThucThe> kq = dongTheoBang.get(loai);
        if (kq == null) throw new IllegalStateException("Chưa yêu cầu bảng " + loai.getSimpleName() + " trong db.lay(...)");
        return kq;
    }
}
