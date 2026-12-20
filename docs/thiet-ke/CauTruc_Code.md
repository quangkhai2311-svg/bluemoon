# Cấu trúc mã nguồn BlueMoon (bản rà soát)

> Sinh bởi `docs/thiet-ke/ve_cau_truc_code.py` từ mã hiện tại. Không dùng trong báo cáo.

**Chú giải:** xanh dương = controller · xanh lá = service · vàng = hạ tầng (cổng CSDL, filter, cấu hình) · hồng = AOP · tím = repository · trụ = bảng · thư mục cam = cache · khối xanh nhạt = dữ liệu giữ trong RAM · xám đứt = hàm/lớp không còn đường gọi từ HTTP hay lúc khởi động.

Mũi tên: liền xanh dương = gọi hàm · xanh lá = đọc CSDL · đỏ = ghi CSDL · tím đứt = gọi repository thẳng (không qua `DbGateway`) · cam đứt = sửa entity, Hibernate tự `UPDATE` lúc commit · cam hai chiều = đọc cache, trượt thì nạp từ CSDL.

![Tổng quan](so-do/code/00_tong_quan.png)

![Luồng request](so-do/code/01_luong_request.png)

## Sơ đồ

| Sơ đồ | Nội dung |
|---|---|
| [00_tong_quan](so-do/code/00_tong_quan.svg) | Mức lớp: trình duyệt → controller → service → bảng, cache, RAM |
| [01_luong_request](so-do/code/01_luong_request.svg) | Thứ tự thực thi một request ghi, kèm bảo mật, giao dịch, cache |
| [api](so-do/code/api.svg) | Từng hàm của 16 lớp trong package `api` |
| [cauhinh](so-do/code/cauhinh.svg) | Từng hàm của 11 lớp trong package `cauhinh` |
| [chung](so-do/code/chung.svg) | Từng hàm của 2 lớp trong package `chung` |
| [cudan](so-do/code/cudan.svg) | Từng hàm của 5 lớp trong package `cudan` |
| [taikhoan](so-do/code/taikhoan.svg) | Từng hàm của 5 lớp trong package `taikhoan` |
| [thuphi](so-do/code/thuphi.svg) | Từng hàm của 7 lớp trong package `thuphi` |

## Truy cập CSDL theo hàm

| Hàm | Bảng | Đọc/Ghi | Cách | Repository |
|---|---|:-:|---|---|
| `AuthApiController.dangNhap` | tai_khoan | r | **gọi thẳng** | `TaiKhoanRepository.findByTenDangNhapIgnoreCase` (truy vấn theo tên hàm) |
| `CaNhanApiController.thongTin` | tai_khoan | r | **gọi thẳng** | `TaiKhoanRepository.layDtoTheoTenDangNhap` (@Query JPQL) |
| `CaNhanService.capNhatThongTin` | tai_khoan | w | sửa entity `TaiKhoan.capNhatThongTin()` (UPDATE lúc commit) | – |
| `CaNhanService.doiMatKhau` | tai_khoan | w | sửa entity `TaiKhoan.doiMatKhau()` (UPDATE lúc commit) | – |
| `CaNhanService.khoa` | tai_khoan | w | `db.ghiCaNhan` | `TaiKhoanRepository.khoaTheoTenDangNhap` (SELECT … FOR UPDATE (khóa dòng)) |
| `CanHoApiController.chiTiet` | can_ho | r | `db.doc` | `CanHoRepository.layDto` (@Query JPQL) |
| `CanHoApiController.danhSach` | can_ho | r | `db.doc` | `CanHoRepository.dsDto` (@Query JPQL) |
| `CanHoService.capNhat` | can_ho | w | `db.ghi` | `CanHoRepository.khoaDeGhi` (SELECT … FOR UPDATE (khóa dòng)) |
| `CanHoService.capNhat` | can_ho | w | sửa entity `CanHo.capNhat()` (UPDATE lúc commit) | – |
| `CanHoService.danhSach` | can_ho | r | `db.doc` | `CanHoRepository.findAllByOrderByMaCanHoAsc` (truy vấn theo tên hàm) |
| `CanHoService.lay` | can_ho | r | `db.doc` | `CanHoRepository.findById` (kế thừa JpaRepository) |
| `CanHoService.tao` | can_ho | r | `db.doc` | `CanHoRepository.existsByMaCanHoIgnoreCase` (truy vấn theo tên hàm) |
| `CanHoService.tao` | can_ho | w | `db.ghi` | `CanHoRepository.save` (kế thừa JpaRepository) |
| `CongNoService.locConThieu` | khoan_phai_thu | r | `db.doc` | `KhoanPhaiThuRepository.conThieuDto` (@Query JPQL) |
| `CongNoService.locConThieu` | ky_thu | r | `db.doc` | `KyThuRepository.coKy` (@Query JPQL) |
| `CongNoService.locConThieu` | khoan_phai_thu | r | `db.doc` | `KhoanPhaiThuRepository.demChuaLapDuoc` (@Query JPQL) |
| `DongGopService.dotDangMo` | dot_dong_gop | r | `db.doc` | `DotDongGopRepository.dangMo` (@Query JPQL) |
| `DongGopService.ghi` | dot_dong_gop | w | `db.ghi` | `DotDongGopRepository.khoaDeGhi` (SELECT … FOR UPDATE (khóa dòng)) |
| `DongGopService.ghi` | dong_gop | r | `db.doc` | `DongGopRepository.findByMaPhien` (truy vấn theo tên hàm) |
| `DongGopService.ghi` | ho | r | `db.doc` | `HoRepository.findById` (truy vấn theo tên hàm) |
| `DongGopService.ghi` | dong_gop | w | `db.ghi` | `DongGopRepository.saveAndFlush` (kế thừa JpaRepository) |
| `DongGopService.layDot` | dot_dong_gop | r | `db.doc` | `DotDongGopRepository.findById` (truy vấn theo tên hàm) |
| `DongGopService.tongCuaDot` | dong_gop | r | `db.doc` | `DongGopRepository.tongCuaDot` (@Query JPQL) |
| `DuLieuMau.napToanBo` | can_ho | r | **gọi thẳng** | `CanHoRepository.count` (kế thừa JpaRepository) |
| `DuLieuMau.run` | can_ho | r | **gọi thẳng** | `CanHoRepository.count` (kế thừa JpaRepository) |
| `DuLieuMau.taiKhoan` | tai_khoan | r | **gọi thẳng** | `TaiKhoanRepository.findByTenDangNhapIgnoreCase` (truy vấn theo tên hàm) |
| `HoApiController.danhSach` | ho | r | `db.doc` | `HoRepository.dsDto` (@Query JPQL) |
| `HoApiController.danhSach` | ho | r | `db.doc` | `HoRepository.timKiemDto` (@Query JPQL) |
| `HoService.capNhat` | ho | w | `db.ghi` | `HoRepository.khoaDeGhi` (SELECT … FOR UPDATE (khóa dòng)) |
| `HoService.capNhat` | ho | w | sửa entity `Ho.capNhat()` (UPDATE lúc commit) | – |
| `HoService.danhSach` | ho | r | `db.doc` | `HoRepository.findAllByOrderByMaHoAsc` (truy vấn theo tên hàm) |
| `HoService.lay` | ho | r | `db.doc` | `HoRepository.findById` (truy vấn theo tên hàm) |
| `HoService.tao` | ho | r | `db.doc` | `HoRepository.existsByMaHoIgnoreCase` (truy vấn theo tên hàm) |
| `HoService.tao` | can_ho | r | `db.doc` | `CanHoRepository.findById` (kế thừa JpaRepository) |
| `HoService.tao` | ho | r | `db.doc` | `HoRepository.existsByCanHoId` (truy vấn theo tên hàm) |
| `HoService.tao` | ho | w | `db.ghi` | `HoRepository.save` (kế thừa JpaRepository) |
| `HoService.timKiem` | ho | r | `db.doc` | `HoRepository.timKiem` (@Query JPQL) |
| `KhoanThuApiController.chiTietKy` | khoan_phai_thu | r | `db.doc` | `KhoanPhaiThuRepository.dsDtoTheoKy` (@Query JPQL) |
| `KhoanThuService.danhSach` | khoan_thu | r | `db.doc` | `KhoanThuRepository.findAllByOrderByLoaiAscMaKhoanThuAsc` (truy vấn theo tên hàm) |
| `KhoanThuService.dsDot` | dot_dong_gop | r | `db.doc` | `DotDongGopRepository.findByKhoanThuIdOrderByNgayBatDauDescIdDesc` (truy vấn theo tên hàm) |
| `KhoanThuService.lay` | khoan_thu | r | `db.doc` | `KhoanThuRepository.findById` (kế thừa JpaRepository) |
| `KhoanThuService.layDeGhi` | khoan_thu | w | `db.ghi` | `KhoanThuRepository.khoaDeGhi` (SELECT … FOR UPDATE (khóa dòng)) |
| `KhoanThuService.moDot` | dot_dong_gop | w | `db.ghi` | `DotDongGopRepository.save` (kế thừa JpaRepository) |
| `KhoanThuService.tao` | khoan_thu | r | `db.doc` | `KhoanThuRepository.existsByMaKhoanThuIgnoreCase` (truy vấn theo tên hàm) |
| `KhoanThuService.tao` | khoan_thu | w | `db.ghi` | `KhoanThuRepository.save` (kế thừa JpaRepository) |
| `KhoiTaoQuanTri.run` | tai_khoan | r | **gọi thẳng** | `TaiKhoanRepository.count` (kế thừa JpaRepository) |
| `KhoiTaoQuanTri.run` | tai_khoan | w | **gọi thẳng** | `TaiKhoanRepository.save` (kế thừa JpaRepository) |
| `KyThuService.dsKy` | ky_thu | r | `db.doc` | `KyThuRepository.findByKhoanThuIdOrderByNamDescThangDesc` (truy vấn theo tên hàm) |
| `KyThuService.dsPhaiThu` | khoan_phai_thu | r | `db.doc` | `KhoanPhaiThuRepository.findByKyThuIdOrderByHoMaHoAsc` (truy vấn theo tên hàm) |
| `KyThuService.lapKy` | ky_thu | r | `db.doc` | `KyThuRepository.findByKhoanThuIdAndNamAndThang` (truy vấn theo tên hàm) |
| `KyThuService.lapKy` | ky_thu | w | `db.ghi` | `KyThuRepository.save` (kế thừa JpaRepository) |
| `KyThuService.lapLai` | ky_thu | w | `db.ghi` | `KyThuRepository.khoaDeGhi` (SELECT … FOR UPDATE (khóa dòng)) |
| `KyThuService.lay` | ky_thu | r | `db.doc` | `KyThuRepository.findById` (truy vấn theo tên hàm) |
| `KyThuService.layPhaiThu` | khoan_phai_thu | r | `db.doc` | `KhoanPhaiThuRepository.findById` (truy vấn theo tên hàm) |
| `KyThuService.phaiThuCuaHo` | khoan_phai_thu | r | `db.doc` | `KhoanPhaiThuRepository.cuaHo` (@Query JPQL) |
| `KyThuService.tinh` | ky_thu | w | `db.ghi` | `KyThuRepository.flush` (kế thừa JpaRepository) |
| `KyThuService.tinh` | ho | r | `db.doc` | `HoRepository.findByOrderByMaHoAsc` (truy vấn theo tên hàm) |
| `KyThuService.tinh` | khoan_phai_thu | r | `db.doc` | `KhoanPhaiThuRepository.findByKyThuIdAndHoIdIn` (@Query JPQL) |
| `KyThuService.tinh` | khoan_phai_thu | w | `db.ghi` | `KhoanPhaiThuRepository.save` (kế thừa JpaRepository) |
| `KyThuService.tinh` | khoan_phai_thu | w | `db.ghi` | `KhoanPhaiThuRepository.flush` (kế thừa JpaRepository) |
| `KyThuService.tinh` | ky_thu | r | `db.doc` | `KyThuRepository.findById` (truy vấn theo tên hàm) |
| `KyThuService.tinhMotHo` | khoan_phai_thu | w | sửa entity `KhoanPhaiThu.daLap()` (UPDATE lúc commit) | – |
| `KyThuService.tinhMotHo` | khoan_phai_thu | w | sửa entity `KhoanPhaiThu.chuaLapDuoc()` (UPDATE lúc commit) | – |
| `NhanKhauService.chuyenDen` | nhan_khau | w | `db.ghi` | `NhanKhauRepository.khoaTheoMa` (SELECT … FOR UPDATE (khóa dòng)) |
| `NhanKhauService.chuyenDen` | nhan_khau | w | `db.ghi` | `NhanKhauRepository.save` (kế thừa JpaRepository) |
| `NhanKhauService.chuyenDen` | nhan_khau | w | sửa entity `NhanKhau.chuyenDen()` (UPDATE lúc commit) | – |
| `NhanKhauService.chuyenDi` | nhan_khau | w | `db.ghi` | `NhanKhauRepository.khoaDeGhi` (SELECT … FOR UPDATE (khóa dòng)) |
| `NhanKhauService.chuyenDi` | nhan_khau | w | sửa entity `NhanKhau.chuyenDi()` (UPDATE lúc commit) | – |
| `NhanKhauService.dangO` | nhan_khau | r | `db.doc` | `NhanKhauRepository.findByHoIdAndTrangThaiOrderByMaNhanKhauAsc` (truy vấn theo tên hàm) |
| `NhanKhauService.ghi` | bien_dong | w | `db.ghi` | `BienDongRepository.save` (kế thừa JpaRepository) |
| `NhanKhauService.kiemTraThuTuNgay` | bien_dong | r | `db.doc` | `BienDongRepository.findFirstByNhanKhauIdOrderByNgayHieuLucDescIdDesc` (truy vấn theo tên hàm) |
| `NhanKhauService.lichSu` | bien_dong | r | `db.doc` | `BienDongRepository.findByHoIdOrderByNgayHieuLucDescIdDesc` (truy vấn theo tên hàm) |
| `NhanKhauService.them` | nhan_khau | r | `db.doc` | `NhanKhauRepository.existsByMaNhanKhauIgnoreCase` (truy vấn theo tên hàm) |
| `NhanKhauService.them` | nhan_khau | w | `db.ghi` | `NhanKhauRepository.save` (kế thừa JpaRepository) |
| `NopTienDongGopApiController.chiTietDot` | dong_gop | r | `db.doc` | `DongGopRepository.cuaDotDto` (@Query JPQL) |
| `NopTienDongGopApiController.chiTietLanNop` | lan_nop | r | `db.doc` | `LanNopRepository.layDto` (@Query JPQL) |
| `NopTienDongGopApiController.ghiDongGop` | dong_gop | r | `db.doc` | `DongGopRepository.layDto` (@Query JPQL) |
| `NopTienDongGopApiController.ghiNop` | lan_nop | r | `db.doc` | `LanNopRepository.layDto` (@Query JPQL) |
| `NopTienDongGopApiController.lichSuGanDay` | lan_nop | r | `db.doc` | `LanNopRepository.lichSuDto` (@Query JPQL) |
| `NopTienDongGopApiController.thuPhiCuaHo` | khoan_phai_thu | r | `db.doc` | `KhoanPhaiThuRepository.dsDtoCuaHo` (@Query JPQL) |
| `NopTienDongGopApiController.thuPhiCuaHo` | lan_nop | r | `db.doc` | `LanNopRepository.cuaHoDto` (@Query JPQL) |
| `NopTienDongGopApiController.thuPhiCuaHo` | dong_gop | r | `db.doc` | `DongGopRepository.cuaHoDto` (@Query JPQL) |
| `NopTienDongGopApiController.xacNhanDongGop` | dong_gop | r | `db.doc` | `DongGopRepository.layDto` (@Query JPQL) |
| `NopTienDongGopApiController.xacNhanNopTien` | lan_nop | r | `db.doc` | `LanNopRepository.layDto` (@Query JPQL) |
| `NopTienService.ghi` | khoan_phai_thu | w | `db.ghi` | `KhoanPhaiThuRepository.khoaDeGhi` (SELECT … FOR UPDATE (khóa dòng)) |
| `NopTienService.ghi` | lan_nop | r | `db.doc` | `LanNopRepository.findByMaPhien` (truy vấn theo tên hàm) |
| `NopTienService.ghi` | lan_nop | w | `db.ghi` | `LanNopRepository.saveAndFlush` (kế thừa JpaRepository) |
| `NopTienService.ghi` | khoan_phai_thu | w | sửa entity `KhoanPhaiThu.ghiNhan()` (UPDATE lúc commit) | – |
| `TaiKhoanApiController.danhSach` | tai_khoan | r | `db.doc` | `TaiKhoanRepository.dsDto` (@Query JPQL) |
| `TaiKhoanCacheService.lay` | tai_khoan | r | **gọi thẳng** | `TaiKhoanRepository.findByTenDangNhapIgnoreCase` (truy vấn theo tên hàm) |
| `TaiKhoanCacheService.lay` | vai_tro | r | **gọi thẳng** | `VaiTroRepository.findByMaVaiTroIgnoreCase` (truy vấn theo tên hàm) |
| `TaiKhoanService.dangKyVoiMaVaiTro` | tai_khoan | r | `db.doc` | `TaiKhoanRepository.existsByTenDangNhapIgnoreCase` (truy vấn theo tên hàm) |
| `TaiKhoanService.dangKyVoiMaVaiTro` | tai_khoan | w | `db.ghi` | `TaiKhoanRepository.save` (kế thừa JpaRepository) |
| `TaiKhoanService.dangKyVoiMaVaiTro` | vai_tro | r | **gọi thẳng** | `VaiTroRepository.findByMaVaiTroIgnoreCase` (truy vấn theo tên hàm) |
| `TaiKhoanService.doiMaVaiTro` | vai_tro | r | **gọi thẳng** | `VaiTroRepository.findByMaVaiTroIgnoreCase` (truy vấn theo tên hàm) |
| `TaiKhoanService.doiMaVaiTro` | tai_khoan | w | sửa entity `TaiKhoan.doiMaVaiTro()` (UPDATE lúc commit) | – |
| `TaiKhoanService.khoa` | tai_khoan | w | sửa entity `TaiKhoan.datHoatDong()` (UPDATE lúc commit) | – |
| `TaiKhoanService.lay` | tai_khoan | w | `db.ghi` | `TaiKhoanRepository.khoaDeGhi` (SELECT … FOR UPDATE (khóa dòng)) |
| `TaiKhoanService.moKhoa` | tai_khoan | w | sửa entity `TaiKhoan.datHoatDong()` (UPDATE lúc commit) | – |
| `TamTruService.cuaHo` | tam_tru_tam_vang | r | `db.doc` | `TamTruTamVangRepository.findByHoIdOrderByTuNgayDescIdDesc` (truy vấn theo tên hàm) |
| `TamTruService.ghi` | nhan_khau | w | `db.ghi` | `NhanKhauRepository.khoaDeGhi` (SELECT … FOR UPDATE (khóa dòng)) |
| `TamTruService.ghi` | tam_tru_tam_vang | r | `db.doc` | `TamTruTamVangRepository.giaoNhau` (@Query JPQL) |
| `TamTruService.ghi` | tam_tru_tam_vang | w | `db.ghi` | `TamTruTamVangRepository.save` (kế thừa JpaRepository) |
| `TamTruService.trangThai` | tam_tru_tam_vang | r | `db.doc` | `TamTruTamVangRepository.findByNhanKhauIdOrderByTuNgayDescIdDesc` (truy vấn theo tên hàm) |
| `TamTruService.trangThai` | tam_tru_tam_vang | w | sửa entity `TamTruTamVang.baoGom()` (UPDATE lúc commit) | – |
| `ThongKeService.thongKe` | lan_nop | r | `db.doc` | `LanNopRepository.thongKe` (@Query JPQL) |
| `ThongKeService.thongKe` | dong_gop | r | `db.doc` | `DongGopRepository.thongKe` (@Query JPQL) |
| `TongQuanCacheService.lay` | can_ho | r | **gọi thẳng** | `CanHoRepository.count` (kế thừa JpaRepository) |
| `TongQuanCacheService.lay` | ho | r | **gọi thẳng** | `HoRepository.count` (kế thừa JpaRepository) |
| `TongQuanCacheService.lay` | nhan_khau | r | **gọi thẳng** | `NhanKhauRepository.countByTrangThai` (truy vấn theo tên hàm) |
| `TongQuanCacheService.lay` | tai_khoan | r | **gọi thẳng** | `TaiKhoanRepository.count` (kế thừa JpaRepository) |
| `TraCuuService.traCuu` | nhan_khau | r | `db.doc` | `NhanKhauRepository.traCuuDto` (truy vấn theo tên hàm) |
| `VaiTroService.capNhat` | vai_tro | w | `db.ghi` | `VaiTroRepository.khoaDeGhi` (SELECT … FOR UPDATE (khóa dòng)) |
| `VaiTroService.capNhat` | vai_tro | w | sửa entity `VaiTroEntity.capNhat()` (UPDATE lúc commit) | – |
| `VaiTroService.danhSach` | vai_tro | r | `db.doc` | `VaiTroRepository.findByOrderByMaVaiTroAsc` (truy vấn theo tên hàm) |
| `VaiTroService.tao` | vai_tro | r | `db.doc` | `VaiTroRepository.existsByMaVaiTroIgnoreCase` (truy vấn theo tên hàm) |
| `VaiTroService.tao` | vai_tro | w | `db.ghi` | `VaiTroRepository.save` (kế thừa JpaRepository) |

## Cache

| Cache | Lưu ở | Nạp bởi | Xóa bởi |
|---|---|---|---|
| TAI_KHOAN_AUTH | Caffeine trong RAM · tối đa 500 mục · TTL 5 minutes | `TaiKhoanCacheService.lay` | `TuDongXoaCacheAspect.lenLichTheoThayDoi` |
| TONG_QUAN | Caffeine trong RAM · tối đa 10 mục · TTL 2 minutes | `TongQuanCacheService.lay` | `TuDongXoaCacheAspect.lenLichTheoThayDoi` |

## Dữ liệu giữ trong RAM (ngoài cache)

| Trường | Lớp | Kiểu | Dùng bởi |
|---|---|---|---|
| `boNhoLaGhi` | [BaoVeTruyCapDbAspect.java:48](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/BaoVeTruyCapDbAspect.java#L48) | Map | `xacDinhLaGhi` |
| `BO_NHO_LUONG` | [BoKiemTraQuyen.java:23](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/BoKiemTraQuyen.java#L23) | ThreadLocal static | `donDepLuong`, `layPhien` |
| `daDuyet` | [BoKiemTraQuyen.java:83](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/BoKiemTraQuyen.java#L83) | Set | `kiemTraVaGhiNho` |
| `PHAM_VI_DA_DUYET` | [DbGateway.java:21](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/DbGateway.java#L21) | ThreadLocal static | `daDuyetCho`, `docCaNhan`, `ghiCaNhan`, `thucThi` |
| `ketNoi` | [LiveService.java:23](../../src/main/java/vn/edu/hust/bluemoon/api/LiveService.java#L23) | CopyOnWriteArrayList | `dangKy`, `dayXuongTrinhDuyet` |

## Hàm không còn đường gọi

Không có controller, filter, AOP hay bộ khởi động nào gọi tới (dò tĩnh, có thể sót lời gọi qua reflection).

| Lớp | Hàm |
|---|---|
| `cudan/CanHoService` (1/5) | `lay` |
| `cudan/HoService` (1/5) | `timKiem` |
| `thuphi/KyThuService` (2/9) | `layPhaiThu`, `phaiThuCuaHo` |
| `cudan/TamTruService` (1/3) | `trangThai` |
| `thuphi/ThongKeService` (2/4) | `soGiaoDich`, `tongCong` |

## Chi tiết từng package

### api

![api](so-do/code/api.png)

### cauhinh

![cauhinh](so-do/code/cauhinh.png)

### chung

![chung](so-do/code/chung.png)

### cudan

![cudan](so-do/code/cudan.png)

### taikhoan

![taikhoan](so-do/code/taikhoan.png)

### thuphi

![thuphi](so-do/code/thuphi.png)

