package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHopLe;

/** ngayDung là ngày đầu tiên đợt không còn hiệu lực. */
public record KetThucTamTruForm(@NotBlank(message = "Chưa nhập ngày dừng") @NgayHopLe String ngayDung) {
    public KetThucTamTruForm {
        ngayDung = Chuoi.chuanHoa(ngayDung);
    }
}
