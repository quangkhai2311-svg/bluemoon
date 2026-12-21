package vn.edu.hust.bluemoon.thuphi.repo;


import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu;

public interface KhoanPhaiThuRepository extends JpaRepository<KhoanPhaiThu, Long> {

    @EntityGraph(attributePaths = {"ho", "ho.canHo", "kyThu", "kyThu.khoanThu"})
    @Override
    Optional<KhoanPhaiThu> findById(Long id);

    @EntityGraph(attributePaths = {"ho", "ho.canHo", "kyThu", "kyThu.khoanThu"})
    List<KhoanPhaiThu> findByKyThuIdOrderByHoMaHoAsc(Long kyThuId);

    @Query("select k from KhoanPhaiThu k where k.kyThu.id = :kyThuId and k.ho.id in :hoIds")
    List<KhoanPhaiThu> findByKyThuIdAndHoIdIn(Long kyThuId, Collection<Long> hoIds);

    @Query("""
            select k from KhoanPhaiThu k join fetch k.ho h join fetch h.canHo join fetch k.kyThu ky join fetch ky.khoanThu kt
            where h.id = :hoId order by ky.nam desc, ky.thang desc, kt.maKhoanThu""")
    List<KhoanPhaiThu> cuaHo(Long hoId);

    /**
     * Khóa dòng số phải thu trong lúc ghi nộp: hai lần lưu cùng lúc vào cùng một khoản phải chờ nhau,
     * nên kiểm tra "đã lưu chưa" và "có vượt số còn thiếu không" luôn đúng (US-010 AC5, US-011).
     */
    /**
     * US-014: các khoản đã lập trong tháng mà hộ chưa nộp đủ (đã thu &lt; phải thu).
     * khoanThuId null nghĩa là mọi khoản bắt buộc. Hộ đã nộp đủ không có trong kết quả (AC2).
     */
    @Query("""
            select k from KhoanPhaiThu k join fetch k.ho h join fetch h.canHo join fetch k.kyThu ky join fetch ky.khoanThu kt
            where ky.nam = :nam and ky.thang = :thang and (:khoanThuId is null or kt.id = :khoanThuId)
              and k.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu.DA_LAP and k.soDaThu < k.soPhaiThu
            order by h.maHo, kt.maKhoanThu""")
    List<KhoanPhaiThu> conThieu(int nam, int thang, Long khoanThuId);

    @Query("""
            select count(distinct k.ho.id) from KhoanPhaiThu k
            where k.kyThu.nam = :nam and k.kyThu.thang = :thang and (:khoanThuId is null or k.kyThu.khoanThu.id = :khoanThuId)
              and k.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu.CHUA_LAP_DUOC""")
    long demChuaLapDuoc(int nam, int thang, Long khoanThuId);
    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto(
                k.id, ky.id, ky.nam, ky.thang, ky.hanNop, kt.maKhoanThu, kt.tenKhoanThu,
                h.id, h.maHo, c.maCanHo, h.nguoiDaiDien,
                k.dienTich, k.soPhaiThu, k.soDaThu, k.trangThai, k.lyDo)
            from KhoanPhaiThu k join k.ho h join h.canHo c join k.kyThu ky join ky.khoanThu kt
            where ky.id = :kyThuId order by h.maHo""")
    Slice<PhaiThuDto> dsDtoTheoKy(Long kyThuId, Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto(
                k.id, ky.id, ky.nam, ky.thang, ky.hanNop, kt.maKhoanThu, kt.tenKhoanThu,
                h.id, h.maHo, c.maCanHo, h.nguoiDaiDien,
                k.dienTich, k.soPhaiThu, k.soDaThu, k.trangThai, k.lyDo)
            from KhoanPhaiThu k join k.ho h join h.canHo c join k.kyThu ky join ky.khoanThu kt
            where h.id = :hoId order by ky.nam desc, ky.thang desc, kt.maKhoanThu""")
    List<PhaiThuDto> dsDtoCuaHo(Long hoId);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto(
                k.id, ky.id, ky.nam, ky.thang, ky.hanNop, kt.maKhoanThu, kt.tenKhoanThu,
                h.id, h.maHo, c.maCanHo, h.nguoiDaiDien,
                k.dienTich, k.soPhaiThu, k.soDaThu, k.trangThai, k.lyDo)
            from KhoanPhaiThu k join k.ho h join h.canHo c join k.kyThu ky join ky.khoanThu kt
            where ky.nam = :nam and ky.thang = :thang and (:khoanThuId is null or kt.id = :khoanThuId)
              and (:hanTruoc is null or ky.hanNop < :hanTruoc)
              and k.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu.DA_LAP and k.soDaThu < k.soPhaiThu
            order by h.maHo, kt.maKhoanThu""")
    List<PhaiThuDto> conThieuDto(int nam, int thang, Long khoanThuId, LocalDate hanTruoc);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto(
                k.id, ky.id, ky.nam, ky.thang, ky.hanNop, kt.maKhoanThu, kt.tenKhoanThu,
                h.id, h.maHo, c.maCanHo, h.nguoiDaiDien,
                k.dienTich, k.soPhaiThu, k.soDaThu, k.trangThai, k.lyDo)
            from KhoanPhaiThu k join k.ho h join h.canHo c join k.kyThu ky join ky.khoanThu kt
            where ky.nam = :nam and ky.thang = :thang and (:khoanThuId is null or kt.id = :khoanThuId)
              and (:hanTruoc is null or ky.hanNop < :hanTruoc)
              and k.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu.DA_LAP and k.soDaThu < k.soPhaiThu
            order by h.maHo, kt.maKhoanThu""")
    Slice<PhaiThuDto> conThieuDto(int nam, int thang, Long khoanThuId, LocalDate hanTruoc, Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository$TongHopConThieu(
                count(distinct k.ho.id), coalesce(sum(k.soPhaiThu - k.soDaThu), 0))
            from KhoanPhaiThu k
            where k.kyThu.nam = :nam and k.kyThu.thang = :thang and (:khoanThuId is null or k.kyThu.khoanThu.id = :khoanThuId)
              and (:hanTruoc is null or k.kyThu.hanNop < :hanTruoc)
              and k.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu.DA_LAP and k.soDaThu < k.soPhaiThu""")
    TongHopConThieu tongHopConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc);

    @Query("""
            select k from KhoanPhaiThu k join fetch k.kyThu ky join fetch ky.khoanThu kt
            where k.ho.id = :hoId and ky.nam = :nam and ky.thang = :thang
            order by kt.maKhoanThu""")
    List<KhoanPhaiThu> cuaHoTrongKy(Long hoId, int nam, int thang);

    record TongHopConThieu(long soHo, BigDecimal tongConThieu) {}
}
