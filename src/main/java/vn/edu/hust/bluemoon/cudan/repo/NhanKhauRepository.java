package vn.edu.hust.bluemoon.cudan.repo;

import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;

public interface NhanKhauRepository extends JpaRepository<NhanKhau, Long> {

    @TraLoi(MaNhanKhauDaCo.class)
    boolean existsByMaNhanKhauIgnoreCase(String maNhanKhau);
    @Query("select n.id from NhanKhau n where lower(n.maNhanKhau) = lower(:maNhanKhau)")
    @TraLoi(NhanKhauTheoMa.class)
    List<Long> timIdTheoMa(String maNhanKhau);

    @TraLoi(HoSoNhanKhauCuaHo.class)
    List<NhanKhau> findByHoIdAndTrangThaiOrderByMaNhanKhauAsc(Long hoId, TrangThaiCuTru trangThai);

    @Query("select n.id from NhanKhau n where n.ho.id = :hoId and n.trangThai = :trangThai")
    @TraLoi(NhanKhauCuaHo.class)
    List<Long> idTheoHo(Long hoId, TrangThaiCuTru trangThai);

    @Query("select n.maNhanKhau from NhanKhau n where n.soCccd = :soCccd and (:boQuaNhanKhauId is null or n.id <> :boQuaNhanKhauId)")
    @TraLoi(MaTheoCccd.class)
    List<String> maTheoCccd(String soCccd, Long boQuaNhanKhauId);

    @TraLoi(SoNhanKhau.class)
    long countByTrangThai(TrangThaiCuTru trangThai);

    /** US-007 CQRS Read: 1 câu SQL LEFT JOIN + phân trang thật dưới DB, trả thẳng DTO (0 Entity). */
    String TRA_CUU = """
            select new vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto(
                n.id, n.maNhanKhau, n.hoTen, n.ngaySinh, n.gioiTinh, n.quanHeChuHo,
                h.id, h.maHo, c.maCanHo, n.trangThai, t.loai, t.tuNgay, t.denNgay, t.diaDiem, n.soCccd,
                (select b.diaDiem from BienDong b where b.id = (select max(x.id) from BienDong x
                    where x.nhanKhau.id = n.id and x.loai = vn.edu.hust.bluemoon.cudan.entity.LoaiBienDong.CHUYEN_DI
                      and n.trangThai = vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru.DA_CHUYEN_DI)))
            from NhanKhau n join n.ho h join h.canHo c
            left join TamTruTamVang t on t.nhanKhau.id = n.id and t.ho.id = h.id
                and t.ngayNgungHieuLuc is null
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
            """;

    @Query(TRA_CUU + " order by h.maHo, n.maNhanKhau")
    @TraLoi(TraCuuNhanKhau.class)
    List<TraCuuNhanKhauDto> traCuuDto(
            TrangThaiCuTru trangThai, String maHo, String maCanHo, String hoTen,
            LocalDate homNay, String loaiLoc, Pageable pageable);

    /** US-007 Streaming Export: Keyset Pagination theo khóa chính n.id > :sauId (luôn OFFSET 0, tốc độ O(1) mọi lô). */
    @Query(TRA_CUU + " and (:sauId is null or n.id > :sauId) order by n.id asc")
    @TraLoi(TraCuuNhanKhauSauId.class)
    List<TraCuuNhanKhauDto> traCuuDtoKeyset(
            TrangThaiCuTru trangThai, String maHo, String maCanHo, String hoTen,
            LocalDate homNay, String loaiLoc, Long sauId, Pageable pageable);

    @TraLoi(NhanKhauCoThat.class)
    @Override
    boolean existsById(Long id);
}
