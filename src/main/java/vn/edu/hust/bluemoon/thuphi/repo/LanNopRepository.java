package vn.edu.hust.bluemoon.thuphi.repo;


import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;
import vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

public interface LanNopRepository extends JpaRepository<LanNop, Long> {

    @TraLoi(LanNopTheoMaPhien.class)
    Optional<LanNop> findByMaPhien(String maPhien);

    @Query("select count(l) > 0 from LanNop l where l.khoanPhaiThu.kyThu.id = :kyThuId")
    @TraLoi(KyCoPhieuThu.class)
    boolean coPhieuCuaKy(Long kyThuId);

    /** US-015: thực thu phí bắt buộc theo khoản trong khoảng [tu, den) (chỉ tính phiếu hợp lệ). */
    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.DongThongKe(kt.maKhoanThu, kt.tenKhoanThu, kt.loai, count(l), sum(l.soTien))
            from LanNop l join l.khoanPhaiThu p join p.kyThu ky join ky.khoanThu kt
            where l.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich.HOP_LE
              and l.thoiDiem >= :tu and l.thoiDiem < :den
            group by kt.maKhoanThu, kt.tenKhoanThu, kt.loai
            order by kt.maKhoanThu""")
    @TraLoi(ThucThuBatBuoc.class)
    List<DongThongKe> thongKe(java.time.LocalDateTime tu, java.time.LocalDateTime den);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc(l.hinhThuc, count(l), coalesce(sum(l.soTien), 0))
            from LanNop l
            where l.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich.HOP_LE
              and l.thoiDiem >= :tu and l.thoiDiem < :den
            group by l.hinhThuc""")
    @TraLoi(ThucThuBatBuocTheoHinhThuc.class)
    List<TongHinhThuc> thongKeHinhThuc(java.time.LocalDateTime tu, java.time.LocalDateTime den);

    String CHON_PHIEU = """
            select new vn.edu.hust.bluemoon.thuphi.dto.LanNopDto(
                l.id, p.id, h.maHo, c.maCanHo, coalesce(l.chuHoLucThu, h.nguoiDaiDien), kt.maKhoanThu, kt.tenKhoanThu,
                ky.nam, ky.thang, l.soTien, l.nguoiNop, l.nguoiThu, l.thoiDiem, l.ghiChu, l.tenNguoiThu,
                l.hinhThuc, l.trangThai, l.lyDoHuy, l.nguoiHuy, l.thoiDiemHuy, l.soLanIn, ky.daChot)
            from LanNop l join l.khoanPhaiThu p join p.ho h join h.canHo c join p.kyThu ky join ky.khoanThu kt
            """;
    String THU_TU = " order by l.thoiDiem desc, l.id desc";

    @Query(CHON_PHIEU + THU_TU)
    @TraLoi(LichSuNop.class)
    List<LanNopDto> lichSuDto(Pageable pageable);

    @Query(CHON_PHIEU + " where h.id = :hoId" + THU_TU)
    @TraLoi(LanNopCuaHo.class)
    List<LanNopDto> cuaHoDto(Long hoId);

    @Query(CHON_PHIEU + " where l.id = :id")
    @TraLoi(ThongTinLanNop.class)
    Optional<LanNopDto> layDto(Long id);
}
