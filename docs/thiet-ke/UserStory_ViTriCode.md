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
| [US-005](#us-005) | Ghi chuyển đến, chuyển đi | E1 | 1 | 3 | Must | HoApiController | NhanKhauService | `HoDetailPage.jsx` | 7 |
| [US-006](#us-006) | Ghi tạm trú, tạm vắng | E1 | 2 | 3 | Should | CuDanMoRongApiController | TamTruService | `HoDetailPage.jsx` | 7 |
| [US-007](#us-007) | Tra cứu, xuất danh sách cư dân | E1 | 3 | 5 | Should | CuDanMoRongApiController | TraCuuService | `TraCuuPage.jsx` | 6 |
| [US-008](#us-008) | Tạo khoản thu, mở đợt đóng góp | E2 | 2 | 3 | Must | KhoanThuApiController | KhoanThuService | `KhoanThuPage.jsx` | 8 |
| [US-009](#us-009) | Tính số phải thu theo kỳ | E2 | 2 | 5 | Must | KhoanThuApiController | KyThuService | `KhoanThuPage.jsx` | 8 |
| [US-010](#us-010) | Ghi lần nộp | E3 | 2 | 5 | Must | NopTienDongGopApiController | NopTienService | `NopTienPage.jsx` | 7 |
| [US-011](#us-011) | Chống ghi trùng lần nộp | E3 | 2 | 3 | Must | NopTienDongGopApiController | NopTienService | `NopTienPage.jsx` | 4 |
| [US-012](#us-012) | Ghi đóng góp tự nguyện | E3 | 3 | 2 | Must | NopTienDongGopApiController | DongGopService | `NopTienPage.jsx` | 10 |
| [US-013](#us-013) | Xuất xác nhận giao dịch | E3 | 3 | 2 | Should | NopTienDongGopApiController | – | `NopTienPage.jsx` | 2 |
| [US-014](#us-014) | Lọc hộ còn thiếu | E4 | 3 | 5 | Must | CongNoThongKeApiController | CongNoService | `CongNoPage.jsx` | 7 |
| [US-015](#us-015) | Thống kê thực thu | E4 | 3 | 3 | Must | CongNoThongKeApiController | ThongKeService | `ThongKePage.jsx` | 6 |
| [US-016](#us-016) | Đăng nhập | E5 | 1 | 2 | Must | AuthApiController | JwtService, TaiKhoanCacheService | `LoginPage.jsx`, `DashboardPage.jsx` | 3 |
| [US-017](#us-017) | Đăng ký tài khoản, phân quyền | E5 | 1 | 5 | Must | TaiKhoanApiController, VaiTroApiController | TaiKhoanService, VaiTroService | `TaiKhoanPage.jsx` | 14 |
| [US-018](#us-018) | Đổi mật khẩu, thông tin cá nhân | E5 | 3 | 2 | Should | CaNhanApiController | CaNhanService | `CaNhanPage.jsx` | 7 |

Tổng: 18 user story, 58 SP. Cột *Số test* đếm các `@Test` trong lớp/phương thức test mang mã user story (một test có thể phục vụ nhiều story).

## 2. Chi tiết từng user story

### E1 – Quản lý cư dân

<a id="us-001"></a>
#### US-001 · Quản lý căn hộ

Vai trò: **Cán bộ cư dân** · Sprint 1 · 3 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CanHoApiController.danhSach()` | [api/cudan/CanHoApiController.java:24](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/CanHoApiController.java#L24) | `GET /api/can-ho` |
| Controller | `CanHoApiController.them()` | [api/cudan/CanHoApiController.java:37](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/CanHoApiController.java#L37) | `POST /api/can-ho` |
| Controller | `CanHoApiController.sua()` | [api/cudan/CanHoApiController.java:43](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/CanHoApiController.java#L43) | `PUT /api/can-ho/{id}` |
| Service | `CanHoService.tao()` | [cudan/service/CanHoService.java:54](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/CanHoService.java#L54) |  |
| Service | `CanHoService.capNhat()` | [cudan/service/CanHoService.java:64](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/CanHoService.java#L64) |  |
| Miền / tiện ích | `CanHo` | [cudan/entity/CanHo.java:11](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/CanHo.java#L11) |  |
| Repository | `CanHoRepository` | [cudan/repo/CanHoRepository.java:14](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/CanHoRepository.java#L14) |  |
| Form | `CanHoForm` | [cudan/dto/CanHoForm.java:15](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/CanHoForm.java#L15) |  |
| Giao diện | `CanHoPage.jsx` | [frontend/src/pages/CanHoPage.jsx](../../frontend/src/pages/CanHoPage.jsx) | |
| Test (4) | `CuDanTest.US001_CanHo` | [CuDanTest.java:86](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L86) | |
| Test (1) | `ThuPhiTest.US001_AC3_KyDaLapKhongDoi` | [ThuPhiTest.java:286](../../src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L286) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |

<a id="us-002"></a>
#### US-002 · Thêm hộ

Vai trò: **Cán bộ cư dân** · Sprint 1 · 2 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `HoApiController.them()` | [api/cudan/HoApiController.java:86](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/HoApiController.java#L86) | `POST /api/ho` |
| Controller | `HoApiController.chiTiet()` | [api/cudan/HoApiController.java:76](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/HoApiController.java#L76) | `GET /api/ho/{id}` |
| Service | `HoService.tao()` | [cudan/service/HoService.java:104](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/HoService.java#L104) |  |
| Miền / tiện ích | `Ho` | [cudan/entity/Ho.java:17](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/Ho.java#L17) |  |
| Repository | `HoRepository.existsByMaHoIgnoreCase()` | [cudan/repo/HoRepository.java:20](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/HoRepository.java#L20) |  |
| Form | `HoForm` | [cudan/dto/HoForm.java:16](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/HoForm.java#L16) |  |
| Giao diện | `HoListPage.jsx` | [frontend/src/pages/HoListPage.jsx](../../frontend/src/pages/HoListPage.jsx) | |
| Giao diện | `HoDetailPage.jsx` | [frontend/src/pages/HoDetailPage.jsx](../../frontend/src/pages/HoDetailPage.jsx) | |
| Test (4) | `CuDanTest.US002_Ho` | [CuDanTest.java:122](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L122) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |

<a id="us-003"></a>
#### US-003 · Tìm, sửa hộ

Vai trò: **Cán bộ cư dân** · Sprint 2 · 3 SP · Should

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `HoApiController.danhSach()` | [api/cudan/HoApiController.java:57](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/HoApiController.java#L57) | `GET /api/ho` |
| Controller | `HoApiController.sua()` | [api/cudan/HoApiController.java:92](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/HoApiController.java#L92) | `PUT /api/ho/{id}` |
| Service | `HoService.capNhat()` | [cudan/service/HoService.java:112](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/HoService.java#L112) |  |
| Repository | `HoRepository.timKiemDto()` | [cudan/repo/HoRepository.java:94](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/HoRepository.java#L94) |  |
| Miền / tiện ích | `Chuoi.mauChua()` | [chung/Chuoi.java:42](../../src/main/java/vn/edu/hust/bluemoon/chung/Chuoi.java#L42) |  |
| Giao diện | `HoListPage.jsx` | [frontend/src/pages/HoListPage.jsx](../../frontend/src/pages/HoListPage.jsx) | |
| Giao diện | `HoDetailPage.jsx` | [frontend/src/pages/HoDetailPage.jsx](../../frontend/src/pages/HoDetailPage.jsx) | |
| Test (4) | `CuDanTest.US003_TimSuaHo` | [CuDanTest.java:285](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L285) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |
| Test (1) | `HieuNangTest.NFR002_timHo` | [HieuNangTest.java:100](../../src/test/java/vn/edu/hust/bluemoon/HieuNangTest.java#L100) | |

<a id="us-004"></a>
#### US-004 · Thêm nhân khẩu

Vai trò: **Cán bộ cư dân** · Sprint 1 · 2 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `HoApiController.themNhanKhau()` | [api/cudan/HoApiController.java:119](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/HoApiController.java#L119) | `POST /api/ho/{id}/nhan-khau` |
| Service | `NhanKhauService.them()` | [cudan/service/NhanKhauService.java:60](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/NhanKhauService.java#L60) |  |
| Service | `NhanKhauService.dangO()` | [cudan/service/NhanKhauService.java:52](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/NhanKhauService.java#L52) |  |
| Miền / tiện ích | `NhanKhau` | [cudan/entity/NhanKhau.java:17](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/NhanKhau.java#L17) |  |
| Repository | `NhanKhauRepository` | [cudan/repo/NhanKhauRepository.java:17](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/NhanKhauRepository.java#L17) |  |
| Form | `NhanKhauForm` | [cudan/dto/NhanKhauForm.java:17](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/NhanKhauForm.java#L17) |  |
| Giao diện | `HoDetailPage.jsx` | [frontend/src/pages/HoDetailPage.jsx](../../frontend/src/pages/HoDetailPage.jsx) | |
| Test (5) | `CuDanTest.US004_NhanKhau` | [CuDanTest.java:159](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L159) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |

<a id="us-005"></a>
#### US-005 · Ghi chuyển đến, chuyển đi

Vai trò: **Cán bộ cư dân** · Sprint 1 · 3 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `HoApiController.chuyenDen()` | [api/cudan/HoApiController.java:132](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/HoApiController.java#L132) | `POST /api/ho/{id}/chuyen-den` |
| Controller | `HoApiController.chuyenDi()` | [api/cudan/HoApiController.java:138](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/HoApiController.java#L138) | `POST /api/ho/{id}/nhan-khau/{nhanKhauId}/chuyen-di` |
| Service | `NhanKhauService.chuyenDen()` | [cudan/service/NhanKhauService.java:94](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/NhanKhauService.java#L94) |  |
| Service | `NhanKhauService.chuyenDi()` | [cudan/service/NhanKhauService.java:113](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/NhanKhauService.java#L113) |  |
| Miền / tiện ích | `SoBienDong.ghi()` | [cudan/service/SoBienDong.java:26](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/SoBienDong.java#L26) |  |
| Miền / tiện ích | `BienDong` | [cudan/entity/BienDong.java:15](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/BienDong.java#L15) |  |
| Miền / tiện ích | `LoaiBienDong` | [cudan/entity/LoaiBienDong.java:4](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/LoaiBienDong.java#L4) |  |
| Repository | `BienDongRepository` | [cudan/repo/BienDongRepository.java:12](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/BienDongRepository.java#L12) |  |
| Form | `ChuyenDiForm` | [cudan/dto/ChuyenDiForm.java:8](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/ChuyenDiForm.java#L8) |  |
| Miền / tiện ích | `TrangThaiCuTru` | [cudan/entity/TrangThaiCuTru.java:4](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/TrangThaiCuTru.java#L4) |  |
| Giao diện | `HoDetailPage.jsx` | [frontend/src/pages/HoDetailPage.jsx](../../frontend/src/pages/HoDetailPage.jsx) | |
| Test (7) | `CuDanTest.US005_BienDong` | [CuDanTest.java:202](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L202) | |

<a id="us-006"></a>
#### US-006 · Ghi tạm trú, tạm vắng

Vai trò: **Cán bộ cư dân** · Sprint 2 · 3 SP · Should

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CuDanMoRongApiController.dsTamTru()` | [api/cudan/CuDanMoRongApiController.java:49](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/CuDanMoRongApiController.java#L49) | `GET /api/ho/{hoId}/tam-tru` |
| Controller | `CuDanMoRongApiController.ghiTamTru()` | [api/cudan/CuDanMoRongApiController.java:61](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/CuDanMoRongApiController.java#L61) | `POST /api/ho/{hoId}/tam-tru` |
| Service | `TamTruService.ghi()` | [cudan/service/TamTruService.java:53](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/TamTruService.java#L53) |  |
| Service | `TamTruService.cuTru()` | [cudan/service/TamTruService.java:78](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/TamTruService.java#L78) |  |
| Miền / tiện ích | `TamTruTamVang` | [cudan/entity/TamTruTamVang.java:23](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/TamTruTamVang.java#L23) |  |
| Repository | `TamTruTamVangRepository.giaoNhau()` | [cudan/repo/TamTruTamVangRepository.java:36](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/TamTruTamVangRepository.java#L36) |  |
| Miền / tiện ích | `LoaiTamTru` | [cudan/entity/LoaiTamTru.java:4](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/LoaiTamTru.java#L4) |  |
| Form | `TamTruForm` | [cudan/dto/TamTruForm.java:15](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/TamTruForm.java#L15) |  |
| Giao diện | `HoDetailPage.jsx` | [frontend/src/pages/HoDetailPage.jsx](../../frontend/src/pages/HoDetailPage.jsx) | |
| Test (6) | `CuDanTest.US006_TamTruTamVang` | [CuDanTest.java:337](../../src/test/java/vn/edu/hust/bluemoon/CuDanTest.java#L337) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

<a id="us-007"></a>
#### US-007 · Tra cứu, xuất danh sách cư dân

Vai trò: **Cán bộ cư dân** · Sprint 3 · 5 SP · Should

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CuDanMoRongApiController.traCuu()` | [api/cudan/CuDanMoRongApiController.java:78](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/CuDanMoRongApiController.java#L78) | `GET /api/nhan-khau` |
| Controller | `CuDanMoRongApiController.xuatExcel()` | [api/cudan/CuDanMoRongApiController.java:90](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/CuDanMoRongApiController.java#L90) | `GET /api/nhan-khau/xuat` |
| Service | `TraCuuService.traCuu()` | [cudan/service/TraCuuService.java:41](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/TraCuuService.java#L41) |  |
| Service | `TraCuuService.duyet()` | [cudan/service/TraCuuService.java:48](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/TraCuuService.java#L48) |  |
| Repository | `NhanKhauRepository.traCuuDto()` | [cudan/repo/NhanKhauRepository.java:61](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/NhanKhauRepository.java#L61) |  |
| DTO | `TraCuuNhanKhauDto` | [cudan/dto/TraCuuNhanKhauDto.java:17](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/TraCuuNhanKhauDto.java#L17) |  |
| Miền / tiện ích | `LoaiCuTru` | [cudan/entity/LoaiCuTru.java:5](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/LoaiCuTru.java#L5) |  |
| Miền / tiện ích | `XuatExcel.ghiStream()` | [chung/XuatExcel.java:37](../../src/main/java/vn/edu/hust/bluemoon/chung/XuatExcel.java#L37) |  |
| Giao diện | `TraCuuPage.jsx` | [frontend/src/pages/TraCuuPage.jsx](../../frontend/src/pages/TraCuuPage.jsx) | |
| Test (4) | `TraCuuCuDanTest.US007_TraCuuXuatDanhSach` | [TraCuuCuDanTest.java:104](../../src/test/java/vn/edu/hust/bluemoon/TraCuuCuDanTest.java#L104) | |
| Test (1) | `GoiApiNgauNhienTest.tepExcelKhopVoiTrang` | [GoiApiNgauNhienTest.java:318](../../src/test/java/vn/edu/hust/bluemoon/GoiApiNgauNhienTest.java#L318) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

### E2 – Khoản thu và kỳ thu

<a id="us-008"></a>
#### US-008 · Tạo khoản thu, mở đợt đóng góp

Vai trò: **Cán bộ thu phí** · Sprint 2 · 3 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `KhoanThuApiController.danhSach()` | [api/thuphi/KhoanThuApiController.java:52](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/KhoanThuApiController.java#L52) | `GET /api/khoan-thu` |
| Controller | `KhoanThuApiController.tao()` | [api/thuphi/KhoanThuApiController.java:58](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/KhoanThuApiController.java#L58) | `POST /api/khoan-thu` |
| Controller | `KhoanThuApiController.chiTiet()` | [api/thuphi/KhoanThuApiController.java:94](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/KhoanThuApiController.java#L94) | `GET /api/khoan-thu/{id}` |
| Controller | `KhoanThuApiController.moDot()` | [api/thuphi/KhoanThuApiController.java:105](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/KhoanThuApiController.java#L105) | `POST /api/khoan-thu/{id}/dot` |
| Service | `KhoanThuService.tao()` | [thuphi/service/KhoanThuService.java:70](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/KhoanThuService.java#L70) |  |
| Service | `KhoanThuService.moDot()` | [thuphi/service/KhoanThuService.java:109](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/KhoanThuService.java#L109) |  |
| Miền / tiện ích | `KhoanThu` | [thuphi/entity/KhoanThu.java:18](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/KhoanThu.java#L18) |  |
| Miền / tiện ích | `LoaiKhoanThu` | [thuphi/entity/LoaiKhoanThu.java:4](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/LoaiKhoanThu.java#L4) |  |
| Miền / tiện ích | `CachTinh` | [thuphi/entity/CachTinh.java:5](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/CachTinh.java#L5) |  |
| Miền / tiện ích | `DotDongGop` | [thuphi/entity/DotDongGop.java:17](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/DotDongGop.java#L17) |  |
| Form | `KhoanThuForm` | [thuphi/dto/KhoanThuForm.java:15](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/KhoanThuForm.java#L15) |  |
| Form | `DotDongGopForm` | [thuphi/dto/DotDongGopForm.java:11](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/DotDongGopForm.java#L11) |  |
| Repository | `KhoanThuRepository` | [thuphi/repo/KhoanThuRepository.java:12](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/KhoanThuRepository.java#L12) |  |
| Giao diện | `KhoanThuPage.jsx` | [frontend/src/pages/KhoanThuPage.jsx](../../frontend/src/pages/KhoanThuPage.jsx) | |
| Test (7) | `ThuPhiTest.US008_KhoanThu` | [ThuPhiTest.java:105](../../src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L105) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

<a id="us-009"></a>
#### US-009 · Tính số phải thu theo kỳ

Vai trò: **Cán bộ thu phí** · Sprint 2 · 5 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `KhoanThuApiController.lapKy()` | [api/thuphi/KhoanThuApiController.java:112](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/KhoanThuApiController.java#L112) | `POST /api/khoan-thu/{id}/ky` |
| Controller | `KhoanThuApiController.chiTietKy()` | [api/thuphi/KhoanThuApiController.java:118](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/KhoanThuApiController.java#L118) | `GET /api/ky-thu/{id}` |
| Controller | `KhoanThuApiController.lapLai()` | [api/thuphi/KhoanThuApiController.java:127](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/KhoanThuApiController.java#L127) | `POST /api/ky-thu/{id}/lap-lai` |
| Service | `KyThuService.lapKy()` | [thuphi/service/KyThuService.java:106](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/KyThuService.java#L106) |  |
| Service | `KyThuService.lapLai()` | [thuphi/service/KyThuService.java:180](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/KyThuService.java#L180) |  |
| Service | `KyThuService.tinh()` | [thuphi/service/KyThuService.java:113](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/KyThuService.java#L113) |  |
| Miền / tiện ích | `KyThu` | [thuphi/entity/KyThu.java:17](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/KyThu.java#L17) |  |
| Miền / tiện ích | `KhoanPhaiThu.capNhatKetQuaTinh()` | [thuphi/entity/KhoanPhaiThu.java:114](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/KhoanPhaiThu.java#L114) |  |
| Miền / tiện ích | `KhoanPhaiThu.chuaLapDuoc()` | [thuphi/entity/KhoanPhaiThu.java:124](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/KhoanPhaiThu.java#L124) |  |
| Miền / tiện ích | `KetQuaLapKy` | [thuphi/dto/KetQuaLapKy.java:6](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/KetQuaLapKy.java#L6) |  |
| Form | `KyThuForm` | [thuphi/dto/KyThuForm.java:8](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/KyThuForm.java#L8) |  |
| Miền / tiện ích | `TrangThaiPhaiThu` | [thuphi/entity/TrangThaiPhaiThu.java:4](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/TrangThaiPhaiThu.java#L4) |  |
| Giao diện | `KhoanThuPage.jsx` | [frontend/src/pages/KhoanThuPage.jsx](../../frontend/src/pages/KhoanThuPage.jsx) | |
| Test (7) | `ThuPhiTest.US009_LapKy` | [ThuPhiTest.java:188](../../src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L188) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

### E3 – Thu phí

<a id="us-010"></a>
#### US-010 · Ghi lần nộp

Vai trò: **Thủ quỹ** · Sprint 2 · 5 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `NopTienDongGopApiController.lichSuGanDay()` | [api/thuphi/NopTienDongGopApiController.java:53](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java#L53) | `GET /api/nop-tien` |
| Controller | `NopTienDongGopApiController.thuPhiCuaHo()` | [api/thuphi/NopTienDongGopApiController.java:60](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java#L60) | `GET /api/nop-tien/ho/{hoId}` |
| Controller | `NopTienDongGopApiController.ghiNop()` | [api/thuphi/NopTienDongGopApiController.java:69](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java#L69) | `POST /api/nop-tien` |
| Controller | `NopTienDongGopApiController.chiTietLanNop()` | [api/thuphi/NopTienDongGopApiController.java:76](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java#L76) | `GET /api/nop-tien/{id}` |
| Service | `NopTienService.ghi()` | [thuphi/service/NopTienService.java:92](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/NopTienService.java#L92) |  |
| Miền / tiện ích | `LuatThuPhi.NopTien` | [thuphi/service/LuatThuPhi.java:121](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/LuatThuPhi.java#L121) |  |
| Miền / tiện ích | `KhoanPhaiThu.nopThem()` | [thuphi/entity/KhoanPhaiThu.java:147](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/KhoanPhaiThu.java#L147) |  |
| Miền / tiện ích | `KhoanPhaiThu.getSoConThieu()` | [thuphi/entity/KhoanPhaiThu.java:90](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/KhoanPhaiThu.java#L90) |  |
| Miền / tiện ích | `LanNop` | [thuphi/entity/LanNop.java:23](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/LanNop.java#L23) |  |
| DTO | `LanNopDto` | [thuphi/dto/LanNopDto.java:10](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/LanNopDto.java#L10) |  |
| Form | `NopTienForm` | [thuphi/dto/NopTienForm.java:10](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/NopTienForm.java#L10) |  |
| Miền / tiện ích | `KetQuaGhiNop` | [thuphi/dto/KetQuaGhiNop.java:6](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/KetQuaGhiNop.java#L6) |  |
| Miền / tiện ích | `SoTien.doc()` | [chung/SoTien.java:26](../../src/main/java/vn/edu/hust/bluemoon/chung/SoTien.java#L26) |  |
| Giao diện | `NopTienPage.jsx` | [frontend/src/pages/NopTienPage.jsx](../../frontend/src/pages/NopTienPage.jsx) | |
| Test (4) | `ThuPhiTest.US010_GhiNop` | [ThuPhiTest.java:305](../../src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L305) | |
| Test (1) | `GiaoDichNopTienTest.US010_AC4_loiGiuaChungThiKhongGhiGiVaSoConThieuGiuNguyen` | [GiaoDichNopTienTest.java:99](../../src/test/java/vn/edu/hust/bluemoon/GiaoDichNopTienTest.java#L99) | |
| Test (1) | `GiaoDichNopTienTest.US010_AC5_haiLanNopKhacNhauCungLucKhongVuotSoConThieu` | [GiaoDichNopTienTest.java:120](../../src/test/java/vn/edu/hust/bluemoon/GiaoDichNopTienTest.java#L120) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

<a id="us-011"></a>
#### US-011 · Chống ghi trùng lần nộp

Vai trò: **Thủ quỹ** · Sprint 2 · 3 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `NopTienDongGopApiController.ghiNop()` | [api/thuphi/NopTienDongGopApiController.java:69](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java#L69) | `POST /api/nop-tien` |
| Service | `NopTienService.ghi()` | [thuphi/service/NopTienService.java:92](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/NopTienService.java#L92) |  |
| Repository | `LanNopRepository.findByMaPhien()` | [thuphi/repo/LanNopRepository.java:18](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/LanNopRepository.java#L18) |  |
| Miền / tiện ích | `GiaoDichThu (`private String maPhien`)` | [thuphi/entity/GiaoDichThu.java:24](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/GiaoDichThu.java#L24) |  |
| Giao diện | `NopTienPage.jsx` | [frontend/src/pages/NopTienPage.jsx](../../frontend/src/pages/NopTienPage.jsx) | |
| Test (3) | `ThuPhiTest.US011_ChongGhiTrung` | [ThuPhiTest.java:359](../../src/test/java/vn/edu/hust/bluemoon/ThuPhiTest.java#L359) | |
| Test (1) | `GiaoDichNopTienTest.US011_haiLanLuuCungLucChiGhiMotLan` | [GiaoDichNopTienTest.java:110](../../src/test/java/vn/edu/hust/bluemoon/GiaoDichNopTienTest.java#L110) | |

<a id="us-012"></a>
#### US-012 · Ghi đóng góp tự nguyện

Vai trò: **Thủ quỹ** · Sprint 3 · 2 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `NopTienDongGopApiController.dotDangMo()` | [api/thuphi/NopTienDongGopApiController.java:93](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java#L93) | `GET /api/dong-gop/dot-dang-mo` |
| Controller | `NopTienDongGopApiController.chiTietDot()` | [api/thuphi/NopTienDongGopApiController.java:98](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java#L98) | `GET /api/dong-gop/dot/{dotId}` |
| Controller | `NopTienDongGopApiController.ghiDongGop()` | [api/thuphi/NopTienDongGopApiController.java:129](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java#L129) | `POST /api/dong-gop` |
| Service | `DongGopService.ghi()` | [thuphi/service/DongGopService.java:127](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/DongGopService.java#L127) |  |
| Service | `DongGopService.chiTietDot()` | [thuphi/service/DongGopService.java:102](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/DongGopService.java#L102) |  |
| Miền / tiện ích | `DongGop` | [thuphi/entity/DongGop.java:25](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/DongGop.java#L25) |  |
| DTO | `DongGopDto` | [thuphi/dto/DongGopDto.java:9](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/DongGopDto.java#L9) |  |
| Repository | `DongGopRepository` | [thuphi/repo/DongGopRepository.java:17](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/DongGopRepository.java#L17) |  |
| Repository | `DotDongGopRepository` | [thuphi/repo/DotDongGopRepository.java:14](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/DotDongGopRepository.java#L14) |  |
| Form | `DongGopForm` | [thuphi/dto/DongGopForm.java:12](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/DongGopForm.java#L12) |  |
| Miền / tiện ích | `KetQuaDongGop` | [thuphi/dto/KetQuaDongGop.java:6](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/KetQuaDongGop.java#L6) |  |
| Giao diện | `NopTienPage.jsx` | [frontend/src/pages/NopTienPage.jsx](../../frontend/src/pages/NopTienPage.jsx) | |
| Test (9) | `DongGopTest.US012_DongGop` | [DongGopTest.java:95](../../src/test/java/vn/edu/hust/bluemoon/DongGopTest.java#L95) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

<a id="us-013"></a>
#### US-013 · Xuất xác nhận giao dịch

Vai trò: **Thủ quỹ** · Sprint 3 · 2 SP · Should

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `NopTienDongGopApiController.xacNhanNopTien()` | [api/thuphi/NopTienDongGopApiController.java:142](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java#L142) | `GET /api/xac-nhan/nop-tien/{id}` |
| Controller | `NopTienDongGopApiController.xacNhanDongGop()` | [api/thuphi/NopTienDongGopApiController.java:152](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java#L152) | `GET /api/xac-nhan/dong-gop/{id}` |
| Repository | `LanNopRepository.layDto()` | [thuphi/repo/LanNopRepository.java:66](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/LanNopRepository.java#L66) |  |
| Repository | `DongGopRepository.layDto()` | [thuphi/repo/DongGopRepository.java:68](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/DongGopRepository.java#L68) |  |
| Miền / tiện ích | `SoTien.bangChu()` | [chung/SoTien.java:58](../../src/main/java/vn/edu/hust/bluemoon/chung/SoTien.java#L58) |  |
| Giao diện | `NopTienPage.jsx` | [frontend/src/pages/NopTienPage.jsx](../../frontend/src/pages/NopTienPage.jsx) | |
| Test (1) | `HoiQuyThuPhiTest.US013_AC1_giayXacNhanDuMaHoKhoanTienNgayNguoiThu` | [HoiQuyThuPhiTest.java:157](../../src/test/java/vn/edu/hust/bluemoon/HoiQuyThuPhiTest.java#L157) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

### E4 – Công nợ và thống kê

<a id="us-014"></a>
#### US-014 · Lọc hộ còn thiếu

Vai trò: **Cán bộ BQT** · Sprint 3 · 5 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CongNoThongKeApiController.locConThieu()` | [api/thuphi/CongNoThongKeApiController.java:47](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/CongNoThongKeApiController.java#L47) | `GET /api/cong-no` |
| Service | `CongNoService.locConThieu()` | [thuphi/service/CongNoService.java:56](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/CongNoService.java#L56) |  |
| Repository | `KhoanPhaiThuRepository.conThieuDto()` | [thuphi/repo/KhoanPhaiThuRepository.java:80](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/KhoanPhaiThuRepository.java#L80) |  |
| Repository | `KhoanPhaiThuRepository.demChuaLapDuoc()` | [thuphi/repo/KhoanPhaiThuRepository.java:49](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/KhoanPhaiThuRepository.java#L49) |  |
| Repository | `KyThuRepository.coKy()` | [thuphi/repo/KyThuRepository.java:44](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/KyThuRepository.java#L44) |  |
| Giao diện | `CongNoPage.jsx` | [frontend/src/pages/CongNoPage.jsx](../../frontend/src/pages/CongNoPage.jsx) | |
| Test (5) | `CongNoThongKeTest.US014_LocHoConThieu` | [CongNoThongKeTest.java:79](../../src/test/java/vn/edu/hust/bluemoon/CongNoThongKeTest.java#L79) | |
| Test (1) | `HieuNangTest.NFR002_locHoConThieu` | [HieuNangTest.java:133](../../src/test/java/vn/edu/hust/bluemoon/HieuNangTest.java#L133) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

<a id="us-015"></a>
#### US-015 · Thống kê thực thu

Vai trò: **Cán bộ BQT** · Sprint 3 · 3 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CongNoThongKeApiController.thongKe()` | [api/thuphi/CongNoThongKeApiController.java:91](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/CongNoThongKeApiController.java#L91) | `GET /api/thong-ke` |
| Controller | `CongNoThongKeApiController.xuatExcel()` | [api/thuphi/CongNoThongKeApiController.java:105](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/CongNoThongKeApiController.java#L105) | `GET /api/thong-ke/xuat` |
| Service | `ThongKeService.thongKe()` | [thuphi/service/ThongKeService.java:42](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/ThongKeService.java#L42) |  |
| Repository | `LanNopRepository.thongKe()` | [thuphi/repo/LanNopRepository.java:33](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/LanNopRepository.java#L33) |  |
| Repository | `DongGopRepository.thongKe()` | [thuphi/repo/DongGopRepository.java:31](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/DongGopRepository.java#L31) |  |
| Miền / tiện ích | `DongThongKe` | [thuphi/dto/DongThongKe.java:8](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/DongThongKe.java#L8) |  |
| Miền / tiện ích | `XuatExcel.ghiStream()` | [chung/XuatExcel.java:37](../../src/main/java/vn/edu/hust/bluemoon/chung/XuatExcel.java#L37) |  |
| Giao diện | `ThongKePage.jsx` | [frontend/src/pages/ThongKePage.jsx](../../frontend/src/pages/ThongKePage.jsx) | |
| Test (4) | `CongNoThongKeTest.US015_ThongKeThucThu` | [CongNoThongKeTest.java:127](../../src/test/java/vn/edu/hust/bluemoon/CongNoThongKeTest.java#L127) | |
| Test (1) | `HieuNangTest.NFR002_thongKeThucThu` | [HieuNangTest.java:140](../../src/test/java/vn/edu/hust/bluemoon/HieuNangTest.java#L140) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

### E5 – Tài khoản và phân quyền

<a id="us-016"></a>
#### US-016 · Đăng nhập

Vai trò: **Thành viên BQT** · Sprint 1 · 2 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Cấu hình | `SecurityConfig.apiSecurityFilterChain()` | [cauhinh/baomat/SecurityConfig.java:32](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/baomat/SecurityConfig.java#L32) |  |
| Controller | `AuthApiController.dangNhap()` | [api/taikhoan/AuthApiController.java:31](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/AuthApiController.java#L31) | `POST /api/auth/login` |
| Controller | `AuthApiController.hienTai()` | [api/taikhoan/AuthApiController.java:43](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/AuthApiController.java#L43) | `GET /api/auth/me` |
| Cấu hình | `JwtService.taoToken()` | [cauhinh/baomat/JwtService.java:69](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/baomat/JwtService.java#L69) |  |
| Cấu hình | `JwtAuthFilter` | [cauhinh/baomat/JwtAuthFilter.java:28](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/baomat/JwtAuthFilter.java#L28) |  |
| Service | `TaiKhoanCacheService.lay()` | [taikhoan/service/TaiKhoanCacheService.java:34](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/TaiKhoanCacheService.java#L34) |  |
| Repository | `TaiKhoanRepository.findByTenDangNhapIgnoreCase()` | [taikhoan/repo/TaiKhoanRepository.java:18](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/repo/TaiKhoanRepository.java#L18) |  |
| Giao diện | `LoginPage.jsx` | [frontend/src/pages/LoginPage.jsx](../../frontend/src/pages/LoginPage.jsx) | |
| Giao diện | `DashboardPage.jsx` | [frontend/src/pages/DashboardPage.jsx](../../frontend/src/pages/DashboardPage.jsx) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |

<a id="us-017"></a>
#### US-017 · Đăng ký tài khoản, phân quyền

Vai trò: **Quản trị viên** · Sprint 1 · 5 SP · Must

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `TaiKhoanApiController.danhSach()` | [api/taikhoan/TaiKhoanApiController.java:27](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/TaiKhoanApiController.java#L27) | `GET /api/tai-khoan` |
| Controller | `TaiKhoanApiController.dangKy()` | [api/taikhoan/TaiKhoanApiController.java:35](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/TaiKhoanApiController.java#L35) | `POST /api/tai-khoan` |
| Controller | `TaiKhoanApiController.doiVaiTro()` | [api/taikhoan/TaiKhoanApiController.java:41](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/TaiKhoanApiController.java#L41) | `PUT /api/tai-khoan/{id}/vai-tro` |
| Controller | `TaiKhoanApiController.khoa()` | [api/taikhoan/TaiKhoanApiController.java:53](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/TaiKhoanApiController.java#L53) | `POST /api/tai-khoan/{id}/khoa` |
| Controller | `VaiTroApiController.danhSach()` | [api/taikhoan/VaiTroApiController.java:22](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/VaiTroApiController.java#L22) | `GET /api/vai-tro` |
| Controller | `VaiTroApiController.tao()` | [api/taikhoan/VaiTroApiController.java:28](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/VaiTroApiController.java#L28) | `POST /api/vai-tro` |
| Service | `TaiKhoanService.dangKy()` | [taikhoan/service/TaiKhoanService.java:81](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/TaiKhoanService.java#L81) |  |
| Service | `TaiKhoanService.doiMaVaiTro()` | [taikhoan/service/TaiKhoanService.java:92](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/TaiKhoanService.java#L92) |  |
| Service | `TaiKhoanService.khoa()` | [taikhoan/service/TaiKhoanService.java:105](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/TaiKhoanService.java#L105) |  |
| Service | `VaiTroService.tao()` | [taikhoan/service/VaiTroService.java:40](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/VaiTroService.java#L40) |  |
| Miền / tiện ích | `TaiKhoan` | [taikhoan/entity/TaiKhoan.java:10](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/entity/TaiKhoan.java#L10) |  |
| Miền / tiện ích | `VaiTro` | [taikhoan/entity/VaiTro.java:8](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/entity/VaiTro.java#L8) |  |
| Miền / tiện ích | `VaiTroEntity` | [taikhoan/entity/VaiTroEntity.java:16](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/entity/VaiTroEntity.java#L16) |  |
| Cấu hình | `QuyenChuoi` | [cauhinh/baomat/QuyenChuoi.java:10](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/baomat/QuyenChuoi.java#L10) |  |
| Cấu hình | `DbGateway` | [cauhinh/db/DbGateway.java:48](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/db/DbGateway.java#L48) |  |
| Cấu hình | `BaoVeTruyCapDbAspect` | [cauhinh/db/BaoVeTruyCapDbAspect.java:35](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/db/BaoVeTruyCapDbAspect.java#L35) |  |
| Miền / tiện ích | `KhoiTaoQuanTri.run()` | [taikhoan/service/KhoiTaoQuanTri.java:52](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/KhoiTaoQuanTri.java#L52) |  |
| Giao diện | `TaiKhoanPage.jsx` | [frontend/src/pages/TaiKhoanPage.jsx](../../frontend/src/pages/TaiKhoanPage.jsx) | |
| Test (11) | `RbacDongVaRollbackTest` | [RbacDongVaRollbackTest.java:46](../../src/test/java/vn/edu/hust/bluemoon/RbacDongVaRollbackTest.java#L46) | |
| Test (3) | `Sprint1ApiTest` | [Sprint1ApiTest.java:24](../../src/test/java/vn/edu/hust/bluemoon/Sprint1ApiTest.java#L24) | |

<a id="us-018"></a>
#### US-018 · Đổi mật khẩu, thông tin cá nhân

Vai trò: **Thành viên BQT** · Sprint 3 · 2 SP · Should

| Tầng | Lớp / thành phần | Vị trí | Endpoint API |
|---|---|---|---|
| Controller | `CaNhanApiController.thongTin()` | [api/taikhoan/CaNhanApiController.java:33](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/CaNhanApiController.java#L33) | `GET /api/ca-nhan` |
| Controller | `CaNhanApiController.capNhatThongTin()` | [api/taikhoan/CaNhanApiController.java:38](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/CaNhanApiController.java#L38) | `PUT /api/ca-nhan/thong-tin` |
| Controller | `CaNhanApiController.doiMatKhau()` | [api/taikhoan/CaNhanApiController.java:43](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/CaNhanApiController.java#L43) | `PUT /api/ca-nhan/mat-khau` |
| Service | `CaNhanService.doiMatKhau()` | [taikhoan/service/CaNhanService.java:47](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/CaNhanService.java#L47) |  |
| Service | `CaNhanService.capNhatThongTin()` | [taikhoan/service/CaNhanService.java:55](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/CaNhanService.java#L55) |  |
| Form | `DoiMatKhauForm` | [taikhoan/dto/DoiMatKhauForm.java:7](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/dto/DoiMatKhauForm.java#L7) |  |
| Form | `ThongTinCaNhanForm` | [taikhoan/dto/ThongTinCaNhanForm.java:9](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/dto/ThongTinCaNhanForm.java#L9) |  |
| Giao diện | `CaNhanPage.jsx` | [frontend/src/pages/CaNhanPage.jsx](../../frontend/src/pages/CaNhanPage.jsx) | |
| Test (6) | `CaNhanTest.US018_DoiMatKhauThongTinCaNhan` | [CaNhanTest.java:63](../../src/test/java/vn/edu/hust/bluemoon/CaNhanTest.java#L63) | |
| Test (1) | `Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi` | [Sprint23ApiTest.java:68](../../src/test/java/vn/edu/hust/bluemoon/Sprint23ApiTest.java#L68) | |

## 3. Ma trận ngược: tệp mã nguồn → user story

Dùng khi sửa một tệp để biết cần chạy lại test của những story nào.

| Tệp | User story |
|---|---|
| [api/cudan/CanHoApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/CanHoApiController.java) | US-001 |
| [api/cudan/CuDanMoRongApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/CuDanMoRongApiController.java) | US-006, US-007 |
| [api/cudan/HoApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/cudan/HoApiController.java) | US-002, US-003, US-004, US-005 |
| [api/taikhoan/AuthApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/AuthApiController.java) | US-016 |
| [api/taikhoan/CaNhanApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/CaNhanApiController.java) | US-018 |
| [api/taikhoan/TaiKhoanApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/TaiKhoanApiController.java) | US-017 |
| [api/taikhoan/VaiTroApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/taikhoan/VaiTroApiController.java) | US-017 |
| [api/thuphi/CongNoThongKeApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/CongNoThongKeApiController.java) | US-014, US-015 |
| [api/thuphi/KhoanThuApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/KhoanThuApiController.java) | US-008, US-009 |
| [api/thuphi/NopTienDongGopApiController.java](../../src/main/java/vn/edu/hust/bluemoon/api/thuphi/NopTienDongGopApiController.java) | US-010, US-011, US-012, US-013 |
| [cauhinh/baomat/JwtAuthFilter.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/baomat/JwtAuthFilter.java) | US-016 |
| [cauhinh/baomat/JwtService.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/baomat/JwtService.java) | US-016 |
| [cauhinh/baomat/QuyenChuoi.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/baomat/QuyenChuoi.java) | US-017 |
| [cauhinh/baomat/SecurityConfig.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/baomat/SecurityConfig.java) | US-016 |
| [cauhinh/db/BaoVeTruyCapDbAspect.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/db/BaoVeTruyCapDbAspect.java) | US-017 |
| [cauhinh/db/DbGateway.java](../../src/main/java/vn/edu/hust/bluemoon/cauhinh/db/DbGateway.java) | US-017 |
| [chung/Chuoi.java](../../src/main/java/vn/edu/hust/bluemoon/chung/Chuoi.java) | US-003 |
| [chung/SoTien.java](../../src/main/java/vn/edu/hust/bluemoon/chung/SoTien.java) | US-010, US-013 |
| [chung/XuatExcel.java](../../src/main/java/vn/edu/hust/bluemoon/chung/XuatExcel.java) | US-007, US-015 |
| [cudan/dto/CanHoForm.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/CanHoForm.java) | US-001 |
| [cudan/dto/ChuyenDiForm.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/ChuyenDiForm.java) | US-005 |
| [cudan/dto/HoForm.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/HoForm.java) | US-002 |
| [cudan/dto/NhanKhauForm.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/NhanKhauForm.java) | US-004 |
| [cudan/dto/TamTruForm.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/TamTruForm.java) | US-006 |
| [cudan/dto/TraCuuNhanKhauDto.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/dto/TraCuuNhanKhauDto.java) | US-007 |
| [cudan/entity/BienDong.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/BienDong.java) | US-005 |
| [cudan/entity/CanHo.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/CanHo.java) | US-001 |
| [cudan/entity/Ho.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/Ho.java) | US-002 |
| [cudan/entity/LoaiBienDong.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/LoaiBienDong.java) | US-005 |
| [cudan/entity/LoaiCuTru.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/LoaiCuTru.java) | US-007 |
| [cudan/entity/LoaiTamTru.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/LoaiTamTru.java) | US-006 |
| [cudan/entity/NhanKhau.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/NhanKhau.java) | US-004 |
| [cudan/entity/TamTruTamVang.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/TamTruTamVang.java) | US-006 |
| [cudan/entity/TrangThaiCuTru.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/entity/TrangThaiCuTru.java) | US-005 |
| [cudan/repo/BienDongRepository.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/BienDongRepository.java) | US-005 |
| [cudan/repo/CanHoRepository.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/CanHoRepository.java) | US-001 |
| [cudan/repo/HoRepository.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/HoRepository.java) | US-002, US-003 |
| [cudan/repo/NhanKhauRepository.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/NhanKhauRepository.java) | US-004, US-007 |
| [cudan/repo/TamTruTamVangRepository.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/repo/TamTruTamVangRepository.java) | US-006 |
| [cudan/service/CanHoService.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/CanHoService.java) | US-001 |
| [cudan/service/HoService.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/HoService.java) | US-002, US-003 |
| [cudan/service/NhanKhauService.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/NhanKhauService.java) | US-004, US-005 |
| [cudan/service/SoBienDong.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/SoBienDong.java) | US-005 |
| [cudan/service/TamTruService.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/TamTruService.java) | US-006 |
| [cudan/service/TraCuuService.java](../../src/main/java/vn/edu/hust/bluemoon/cudan/service/TraCuuService.java) | US-007 |
| [taikhoan/dto/DoiMatKhauForm.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/dto/DoiMatKhauForm.java) | US-018 |
| [taikhoan/dto/ThongTinCaNhanForm.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/dto/ThongTinCaNhanForm.java) | US-018 |
| [taikhoan/entity/TaiKhoan.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/entity/TaiKhoan.java) | US-017 |
| [taikhoan/entity/VaiTro.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/entity/VaiTro.java) | US-017 |
| [taikhoan/entity/VaiTroEntity.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/entity/VaiTroEntity.java) | US-017 |
| [taikhoan/repo/TaiKhoanRepository.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/repo/TaiKhoanRepository.java) | US-016 |
| [taikhoan/service/CaNhanService.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/CaNhanService.java) | US-018 |
| [taikhoan/service/KhoiTaoQuanTri.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/KhoiTaoQuanTri.java) | US-017 |
| [taikhoan/service/TaiKhoanCacheService.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/TaiKhoanCacheService.java) | US-016 |
| [taikhoan/service/TaiKhoanService.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/TaiKhoanService.java) | US-017 |
| [taikhoan/service/VaiTroService.java](../../src/main/java/vn/edu/hust/bluemoon/taikhoan/service/VaiTroService.java) | US-017 |
| [thuphi/dto/DongGopDto.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/DongGopDto.java) | US-012 |
| [thuphi/dto/DongGopForm.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/DongGopForm.java) | US-012 |
| [thuphi/dto/DongThongKe.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/DongThongKe.java) | US-015 |
| [thuphi/dto/DotDongGopForm.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/DotDongGopForm.java) | US-008 |
| [thuphi/dto/KetQuaDongGop.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/KetQuaDongGop.java) | US-012 |
| [thuphi/dto/KetQuaGhiNop.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/KetQuaGhiNop.java) | US-010 |
| [thuphi/dto/KetQuaLapKy.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/KetQuaLapKy.java) | US-009 |
| [thuphi/dto/KhoanThuForm.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/KhoanThuForm.java) | US-008 |
| [thuphi/dto/KyThuForm.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/KyThuForm.java) | US-009 |
| [thuphi/dto/LanNopDto.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/LanNopDto.java) | US-010 |
| [thuphi/dto/NopTienForm.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/dto/NopTienForm.java) | US-010 |
| [thuphi/entity/CachTinh.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/CachTinh.java) | US-008 |
| [thuphi/entity/DongGop.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/DongGop.java) | US-012 |
| [thuphi/entity/DotDongGop.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/DotDongGop.java) | US-008 |
| [thuphi/entity/KhoanPhaiThu.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/KhoanPhaiThu.java) | US-009, US-010 |
| [thuphi/entity/KhoanThu.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/KhoanThu.java) | US-008 |
| [thuphi/entity/KyThu.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/KyThu.java) | US-009 |
| [thuphi/entity/LanNop.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/LanNop.java) | US-010, US-011 |
| [thuphi/entity/LoaiKhoanThu.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/LoaiKhoanThu.java) | US-008 |
| [thuphi/entity/TrangThaiPhaiThu.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/entity/TrangThaiPhaiThu.java) | US-009 |
| [thuphi/repo/DongGopRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/DongGopRepository.java) | US-012, US-013, US-015 |
| [thuphi/repo/DotDongGopRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/DotDongGopRepository.java) | US-012 |
| [thuphi/repo/KhoanPhaiThuRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/KhoanPhaiThuRepository.java) | US-014 |
| [thuphi/repo/KhoanThuRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/KhoanThuRepository.java) | US-008 |
| [thuphi/repo/KyThuRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/KyThuRepository.java) | US-014 |
| [thuphi/repo/LanNopRepository.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/repo/LanNopRepository.java) | US-011, US-013, US-015 |
| [thuphi/service/CongNoService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/CongNoService.java) | US-014 |
| [thuphi/service/DongGopService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/DongGopService.java) | US-012 |
| [thuphi/service/KhoanThuService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/KhoanThuService.java) | US-008 |
| [thuphi/service/KyThuService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/KyThuService.java) | US-009 |
| [thuphi/service/LuatThuPhi.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/LuatThuPhi.java) | US-010 |
| [thuphi/service/NopTienService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/NopTienService.java) | US-010, US-011 |
| [thuphi/service/ThongKeService.java](../../src/main/java/vn/edu/hust/bluemoon/thuphi/service/ThongKeService.java) | US-015 |

Các tệp không gắn trực tiếp với một story (hạ tầng dùng chung): `BlueMoonApplication`, `api/ApiExceptionHandler`, `api/ExcelHttp`, `api/HeThongApiController`, `api/cudan/CanHoApiController`, `api/cudan/CuDanMoRongApiController`, `api/cudan/HoApiController`, `api/cudan/NhapHoApiController`, `api/live/LiveController`, `api/live/LiveEventBus`, `api/live/LiveService`, `api/live/RedisLiveEventBus`, `api/taikhoan/AuthApiController`, `api/taikhoan/CaNhanApiController`, `api/taikhoan/NhatKyApiController`, `api/taikhoan/TaiKhoanApiController`, `api/taikhoan/VaiTroApiController`, `api/thuphi/CongNoThongKeApiController`, `api/thuphi/KhoanThuApiController`, `api/thuphi/NopTienDongGopApiController`, `cauhinh/KiemTraNhapLieuAspect`, `cauhinh/NhapLieuConfig`, `cauhinh/RedisConfig`, `cauhinh/SpaWebConfig`, `cauhinh/ThoiGianConfig`, `cauhinh/baomat/BoKiemTraQuyen`, `cauhinh/baomat/GioiHanDangNhap`, `cauhinh/baomat/JwtAuthFilter`, `cauhinh/baomat/JwtService`, `cauhinh/baomat/KiemTraQuyenAspect`, `cauhinh/baomat/NguonXacThuc`, `cauhinh/baomat/QuyenChuoi`, `cauhinh/baomat/SecurityConfig`, `cauhinh/baomat/VeSse`, `cauhinh/baomat/YeuCauQuyen`, `cauhinh/cache/CacheConfig`, `cauhinh/cache/ChotCache`, `cauhinh/cache/KhaiBaoCache`, `cauhinh/cache/NhipNghe`, `cauhinh/cache/RedisCacheConfig`, `cauhinh/cache/TuDongXoaCacheAspect`, `cauhinh/db/BangDaDoc`, `cauhinh/db/BangGhiBoSung`, `cauhinh/db/BangJdbc`, `cauhinh/db/BaoDaLuu`, `cauhinh/db/BaoVeTruyCapDbAspect`, `cauhinh/db/CanDong`, `cauhinh/db/CauHoi`, `cauhinh/db/ChanSuaChuaKhoa`, `cauhinh/db/ChayLuatAspect`, `cauhinh/db/ChuyenCsdlCu`, `cauhinh/db/CongGhi`, `cauhinh/db/DaLay`, `cauhinh/db/DanhBaTruyVan`, `cauhinh/db/DbGateway`, `cauhinh/db/DieuTietCum`, `cauhinh/db/DieuTietDeadlock`, `cauhinh/db/DieuTietTheo`, `cauhinh/db/DocHeThong`, `cauhinh/db/HangDoiUuTien`, `cauhinh/db/HanhDongDb`, `cauhinh/db/HoiDeKiemTra`, `cauhinh/db/KeHoachTranhChap`, `cauhinh/db/KhongCanHoiLai`, `cauhinh/db/KhongTrung`, `cauhinh/db/KiemTraCuoi`, `cauhinh/db/KinhNghiem`, `cauhinh/db/Lenh`, `cauhinh/db/LichSuTranhChap`, `cauhinh/db/Luat`, `cauhinh/db/PhaiCo`, `cauhinh/db/RedisDieuTietCum`, `cauhinh/db/TheoLuat`, `cauhinh/db/ThuLaiKhiDeadlockAspect`, `cauhinh/db/ThuTuKhoa`, `cauhinh/db/TraLoi`, `cauhinh/db/UuTien`, `cauhinh/db/XungDotException`, `chung/BangEntity`, `chung/ChiThem`, `chung/CoPhienBan`, `chung/CuaCaNhan`, `chung/DaLuu`, `chung/KhoaCung`, `chung/KhongTimThayException`, `chung/LoiCsdl`, `chung/MaGiaoDich`, `chung/NgayThang`, `chung/NghiepVuException`, `chung/NhanTungDong`, `chung/PhanTrang`, `chung/TenGoi`, `chung/ThucThe`, `chung/rangbuoc/BaoLoi`, `chung/rangbuoc/NamHopLe`, `chung/rangbuoc/NgayHieuLuc`, `chung/rangbuoc/NgayHopLe`, `chung/rangbuoc/SoDienThoaiHopLe`, `chung/rangbuoc/SoTienHopLe`, `chung/rangbuoc/TaoMoi`, `chung/rangbuoc/ThangHopLe`, `chung/rangbuoc/ThuTuNgay`, `chung/rangbuoc/ToiDaTrim`, `chung/rangbuoc/TrungKhop`, `cudan/dto/CanHoDto`, `cudan/dto/CanHoForm`, `cudan/dto/ChuyenDiForm`, `cudan/dto/DoiChuHoForm`, `cudan/dto/NgungHoatDongHoForm`, `cudan/dto/KetThucTamTruForm`, `cudan/dto/HoDto`, `cudan/dto/HoForm`, `cudan/dto/HoXuatDto`, `cudan/dto/NhanKhauForm`, `cudan/dto/NhapHoForm`, `cudan/dto/QuanHeForm`, `cudan/dto/SoHoTheoDienTich`, `cudan/dto/TachHoForm`, `cudan/dto/TamTruForm`, `cudan/dto/TraCuuForm`, `cudan/dto/TraCuuNhanKhauDto`, `cudan/entity/BienDong`, `cudan/entity/CanHo`, `cudan/entity/GioiTinh`, `cudan/entity/Ho`, `cudan/entity/LoaiBienDong`, `cudan/entity/LoaiCuTru`, `cudan/entity/LoaiTamTru`, `cudan/entity/NhanKhau`, `cudan/entity/TamTruTamVang`, `cudan/entity/TrangThaiCuTru`, `cudan/repo/BienDongRepository`, `cudan/repo/CanHoRepository`, `cudan/repo/HoRepository`, `cudan/repo/NhanKhauRepository`, `cudan/repo/TamTruTamVangRepository`, `cudan/service/BienDongHoService`, `cudan/service/CanHoService`, `cudan/service/DieuKienNgungHoatDong`, `cudan/service/HoService`, `cudan/service/LuatBienDongHo`, `cudan/service/LuatChungCuDan`, `cudan/service/LuatNhanKhau`, `cudan/service/LuatNhapHo`, `cudan/service/LuatTamTru`, `cudan/service/NhanKhauService`, `cudan/service/NhapHoService`, `cudan/service/QuyenXemCccd`, `cudan/service/SoBienDong`, `cudan/service/TamTruService`, `cudan/service/TraCuuService`, `cudan/truyvan/HoiCuDan`, `khoitao/DuLieuMau`, `taikhoan/dto/CapLaiMatKhauRequest`, `taikhoan/dto/DangKyRequest`, `taikhoan/dto/DoiMatKhauForm`, `taikhoan/dto/MatKhauHopLe`, `taikhoan/dto/NhatKyDto`, `taikhoan/dto/QuyenHopLe`, `taikhoan/dto/TaiKhoanDto`, `taikhoan/dto/ThongTinCaNhanForm`, `taikhoan/dto/VaiTroRequest`, `taikhoan/entity/NhatKyKiemToan`, `taikhoan/entity/TaiKhoan`, `taikhoan/entity/VaiTro`, `taikhoan/entity/VaiTroEntity`, `taikhoan/repo/NhatKyKiemToanRepository`, `taikhoan/repo/TaiKhoanRepository`, `taikhoan/repo/VaiTroRepository`, `taikhoan/service/CaNhanService`, `taikhoan/service/CacheXacThuc`, `taikhoan/service/DangNhapService`, `taikhoan/service/KhoiTaoQuanTri`, `taikhoan/service/LuatTaiKhoan`, `taikhoan/service/NhatKyKiemToanService`, `taikhoan/service/QuanTriGoc`, `taikhoan/service/TaiKhoanCacheService`, `taikhoan/service/TaiKhoanService`, `taikhoan/service/VaiTroService`, `taikhoan/truyvan/HoiTaiKhoan`, `thuphi/dto/DieuChinhGiaoDichForm`, `thuphi/dto/DieuChinhPhaiThuForm`, `thuphi/dto/DonGiaForm`, `thuphi/dto/DongGopDto`, `thuphi/dto/DongGopForm`, `thuphi/dto/DongThongKe`, `thuphi/dto/DotDongGopForm`, `thuphi/dto/DotDto`, `thuphi/dto/DuCachTinhGia`, `thuphi/dto/HinhThucHopLe`, `thuphi/dto/HuyGiaoDichForm`, `thuphi/dto/KetQuaDongGop`, `thuphi/dto/KetQuaGhiNop`, `thuphi/dto/KetQuaLapKy`, `thuphi/dto/KhoanThuForm`, `thuphi/dto/KhoanTrongKy`, `thuphi/dto/KhoangNgay`, `thuphi/dto/KyThuForm`, `thuphi/dto/LanNopDto`, `thuphi/dto/NopTienForm`, `thuphi/dto/PhaiThuDto`, `thuphi/dto/SuaKhoanThuForm`, `thuphi/dto/ThangNam`, `thuphi/dto/ThongBaoPhiDto`, `thuphi/dto/TinhHinhKy`, `thuphi/dto/TongHinhThuc`, `thuphi/dto/TongHopConThieu`, `thuphi/dto/XemTruocKy`, `thuphi/entity/CachTinh`, `thuphi/entity/DongGop`, `thuphi/entity/DotDongGop`, `thuphi/entity/GiaoDichThu`, `thuphi/entity/HinhThucThanhToan`, `thuphi/entity/KhoanPhaiThu`, `thuphi/entity/KhoanThu`, `thuphi/entity/KyThu`, `thuphi/entity/LanNop`, `thuphi/entity/LoaiKhoanThu`, `thuphi/entity/MucGia`, `thuphi/entity/TrangThaiGiaoDich`, `thuphi/entity/TrangThaiPhaiThu`, `thuphi/entity/XungDotMaPhienException`, `thuphi/repo/DongGopRepository`, `thuphi/repo/DotDongGopRepository`, `thuphi/repo/KhoanPhaiThuBatchRepository`, `thuphi/repo/KhoanPhaiThuRepository`, `thuphi/repo/KhoanThuRepository`, `thuphi/repo/KyThuRepository`, `thuphi/repo/LanNopRepository`, `thuphi/service/ChungTuService`, `thuphi/service/CongNoService`, `thuphi/service/DongGopService`, `thuphi/service/KhoanThuService`, `thuphi/service/KiemTraNoKhiNgungHoatDong`, `thuphi/service/KyThuService`, `thuphi/service/LuatThuPhi`, `thuphi/service/NopTienService`, `thuphi/service/QuyenSuaPhieu`, `thuphi/service/ThongKeService`, `thuphi/truyvan/HoiThuPhi`, `tongquan/dto/TongQuanDto`, `tongquan/service/CacheTongQuan`, `tongquan/service/TongQuanService`.
