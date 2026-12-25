package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Nghe các bảng được đọc trong lúc nạp cache, kể cả khi lồng nhiều lần nạp. */
public final class BangDaDoc {
    private static final String TEN = "(?:[a-z_][a-z0-9_$]*+|`(?:[^`]|``)++`|\"(?:[^\"]|\"\")++\")";
    private static final String CHU_THICH = "/\\*(?s:.*?)\\*/|--[^\\r\\n]*";
    private static final String CACH = "(?:\\s|" + CHU_THICH + ")*+";
    private static final Pattern BANG = Pattern.compile(
            "'(?:''|[^'])*+'|" + CHU_THICH + "|\\b(from|join)\\b" + CACH
            + "(?:" + TEN + CACH + "\\." + CACH + ")*+(" + TEN + ")?",
            Pattern.CASE_INSENSITIVE);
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
        for (Matcher m = BANG.matcher(sql); m.find(); ) {
            if (m.group(1) == null) continue; // Chuỗi hoặc chú thích.
            String ten = m.group(2); // Chỉ lấy phần cuối của schema.bảng.
            if (ten == null) {
                // ChotCache không cất kết quả khi có phụ thuộc chưa xác định.
                bang.add("?");
                continue;
            }
            if (ten.startsWith("`") || ten.startsWith("\"")) ten = ten.substring(1, ten.length() - 1);
            bang.add(ten.toLowerCase(Locale.ROOT));
        }
    }
}
