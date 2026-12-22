package vn.edu.hust.bluemoon.thuphi.repo;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.TinhHinhKy;
import vn.edu.hust.bluemoon.thuphi.dto.TongHopConThieu;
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

    String TRANG_THAI_KY = """
            select ky.daChot from KyThu ky
            where ky.id = (select p.kyThu.id from KhoanPhaiThu p where p.id = :id)
            """;

    @Query(TRANG_THAI_KY)
    Optional<Boolean> kyDaChot(Long id);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query(TRANG_THAI_KY)
    Optional<Boolean> khoaDocTrangThaiKy(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select k from KhoanPhaiThu k where k.kyThu.id = :kyThuId order by k.id")
    List<KhoanPhaiThu> khoaCuaKy(Long kyThuId);

    @Query("""
            select k from KhoanPhaiThu k join fetch k.ho h join fetch h.canHo join fetch k.kyThu ky join fetch ky.khoanThu kt
            where h.id = :hoId order by ky.nam desc, ky.thang desc, kt.maKhoanThu""")
    List<KhoanPhaiThu> cuaHo(Long hoId);

    @Query("select count(k) from KhoanPhaiThu k where k.ho.id = :hoId and k.soDaThu < k.soPhaiThu")
    long demConNo(Long hoId);

    @Query("""
            select count(distinct k.ho.id) from KhoanPhaiThu k
            where k.kyThu.nam = :nam and k.kyThu.thang = :thang and (:khoanThuId is null or k.kyThu.khoanThu.id = :khoanThuId)
              and k.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu.CHUA_LAP_DUOC""")
    long demChuaLapDuoc(int nam, int thang, Long khoanThuId);

    String CHON_DTO = """
            select new vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto(
                k.id, ky.id, ky.nam, ky.thang, ky.hanNop, kt.maKhoanThu, kt.tenKhoanThu,
                h.id, h.maHo, c.maCanHo, h.nguoiDaiDien, h.soDienThoai,
                k.dienTich, k.soPhaiThu, k.soDaThu, k.trangThai, k.lyDo, ky.daChot,
                k.soTinhBanDau, k.lyDoDieuChinh)
            from KhoanPhaiThu k join k.ho h join h.canHo c join k.kyThu ky join ky.khoanThu kt
            """;

    @Query(CHON_DTO + " where ky.id = :kyThuId order by h.maHo")
    Slice<PhaiThuDto> dsDtoTheoKy(Long kyThuId, Pageable pageable);

    @Query(CHON_DTO + " where h.id = :hoId order by ky.nam desc, ky.thang desc, kt.maKhoanThu")
    List<PhaiThuDto> dsDtoCuaHo(Long hoId);

    /** US-014: khoản đã lập trong tháng mà hộ chưa nộp đủ. khoanThuId null nghĩa là mọi khoản bắt buộc (AC2). */
    String LOC_CON_THIEU = """
            where ky.nam = :nam and ky.thang = :thang and (:khoanThuId is null or kt.id = :khoanThuId)
              and (:hanTruoc is null or ky.hanNop < :hanTruoc)
              and k.trangThai = vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu.DA_LAP
              and k.soDaThu < k.soPhaiThu
            """;
    String DS_CON_THIEU = CHON_DTO + LOC_CON_THIEU;
    String THU_TU = " order by h.maHo, kt.maKhoanThu";

    @Query(DS_CON_THIEU + THU_TU)
    List<PhaiThuDto> conThieuDto(int nam, int thang, Long khoanThuId, LocalDate hanTruoc);

    @Query(DS_CON_THIEU + THU_TU)
    Slice<PhaiThuDto> conThieuDto(int nam, int thang, Long khoanThuId, LocalDate hanTruoc, Pageable pageable);

    @Query(DS_CON_THIEU + """
            and (:maHo is null or h.maHo > :maHo or (h.maHo = :maHo and kt.maKhoanThu > :maKhoan))
            """ + THU_TU)
    List<PhaiThuDto> loConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc,
                                String maHo, String maKhoan, Pageable pageable);

    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.TongHopConThieu(
                count(distinct k.ho.id), coalesce(sum(k.soPhaiThu - k.soDaThu), 0))
            from KhoanPhaiThu k join k.kyThu ky join ky.khoanThu kt
            """ + LOC_CON_THIEU)
    TongHopConThieu tongHopConThieu(int nam, int thang, Long khoanThuId, LocalDate hanTruoc);

    @Query("""
            select k from KhoanPhaiThu k join fetch k.kyThu ky join fetch ky.khoanThu kt
            where k.ho.id = :hoId and ky.nam = :nam and ky.thang = :thang
            order by kt.maKhoanThu""")
    List<KhoanPhaiThu> cuaHoTrongKy(Long hoId, int nam, int thang);

    /** Các khoản còn nợ của những kỳ trước tháng này. */
    @Query("""
            select k from KhoanPhaiThu k join fetch k.kyThu ky join fetch ky.khoanThu kt
            where k.ho.id = :hoId and k.soDaThu < k.soPhaiThu
              and (ky.nam < :nam or (ky.nam = :nam and ky.thang < :thang))
            order by ky.nam, ky.thang, kt.maKhoanThu""")
    List<KhoanPhaiThu> conNoTruocKy(Long hoId, int nam, int thang);

    /** US-015: tình hình thu từng kỳ; thang, khoanThuId null nghĩa là lấy tất cả. */
    @Query("""
            select new vn.edu.hust.bluemoon.thuphi.dto.TinhHinhKy(
                ky.id, kt.maKhoanThu, kt.tenKhoanThu, ky.nam, ky.thang, ky.donGia, ky.daChot, count(k),
                sum(case when k.soDaThu >= k.soPhaiThu then 1L else 0L end),
                sum(case when k.soPhaiThu is null then 1L else 0L end),
                coalesce(sum(k.soPhaiThu), 0), coalesce(sum(k.soDaThu), 0))
            from KhoanPhaiThu k join k.kyThu ky join ky.khoanThu kt
            where ky.nam = :nam and (:thang is null or ky.thang = :thang) and (:khoanThuId is null or kt.id = :khoanThuId)
            group by ky.id, kt.maKhoanThu, kt.tenKhoanThu, ky.nam, ky.thang, ky.donGia, ky.daChot
            order by ky.thang, kt.maKhoanThu""")
    List<TinhHinhKy> tinhHinh(int nam, Integer thang, Long khoanThuId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from KhoanPhaiThu k where k.kyThu.id = :kyThuId")
    int xoaCuaKy(Long kyThuId);
}
