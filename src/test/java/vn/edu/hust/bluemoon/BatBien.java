package vn.edu.hust.bluemoon;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;

/** Những điều phải luôn đúng trên toàn CSDL, sau bất kỳ chuỗi thao tác nào và dù ai làm. Mỗi câu SQL tìm các dòng sai. */
final class BatBien {

    private static final Map<String, String> CAU = new LinkedHashMap<>();

    static {
        CAU.put("số đã thu lệch với các phiếu còn hiệu lực", """
                select p.id from khoan_phai_thu p where p.so_da_thu <>
                    (select coalesce(sum(l.so_tien), 0) from lan_nop l where l.khoan_phai_thu_id = p.id and l.trang_thai = 'HOP_LE')""");
        CAU.put("thu quá số phải thu", "select id from khoan_phai_thu where so_da_thu > so_phai_thu or so_da_thu < 0");
        CAU.put("phiếu có số tiền không dương", "select id from lan_nop where so_tien <= 0 union all select id from dong_gop where so_tien <= 0");
        CAU.put("tiền lẻ dưới một đồng", """
                select id from lan_nop where so_tien <> floor(so_tien) union all select id from dong_gop where so_tien <> floor(so_tien)
                union all select id from khoan_phai_thu where so_phai_thu <> floor(so_phai_thu)""");
        CAU.put("phiếu đã hủy mà thiếu lý do hoặc người hủy", """
                select id from lan_nop where trang_thai <> 'HOP_LE' and (ly_do_huy is null or nguoi_huy is null or thoi_diem_huy is null)""");
        CAU.put("người còn ở trong hộ đã đóng", """
                select n.id from nhan_khau n join ho h on h.id = n.ho_id where n.trang_thai = 'DANG_O' and h.ngay_dong is not null""");
        CAU.put("chủ hộ không ở trong hộ", """
                select h.id from ho h join nhan_khau n on n.id = h.chu_ho_id where n.ho_id <> h.id or n.trang_thai <> 'DANG_O'""");
        CAU.put("ghi quan hệ Chủ hộ mà không phải chủ hộ, hoặc ngược lại", """
                select n.id from nhan_khau n join ho h on h.id = n.ho_id where n.trang_thai = 'DANG_O'
                and (lower(coalesce(n.quan_he_chu_ho, '')) = 'chủ hộ') <> (coalesce(h.chu_ho_id, 0) = n.id)""");
        CAU.put("tên người đại diện khác tên chủ hộ", """
                select h.id from ho h join nhan_khau n on n.id = h.chu_ho_id where n.ho_ten <> h.nguoi_dai_dien""");
        CAU.put("hai hộ đang ở cùng một căn hộ", """
                select can_ho_id from ho where ngay_dong is null and can_ho_id is not null group by can_ho_id having count(*) > 1""");
        CAU.put("hai người trùng số CCCD", "select min(id) from nhan_khau where so_cccd is not null group by so_cccd having count(*) > 1");
        CAU.put("số CCCD rỗng", "select id from nhan_khau where trim(so_cccd) = ''");
        CAU.put("khoản bắt buộc thiếu đơn giá hoặc cách tính", """
                select id from khoan_thu where loai = 'BAT_BUOC' and (don_gia is null or don_gia <= 0 or cach_tinh is null)""");
        CAU.put("ô bắt buộc để trống", """
                select id from ho where trim(nguoi_dai_dien) = '' or trim(ma_ho) = '' union all select id from nhan_khau where trim(ho_ten) = ''
                union all select id from can_ho where trim(ma_can_ho) = '' union all select id from khoan_thu where trim(ten_khoan_thu) = ''
                union all select id from dot_dong_gop where trim(ten_dot) = ''""");
        CAU.put("tạm trú/tạm vắng ngược ngày", """
                select id from tam_tru_tam_vang where den_ngay < tu_ngay""");
        CAU.put("một người có hai đợt tạm trú/tạm vắng chồng ngày trong cùng hộ", """
                select a.id from tam_tru_tam_vang a join tam_tru_tam_vang b on a.nhan_khau_id = b.nhan_khau_id and a.ho_id = b.ho_id and a.id < b.id
                where a.ngay_dung is null and b.ngay_dung is null and a.tu_ngay <= b.den_ngay and b.tu_ngay <= a.den_ngay""");
        CAU.put("đợt đóng góp ngược ngày", "select id from dot_dong_gop where ngay_ket_thuc < ngay_bat_dau");
        CAU.put("đóng góp ngoài thời gian của đợt", """
                select g.id from dong_gop g join dot_dong_gop d on d.id = g.dot_dong_gop_id
                where cast(g.thoi_diem as date) < d.ngay_bat_dau or cast(g.thoi_diem as date) > d.ngay_ket_thuc""");
        CAU.put("hai kỳ của một khoản thu trong cùng tháng", "select min(id) from ky_thu group by khoan_thu_id, nam, thang having count(*) > 1");
        CAU.put("một hộ có hai khoản trong cùng kỳ", "select min(id) from khoan_phai_thu group by ky_thu_id, ho_id having count(*) > 1");
    }

    private BatBien() {}

    /** Điều bị vi phạm, kèm ID vài dòng sai; rỗng là tốt. */
    static Map<String, List<Long>> viPham(JdbcTemplate jdbc) {
        Map<String, List<Long>> sai = new LinkedHashMap<>();
        CAU.forEach((ten, sql) -> {
            List<Long> id = jdbc.queryForList("select * from (" + sql + ") x limit 5", Long.class);
            if (!id.isEmpty()) sai.put(ten, id);
        });
        return sai;
    }
}
