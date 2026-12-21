package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import vn.edu.hust.bluemoon.cudan.repo.CanHoRepository;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.LanNopRepository;

/** Dữ liệu demo phải nạp được qua đúng các quy tắc nghiệp vụ, không lỗi. */
@SpringBootTest(properties = {"bluemoon.du-lieu-mau=true",
        "spring.datasource.url=jdbc:h2:mem:bluemoon-demo;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
class DuLieuMauTest {

    @Autowired CanHoRepository canHoRepo;
    @Autowired HoRepository hoRepo;
    @Autowired NhanKhauRepository nhanKhauRepo;
    @Autowired TaiKhoanRepository taiKhoanRepo;
    @Autowired KhoanThuRepository khoanThuRepo;
    @Autowired KhoanPhaiThuRepository phaiThuRepo;
    @Autowired LanNopRepository lanNopRepo;

    @Test
    void napDuDuLieuMau() {
        assertThat(canHoRepo.count()).isEqualTo(12);
        assertThat(hoRepo.count()).isEqualTo(6);
        assertThat(nhanKhauRepo.count()).isEqualTo(14);
        assertThat(nhanKhauRepo.findAll()).filteredOn(n -> n.getTrangThai() == TrangThaiCuTru.DA_CHUYEN_DI).hasSize(1);
        assertThat(taiKhoanRepo.count()).isEqualTo(5);
        assertThat(khoanThuRepo.count()).isEqualTo(3);
        assertThat(phaiThuRepo.count()).isEqualTo(12); // 2 khoản bắt buộc × 6 hộ
        assertThat(lanNopRepo.count()).isEqualTo(3);
    }
}
