package vn.edu.hust.bluemoon.thuphi.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;

public interface DongGopRepository extends JpaRepository<DongGop, Long> {

    @TraLoi(DongGopTheoMaPhien.class)
    Optional<DongGop> findByMaPhien(String maPhien);

    /** US-015: thực thu đóng góp tự nguyện theo khoản trong khoảng [tu, den) (chỉ tính phiếu hợp lệ). */
    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.DongThongKe(k.maKhoanThu, k.tenKhoanThu, k.loai, count(d), sum(d.soTien))
            from DongGop d join d.dotDongGop dot join dot.khoanThu k
            where d.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich.HOP_LE
              and d.thoiDiem >= :tu and d.thoiDiem < :den
            group by k.maKhoanThu, k.tenKhoanThu, k.loai
            order by k.maKhoanThu""")
    @TraLoi(ThucThuTuNguyen.class)
    List<DongThongKe> thongKe(LocalDateTime tu, LocalDateTime den);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc(d.hinhThuc, count(d), coalesce(sum(d.soTien), 0))
            from DongGop d
            where d.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich.HOP_LE
              and d.thoiDiem >= :tu and d.thoiDiem < :den
            group by d.hinhThuc""")
    @TraLoi(ThucThuTuNguyenTheoHinhThuc.class)
    List<TongHinhThuc> thongKeHinhThuc(LocalDateTime tu, LocalDateTime den);

    String CHON_PHIEU = """
            select new vn.edu.hust.bluemoon.thuphi.dto.DongGopDto(
                d.id, dot.id, dot.tenDot, kt.maKhoanThu, kt.tenKhoanThu,
                h.id, h.maHo, c.maCanHo, coalesce(d.chuHoLucThu, h.nguoiDaiDien), d.soTien, d.nguoiDongGop, d.nguoiThu, d.thoiDiem, d.ghiChu, d.tenNguoiThu,
                d.hinhThuc, d.trangThai, d.lyDoHuy, d.nguoiHuy, d.thoiDiemHuy, d.soLanIn)
            from DongGop d join d.dotDongGop dot join dot.khoanThu kt join d.ho h join h.canHo c
            """;
    String THU_TU = " order by d.thoiDiem desc, d.id desc";
    String CUA_DOT = CHON_PHIEU + " where dot.id = :dotId";

    @Query(CUA_DOT + THU_TU)
    @TraLoi(DongGopCuaDot.class)
    List<DongGopDto> cuaDotDto(Long dotId);

    @Query(CUA_DOT + """
             and (:luc is null or d.thoiDiem < :luc or (d.thoiDiem = :luc and d.id < :sauId))
            """ + THU_TU)
    @TraLoi(LoDongGopCuaDot.class)
    List<DongGopDto> loCuaDot(Long dotId, LocalDateTime luc, Long sauId, Pageable pageable);

    @Query(CHON_PHIEU + " where h.id = :hoId" + THU_TU)
    @TraLoi(DongGopCuaHo.class)
    List<DongGopDto> cuaHoDto(Long hoId);

    @Query(CHON_PHIEU + " where d.id = :id")
    @TraLoi(ThongTinDongGop.class)
    Optional<DongGopDto> layDto(Long id);
}
