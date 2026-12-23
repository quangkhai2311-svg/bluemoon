package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Những dòng một thao tác cần, dùng với {@link DbGateway#lay}. Thứ tự viết không quan trọng, DbGateway tự sắp.
 * Truyền câu hỏi thay cho ID khi phải đọc mới biết cần dòng nào (ví dụ mọi người trong hộ): câu hỏi chỉ chạy sau khi các
 * bảng đứng trước đã khóa xong, nên danh sách đọc được không đổi nữa.
 */
public record CanDong<T extends ThucThe>(Class<T> loai, Kieu kieu, Collection<Long> ids, CauHoi<List<Long>> tinhSau, Long phienBanDangXem) {

    enum Kieu { SUA, DUA, KHOA_HET }

    private static <T extends ThucThe> CanDong<T> theoId(Class<T> loai, Kieu kieu, Collection<Long> ids) {
        return new CanDong<>(loai, kieu, ids.stream().filter(Objects::nonNull).toList(), null, null);
    }

    /** Sẽ sửa các dòng này. */
    public static <T extends ThucThe> CanDong<T> canSua(Class<T> loai, Long... ids) {
        return theoId(loai, Kieu.SUA, Arrays.asList(ids));
    }

    public static <T extends ThucThe> CanDong<T> canSua(Class<T> loai, Collection<Long> ids) {
        return theoId(loai, Kieu.SUA, ids);
    }

    public static <T extends ThucThe> CanDong<T> canSua(Class<T> loai, CauHoi<List<Long>> ids) {
        return new CanDong<>(loai, Kieu.SUA, null, ids, null);
    }

    /** Không sửa, nhưng quyết định dựa vào các dòng này, nên không ai được đổi chúng tới khi xong. */
    public static <T extends ThucThe> CanDong<T> canDua(Class<T> loai, Long... ids) {
        return theoId(loai, Kieu.DUA, Arrays.asList(ids));
    }

    /** Khóa cả nhóm lớn để chờ các thao tác đang dở, không nạp dòng nào lên. */
    public static <T extends ThucThe> CanDong<T> khoaHet(Class<T> loai, CauHoi<List<Long>> ids) {
        return new CanDong<>(loai, Kieu.KHOA_HET, null, ids, null);
    }

    /** Từ chối nếu dòng đã đổi kể từ bản người dùng đang xem. Null thì không đối chiếu. */
    public CanDong<T> phienBan(Long dangXem) {
        return new CanDong<>(loai, kieu, ids, tinhSau, dangXem);
    }

    boolean ghi() {
        return kieu != Kieu.DUA;
    }
}
