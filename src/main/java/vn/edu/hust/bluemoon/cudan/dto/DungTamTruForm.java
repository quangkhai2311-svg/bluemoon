package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHopLe;

/** ngayDung là ngày đầu tiên đợt không còn hiệu lực. */
public record DungTamTruForm(@NotBlank(message = "Chưa nhập ngày dừng") @NgayHopLe String ngayDung) {
    public DungTamTruForm {
        ngayDung = Chuoi.chuanHoa(ngayDung);
    }
}
