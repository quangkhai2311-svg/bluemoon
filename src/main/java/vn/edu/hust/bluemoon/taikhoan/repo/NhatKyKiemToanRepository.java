package vn.edu.hust.bluemoon.taikhoan.repo;

import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.*;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.taikhoan.dto.NhatKyDto;
import vn.edu.hust.bluemoon.taikhoan.entity.NhatKyKiemToan;

public interface NhatKyKiemToanRepository extends JpaRepository<NhatKyKiemToan, Long> {

    @Query("""
            select new vn.edu.hust.bluemoon.taikhoan.dto.NhatKyDto(
                n.id, n.thoiDiem, n.nguoiThucHien, n.hanhDong, n.doiTuong, n.chiTiet)
            from NhatKyKiemToan n order by n.thoiDiem desc, n.id desc""")
    @TraLoi(DanhSachNhatKy.class)
    List<NhatKyDto> dsDto(Pageable pageable);
}
