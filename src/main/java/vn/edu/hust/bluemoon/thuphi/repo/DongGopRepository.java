package vn.edu.hust.bluemoon.thuphi.repo;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;

public interface DongGopRepository extends JpaRepository<DongGop, Long> {

    @EntityGraph(attributePaths = {"dot", "dot.khoanThu", "ho", "ho.canHo"})
    @Override
    Optional<DongGop> findById(Long id);

    Optional<DongGop> findByMaPhien(String maPhien);

    @EntityGraph(attributePaths = {"dot", "dot.khoanThu", "ho", "ho.canHo"})
    List<DongGop> findByDotIdOrderByThoiDiemDescIdDesc(Long dotId);

    @Query("""
            select d from DongGop d join fetch d.dot dot join fetch dot.khoanThu join fetch d.ho h join fetch h.canHo
            where h.id = :hoId order by d.thoiDiem desc, d.id desc""")
    List<DongGop> cuaHo(Long hoId);

    @Query("select coalesce(sum(d.soTien), 0) from DongGop d where d.dot.id = :dotId and d.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich.HOP_LE")
    BigDecimal tongCuaDot(Long dotId);

    /** US-015: thực thu đóng góp tự nguyện theo khoản trong khoảng [tu, den) (chỉ tính phiếu hợp lệ). */
    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.DongThongKe(k.maKhoanThu, k.tenKhoanThu, k.loai, count(d), sum(d.soTien))
            from DongGop d join d.dot dot join dot.khoanThu k
            where d.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich.HOP_LE
              and d.thoiDiem >= :tu and d.thoiDiem < :den
            group by k.maKhoanThu, k.tenKhoanThu, k.loai
            order by k.maKhoanThu""")
    List<DongThongKe> thongKe(LocalDateTime tu, LocalDateTime den);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc(d.hinhThuc, count(d), coalesce(sum(d.soTien), 0))
            from DongGop d
            where d.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich.HOP_LE
              and d.thoiDiem >= :tu and d.thoiDiem < :den
            group by d.hinhThuc""")
    List<TongHinhThuc> thongKeHinhThuc(LocalDateTime tu, LocalDateTime den);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.DongGopDto(
                d.id, dot.id, dot.tenDot, kt.maKhoanThu, kt.tenKhoanThu,
                h.id, h.maHo, c.maCanHo, coalesce(d.chuHoLucThu, h.nguoiDaiDien), d.soTien, d.nguoiDong, d.nguoiThu, d.thoiDiem, d.ghiChu, d.tenNguoiThu,
                d.hinhThuc, d.trangThai, d.lyDoHuy, d.nguoiHuy, d.thoiDiemHuy, d.soLanIn)
            from DongGop d join d.dot dot join dot.khoanThu kt join d.ho h join h.canHo c
            where dot.id = :dotId order by d.thoiDiem desc, d.id desc""")
    List<DongGopDto> cuaDotDto(Long dotId);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.DongGopDto(
                d.id, dot.id, dot.tenDot, kt.maKhoanThu, kt.tenKhoanThu,
                h.id, h.maHo, c.maCanHo, coalesce(d.chuHoLucThu, h.nguoiDaiDien), d.soTien, d.nguoiDong, d.nguoiThu, d.thoiDiem, d.ghiChu, d.tenNguoiThu,
                d.hinhThuc, d.trangThai, d.lyDoHuy, d.nguoiHuy, d.thoiDiemHuy, d.soLanIn)
            from DongGop d join d.dot dot join dot.khoanThu kt join d.ho h join h.canHo c
            where h.id = :hoId order by d.thoiDiem desc, d.id desc""")
    List<DongGopDto> cuaHoDto(Long hoId);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.DongGopDto(
                d.id, dot.id, dot.tenDot, kt.maKhoanThu, kt.tenKhoanThu,
                h.id, h.maHo, c.maCanHo, coalesce(d.chuHoLucThu, h.nguoiDaiDien), d.soTien, d.nguoiDong, d.nguoiThu, d.thoiDiem, d.ghiChu, d.tenNguoiThu,
                d.hinhThuc, d.trangThai, d.lyDoHuy, d.nguoiHuy, d.thoiDiemHuy, d.soLanIn)
            from DongGop d join d.dot dot join dot.khoanThu kt join d.ho h join h.canHo c
            where d.id = :id""")
    Optional<DongGopDto> layDto(Long id);
}
