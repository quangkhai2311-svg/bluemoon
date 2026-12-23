package vn.edu.hust.bluemoon.thuphi.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;

public interface KhoanThuRepository extends JpaRepository<KhoanThu, Long> {

    @TraLoi(MaKhoanThuDaCo.class)
    boolean existsByMaKhoanThuIgnoreCase(String maKhoanThu);

    @EntityGraph(attributePaths = "bangGia")
    @TraLoi(MoiKhoanThu.class)
    List<KhoanThu> findAllByOrderByLoaiAscMaKhoanThuAsc();

    /** Bảng giá đi kèm vì nơi hiển thị đọc nó sau khi giao dịch đã đóng. */
    @EntityGraph(attributePaths = "bangGia")
    @Override
    Optional<KhoanThu> findById(Long id);
}
