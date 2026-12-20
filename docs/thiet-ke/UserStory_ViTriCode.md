# Truy vết User Story → vị trí mã nguồn (BlueMoon REST API + React)

> Tệp sinh tự động bởi `docs/thiet-ke/tao_truy_vet.py` từ mã nguồn hiện tại. Số dòng được dò lại mỗi lần chạy:
> sau khi sửa mã, chạy lại `python3 docs/thiet-ke/tao_truy_vet.py`. Bấm vào tên tệp để mở đúng dòng.

Gốc gói Java: `src/main/java/vn/edu/hust/bluemoon/` · Giao diện React: `frontend/src/pages/` · Test: `src/test/java/vn/edu/hust/bluemoon/`.

## 1. Tổng quan

| User story | Tên | Epic | Sprint | SP | Ưu tiên | REST API Controller | Service chính | Màn hình React | Số test |
|---|---|---|:-:|:-:|:-:|---|---|---|:-:|
| [US-001](#us-001) | Quản lý căn hộ | E1 | 1 | 3 | Must | CanHoApiController | CanHoService | `CanHoPage.jsx` | 8 |
| [US-002](#us-002) | Thêm hộ | E1 | 1 | 2 | Must | HoApiController | HoService | `HoListPage.jsx`, `HoDetailPage.jsx` | 7 |
| [US-003](#us-003) | Tìm, sửa hộ | E1 | 2 | 3 | Should | HoApiController | HoService | `HoListPage.jsx`, `HoDetailPage.jsx` | 8 |
| [US-004](#us-004) | Thêm nhân khẩu | E1 | 1 | 2 | Must | HoApiController | NhanKhauService | `HoDetailPage.jsx` | 8 |
| [US-005](#us-005) | Ghi chuyển đến, chuyển đi | E1 | 1 | 3 | Must | HoApiController | NhanKhauService | `HoDetailPage.jsx` | 6 |
| [US-006](#us-006) | Ghi tạm trú, tạm vắng | E1 | 2 | 3 | Should | CuDanMoRongApiController | TamTruService | `HoDetailPage.jsx` | 7 |
| [US-007](#us-007) | Tra cứu, xuất danh sách cư dân | E1 | 3 | 5 | Should | CuDanMoRongApiController | TraCuuService | `TraCuuPage.jsx` | 5 |
| [US-008](#us-008) | Tạo khoản thu, mở đợt đóng góp | E2 | 2 | 3 | Must | KhoanThuApiController | KhoanThuService | `KhoanThuPage.jsx` | 8 |
| [US-009](#us-009) | Tính số phải thu theo kỳ | E2 | 2 | 5 | Must | KhoanThuApiController | KyThuService | `KhoanThuPage.jsx` | 8 |
| [US-010](#us-010) | Ghi lần nộp | E3 | 2 | 5 | Must | NopTienDongGopApiController | NopTienService | `NopTienPage.jsx` | 7 |
| [US-011](#us-011) | Chống ghi trùng lần nộp | E3 | 2 | 3 | Must | NopTienDongGopApiController | NopTienService | `NopTienPage.jsx` | 4 |
| [US-012](#us-012) | Ghi đóng góp tự nguyện | E3 | 3 | 2 | Must | NopTienDongGopApiController | DongGopService | `NopTienPage.jsx` | 10 |
| [US-013](#us-013) | Xuất xác nhận giao dịch | E3 | 3 | 2 | Should | NopTienDongGopApiController | – | `NopTienPage.jsx` | 1 |
| [US-014](#us-014) | Lọc hộ còn thiếu | E4 | 3 | 5 | Must | CongNoThongKeApiController | CongNoService | `CongNoPage.jsx` | 7 |
| [US-015](#us-015) | Thống kê thực thu | E4 | 3 | 3 | Must | CongNoThongKeApiController | ThongKeService | `ThongKePage.jsx` | 6 |
| [US-016](#us-016) | Đăng nhập | E5 | 1 | 2 | Must | AuthApiController | JwtService, TaiKhoanCacheService | `LoginPage.jsx`, `DashboardPage.jsx` | 3 |
| [US-017](#us-017) | Đăng ký tài khoản, phân quyền | E5 | 1 | 5 | Must | TaiKhoanApiController, VaiTroApiController | TaiKhoanService, VaiTroService | `TaiKhoanPage.jsx` | 9 |
| [US-018](#us-018) | Đổi mật khẩu, thông tin cá nhân | E5 | 3 | 2 | Should | CaNhanApiController | CaNhanService | `CaNhanPage.jsx` | 7 |

Tổng: 18 user story, 58 SP. Cột *Số test* đếm các `@Test` trong lớp/phương thức test mang mã user story (một test có thể phục vụ nhiều story).

## 2. Chi tiết từng user story

### E1 – Quản lý cư dân

<a id="us-001"></a>
#### US-001 · Quản lý căn hộ

Vai trò: **Cán bộ cư dân** · Sprint 1 · 3 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CanHoApiController.danhSach()` | [api/CanHoApiController.java:39](../../src/main/java/vn/edu/hust/bluemoon/api/CanHoApiController.java#L39) | `GET /api/can-ho` |
| Controller | `CanHoApiController.them()` | [api/CanHoApiController.java:54](../../src/main/java/vn/edu/hust/bluemoon/api/CanHoApiController.java#L54) | `POST /api/can-ho` |
| Controller | `CanHoApiController.sua()` | [api/CanHoApiController.java:61](../../src/main/java/vn/edu/hust/bluemoon/api/CanHoApiController.java#L61) | `PUT /api/can-ho/{id}` |
| Service | `CanHoService.tao()` | [cudan/CanHoService.java:41](../../src/main/java/vn/edu/hust/bluemoon/cudan/CanHoService.java#L41) |  |
| Service | `CanHoService.capNhat()` | [cudan/CanHoService.java:55](../../src/main/java/vn/edu/hust/bluemoon/cudan/CanHoService.java#L55) |  |
| Miền / tiện ích | `CanHo` | [cudan/CanHo.java:8](../../src/main/java/vn/edu/hust/bluemoon/cudan/CanHo.java#L8) |  |
| Repository | `CanHoRepository` | [cudan/CanHoRepository.java:12](../../src/main/java/vn/edu/hust/bluemoon/cudan/CanHoRepository.java#L12) |  |
| Form | `CanHoForm` | [cudan/CanHoForm.java:5](../../src/main/java/vn/edu/hust/bluemoon/cudan/CanHoForm.java#L5) |  |
| Giao diện | `CanHoPage.jsx` | [frontend/src/pages/CanHoPage.jsx](../../frontend/src/pages/CanHoPage.jsx) | |
| Test (4) | `CuDanTest.US001_CanHo` | [CuDanTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L68) | |
| Test (1) | `ThuPhiTest.US001_AC3_KyDaLapKhongDoi` | [ThuPhiTest.java:268](../../src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L268) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |

<a id="us-002"></a>
#### US-002 · Thêm hộ

Vai trò: **Cán bộ cư dân** · Sprint 1 · 2 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `HoApiController.them()` | [api/HoApiController.java:59](../../src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L59) | `POST /api/ho` |
| Controller | `HoApiController.chiTiet()` | [api/HoApiController.java:50](../../src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L50) | `GET /api/ho/{id}` |
| Service | `HoService.tao()` | [cudan/HoService.java:54](../../src/main/java/vn/edu/hust/bluemoon/cudan/HoService.java#L54) |  |
| Miền / tiện ích | `Ho` | [cudan/Ho.java:10](../../src/main/java/vn/edu/hust/bluemoon/cudan/Ho.java#L10) |  |
| Repository | `HoRepository.existsByMaHoIgnoreCase()` | [cudan/HoRepository.java:15](../../src/main/java/vn/edu/hust/bluemoon/cudan/HoRepository.java#L15) |  |
| Form | `HoForm` | [cudan/HoForm.java:3](../../src/main/java/vn/edu/hust/bluemoon/cudan/HoForm.java#L3) |  |
| Giao diện | `HoListPage.jsx` | [frontend/src/pages/HoListPage.jsx](../../frontend/src/pages/HoListPage.jsx) | |
| Giao diện | `HoDetailPage.jsx` | [frontend/src/pages/HoDetailPage.jsx](../../frontend/src/pages/HoDetailPage.jsx) | |
| Test (4) | `CuDanTest.US002_Ho` | [CuDanTest.java:104](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L104) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |

<a id="us-003"></a>
#### US-003 · Tìm, sửa hộ

Vai trò: **Cán bộ cư dân** · Sprint 2 · 3 SP · Should

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `HoApiController.danhSach()` | [api/HoApiController.java:40](../../src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L40) | `GET /api/ho` |
| Controller | `HoApiController.sua()` | [api/HoApiController.java:66](../../src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L66) | `PUT /api/ho/{id}` |
| Service | `HoService.capNhat()` | [cudan/HoService.java:77](../../src/main/java/vn/edu/hust/bluemoon/cudan/HoService.java#L77) |  |
| Repository | `HoRepository.timKiemDto()` | [cudan/HoRepository.java:41](../../src/main/java/vn/edu/hust/bluemoon/cudan/HoRepository.java#L41) |  |
| Miền / tiện ích | `KiemTra.mauChua()` | [chung/KiemTra.java:49](../../src/main/java/vn/edu/hust/bluemoon/chung/KiemTra.java#L49) |  |
| Giao diện | `HoListPage.jsx` | [frontend/src/pages/HoListPage.jsx](../../frontend/src/pages/HoListPage.jsx) | |
| Giao diện | `HoDetailPage.jsx` | [frontend/src/pages/HoDetailPage.jsx](../../frontend/src/pages/HoDetailPage.jsx) | |
| Test (4) | `CuDanTest.US003_TimSuaHo` | [CuDanTest.java:253](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L253) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |
| Test (1) | `HieuNangTest.NFR002_timHo` | [HieuNangTest.java:91](../../src/test/java/vn/edu/hust/bluemoon/HieuNangTest.java#L91) | |

<a id="us-004"></a>
#### US-004 · Thêm nhân khẩu

Vai trò: **Cán bộ cư dân** · Sprint 1 · 2 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `HoApiController.themNhanKhau()` | [api/HoApiController.java:74](../../src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L74) | `POST /api/ho/{id}/nhan-khau` |
| Service | `NhanKhauService.them()` | [cudan/NhanKhauService.java:48](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L48) |  |
| Service | `NhanKhauService.dangO()` | [cudan/NhanKhauService.java:38](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L38) |  |
| Miền / tiện ích | `NhanKhau` | [cudan/NhanKhau.java:11](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhau.java#L11) |  |
| Repository | `NhanKhauRepository` | [cudan/NhanKhauRepository.java:12](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauRepository.java#L12) |  |
| Form | `NhanKhauForm` | [cudan/NhanKhauForm.java:4](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauForm.java#L4) |  |
| Giao diện | `HoDetailPage.jsx` | [frontend/src/pages/HoDetailPage.jsx](../../frontend/src/pages/HoDetailPage.jsx) | |
| Test (5) | `CuDanTest.US004_NhanKhau` | [CuDanTest.java:141](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L141) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |

<a id="us-005"></a>
#### US-005 · Ghi chuyển đến, chuyển đi

Vai trò: **Cán bộ cư dân** · Sprint 1 · 3 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `HoApiController.chuyenDen()` | [api/HoApiController.java:82](../../src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L82) | `POST /api/ho/{id}/chuyen-den` |
| Controller | `HoApiController.chuyenDi()` | [api/HoApiController.java:89](../../src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java#L89) | `POST /api/ho/{id}/nhan-khau/{nhanKhauId}/chuyen-di` |
| Service | `NhanKhauService.chuyenDen()` | [cudan/NhanKhauService.java:65](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L65) |  |
| Service | `NhanKhauService.chuyenDi()` | [cudan/NhanKhauService.java:89](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L89) |  |
| Service | `NhanKhauService.lichSu()` | [cudan/NhanKhauService.java:43](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java#L43) |  |
| Miền / tiện ích | `BienDong` | [cudan/BienDong.java:13](../../src/main/java/vn/edu/hust/bluemoon/cudan/BienDong.java#L13) |  |
| Miền / tiện ích | `LoaiBienDong` | [cudan/LoaiBienDong.java:3](../../src/main/java/vn/edu/hust/bluemoon/cudan/LoaiBienDong.java#L3) |  |
| Repository | `BienDongRepository` | [cudan/BienDongRepository.java:8](../../src/main/java/vn/edu/hust/bluemoon/cudan/BienDongRepository.java#L8) |  |
| Form | `ChuyenDiForm` | [cudan/ChuyenDiForm.java:3](../../src/main/java/vn/edu/hust/bluemoon/cudan/ChuyenDiForm.java#L3) |  |
| Miền / tiện ích | `TrangThaiCuTru` | [cudan/TrangThaiCuTru.java:3](../../src/main/java/vn/edu/hust/bluemoon/cudan/TrangThaiCuTru.java#L3) |  |
| Giao diện | `HoDetailPage.jsx` | [frontend/src/pages/HoDetailPage.jsx](../../frontend/src/pages/HoDetailPage.jsx) | |
| Test (6) | `CuDanTest.US005_BienDong` | [CuDanTest.java:184](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L184) | |

<a id="us-006"></a>
#### US-006 · Ghi tạm trú, tạm vắng

Vai trò: **Cán bộ cư dân** · Sprint 2 · 3 SP · Should

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CuDanMoRongApiController.dsTamTru()` | [api/CuDanMoRongApiController.java:45](../../src/main/java/vn/edu/hust/bluemoon/api/CuDanMoRongApiController.java#L45) | `GET /api/ho/{hoId}/tam-tru` |
| Controller | `CuDanMoRongApiController.ghiTamTru()` | [api/CuDanMoRongApiController.java:51](../../src/main/java/vn/edu/hust/bluemoon/api/CuDanMoRongApiController.java#L51) | `POST /api/ho/{hoId}/tam-tru` |
| Service | `TamTruService.ghi()` | [cudan/TamTruService.java:42](../../src/main/java/vn/edu/hust/bluemoon/cudan/TamTruService.java#L42) |  |
| Service | `TamTruService.trangThai()` | [cudan/TamTruService.java:78](../../src/main/java/vn/edu/hust/bluemoon/cudan/TamTruService.java#L78) |  |
| Miền / tiện ích | `TamTruTamVang` | [cudan/TamTruTamVang.java:17](../../src/main/java/vn/edu/hust/bluemoon/cudan/TamTruTamVang.java#L17) |  |
| Repository | `TamTruTamVangRepository.giaoNhau()` | [cudan/TamTruTamVangRepository.java:21](../../src/main/java/vn/edu/hust/bluemoon/cudan/TamTruTamVangRepository.java#L21) |  |
| Miền / tiện ích | `LoaiTamTru` | [cudan/LoaiTamTru.java:3](../../src/main/java/vn/edu/hust/bluemoon/cudan/LoaiTamTru.java#L3) |  |
| Form | `TamTruForm` | [cudan/TamTruForm.java:3](../../src/main/java/vn/edu/hust/bluemoon/cudan/TamTruForm.java#L3) |  |
| Giao diện | `HoDetailPage.jsx` | [frontend/src/pages/HoDetailPage.jsx](../../frontend/src/pages/HoDetailPage.jsx) | |
| Test (6) | `CuDanTest.US006_TamTruTamVang` | [CuDanTest.java:301](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L301) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

<a id="us-007"></a>
#### US-007 · Tra cứu, xuất danh sách cư dân

Vai trò: **Cán bộ cư dân** · Sprint 3 · 5 SP · Should

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CuDanMoRongApiController.traCuu()` | [api/CuDanMoRongApiController.java:58](../../src/main/java/vn/edu/hust/bluemoon/api/CuDanMoRongApiController.java#L58) | `GET /api/nhan-khau` |
| Controller | `CuDanMoRongApiController.xuatExcel()` | [api/CuDanMoRongApiController.java:70](../../src/main/java/vn/edu/hust/bluemoon/api/CuDanMoRongApiController.java#L70) | `GET /api/nhan-khau/xuat` |
| Service | `TraCuuService.traCuu()` | [cudan/TraCuuService.java:38](../../src/main/java/vn/edu/hust/bluemoon/cudan/TraCuuService.java#L38) |  |
| Repository | `NhanKhauRepository.traCuuDto()` | [cudan/NhanKhauRepository.java:60](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauRepository.java#L60) |  |
| DTO | `TraCuuNhanKhauDto` | [cudan/TraCuuNhanKhauDto.java:12](../../src/main/java/vn/edu/hust/bluemoon/cudan/TraCuuNhanKhauDto.java#L12) |  |
| Miền / tiện ích | `LoaiCuTru` | [cudan/LoaiCuTru.java:4](../../src/main/java/vn/edu/hust/bluemoon/cudan/LoaiCuTru.java#L4) |  |
| Miền / tiện ích | `XuatExcel.taoFile()` | [chung/XuatExcel.java:24](../../src/main/java/vn/edu/hust/bluemoon/chung/XuatExcel.java#L24) |  |
| Giao diện | `TraCuuPage.jsx` | [frontend/src/pages/TraCuuPage.jsx](../../frontend/src/pages/TraCuuPage.jsx) | |
| Test (4) | `TraCuuCuDanTest.US007_TraCuuXuatDanhSach` | [TraCuuCuDanTest.java:67](../../src/test/java/vn/edu/hust/bluemoon/TraCuuCuDanTest.java#L67) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

### E2 – Khoản thu và kỳ thu

<a id="us-008"></a>
#### US-008 · Tạo khoản thu, mở đợt đóng góp

Vai trò: **Cán bộ thu phí** · Sprint 2 · 3 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `KhoanThuApiController.danhSach()` | [api/KhoanThuApiController.java:38](../../src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L38) | `GET /api/khoan-thu` |
| Controller | `KhoanThuApiController.tao()` | [api/KhoanThuApiController.java:44](../../src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L44) | `POST /api/khoan-thu` |
| Controller | `KhoanThuApiController.chiTiet()` | [api/KhoanThuApiController.java:51](../../src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L51) | `GET /api/khoan-thu/{id}` |
| Controller | `KhoanThuApiController.moDot()` | [api/KhoanThuApiController.java:60](../../src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L60) | `POST /api/khoan-thu/{id}/dot` |
| Service | `KhoanThuService.tao()` | [thuphi/KhoanThuService.java:58](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuService.java#L58) |  |
| Service | `KhoanThuService.moDot()` | [thuphi/KhoanThuService.java:89](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuService.java#L89) |  |
| Miền / tiện ích | `KhoanThu` | [thuphi/KhoanThu.java:10](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThu.java#L10) |  |
| Miền / tiện ích | `LoaiKhoanThu` | [thuphi/LoaiKhoanThu.java:3](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LoaiKhoanThu.java#L3) |  |
| Miền / tiện ích | `CachTinh` | [thuphi/CachTinh.java:4](../../src/main/java/vn/edu/hust/bluemoon/thuphi/CachTinh.java#L4) |  |
| Miền / tiện ích | `DotDongGop` | [thuphi/DotDongGop.java:12](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DotDongGop.java#L12) |  |
| Form | `KhoanThuForm` | [thuphi/KhoanThuForm.java:3](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuForm.java#L3) |  |
| Form | `DotDongGopForm` | [thuphi/DotDongGopForm.java:3](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DotDongGopForm.java#L3) |  |
| Repository | `KhoanThuRepository` | [thuphi/KhoanThuRepository.java:10](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuRepository.java#L10) |  |
| Giao diện | `KhoanThuPage.jsx` | [frontend/src/pages/KhoanThuPage.jsx](../../frontend/src/pages/KhoanThuPage.jsx) | |
| Test (7) | `ThuPhiTest.US008_KhoanThu` | [ThuPhiTest.java:87](../../src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L87) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

<a id="us-009"></a>
#### US-009 · Tính số phải thu theo kỳ

Vai trò: **Cán bộ thu phí** · Sprint 2 · 5 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `KhoanThuApiController.lapKy()` | [api/KhoanThuApiController.java:68](../../src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L68) | `POST /api/khoan-thu/{id}/ky` |
| Controller | `KhoanThuApiController.chiTietKy()` | [api/KhoanThuApiController.java:75](../../src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L75) | `GET /api/ky-thu/{id}` |
| Controller | `KhoanThuApiController.lapLai()` | [api/KhoanThuApiController.java:82](../../src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java#L82) | `POST /api/ky-thu/{id}/lap-lai` |
| Service | `KyThuService.lapKy()` | [thuphi/KyThuService.java:83](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuService.java#L83) |  |
| Service | `KyThuService.lapLai()` | [thuphi/KyThuService.java:105](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuService.java#L105) |  |
| Service | `KyThuService.tinh()` | [thuphi/KyThuService.java:100](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuService.java#L100) |  |
| Miền / tiện ích | `KyThu` | [thuphi/KyThu.java:13](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KyThu.java#L13) |  |
| Miền / tiện ích | `KhoanPhaiThu.daLap()` | [thuphi/KhoanPhaiThu.java:77](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThu.java#L77) |  |
| Miền / tiện ích | `KhoanPhaiThu.chuaLapDuoc()` | [thuphi/KhoanPhaiThu.java:84](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThu.java#L84) |  |
| Miền / tiện ích | `KetQuaLapKy` | [thuphi/KetQuaLapKy.java:4](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KetQuaLapKy.java#L4) |  |
| Form | `KyThuForm` | [thuphi/KyThuForm.java:3](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuForm.java#L3) |  |
| Miền / tiện ích | `TrangThaiPhaiThu` | [thuphi/TrangThaiPhaiThu.java:3](../../src/main/java/vn/edu/hust/bluemoon/thuphi/TrangThaiPhaiThu.java#L3) |  |
| Giao diện | `KhoanThuPage.jsx` | [frontend/src/pages/KhoanThuPage.jsx](../../frontend/src/pages/KhoanThuPage.jsx) | |
| Test (7) | `ThuPhiTest.US009_LapKy` | [ThuPhiTest.java:170](../../src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L170) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

### E3 – Thu phí

<a id="us-010"></a>
#### US-010 · Ghi lần nộp

Vai trò: **Thủ quỹ** · Sprint 2 · 5 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `NopTienDongGopApiController.lichSuGanDay()` | [api/NopTienDongGopApiController.java:50](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L50) | `GET /api/nop-tien` |
| Controller | `NopTienDongGopApiController.thuPhiCuaHo()` | [api/NopTienDongGopApiController.java:58](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L58) | `GET /api/nop-tien/ho/{hoId}` |
| Controller | `NopTienDongGopApiController.ghiNop()` | [api/NopTienDongGopApiController.java:67](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L67) | `POST /api/nop-tien` |
| Controller | `NopTienDongGopApiController.chiTietLanNop()` | [api/NopTienDongGopApiController.java:76](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L76) | `GET /api/nop-tien/{id}` |
| Service | `NopTienService.ghi()` | [thuphi/NopTienService.java:40](../../src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienService.java#L40) |  |
| Repository | `KhoanPhaiThuRepository.khoaDeGhi()` | [thuphi/KhoanPhaiThuRepository.java:52](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThuRepository.java#L52) |  |
| Miền / tiện ích | `KhoanPhaiThu.ghiNhan()` | [thuphi/KhoanPhaiThu.java:91](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThu.java#L91) |  |
| Miền / tiện ích | `KhoanPhaiThu.getSoConThieu()` | [thuphi/KhoanPhaiThu.java:69](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThu.java#L69) |  |
| Miền / tiện ích | `LanNop` | [thuphi/LanNop.java:16](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LanNop.java#L16) |  |
| DTO | `LanNopDto` | [thuphi/LanNopDto.java:7](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LanNopDto.java#L7) |  |
| Form | `NopTienForm` | [thuphi/NopTienForm.java:3](../../src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienForm.java#L3) |  |
| Miền / tiện ích | `KetQuaGhiNop` | [thuphi/KetQuaGhiNop.java:4](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KetQuaGhiNop.java#L4) |  |
| Miền / tiện ích | `SoTien.doc()` | [chung/SoTien.java:22](../../src/main/java/vn/edu/hust/bluemoon/chung/SoTien.java#L22) |  |
| Giao diện | `NopTienPage.jsx` | [frontend/src/pages/NopTienPage.jsx](../../frontend/src/pages/NopTienPage.jsx) | |
| Test (4) | `ThuPhiTest.US010_GhiNop` | [ThuPhiTest.java:287](../../src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L287) | |
| Test (1) | `GiaoDichNopTienTest.US010_AC4_loiGiuaChungThiKhongGhiGiVaSoConThieuGiuNguyen` | [GiaoDichNopTienTest.java:74](../../src/test/java/vn/edu/hust/bluemoon/GiaoDichNopTienTest.java#L74) | |
| Test (1) | `GiaoDichNopTienTest.US010_AC5_haiLanNopKhacNhauCungLucKhongVuotSoConThieu` | [GiaoDichNopTienTest.java:95](../../src/test/java/vn/edu/hust/bluemoon/GiaoDichNopTienTest.java#L95) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

<a id="us-011"></a>
#### US-011 · Chống ghi trùng lần nộp

Vai trò: **Thủ quỹ** · Sprint 2 · 3 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `NopTienDongGopApiController.ghiNop()` | [api/NopTienDongGopApiController.java:67](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L67) | `POST /api/nop-tien` |
| Service | `NopTienService.ghi()` | [thuphi/NopTienService.java:40](../../src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienService.java#L40) |  |
| Repository | `LanNopRepository.findByMaPhien()` | [thuphi/LanNopRepository.java:16](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LanNopRepository.java#L16) |  |
| Miền / tiện ích | `LanNop (`private String maPhien`)` | [thuphi/LanNop.java:23](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LanNop.java#L23) |  |
| Giao diện | `NopTienPage.jsx` | [frontend/src/pages/NopTienPage.jsx](../../frontend/src/pages/NopTienPage.jsx) | |
| Test (3) | `ThuPhiTest.US011_ChongGhiTrung` | [ThuPhiTest.java:341](../../src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L341) | |
| Test (1) | `GiaoDichNopTienTest.US011_haiLanLuuCungLucChiGhiMotLan` | [GiaoDichNopTienTest.java:85](../../src/test/java/vn/edu/hust/bluemoon/GiaoDichNopTienTest.java#L85) | |

<a id="us-012"></a>
#### US-012 · Ghi đóng góp tự nguyện

Vai trò: **Thủ quỹ** · Sprint 3 · 2 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `NopTienDongGopApiController.dotDangMo()` | [api/NopTienDongGopApiController.java:82](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L82) | `GET /api/dong-gop/dot-dang-mo` |
| Controller | `NopTienDongGopApiController.chiTietDot()` | [api/NopTienDongGopApiController.java:87](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L87) | `GET /api/dong-gop/dot/{dotId}` |
| Controller | `NopTienDongGopApiController.ghiDongGop()` | [api/NopTienDongGopApiController.java:96](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L96) | `POST /api/dong-gop` |
| Service | `DongGopService.ghi()` | [thuphi/DongGopService.java:63](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopService.java#L63) |  |
| Service | `DongGopService.tongCuaDot()` | [thuphi/DongGopService.java:52](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopService.java#L52) |  |
| Miền / tiện ích | `DongGop` | [thuphi/DongGop.java:19](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGop.java#L19) |  |
| DTO | `DongGopDto` | [thuphi/DongGopDto.java:7](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopDto.java#L7) |  |
| Repository | `DongGopRepository` | [thuphi/DongGopRepository.java:11](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopRepository.java#L11) |  |
| Repository | `DotDongGopRepository` | [thuphi/DotDongGopRepository.java:12](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DotDongGopRepository.java#L12) |  |
| Form | `DongGopForm` | [thuphi/DongGopForm.java:3](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopForm.java#L3) |  |
| Miền / tiện ích | `KetQuaDongGop` | [thuphi/KetQuaDongGop.java:4](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KetQuaDongGop.java#L4) |  |
| Giao diện | `NopTienPage.jsx` | [frontend/src/pages/NopTienPage.jsx](../../frontend/src/pages/NopTienPage.jsx) | |
| Test (9) | `DongGopTest.US012_DongGop` | [DongGopTest.java:81](../../src/test/java/vn/edu/hust/bluemoon/DongGopTest.java#L81) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

<a id="us-013"></a>
#### US-013 · Xuất xác nhận giao dịch

Vai trò: **Thủ quỹ** · Sprint 3 · 2 SP · Should

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `NopTienDongGopApiController.xacNhanNopTien()` | [api/NopTienDongGopApiController.java:105](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L105) | `GET /api/xac-nhan/nop-tien/{id}` |
| Controller | `NopTienDongGopApiController.xacNhanDongGop()` | [api/NopTienDongGopApiController.java:116](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java#L116) | `GET /api/xac-nhan/dong-gop/{id}` |
| Repository | `LanNopRepository.layDto()` | [thuphi/LanNopRepository.java:63](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LanNopRepository.java#L63) |  |
| Repository | `DongGopRepository.layDto()` | [thuphi/DongGopRepository.java:61](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopRepository.java#L61) |  |
| Miền / tiện ích | `SoTien.bangChu()` | [chung/SoTien.java:50](../../src/main/java/vn/edu/hust/bluemoon/chung/SoTien.java#L50) |  |
| Giao diện | `NopTienPage.jsx` | [frontend/src/pages/NopTienPage.jsx](../../frontend/src/pages/NopTienPage.jsx) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

### E4 – Công nợ và thống kê

<a id="us-014"></a>
#### US-014 · Lọc hộ còn thiếu

Vai trò: **Cán bộ BQT** · Sprint 3 · 5 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CongNoThongKeApiController.locConThieu()` | [api/CongNoThongKeApiController.java:39](../../src/main/java/vn/edu/hust/bluemoon/api/CongNoThongKeApiController.java#L39) | `GET /api/cong-no` |
| Service | `CongNoService.locConThieu()` | [thuphi/CongNoService.java:32](../../src/main/java/vn/edu/hust/bluemoon/thuphi/CongNoService.java#L32) |  |
| Repository | `KhoanPhaiThuRepository.conThieuDto()` | [thuphi/KhoanPhaiThuRepository.java:81](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThuRepository.java#L81) |  |
| Repository | `KhoanPhaiThuRepository.demChuaLapDuoc()` | [thuphi/KhoanPhaiThuRepository.java:48](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThuRepository.java#L48) |  |
| Repository | `KyThuRepository.coKy()` | [thuphi/KyThuRepository.java:27](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuRepository.java#L27) |  |
| Giao diện | `CongNoPage.jsx` | [frontend/src/pages/CongNoPage.jsx](../../frontend/src/pages/CongNoPage.jsx) | |
| Test (5) | `CongNoThongKeTest.US014_LocHoConThieu` | [CongNoThongKeTest.java:62](../../src/test/java/vn/edu/hust/bluemoon/CongNoThongKeTest.java#L62) | |
| Test (1) | `HieuNangTest.NFR002_locHoConThieu` | [HieuNangTest.java:118](../../src/test/java/vn/edu/hust/bluemoon/HieuNangTest.java#L118) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

<a id="us-015"></a>
#### US-015 · Thống kê thực thu

Vai trò: **Cán bộ BQT** · Sprint 3 · 3 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CongNoThongKeApiController.thongKe()` | [api/CongNoThongKeApiController.java:50](../../src/main/java/vn/edu/hust/bluemoon/api/CongNoThongKeApiController.java#L50) | `GET /api/thong-ke` |
| Controller | `CongNoThongKeApiController.xuatExcel()` | [api/CongNoThongKeApiController.java:62](../../src/main/java/vn/edu/hust/bluemoon/api/CongNoThongKeApiController.java#L62) | `GET /api/thong-ke/xuat` |
| Service | `ThongKeService.thongKe()` | [thuphi/ThongKeService.java:34](../../src/main/java/vn/edu/hust/bluemoon/thuphi/ThongKeService.java#L34) |  |
| Repository | `LanNopRepository.thongKe()` | [thuphi/LanNopRepository.java:39](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LanNopRepository.java#L39) |  |
| Repository | `DongGopRepository.thongKe()` | [thuphi/DongGopRepository.java:37](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopRepository.java#L37) |  |
| Miền / tiện ích | `DongThongKe` | [thuphi/DongThongKe.java:6](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongThongKe.java#L6) |  |
| Miền / tiện ích | `XuatExcel.taoFile()` | [chung/XuatExcel.java:24](../../src/main/java/vn/edu/hust/bluemoon/chung/XuatExcel.java#L24) |  |
| Giao diện | `ThongKePage.jsx` | [frontend/src/pages/ThongKePage.jsx](../../frontend/src/pages/ThongKePage.jsx) | |
| Test (4) | `CongNoThongKeTest.US015_ThongKeThucThu` | [CongNoThongKeTest.java:110](../../src/test/java/vn/edu/hust/bluemoon/CongNoThongKeTest.java#L110) | |
| Test (1) | `HieuNangTest.NFR002_thongKeThucThu` | [HieuNangTest.java:125](../../src/test/java/vn/edu/hust/bluemoon/HieuNangTest.java#L125) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

### E5 – Tài khoản và phân quyền

<a id="us-016"></a>
#### US-016 · Đăng nhập

Vai trò: **Thành viên BQT** · Sprint 1 · 2 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Cấu hình | `SecurityConfig.apiSecurityFilterChain()` | [cauhinh/SecurityConfig.java:32](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/SecurityConfig.java#L32) |  |
| Controller | `AuthApiController.dangNhap()` | [api/AuthApiController.java:38](../../src/main/java/vn/edu/hust/bluemoon/api/AuthApiController.java#L38) | `POST /api/auth/login` |
| Controller | `AuthApiController.hienTai()` | [api/AuthApiController.java:53](../../src/main/java/vn/edu/hust/bluemoon/api/AuthApiController.java#L53) | `GET /api/auth/me` |
| Cấu hình | `JwtService.taoToken()` | [cauhinh/JwtService.java:69](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/JwtService.java#L69) |  |
| Cấu hình | `JwtAuthFilter` | [cauhinh/JwtAuthFilter.java:21](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/JwtAuthFilter.java#L21) |  |
| Service | `TaiKhoanCacheService.lay()` | [taikhoan/TaiKhoanCacheService.java:28](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanCacheService.java#L28) |  |
| Repository | `TaiKhoanRepository.findByTenDangNhapIgnoreCase()` | [taikhoan/TaiKhoanRepository.java:14](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanRepository.java#L14) |  |
| Giao diện | `LoginPage.jsx` | [frontend/src/pages/LoginPage.jsx](../../frontend/src/pages/LoginPage.jsx) | |
| Giao diện | `DashboardPage.jsx` | [frontend/src/pages/DashboardPage.jsx](../../frontend/src/pages/DashboardPage.jsx) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |

<a id="us-017"></a>
#### US-017 · Đăng ký tài khoản, phân quyền

Vai trò: **Quản trị viên** · Sprint 1 · 5 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `TaiKhoanApiController.danhSach()` | [api/TaiKhoanApiController.java:39](../../src/main/java/vn/edu/hust/bluemoon/api/TaiKhoanApiController.java#L39) | `GET /api/tai-khoan` |
| Controller | `TaiKhoanApiController.dangKy()` | [api/TaiKhoanApiController.java:48](../../src/main/java/vn/edu/hust/bluemoon/api/TaiKhoanApiController.java#L48) | `POST /api/tai-khoan` |
| Controller | `TaiKhoanApiController.doiVaiTro()` | [api/TaiKhoanApiController.java:55](../../src/main/java/vn/edu/hust/bluemoon/api/TaiKhoanApiController.java#L55) | `PUT /api/tai-khoan/{id}/vai-tro` |
| Controller | `TaiKhoanApiController.khoa()` | [api/TaiKhoanApiController.java:62](../../src/main/java/vn/edu/hust/bluemoon/api/TaiKhoanApiController.java#L62) | `POST /api/tai-khoan/{id}/khoa` |
| Controller | `VaiTroApiController.danhSach()` | [api/VaiTroApiController.java:21](../../src/main/java/vn/edu/hust/bluemoon/api/VaiTroApiController.java#L21) | `GET /api/vai-tro` |
| Controller | `VaiTroApiController.tao()` | [api/VaiTroApiController.java:27](../../src/main/java/vn/edu/hust/bluemoon/api/VaiTroApiController.java#L27) | `POST /api/vai-tro` |
| Service | `TaiKhoanService.dangKyVoiMaVaiTro()` | [taikhoan/TaiKhoanService.java:43](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanService.java#L43) |  |
| Service | `TaiKhoanService.doiMaVaiTro()` | [taikhoan/TaiKhoanService.java:75](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanService.java#L75) |  |
| Service | `TaiKhoanService.khoa()` | [taikhoan/TaiKhoanService.java:91](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanService.java#L91) |  |
| Service | `VaiTroService.tao()` | [taikhoan/VaiTroService.java:32](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/VaiTroService.java#L32) |  |
| Miền / tiện ích | `TaiKhoan` | [taikhoan/TaiKhoan.java:7](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoan.java#L7) |  |
| Miền / tiện ích | `VaiTro` | [taikhoan/VaiTro.java:10](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/VaiTro.java#L10) |  |
| Miền / tiện ích | `VaiTroEntity` | [taikhoan/VaiTroEntity.java:11](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/VaiTroEntity.java#L11) |  |
| Cấu hình | `QuyenChuoi` | [cauhinh/QuyenChuoi.java:10](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/QuyenChuoi.java#L10) |  |
| Cấu hình | `DbGateway` | [cauhinh/DbGateway.java:20](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/DbGateway.java#L20) |  |
| Cấu hình | `BaoVeTruyCapDbAspect` | [cauhinh/BaoVeTruyCapDbAspect.java:31](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/BaoVeTruyCapDbAspect.java#L31) |  |
| Miền / tiện ích | `KhoiTaoQuanTri.run()` | [taikhoan/KhoiTaoQuanTri.java:34](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/KhoiTaoQuanTri.java#L34) |  |
| Giao diện | `TaiKhoanPage.jsx` | [frontend/src/pages/TaiKhoanPage.jsx](../../frontend/src/pages/TaiKhoanPage.jsx) | |
| Test (6) | `RbacDongVaRollbackTest` | [RbacDongVaRollbackTest.java:38](../../src/test/java/vn/edu/hust/bluemoon/RbacDongVaRollbackTest.java#L38) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |

<a id="us-018"></a>
#### US-018 · Đổi mật khẩu, thông tin cá nhân

Vai trò: **Thành viên BQT** · Sprint 3 · 2 SP · Should

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CaNhanApiController.thongTin()` | [api/CaNhanApiController.java:29](../../src/main/java/vn/edu/hust/bluemoon/api/CaNhanApiController.java#L29) | `GET /api/ca-nhan` |
| Controller | `CaNhanApiController.capNhatThongTin()` | [api/CaNhanApiController.java:35](../../src/main/java/vn/edu/hust/bluemoon/api/CaNhanApiController.java#L35) | `PUT /api/ca-nhan/thong-tin` |
| Controller | `CaNhanApiController.doiMatKhau()` | [api/CaNhanApiController.java:41](../../src/main/java/vn/edu/hust/bluemoon/api/CaNhanApiController.java#L41) | `PUT /api/ca-nhan/mat-khau` |
| Service | `CaNhanService.doiMatKhau()` | [taikhoan/CaNhanService.java:31](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/CaNhanService.java#L31) |  |
| Service | `CaNhanService.capNhatThongTin()` | [taikhoan/CaNhanService.java:51](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/CaNhanService.java#L51) |  |
| Form | `DoiMatKhauForm` | [taikhoan/DoiMatKhauForm.java:3](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/DoiMatKhauForm.java#L3) |  |
| Form | `ThongTinCaNhanForm` | [taikhoan/ThongTinCaNhanForm.java:3](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/ThongTinCaNhanForm.java#L3) |  |
| Giao diện | `CaNhanPage.jsx` | [frontend/src/pages/CaNhanPage.jsx](../../frontend/src/pages/CaNhanPage.jsx) | |
| Test (6) | `CaNhanTest.US018_DoiMatKhauThongTinCaNhan` | [CaNhanTest.java:61](../../src/test/java/vn/edu/hust/bluemoon/CaNhanTest.java#L61) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

## 3. Ma trận ngược: tệp mã nguồn → user story

Dùng khi sửa một tệp để biết cần chạy lại test của những story nào.

| Tệp | User story |
|---|---|
| [api/AuthApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/AuthApiController.java) | US-016 |
| [api/CaNhanApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/CaNhanApiController.java) | US-018 |
| [api/CanHoApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/CanHoApiController.java) | US-001 |
| [api/CongNoThongKeApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/CongNoThongKeApiController.java) | US-014, US-015 |
| [api/CuDanMoRongApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/CuDanMoRongApiController.java) | US-006, US-007 |
| [api/HoApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/HoApiController.java) | US-002, US-003, US-004, US-005 |
| [api/KhoanThuApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/KhoanThuApiController.java) | US-008, US-009 |
| [api/NopTienDongGopApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/NopTienDongGopApiController.java) | US-010, US-011, US-012, US-013 |
| [api/TaiKhoanApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/TaiKhoanApiController.java) | US-017 |
| [api/VaiTroApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/VaiTroApiController.java) | US-017 |
| [cauhinh/BaoVeTruyCapDbAspect.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/BaoVeTruyCapDbAspect.java) | US-017 |
| [cauhinh/DbGateway.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/DbGateway.java) | US-017 |
| [cauhinh/JwtAuthFilter.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/JwtAuthFilter.java) | US-016 |
| [cauhinh/JwtService.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/JwtService.java) | US-016 |
| [cauhinh/QuyenChuoi.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/QuyenChuoi.java) | US-017 |
| [cauhinh/SecurityConfig.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/SecurityConfig.java) | US-016 |
| [chung/KiemTra.java](../../src/main/java/vn/edu/hust/bluemoon/chung/KiemTra.java) | US-003 |
| [chung/SoTien.java](../../src/main/java/vn/edu/hust/bluemoon/chung/SoTien.java) | US-010, US-013 |
| [chung/XuatExcel.java](../../src/main/java/vn/edu/hust/bluemoon/chung/XuatExcel.java) | US-007, US-015 |
| [cudan/BienDong.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/BienDong.java) | US-005 |
| [cudan/BienDongRepository.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/BienDongRepository.java) | US-005 |
| [cudan/CanHo.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/CanHo.java) | US-001 |
| [cudan/CanHoForm.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/CanHoForm.java) | US-001 |
| [cudan/CanHoRepository.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/CanHoRepository.java) | US-001 |
| [cudan/CanHoService.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/CanHoService.java) | US-001 |
| [cudan/ChuyenDiForm.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/ChuyenDiForm.java) | US-005 |
| [cudan/Ho.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/Ho.java) | US-002 |
| [cudan/HoForm.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/HoForm.java) | US-002 |
| [cudan/HoRepository.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/HoRepository.java) | US-002, US-003 |
| [cudan/HoService.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/HoService.java) | US-002, US-003 |
| [cudan/LoaiBienDong.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/LoaiBienDong.java) | US-005 |
| [cudan/LoaiCuTru.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/LoaiCuTru.java) | US-007 |
| [cudan/LoaiTamTru.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/LoaiTamTru.java) | US-006 |
| [cudan/NhanKhau.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhau.java) | US-004 |
| [cudan/NhanKhauForm.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauForm.java) | US-004 |
| [cudan/NhanKhauRepository.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauRepository.java) | US-004, US-007 |
| [cudan/NhanKhauService.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/NhanKhauService.java) | US-004, US-005 |
| [cudan/TamTruForm.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/TamTruForm.java) | US-006 |
| [cudan/TamTruService.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/TamTruService.java) | US-006 |
| [cudan/TamTruTamVang.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/TamTruTamVang.java) | US-006 |
| [cudan/TamTruTamVangRepository.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/TamTruTamVangRepository.java) | US-006 |
| [cudan/TraCuuNhanKhauDto.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/TraCuuNhanKhauDto.java) | US-007 |
| [cudan/TraCuuService.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/TraCuuService.java) | US-007 |
| [cudan/TrangThaiCuTru.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/TrangThaiCuTru.java) | US-005 |
| [taikhoan/CaNhanService.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/CaNhanService.java) | US-018 |
| [taikhoan/DoiMatKhauForm.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/DoiMatKhauForm.java) | US-018 |
| [taikhoan/KhoiTaoQuanTri.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/KhoiTaoQuanTri.java) | US-017 |
| [taikhoan/TaiKhoan.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoan.java) | US-017 |
| [taikhoan/TaiKhoanCacheService.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanCacheService.java) | US-016 |
| [taikhoan/TaiKhoanRepository.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanRepository.java) | US-016 |
| [taikhoan/TaiKhoanService.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/TaiKhoanService.java) | US-017 |
| [taikhoan/ThongTinCaNhanForm.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/ThongTinCaNhanForm.java) | US-018 |
| [taikhoan/VaiTro.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/VaiTro.java) | US-017 |
| [taikhoan/VaiTroEntity.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/VaiTroEntity.java) | US-017 |
| [taikhoan/VaiTroService.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/VaiTroService.java) | US-017 |
| [thuphi/CachTinh.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/CachTinh.java) | US-008 |
| [thuphi/CongNoService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/CongNoService.java) | US-014 |
| [thuphi/DongGop.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGop.java) | US-012 |
| [thuphi/DongGopDto.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopDto.java) | US-012 |
| [thuphi/DongGopForm.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopForm.java) | US-012 |
| [thuphi/DongGopRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopRepository.java) | US-012, US-013, US-015 |
| [thuphi/DongGopService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongGopService.java) | US-012 |
| [thuphi/DongThongKe.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DongThongKe.java) | US-015 |
| [thuphi/DotDongGop.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DotDongGop.java) | US-008 |
| [thuphi/DotDongGopForm.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DotDongGopForm.java) | US-008 |
| [thuphi/DotDongGopRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/DotDongGopRepository.java) | US-012 |
| [thuphi/KetQuaDongGop.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KetQuaDongGop.java) | US-012 |
| [thuphi/KetQuaGhiNop.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KetQuaGhiNop.java) | US-010 |
| [thuphi/KetQuaLapKy.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KetQuaLapKy.java) | US-009 |
| [thuphi/KhoanPhaiThu.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThu.java) | US-009, US-010 |
| [thuphi/KhoanPhaiThuRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanPhaiThuRepository.java) | US-010, US-014 |
| [thuphi/KhoanThu.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThu.java) | US-008 |
| [thuphi/KhoanThuForm.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuForm.java) | US-008 |
| [thuphi/KhoanThuRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuRepository.java) | US-008 |
| [thuphi/KhoanThuService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KhoanThuService.java) | US-008 |
| [thuphi/KyThu.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KyThu.java) | US-009 |
| [thuphi/KyThuForm.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuForm.java) | US-009 |
| [thuphi/KyThuRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuRepository.java) | US-014 |
| [thuphi/KyThuService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/KyThuService.java) | US-009 |
| [thuphi/LanNop.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LanNop.java) | US-010, US-011 |
| [thuphi/LanNopDto.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LanNopDto.java) | US-010 |
| [thuphi/LanNopRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LanNopRepository.java) | US-011, US-013, US-015 |
| [thuphi/LoaiKhoanThu.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/LoaiKhoanThu.java) | US-008 |
| [thuphi/NopTienForm.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienForm.java) | US-010 |
| [thuphi/NopTienService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/NopTienService.java) | US-010, US-011 |
| [thuphi/ThongKeService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/ThongKeService.java) | US-015 |
| [thuphi/TrangThaiPhaiThu.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/TrangThaiPhaiThu.java) | US-009 |

Các tệp không gắn trực tiếp với một story (hạ tầng dùng chung): `BlueMoonApplication`, `api/ApiExceptionHandler`, `api/HeThongApiController`, `api/LiveController`, `api/LiveEventBus`, `api/LiveService`, `api/RedisLiveEventBus`, `api/TongQuanCacheService`, `cauhinh/BangDb`, `cauhinh/BoKiemTraQuyen`, `cauhinh/CacheConfig`, `cauhinh/HanhDongDb`, `cauhinh/RedisCacheConfig`, `cauhinh/ThoiGianConfig`, `cauhinh/TuDongXoaCacheAspect`, `chung/DuLieuMau`, `chung/KhongTimThayException`, `chung/NgayThang`, `chung/NghiepVuException`, `cudan/CanHoDto`, `cudan/GioiTinh`, `cudan/HoDto`, `cudan/TraCuuForm`, `taikhoan/TaiKhoanDto`, `taikhoan/TaiKhoanForm`, `taikhoan/VaiTroRepository`, `thuphi/MaGiaoDich`, `thuphi/PhaiThuDto`.
