package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;
import org.springframework.util.ReflectionUtils;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** Đưa câu trả lời về dạng so được bằng equals, để {@link KiemTraCuoi} biết hỏi lại có ra kết quả khác không. */
record ChuanTraLoi(EntityManager em) {

    /** Entity rút còn loại và ID, vì nội dung của nó đã được {@link DongDaDoc} so riêng. */
    Object chuan(Object o) {
        return switch (o) {
            case null -> null;
            case ThucThe e -> Hibernate.getClassLazy(e).getSimpleName() + "#" + em.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(e);
            case Optional<?> x -> x.map(this::chuan);
            case Page<?> p -> List.of(chuan(p.getContent()), p.getTotalElements());
            case Slice<?> s -> List.of(chuan(s.getContent()), s.hasNext());
            case Set<?> s -> s.stream().map(this::chuan).collect(Collectors.toCollection(LinkedHashSet::new));
            case Collection<?> c -> c.stream().map(this::chuan).collect(Collectors.toCollection(ArrayList::new));
            case Object[] a -> chuan(List.of(Stream.of(a).map(Optional::ofNullable).toArray()));
            default -> cuaDuAn(o) ? tungTruong(o) : o;
        };
    }

    private static boolean cuaDuAn(Object o) {
        return !(o instanceof Enum) && o.getClass().getName().startsWith("vn.edu.hust.bluemoon.");
    }

    private Object tungTruong(Object o) {
        Map<String, Object> m = new LinkedHashMap<>();
        ReflectionUtils.doWithFields(o.getClass(), f -> {
            ReflectionUtils.makeAccessible(f);
            m.put(f.getName(), chuan(f.get(o)));
        }, f -> !Modifier.isStatic(f.getModifiers()));
        return m;
    }
}
