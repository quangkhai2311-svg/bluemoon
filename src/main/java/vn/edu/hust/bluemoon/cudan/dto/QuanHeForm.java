package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.constraints.NotNull;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;

/** Quan hệ của một nhân khẩu với chủ hộ mới. */
public class QuanHeForm {

    @NotNull(message = "Chưa chọn nhân khẩu")
    private Long nhanKhauId;

    @ToiDaTrim(entity = NhanKhau.class, field = "quanHeChuHo", tenHienThi = "Quan hệ với chủ hộ")
    private String quanHe;

    /** Quan hệ theo ID nhân khẩu; người khai hai lần thì lấy dòng sau. */
    public static Map<Long, String> theoNguoi(List<QuanHeForm> ds) {
        Map<Long, String> kq = new HashMap<>();
        ds.forEach(q -> kq.put(q.nhanKhauId, q.quanHe));
        return kq;
    }

    public Long getNhanKhauId() { return nhanKhauId; }
    public void setNhanKhauId(Long nhanKhauId) { this.nhanKhauId = nhanKhauId; }
    public String getQuanHe() { return quanHe; }
    public void setQuanHe(String quanHe) { this.quanHe = Chuoi.chuanHoa(quanHe); }
}
