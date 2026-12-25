package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.Set;
import java.util.concurrent.Callable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Nghe xem một đoạn việc trên luồng này đọc những bảng nào, lấy từ chính câu SQL được chạy nên không ai khai sót được. */
public final class BangDaDoc {

    private static final Pattern BANG = Pattern.compile("\\b(?:from|join)\\s+([a-z_][a-z0-9_]*)", Pattern.CASE_INSENSITIVE);
    private static final ThreadLocal<Set<String>> DANG_NGHE = new ThreadLocal<>();

    private BangDaDoc() {
    }

    public static <T> T nghe(Set<String> bang, Callable<T> viec) throws Exception {
        Set<String> ngoai = DANG_NGHE.get();
        DANG_NGHE.set(bang);
        try {
            return viec.call();
        } finally {
            if (ngoai == null) DANG_NGHE.remove();
            else {
                ngoai.addAll(bang);
                DANG_NGHE.set(ngoai);
            }
        }
    }

    static void sapChay(String sql) {
        Set<String> bang = DANG_NGHE.get();
        if (bang == null) return;
        for (Matcher m = BANG.matcher(sql); m.find(); ) bang.add(m.group(1).toLowerCase());
    }
}
