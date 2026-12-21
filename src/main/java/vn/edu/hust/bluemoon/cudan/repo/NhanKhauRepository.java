package vn.edu.hust.bluemoon.cudan.repo;


import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;

public interface NhanKhauRepository extends JpaRepository<NhanKhau, Long> {

    Optional<NhanKhau> findByMaNhanKhauIgnoreCase(String maNhanKhau);

    boolean existsByMaNhanKhauIgnoreCase(String maNhanKhau);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from NhanKhau n where n.id = :id")
    Optional<NhanKhau> khoaDeGhi(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from NhanKhau n where lower(n.maNhanKhau) = lower(:maNhanKhau)")
    Optional<NhanKhau> khoaTheoMa(String maNhanKhau);

    List<NhanKhau> findByHoIdAndTrangThaiOrderByMaNhanKhauAsc(Long hoId, TrangThaiCuTru trangThai);

    long countByHoIdAndTrangThai(Long hoId, TrangThaiCuTru trangThai);

    long countByTrangThai(TrangThaiCuTru trangThai);

    /** US-007 CQRS Read: 1 câu SQL LEFT JOIN + phân trang thật dưới DB, trả thẳng DTO (0 Entity). */
    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto(
                n.id, n.maNhanKhau, n.hoTen, n.ngaySinh, n.gioiTinh, n.quanHeChuHo,
                h.id, h.maHo, c.maCanHo, n.trangThai, t.loai, t.tuNgay, t.denNgay, t.diaDiem)
            from NhanKhau n join n.ho h join h.canHo c
            left join TamTruTamVang t on t.nhanKhau.id = n.id and t.ho.id = h.id
                and t.ngayDung is null
                and n.trangThai = vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru.DANG_O
                and t.tuNgay <= :homNay and t.denNgay >= :homNay
            where n.trangThai = :trangThai
              and (:maHo is null or lower(h.maHo) like :maHo escape '!')
              and (:maCanHo is null or lower(c.maCanHo) like :maCanHo escape '!')
              and (:hoTen is null or lower(n.hoTen) like :hoTen escape '!')
              and (:loaiLoc is null
                   or (:loaiLoc = 'THUONG_TRU' and t.id is null)
                   or (:loaiLoc = 'TAM_TRU' and t.loai = vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru.TAM_TRU)
                   or (:loaiLoc = 'TAM_VANG' and t.loai = vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru.TAM_VANG))
            order by h.maHo, n.maNhanKhau""")
    List<TraCuuNhanKhauDto> traCuuDto(
            TrangThaiCuTru trangThai, String maHo, String maCanHo, String hoTen,
            LocalDate homNay, String loaiLoc, Pageable pageable);

    /** US-007 Streaming Export: Keyset Pagination theo khóa chính n.id > :sauId (luôn OFFSET 0, tốc độ O(1) mọi lô). */
    @Query("""
            select new vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto(
                n.id, n.maNhanKhau, n.hoTen, n.ngaySinh, n.gioiTinh, n.quanHeChuHo,
                h.id, h.maHo, c.maCanHo, n.trangThai, t.loai, t.tuNgay, t.denNgay, t.diaDiem)
            from NhanKhau n join n.ho h join h.canHo c
            left join TamTruTamVang t on t.nhanKhau.id = n.id and t.ho.id = h.id
                and t.ngayDung is null
                and n.trangThai = vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru.DANG_O
                and t.tuNgay <= :homNay and t.denNgay >= :homNay
            where n.trangThai = :trangThai
              and (:sauId is null or n.id > :sauId)
              and (:maHo is null or lower(h.maHo) like :maHo escape '!')
              and (:maCanHo is null or lower(c.maCanHo) like :maCanHo escape '!')
              and (:hoTen is null or lower(n.hoTen) like :hoTen escape '!')
              and (:loaiLoc is null
                   or (:loaiLoc = 'THUONG_TRU' and t.id is null)
                   or (:loaiLoc = 'TAM_TRU' and t.loai = vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru.TAM_TRU)
                   or (:loaiLoc = 'TAM_VANG' and t.loai = vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru.TAM_VANG))
            order by n.id asc""")
    List<TraCuuNhanKhauDto> traCuuDtoKeyset(
            TrangThaiCuTru trangThai, String maHo, String maCanHo, String hoTen,
            LocalDate homNay, String loaiLoc, Long sauId, Pageable pageable);
}
