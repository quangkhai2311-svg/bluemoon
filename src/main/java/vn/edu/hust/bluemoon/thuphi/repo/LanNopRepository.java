package vn.edu.hust.bluemoon.thuphi.repo;


import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;
import vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

public interface LanNopRepository extends JpaRepository<LanNop, Long> {

    @EntityGraph(attributePaths = {"khoanPhaiThu", "khoanPhaiThu.ho", "khoanPhaiThu.ho.canHo", "khoanPhaiThu.kyThu", "khoanPhaiThu.kyThu.khoanThu"})
    @Override
    Optional<LanNop> findById(Long id);

    Optional<LanNop> findByMaPhien(String maPhien);

    @EntityGraph(attributePaths = {"khoanPhaiThu", "khoanPhaiThu.ho", "khoanPhaiThu.ho.canHo", "khoanPhaiThu.kyThu", "khoanPhaiThu.kyThu.khoanThu"})
    List<LanNop> findTop200ByOrderByThoiDiemDescIdDesc();

    @Query("""
            select l from LanNop l
            join fetch l.khoanPhaiThu p join fetch p.ho h join fetch h.canHo join fetch p.kyThu ky join fetch ky.khoanThu
            where h.id = :hoId order by l.thoiDiem desc, l.id desc""")
    List<LanNop> cuaHo(Long hoId);

    @EntityGraph(attributePaths = {"khoanPhaiThu", "khoanPhaiThu.ho", "khoanPhaiThu.kyThu", "khoanPhaiThu.kyThu.khoanThu"})
    List<LanNop> findByKhoanPhaiThuIdOrderByThoiDiemDescIdDesc(Long khoanPhaiThuId);

    long countByKhoanPhaiThuId(Long khoanPhaiThuId);

    /** US-015: thực thu phí bắt buộc theo khoản trong khoảng [tu, den) (chỉ tính phiếu hợp lệ). */
    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.DongThongKe(kt.maKhoanThu, kt.tenKhoanThu, kt.loai, count(l), sum(l.soTien))
            from LanNop l join l.khoanPhaiThu p join p.kyThu ky join ky.khoanThu kt
            where l.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich.HOP_LE
              and l.thoiDiem >= :tu and l.thoiDiem < :den
            group by kt.maKhoanThu, kt.tenKhoanThu, kt.loai
            order by kt.maKhoanThu""")
    List<DongThongKe> thongKe(java.time.LocalDateTime tu, java.time.LocalDateTime den);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc(l.hinhThuc, count(l), coalesce(sum(l.soTien), 0))
            from LanNop l
            where l.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich.HOP_LE
              and l.thoiDiem >= :tu and l.thoiDiem < :den
            group by l.hinhThuc""")
    List<TongHinhThuc> thongKeHinhThuc(java.time.LocalDateTime tu, java.time.LocalDateTime den);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.LanNopDto(
                l.id, p.id, h.maHo, c.maCanHo, coalesce(l.chuHoLucThu, h.nguoiDaiDien), kt.maKhoanThu, kt.tenKhoanThu,
                ky.nam, ky.thang, l.soTien, l.nguoiNop, l.nguoiThu, l.thoiDiem, l.ghiChu, l.tenNguoiThu,
                l.hinhThuc, l.trangThai, l.lyDoHuy, l.nguoiHuy, l.thoiDiemHuy, l.soLanIn)
            from LanNop l join l.khoanPhaiThu p join p.ho h join h.canHo c join p.kyThu ky join ky.khoanThu kt
            order by l.thoiDiem desc, l.id desc""")
    List<LanNopDto> lichSuDto(Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.LanNopDto(
                l.id, p.id, h.maHo, c.maCanHo, coalesce(l.chuHoLucThu, h.nguoiDaiDien), kt.maKhoanThu, kt.tenKhoanThu,
                ky.nam, ky.thang, l.soTien, l.nguoiNop, l.nguoiThu, l.thoiDiem, l.ghiChu, l.tenNguoiThu,
                l.hinhThuc, l.trangThai, l.lyDoHuy, l.nguoiHuy, l.thoiDiemHuy, l.soLanIn)
            from LanNop l join l.khoanPhaiThu p join p.ho h join h.canHo c join p.kyThu ky join ky.khoanThu kt
            where h.id = :hoId order by l.thoiDiem desc, l.id desc""")
    List<LanNopDto> cuaHoDto(Long hoId);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.LanNopDto(
                l.id, p.id, h.maHo, c.maCanHo, coalesce(l.chuHoLucThu, h.nguoiDaiDien), kt.maKhoanThu, kt.tenKhoanThu,
                ky.nam, ky.thang, l.soTien, l.nguoiNop, l.nguoiThu, l.thoiDiem, l.ghiChu, l.tenNguoiThu,
                l.hinhThuc, l.trangThai, l.lyDoHuy, l.nguoiHuy, l.thoiDiemHuy, l.soLanIn)
            from LanNop l join l.khoanPhaiThu p join p.ho h join h.canHo c join p.kyThu ky join ky.khoanThu kt
            where l.id = :id""")
    Optional<LanNopDto> layDto(Long id);
}
