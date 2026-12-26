package vn.edu.hust.bluemoon.cauhinh.baomat;

import java.util.*;
import vn.edu.hust.bluemoon.chung.NghiepVuException;

/**
 * Bộ phân tích và kiểm tra chuỗi quyền dạng "<bang>:<r|w|e>" (hỗ trợ wildcard "*").
 * Bitmask: r = 1 (đọc), w = 2 (ghi/sửa), e = 4 (thực thi đặc quyền / xuất file).
 */
public final class QuyenChuoi {

    public static final int R = 1;
    public static final int W = 2;
    public static final int E = 4;
    public static final int RWE = R | W | E;
    public static final String PREFIX = "perm:";
    public static final String TOAN_QUYEN = "*:rwe";

    private QuyenChuoi() {
    }

    /** Kiểm tra cú pháp và chuẩn hóa chuỗi quyền khi quản trị tạo/sửa vai trò động. */
    public static String chuanHoaVaKiemTra(String chuoi) {
        if (chuoi == null || chuoi.isBlank()) {
            throw new NghiepVuException("quyenChuoi", "Chưa nhập chuỗi quyền (VD: can_ho:rw,ho:r)");
        }
        Map<String, Integer> map = new LinkedHashMap<>();
        for (String phan : chuoi.split(",")) {
            String p = phan.trim().toLowerCase();
            if (p.isEmpty()) continue;
            String[] bangVaMuc = p.split(":", -1);
            if (bangVaMuc.length != 2 || (!"*".equals(bangVaMuc[0]) && !bangVaMuc[0].matches("[a-z0-9_]+")) || bangVaMuc[1].isEmpty()) {
                throw new NghiepVuException("quyenChuoi", "Định dạng quyền không hợp lệ: '" + p + "' (đúng dạng <bang>:<r|w|e>)");
            }
            int mask = 0;
            for (char c : bangVaMuc[1].toCharArray()) {
                mask |= switch (c) {
                    case 'r' -> R;
                    case 'w' -> W;
                    case 'e' -> E;
                    case '*' -> RWE;
                    default -> throw new NghiepVuException("quyenChuoi", "Ký tự quyền không hợp lệ '" + c + "' (chỉ nhận r, w, e hoặc *)");
                };
            }
            map.merge(bangVaMuc[0], mask, (a, b) -> a | b);
        }
        if (map.isEmpty()) {
            throw new NghiepVuException("quyenChuoi", "Chuỗi quyền không được rỗng");
        }
        StringBuilder sb = new StringBuilder();
        map.forEach((bang, mask) -> {
            if (!sb.isEmpty()) sb.append(',');
            sb.append(bang).append(':');
            if ((mask & R) != 0) sb.append('r');
            if ((mask & W) != 0) sb.append('w');
            if ((mask & E) != 0) sb.append('e');
        });
        return sb.toString();
    }

    /** Chuyển chuỗi quyền sang danh sách Spring GrantedAuthority dạng "perm:<bang>:<r|w|e>". */
    public static List<String> moRongAuthorities(String chuoi) {
        if (chuoi == null || chuoi.isBlank()) return List.of();
        Set<String> kq = new LinkedHashSet<>();
        for (String phan : chuoi.split(",")) {
            String p = phan.trim().toLowerCase();
            String[] bangVaMuc = p.split(":");
            if (bangVaMuc.length != 2) continue;
            String bang = bangVaMuc[0];
            for (char c : bangVaMuc[1].toCharArray()) {
                if (c == '*') {
                    kq.add(PREFIX + bang + ":r");
                    kq.add(PREFIX + bang + ":w");
                    kq.add(PREFIX + bang + ":e");
                } else if (c == 'r' || c == 'w' || c == 'e') {
                    kq.add(PREFIX + bang + ":" + c);
                }
            }
        }
        return List.copyOf(kq);
    }

    /** Chuyển tập authority "perm:<bang>:<r|w|e>" của Authentication hiện tại thành Map<bang, bitmask>. */
    public static Map<String, Integer> tuAuthorities(Collection<String> authorities) {
        Map<String, Integer> map = new HashMap<>();
        for (String a : authorities) {
            if (a.startsWith(PREFIX)) {
                themVaoMap(map, a.substring(PREFIX.length()));
            }
        }
        return map;
    }

    public static boolean thoaMan(Map<String, Integer> quyenCo, String yeuCau) {
        String[] bangVaMuc = yeuCau.trim().toLowerCase().split(":");
        if (bangVaMuc.length != 2) return false;
        int mucCan = 0;
        for (char c : bangVaMuc[1].toCharArray()) {
            mucCan |= switch (c) {
                case 'r' -> R;
                case 'w' -> W;
                case 'e' -> E;
                case '*' -> RWE;
                default -> 0;
            };
        }
        if (mucCan == 0) return false;
        int mucDuocCap = quyenCo.getOrDefault("*", 0) | quyenCo.getOrDefault(bangVaMuc[0], 0);
        return (mucDuocCap & mucCan) == mucCan;
    }

    private static void themVaoMap(Map<String, Integer> map, String rule) {
        String[] bangVaMuc = rule.split(":");
        if (bangVaMuc.length != 2) return;
        int mask = 0;
        for (char c : bangVaMuc[1].toCharArray()) {
            mask |= switch (c) {
                case 'r' -> R;
                case 'w' -> W;
                case 'e' -> E;
                case '*' -> RWE;
                default -> 0;
            };
        }
        map.merge(bangVaMuc[0], mask, (a, b) -> a | b);
    }
}
