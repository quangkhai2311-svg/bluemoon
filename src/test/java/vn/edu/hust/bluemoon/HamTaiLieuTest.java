package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.RegexPatternTypeFilter;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;

/**
 * Người viết nghiệp vụ chỉ đọc CLAUDE.md và docs/ham, nên hai nơi này phải khớp code:
 * chữ ký nào trong tài liệu cũng có thật, và hàm ghi nào của service cũng có trong tài liệu.
 */
class HamTaiLieuTest {

    private static final String GOC = "vn.edu.hust.bluemoon.";
    private static final Pattern LOP = Pattern.compile("^### `([\\w.]+)`$");
    private static final Pattern DAU_DONG = Pattern.compile("^- (?:Giá trị )?((?:`[^`]+`(?:, )?)+)");
    private static final Pattern MA = Pattern.compile("`([^`]+)`");

    /** Mỗi mục là "tên.lớp#chữ ký". */
    private static Set<String> trongTaiLieu() throws Exception {
        List<Path> tep = new ArrayList<>(List.of(Path.of("CLAUDE.md")));
        try (var ds = Files.list(Path.of("docs/ham"))) {
            ds.sorted().forEach(tep::add);
        }
        Set<String> kq = new LinkedHashSet<>();
        for (Path p : tep) {
            String lop = null;
            for (String dong : Files.readAllLines(p)) {
                if (dong.startsWith("#")) {
                    var m = LOP.matcher(dong);
                    lop = m.matches() ? m.group(1) : null;
                    if (lop != null) kq.add(lop + "#");
                } else if (lop != null && DAU_DONG.matcher(dong).find()) {
                    var dau = DAU_DONG.matcher(dong);
                    dau.find();
                    var ma = MA.matcher(dau.group(1));
                    while (ma.find()) kq.add(lop + "#" + chuan(ma.group(1)));
                }
            }
        }
        return kq;
    }

    /** "static <T> Optional<T> mot(Class<T> loai, Long id)" thành "Optional<T> mot(Class<T>,Long)". */
    private static String chuan(String chuKy) {
        int mo = chuKy.indexOf('(');
        if (mo < 0) return chuKy;
        String dau = chuKy.substring(0, mo).replaceFirst("^static ", "").replaceFirst("^<(?:[^<>]|<[^<>]*>)*> ", "");
        List<String> thamSo = new ArrayList<>();
        int sau = 0, batDau = mo + 1;
        for (int i = mo + 1; i < chuKy.length(); i++) {
            char c = chuKy.charAt(i);
            if (c == '<') sau++;
            if (c == '>') sau--;
            if (sau == 0 && (c == ',' || c == ')')) {
                String t = chuKy.substring(batDau, i).strip();
                if (!t.isEmpty()) thamSo.add(t.substring(0, t.lastIndexOf(' ')).replace("...", "[]"));
                batDau = i + 1;
            }
        }
        return dau + "(" + String.join(",", thamSo) + ")";
    }

    private static String ten(Type t) {
        return t.getTypeName().replaceAll("(?:\\w+[.$])+(?=\\w)", "");
    }

    private static String chuKy(Executable e) {
        String thamSo = Arrays.stream(e.getGenericParameterTypes()).map(HamTaiLieuTest::ten).collect(Collectors.joining(","));
        return (e instanceof Method m ? ten(m.getGenericReturnType()) + " " + m.getName() : e.getDeclaringClass().getSimpleName())
                + "(" + thamSo + ")";
    }

    private static Set<String> coThat(Class<?> lop) {
        Set<String> kq = new LinkedHashSet<>();
        for (Constructor<?> c : lop.getDeclaredConstructors()) if (!Modifier.isPrivate(c.getModifiers())) kq.add(chuKy(c));
        for (Method m : lop.getDeclaredMethods()) if (!Modifier.isPrivate(m.getModifiers())) kq.add(chuKy(m));
        // Câu hỏi là record lồng trong lớp Hoi…; người đọc cần hàm tạo của chúng.
        for (Class<?> c : lop.getDeclaredClasses()) if (c.isRecord()) kq.add(chuKy(c.getDeclaredConstructors()[0]));
        if (lop.isEnum()) for (Object o : lop.getEnumConstants()) kq.add(((Enum<?>) o).name());
        return kq;
    }

    @Test
    void chuKyTrongTaiLieuDeuCoThat() throws Exception {
        List<String> sai = new ArrayList<>();
        for (String muc : trongTaiLieu()) {
            String[] p = muc.split("#", 2);
            Class<?> lop;
            try {
                lop = Class.forName(GOC + p[0]);
            } catch (ClassNotFoundException e) {
                sai.add("không có lớp " + p[0]);
                continue;
            }
            if (!p[1].isEmpty() && !coThat(lop).contains(p[1])) sai.add(muc);
        }
        assertThat(sai).as("tài liệu nhắc tới hàm không có trong code, hãy sửa CLAUDE.md hoặc docs/ham").isEmpty();
    }

    @Test
    void hamGhiCuaServiceDeuCoTrongTaiLieu() throws Exception {
        Set<String> daCo = trongTaiLieu();
        assertThat(daCo).as("đọc được tài liệu").hasSizeGreaterThan(150);
        var quet = new ClassPathScanningCandidateComponentProvider(false);
        quet.addIncludeFilter(new RegexPatternTypeFilter(Pattern.compile(".*\\.service\\.[A-Z]\\w*Service")));
        List<String> thieu = new ArrayList<>();
        for (var bean : quet.findCandidateComponents(GOC.substring(0, GOC.length() - 1))) {
            Class<?> lop = Class.forName(bean.getBeanClassName());
            for (Method m : lop.getDeclaredMethods()) {
                YeuCauQuyen q = m.getAnnotation(YeuCauQuyen.class);
                if (q == null || q.ghi().length + q.ghiXuat().length == 0) continue;
                String muc = lop.getName().substring(GOC.length()) + "#" + chuKy(m);
                if (!daCo.contains(muc)) thieu.add(muc);
            }
        }
        assertThat(thieu).as("hàm ghi mới, hãy thêm vào docs/ham kèm điều nó bảo đảm").isEmpty();
    }

    /** Service chỉ biết repository qua các câu hỏi, nên thiếu câu nào trong tài liệu là người sau viết trùng câu đó. */
    @Test
    void moiCauHoiDeuCoTrongTaiLieu() throws Exception {
        Set<String> daCo = trongTaiLieu();
        List<String> thieu = new ArrayList<>();
        for (String lop : List.of("cudan.truyvan.HoiCuDan", "taikhoan.truyvan.HoiTaiKhoan", "thuphi.truyvan.HoiThuPhi")) {
            for (Class<?> c : Class.forName(GOC + lop).getDeclaredClasses()) {
                String muc = lop + "#" + chuKy(c.getDeclaredConstructors()[0]);
                if (!daCo.contains(muc)) thieu.add(muc);
            }
        }
        assertThat(thieu).as("câu hỏi mới, hãy thêm vào docs/ham").isEmpty();
    }
}
