# Hàm của module taikhoan: tài khoản, vai trò, nhật ký

Quyền là chuỗi theo bảng, ví dụ `ho:rw,lan_nop:rwe`; `r` đọc, `w` ghi, `e` xuất. Vai trò `QUAN_TRI` và tài khoản quản trị gốc luôn giữ `*:rwe`.
Bảng mới thì migration phải thêm quyền cho các vai trò (`UPDATE vai_tro`), nếu không chỉ quản trị dùng được.
Người dùng sửa thông tin của chính mình thì đi qua `hoiCaNhan`, `layCaNhanDeSua`, không cấp quyền ghi cả bảng.

### `taikhoan.entity.TaiKhoan`
- `Long getId()`, `String getTenDangNhap()`, `String getHoTen()`, `String getMaVaiTro()`, `boolean isHoatDong()`, `String getSoDienThoai()`: thông tin tài khoản.
- `void doiMaVaiTro(String maVaiTro)`, `void datHoatDong(boolean hoatDong)`, `void capNhatThongTin(String hoTen, String soDienThoai)`: sửa tài khoản làm phiên đăng nhập cũ bị thu hồi hoặc nạp lại quyền, không phải tự xóa cache.
- `void doiMatKhau(String matKhauDaBam)`: nhận mật khẩu đã băm bằng `PasswordEncoder`, không nhận mật khẩu gốc.

### `taikhoan.truyvan.HoiTaiKhoan`
Tên đăng nhập và mã vai trò so không phân biệt hoa thường.
- `TenDangNhapDaCo(String ten)`, `MaVaiTroDaCo(String ma)`: `Boolean`, cho `@KhongTrung`, `@PhaiCo`.
- `IdTaiKhoan(String ten)`: danh sách ID, dùng trong `layCaNhanDeSua`.
- `TaiKhoanTheoTen(String ten)`, `ThongTinTaiKhoan(String ten)`: `Optional<TaiKhoan>`, `Optional<TaiKhoanDto>`.
- `VaiTroTheoMa(String ma)`, `MoiVaiTro()`: `Optional<VaiTroEntity>`, `List<VaiTroEntity>`.
- `SoTaiKhoan()`, `DanhSachTaiKhoan(Pageable trang)`, `DanhSachNhatKy(Pageable trang)`: `Long`, `List<TaiKhoanDto>`, `List<NhatKyDto>`.

### `taikhoan.service.TaiKhoanService`
- `TaiKhoanDto dangKy(DangKyRequest f)`: thêm tài khoản.
- `void doiMaVaiTro(Long id, String vaiTro, String nguoiThucHien)`, `void khoa(Long id, String nguoiThucHien)`, `void moKhoa(Long id)`: không áp dụng được cho chính mình hoặc quản trị gốc theo hướng mất quyền.
- `void capLaiMatKhau(Long id, CapLaiMatKhauRequest f, String nguoiThucHien)`: khi người dùng quên mật khẩu.

### `taikhoan.service.LuatTaiKhoan`
Mỗi thao tác một record luật, gắn bằng `@TheoLuat`. Thao tác trên tài khoản người khác thì cài `TrenTaiKhoan` (cần `DaLay d`, `Long id`, `String nguoiThucHien`): có sẵn `taiKhoan()`, `laChinhMinh()`.

### `taikhoan.service.QuanTriGoc`
- `boolean laTaiKhoanGoc(TaiKhoan taiKhoan)`: đây là tài khoản quản trị tối cao khai trong cấu hình.

### `taikhoan.service.TaiKhoanCacheService`
- `Optional<ThongTinXacThuc> lay(String tenDangNhap)`: họ tên và vai trò, có cache, không cần quyền đọc bảng tài khoản.

### `taikhoan.service.CaNhanService`
- `TaiKhoanDto capNhatThongTin(String tenDangNhap, ThongTinCaNhanForm f)`, `void doiMatKhau(String tenDangNhap, DoiMatKhauForm f)`: của chính người đang đăng nhập.

### `taikhoan.service.VaiTroService`
- `List<VaiTroEntity> danhSach()`, `VaiTroEntity tao(VaiTroRequest f)`, `VaiTroEntity capNhat(Long id, VaiTroRequest f)`: vai trò tự đặt.

### `cauhinh.baomat.BoKiemTraQuyen`
- `boolean choPhep(String... yeuCau)`, `boolean laQuanTri()`, `String tenNguoiDungHienTai()`: chỉ dùng khi kết quả phụ thuộc người xem, ví dụ ẩn số CCCD. Chặn quyền thì dùng `@YeuCauQuyen`.

Annotation riêng của module (gói `taikhoan.dto`): `@MatKhauHopLe` 8 đến 64 ký tự, `@QuyenHopLe` chuỗi quyền đúng dạng.
