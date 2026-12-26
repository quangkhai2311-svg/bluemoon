package vn.edu.hust.bluemoon.chung;

import jakarta.persistence.Column;
import jakarta.persistence.Table;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.annotation.AnnotationUtils;

/**
 * Nguồn sự thật duy nhất (Single Source of Truth) cho metadata bảng & cột CSDL trên Entity:
 * - {@link #tenBang(Class)}: đọc trực tiếp từ {@link Table @Table(name = "...")}.
 * - {@link #doDaiCot(Class, String)}: đọc trực tiếp độ dài cột chuỗi từ {@link Column @Column(length = ...)} trên field của Entity.
 * Mọi kết quả đều được cache vĩnh viễn theo vòng đời JVM (O(1), chỉ reflection 1 lần duy nhất).
 */
public final class BangEntity {

    // Cache vĩnh viễn theo vòng đời JVM (không TTL, không evict — chỉ giải phóng khi tắt hệ thống để cập nhật)
    private static final Map<Class<? extends ThucThe>, String> BO_NHO_TEN_BANG = new ConcurrentHashMap<>();
    private static final Map<String, Integer> BO_NHO_DO_DAI_COT = new ConcurrentHashMap<>();

    private BangEntity() {
    }

    public static String tenBang(Class<? extends ThucThe> entityClass) {
        if (entityClass == null) {
            throw new IllegalArgumentException("Entity class không được null");
        }
        return BO_NHO_TEN_BANG.computeIfAbsent(entityClass, BangEntity::docTenBang);
    }

    /** Tên để hiện cho người dùng, khai bằng {@link TenGoi}. */
    public static String tenGoi(Class<? extends ThucThe> loai) {
        TenGoi t = loai.getAnnotation(TenGoi.class);
        return t == null ? "dữ liệu" : t.value();
    }

    public static int doDaiCot(Class<? extends ThucThe> entityClass, String tenTruong) {
        if (entityClass == null || tenTruong == null || tenTruong.isBlank()) {
            throw new IllegalArgumentException("Entity class và tên trường không được rỗng");
        }
        String key = entityClass.getName() + "#" + tenTruong;
        return BO_NHO_DO_DAI_COT.computeIfAbsent(key, k -> docDoDaiCot(entityClass, tenTruong));
    }

    private static String docTenBang(Class<? extends ThucThe> entityClass) {
        Table table = AnnotationUtils.findAnnotation(entityClass, Table.class);
        if (table == null || table.name() == null || table.name().isBlank()) {
            throw new IllegalArgumentException(
                    "Class " + entityClass.getName() + " không khai báo @Table(name = \"...\")");
        }
        return table.name();
    }

    private static int docDoDaiCot(Class<? extends ThucThe> entityClass, String tenTruong) {
        // Đảm bảo entityClass thật sự là JPA @Table Entity
        tenBang(entityClass);
        Field field = timTruong(entityClass, tenTruong);
        if (field == null) {
            throw new IllegalArgumentException(
                    "Entity " + entityClass.getSimpleName() + " không có trường '" + tenTruong + "'");
        }
        if (field.getType() != String.class) {
            throw new IllegalArgumentException(
                    "Trường " + entityClass.getSimpleName() + "." + tenTruong + " không phải kiểu String");
        }
        Column col = field.getAnnotation(Column.class);
        int len = col != null ? col.length() : 255;
        if (len <= 0) {
            throw new IllegalArgumentException(
                    "Độ dài @Column không hợp lệ trên " + entityClass.getSimpleName() + "." + tenTruong);
        }
        return len;
    }

    private static Field timTruong(Class<?> cls, String tenTruong) {
        for (Class<?> cur = cls; cur != null && cur != Object.class; cur = cur.getSuperclass()) {
            try {
                return cur.getDeclaredField(tenTruong);
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }
}
