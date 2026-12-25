package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.MoCong;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.repo.CanHoRepository;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.LanNopRepository;

/** Dữ liệu demo phải nạp được qua đúng các quy tắc nghiệp vụ, không lỗi. */
@SpringBootTest(properties = {"bluemoon.du-lieu-mau=true",
        "spring.datasource.url=jdbc:h2:mem:bluemoon-demo;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
class DuLieuMauTest {

    @Autowired DbGateway db;
    @Autowired CanHoRepository canHoRepo;
    @Autowired HoRepository hoRepo;
    @Autowired NhanKhauRepository nhanKhauRepo;
    @Autowired TaiKhoanRepository taiKhoanRepo;
    @Autowired KhoanThuRepository khoanThuRepo;
    @Autowired KhoanPhaiThuRepository phaiThuRepo;
    @Autowired LanNopRepository lanNopRepo;

    @Test
    @VoiQuyenQuanTri
    void napDuDuLieuMau() {
        assertThat(MoCong.doc(db, CanHo.class, () -> canHoRepo.count())).isEqualTo(12);
        assertThat(MoCong.doc(db, Ho.class, () -> hoRepo.count())).isEqualTo(6);
        assertThat(MoCong.doc(db, NhanKhau.class, () -> nhanKhauRepo.count())).isEqualTo(14);
        assertThat(MoCong.doc(db, NhanKhau.class, () -> nhanKhauRepo.findAll())).filteredOn(n -> n.getTrangThai() == TrangThaiCuTru.DA_CHUYEN_DI).hasSize(1);
        assertThat(MoCong.doc(db, TaiKhoan.class, () -> taiKhoanRepo.count())).isEqualTo(5);
        assertThat(MoCong.doc(db, KhoanThu.class, () -> khoanThuRepo.count())).isEqualTo(3);
        assertThat(MoCong.doc(db, KhoanPhaiThu.class, () -> phaiThuRepo.count())).isEqualTo(12); // 2 khoản bắt buộc × 6 hộ
        assertThat(MoCong.doc(db, LanNop.class, () -> lanNopRepo.count())).isEqualTo(3);
    }
}
