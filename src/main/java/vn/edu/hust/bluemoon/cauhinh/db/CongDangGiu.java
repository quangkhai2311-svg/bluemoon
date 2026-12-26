package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.hibernate.Session;

/** Các cổng (dòng trong {@code cong_ghi}, mỗi bảng một dòng) mà một giao dịch đang giữ tới lúc commit. */
final class CongDangGiu {

    private final EntityManager em;
    /** true là giữ riêng. */
    private final Map<String, Boolean> giuRiengTheoBang = new HashMap<>();

    CongDangGiu(EntityManager em) {
        this.em = em;
    }

    boolean dangGiu(String bang) {
        return giuRiengTheoBang.containsKey(bang);
    }

    boolean giuRieng(String bang) {
        return giuRiengTheoBang.getOrDefault(bang, false);
    }

    static Map<String, Boolean> rieng(Collection<String> bang) {
        Map<String, Boolean> m = new TreeMap<>();
        bang.forEach(b -> m.put(b, true));
        return m;
    }

    /** Trả về false nếu đã giữ đủ từ trước. Luôn xin theo thứ tự tên. */
    boolean giu(Map<String, Boolean> congCanGiu) {
        List<Map.Entry<String, Boolean>> congConThieu = new TreeMap<>(congCanGiu).entrySet().stream()
                .filter(c -> !giuRiengTheoBang.containsKey(c.getKey()) || c.getValue() && !giuRiengTheoBang.get(c.getKey())).toList();
        for (int i = 0; i < congConThieu.size(); ) {
            boolean giuRieng = congConThieu.get(i).getValue();
            List<String> ten = new ArrayList<>();
            for (; i < congConThieu.size() && congConThieu.get(i).getValue() == giuRieng; i++) ten.add(congConThieu.get(i).getKey());
            int soDongTimThay = em.createNativeQuery("select ten from cong_ghi where ten in (:ten) order by ten" + kieuKhoa(giuRieng))
                    .setParameter("ten", ten).setFlushMode(FlushModeType.COMMIT).getResultList().size();
            if (soDongTimThay != ten.size()) throw new IllegalStateException("cong_ghi thiếu dòng cho " + ten);
            ten.forEach(t -> giuRiengTheoBang.put(t, giuRieng));
        }
        return !congConThieu.isEmpty();
    }

    /** H2 không có khóa đọc nên mọi khóa đều là khóa ghi. */
    private String kieuKhoa(boolean ghi) {
        return ghi || laH2() ? " for update" : " for share";
    }

    boolean laH2() {
        return em.unwrap(Session.class).<Boolean>doReturningWork(c -> "H2".equals(c.getMetaData().getDatabaseProductName()));
    }
}
