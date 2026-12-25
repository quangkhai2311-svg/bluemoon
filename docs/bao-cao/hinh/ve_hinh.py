"""Sinh các hình của báo cáo. Chạy: python3 ve_hinh.py (cần Graphviz; riêng Hình 6.6 cần matplotlib)."""
import subprocess, textwrap
from pathlib import Path
OUT = Path(__file__).parent
F = 'Arial'
NAVY, LIGHT, PALE, GREY, ACC = '#1F3A5F', '#DCEBF5', '#F4F8FB', '#6B7280', '#B7791F'
G = f'fontname="{F}"; fontsize=11; bgcolor="white"; pad=0.2;'
N = f'node [fontname="{F}", fontsize=10, color="{NAVY}", penwidth=1.2];'
E = f'edge [fontname="{F}", fontsize=9, color="{NAVY}", arrowsize=0.7];'

def dot(name, body):
    src = OUT / f'{name}.dot'
    src.write_text(body, encoding='utf-8')
    subprocess.run(['dot', '-Tpng', '-Gdpi=170', str(src), '-o', str(OUT / f'{name}.png')], check=True)
    print('ok', name)

# Hình 2.1: quy trình thu phí một kỳ, có phân làn
dot('H2_1_quy_trinh_thu_phi', f'''digraph G {{ {G} rankdir=TB; newrank=true; nodesep=0.35; ranksep=0.32; compound=true;
{N} {E}
node [shape=box, style="rounded,filled", fillcolor="{PALE}"];
start [shape=circle, label="", width=0.22, style=filled, fillcolor="{NAVY}"];
end [shape=doublecircle, label="", width=0.16, style=filled, fillcolor="{NAVY}"];
subgraph cluster_cb {{ label="Cán bộ thu phí"; style="rounded"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=12;
  a1 [label="Chọn khoản thu bắt buộc\\nvà tháng, năm"]; }}
subgraph cluster_ht {{ label="Hệ thống BlueMoon"; style="rounded,filled"; fillcolor="#FAFAFA"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=12;
  d1 [shape=diamond, label="Kỳ đã lập?", fillcolor="{LIGHT}"];
  a2 [label="Tạo kỳ, chụp lại\\nđơn giá, cách tính"]; a3 [label="Chỉ bổ sung\\nhộ chưa có"];
  d2 [shape=diamond, label="Căn hộ có\\ndiện tích?", fillcolor="{LIGHT}"];
  a4 [label="Phải thu = diện tích × đơn giá\\n(làm tròn đến đồng)"]; a5 [label="Đánh dấu \\"Chưa lập được\\",\\nkhông ghi 0 đ", fillcolor="#FDF3E1", color="{ACC}"];
  d3 [shape=diamond, label="Mã phiên\\nđã lưu?", fillcolor="{LIGHT}"];
  a7 [label="Báo \\"đã lưu trước đó\\",\\nkhông ghi thêm", fillcolor="#FDF3E1", color="{ACC}"];
  d4 [shape=diamond, label="0 < số tiền ≤\\nsố còn thiếu?", fillcolor="{LIGHT}"];
  a8 [label="Báo lỗi ngay ô Số tiền", fillcolor="#FDF3E1", color="{ACC}"];
  a9 [label="Ghi lần nộp và cộng số đã thu\\ntrong một giao dịch CSDL"]; }}
subgraph cluster_tq {{ label="Thủ quỹ"; style="rounded"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=12;
  a6 [label="Tìm hộ, chọn khoản phải thu,\\nnhập số tiền, bấm Lưu"]; a10 [label="Nhận phiếu ghi nhận,\\nxuất giấy xác nhận"]; }}
subgraph cluster_bqt {{ label="Cán bộ BQT"; style="rounded"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=12;
  a11 [label="Lọc hộ còn thiếu theo kỳ,\\nthống kê thực thu"]; }}
start -> a1 -> d1; d1 -> a2 [label="Chưa"]; d1 -> a3 [label="Rồi"]; a2 -> d2; a3 -> d2;
d2 -> a4 [label="Có"]; d2 -> a5 [label="Không"]; a4 -> a6; a6 -> d3;
d3 -> a7 [label="Rồi"]; d3 -> d4 [label="Chưa"]; d4 -> a8 [label="Không"]; a8:w -> a6:s [style=dashed, constraint=false, label="nhập lại"];
d4 -> a9 [label="Có"]; a9 -> a10 -> a11 -> end; a7 -> a10 [style=dashed];
}}''')

# Hình 4.1: use case tổng quan
UC = [('UC-001', 'Đăng nhập'), ('UC-002', 'Quản lý tài khoản,\\nphân quyền'), ('UC-003', 'Đổi mật khẩu,\\nthông tin cá nhân'),
      ('UC-004', 'Quản lý căn hộ'), ('UC-005', 'Thêm, tìm, sửa hộ'), ('UC-006', 'Quản lý nhân khẩu,\\nchuyển đến, chuyển đi'),
      ('UC-007', 'Ghi tạm trú, tạm vắng'), ('UC-008', 'Tra cứu, xuất\\ndanh sách cư dân'), ('UC-009', 'Quản lý khoản thu,\\nđợt đóng góp'),
      ('UC-010', 'Lập kỳ thu,\\ntính số phải thu'), ('UC-011', 'Ghi nhận nộp phí'), ('UC-012', 'Ghi đóng góp tự nguyện'),
      ('UC-013', 'Xuất xác nhận giao dịch'), ('UC-014', 'Lọc hộ còn thiếu'), ('UC-015', 'Thống kê thực thu')]
ucn = '\n'.join(f'  u{i+1} [label="{n}\\n({m})"{", style=filled, fillcolor=\"" + LIGHT + "\", penwidth=2" if m == "UC-011" else ""}];' for i, (m, n) in enumerate(UC))
dot('H4_1_use_case_tong_quan', f'''digraph G {{ {G} rankdir=LR; nodesep=0.12; ranksep=1.0;
{N} {E} edge [arrowhead=none];
node [shape=box, style="rounded,filled", fillcolor="{PALE}", width=1.5];
tv [label="Thành viên BQT"]; qt [label="Quản trị viên"]; cd [label="Cán bộ cư dân"]; tp [label="Cán bộ thu phí"]; tq [label="Thủ quỹ"];
subgraph cluster_sys {{ label="Phần mềm BlueMoon"; style=rounded; color="{GREY}"; fontcolor="{NAVY}"; fontsize=12;
node [shape=ellipse, style=solid, width=2.2, fontsize=9];
{ucn}
}}
qt -> tv [arrowhead=empty, style=solid, constraint=false]; cd -> tv [arrowhead=empty, constraint=false]; tp -> tv [arrowhead=empty, constraint=false]; tq -> tv [arrowhead=empty, constraint=false];
tv -> u1; tv -> u3; tv -> u14; tv -> u15; qt -> u2;
cd -> u4; cd -> u5; cd -> u6; cd -> u7; cd -> u8; tp -> u9; tp -> u10; tq -> u11; tq -> u12; tq -> u13;
}}''')

# Hình 4.2: phân rã UC-011
dot('H4_2_phan_ra_uc011', f'''digraph G {{ {G} rankdir=LR; nodesep=0.3; ranksep=0.8;
{N} {E}
tq [shape=box, style="rounded,filled", fillcolor="{PALE}", label="Thủ quỹ"];
node [shape=ellipse, width=2.1];
m [label="Ghi nhận nộp phí\\n(UC-011)", style=filled, fillcolor="{LIGHT}", penwidth=2];
a [label="Tìm hộ, xem khoản\\nphải thu của hộ"]; b [label="Kiểm tra lần lưu\\ntrùng (mã phiên)"]; c [label="Kiểm tra số tiền\\n(> 0, ≤ số còn thiếu)"];
d [label="In phiếu ghi nhận"]; e [label="Xuất giấy xác nhận\\n(UC-013)"];
tq -> m [arrowhead=none];
m -> a [style=dashed, label="«include»"]; m -> b [style=dashed, label="«include»"]; m -> c [style=dashed, label="«include»"];
d -> m [style=dashed, label="«extend»"]; e -> m [style=dashed, label="«extend»"];
}}''')

# Hình 5.2: lớp phân tích (thực thể)
def rec(n, attrs, ops=''):
    return f'{n} [shape=record, style=filled, fillcolor="{PALE}", label="{{{n}|' + '\\l'.join(attrs) + '\\l' + (f'|{ops}\\l' if ops else '') + '}"];'
dot('H5_2_lop_phan_tich', f'''digraph G {{ {G} rankdir=TB; nodesep=0.35; ranksep=0.55; {N} {E} edge [arrowhead=none];
{rec('CanHo', ['maCanHo', 'tang', 'dienTich'])}
{rec('Ho', ['maHo', 'nguoiDaiDien', 'soDienThoai', 'ngayLap', 'ngayDong'], 'dong(ngay)')}
{rec('NhanKhau', ['maNhanKhau', 'hoTen', 'ngaySinh', 'gioiTinh', 'soCccd', 'quanHeChuHo', 'trangThai'])}
{rec('BienDong', ['loai', 'ngayHieuLuc', 'diaDiem', 'nguoiGhi'])}
{rec('TamTruTamVang', ['loai', 'tuNgay', 'denNgay', 'diaDiem', 'lyDo'])}
{rec('KhoanThu', ['maKhoanThu', 'tenKhoanThu', 'loai (bắt buộc / tự nguyện)', 'cachTinh', 'ngungApDung'])}
{rec('DonGiaKhoanThu', ['hieuLucTu', 'donGia', 'nguoiDat'])}
{rec('DotDongGop', ['tenDot', 'ngayBatDau', 'ngayKetThuc'], 'dangMo(ngay)')}
{rec('KyThu', ['thang', 'nam', 'donGia (chụp lại)', 'cachTinh', 'hanNop', 'daChot'], 'chot(), moChot()')}
{rec('KhoanPhaiThu', ['dienTich (chụp lại)', 'soPhaiThu', 'soDaThu', '/soConThieu', 'trangThai'], 'nop(soTien)\\ldieuChinh(soMoi, lyDo)')}
{rec('LanNop', ['maPhien', 'soTien', 'hinhThuc', 'nguoiNop', 'nguoiThu', 'thoiDiem', 'trangThai', '/maGiaoDich'], 'huy(lyDo)')}
{rec('DongGop', ['maPhien', 'soTien', 'hinhThuc', 'nguoiDong', 'nguoiThu', 'thoiDiem', 'trangThai', '/maGiaoDich'], 'huy(lyDo)')}
{rec('TaiKhoan', ['tenDangNhap', 'matKhau (băm)', 'hoTen', 'soDienThoai', 'vaiTro', 'hoatDong'])}
CanHo -> Ho [taillabel="1", headlabel="*"]; Ho -> NhanKhau [taillabel="1", headlabel="*"]; Ho -> NhanKhau [taillabel="0..1", headlabel="1", label="chủ hộ"];
KhoanThu -> DonGiaKhoanThu [taillabel="1", headlabel="*"];
NhanKhau -> BienDong [taillabel="1", headlabel="*"]; NhanKhau -> TamTruTamVang [taillabel="1", headlabel="*"];
KhoanThu -> KyThu [taillabel="1", headlabel="*"]; KhoanThu -> DotDongGop [taillabel="1", headlabel="*"];
KyThu -> KhoanPhaiThu [taillabel="1", headlabel="*"]; Ho -> KhoanPhaiThu [taillabel="1", headlabel="*"];
KhoanPhaiThu -> LanNop [taillabel="1", headlabel="*"]; DotDongGop -> DongGop [taillabel="1", headlabel="*"]; Ho -> DongGop [taillabel="1", headlabel="*"];
{{rank=same; CanHo; KhoanThu; TaiKhoan}}
}}''')

# Hình 5.3: ERD khái niệm (ký hiệu Chen rút gọn)
dot('H5_3_erd_khai_niem', f'''graph G {{ {G} layout=dot; rankdir=LR; nodesep=0.3; ranksep=0.5;
node [fontname="{F}", fontsize=10, color="{NAVY}"]; edge [fontname="{F}", fontsize=9, color="{NAVY}"];
node [shape=box, style=filled, fillcolor="{LIGHT}"];
CanHo [label="Căn hộ"]; Ho [label="Hộ"]; NK [label="Nhân khẩu"]; KT [label="Khoản thu"]; Ky [label="Kỳ thu"]; Dot [label="Đợt đóng góp"]; PT [label="Khoản phải thu"]; DG [label="Đơn giá", peripheries=2]; TK [label="Tài khoản"];
node [shape=diamond, style=filled, fillcolor="{PALE}", fontsize=9];
r1 [label="ở tại"]; r2 [label="gồm"]; r3 [label="có biến động /\\ntạm trú, tạm vắng"]; r4 [label="lập theo"]; r5 [label="mở"]; r6 [label="phải thu\\ncủa"]; r7 [label="nộp\\n(lần nộp)"]; r8 [label="đóng góp\\nvào"]; r9 [label="ghi nhận\\nbởi"]; r10 [label="chủ hộ"]; r11 [label="có đơn giá\\ntheo tháng"];
CanHo -- r1 [label="1"]; r1 -- Ho [label="n (1 hộ đang ở)"]; Ho -- r10 [label="0..1"]; r10 -- NK [label="1"]; KT -- r11 [label="1"]; r11 -- DG [label="n"]; Ho -- r2 [label="1"]; r2 -- NK [label="n"]; NK -- r3 [label="1"]; r3 -- NK [label="n (sự kiện)"];
KT -- r4 [label="1"]; r4 -- Ky [label="n"]; KT -- r5 [label="1"]; r5 -- Dot [label="n"];
Ky -- r6 [label="1"]; r6 -- PT [label="n"]; Ho -- r6 [label="1"];
PT -- r7 [label="1"]; r7 -- TK [label="n … 1"]; Ho -- r8 [label="n"]; r8 -- Dot [label="n"]; r8 -- r9 [style=dotted]; r9 -- TK [label="1"];
}}''')

# Hình 6.1: thành phần
dot('H6_1_thanh_phan', f'''digraph G {{ {G} rankdir=TB; nodesep=0.3; ranksep=0.42; {N} {E}
node [shape=component, style=filled, fillcolor="{PALE}"];
br [label="Trình duyệt\\nReact 19 SPA (13 trang, api.js gắn JWT)", shape=box, style="rounded,filled", fillcolor="{LIGHT}"];
ng [label="Nginx / Vite dev server\\n(phục vụ tệp tĩnh, chuyển /api/** tới backend)"];
subgraph cluster_app {{ label="bluemoon.jar (Spring Boot 4.1.1, Tomcat nhúng, cổng 8080)"; style=rounded; color="{GREY}"; fontcolor="{NAVY}";
  sec [label="JwtAuthFilter + SecurityConfig\\n(xác thực JWT, kiểm phiên bản tài khoản)"];
  api [label="15 REST controller (gói api)\\nnhận JSON, trả DTO hoặc lỗi theo ô"];
  svc [label="Service (cudan, thuphi, taikhoan)\\nnghiệp vụ; khai @YeuCauQuyen, @Valid, @TheoLuat"];
  gw [label="DbGateway\\nkiểm quyền theo bảng, giữ dòng theo thứ tự,\\nxét luật @Luat, kiểm tra cuối trước commit"];
  aop [label="Aspect: KiemTraQuyen, KiemTraNhapLieu, ChayLuat,\\nThuLaiKhiDeadlock, TuDongXoaCache"];
  rep [label="15 Repository (Spring Data JPA)\\nmỗi hàm @TraLoi một câu hỏi"];
  cache [label="Cache L1 Caffeine (RAM)\\nChotCache: không giữ bản cũ sau commit"];
  live [label="LiveService (SSE /api/live)"]; }}
db [label="CSDL quan hệ: H2 (tệp) hoặc MySQL 8\\nlược đồ do Flyway V1–V15 tạo", shape=cylinder, style=filled, fillcolor="{LIGHT}"];
redis [label="Redis (tùy chọn, nhiều máy chủ)\\ncache L2 + Pub/Sub xóa L1, SSE", shape=cylinder, style="filled,dashed", fillcolor="white"];
br -> ng [label="HTTP"]; ng -> sec [label="/api/** JSON\\nAuthorization: Bearer"]; sec -> api; api -> svc; svc -> gw; gw -> rep [label="câu hỏi (record)"];
aop -> svc [style=dashed, label="bọc quanh"]; rep -> db [label="JDBC, SQL"];
sec -> cache [style=dashed, constraint=false]; aop -> cache [style=dashed, label="xóa sau commit"]; api -> live [style=dashed]; live -> br [style=dashed, label="SSE (cập nhật trực tiếp)", constraint=false];
cache -> redis [style=dotted, arrowhead=none]; live -> redis [style=dotted, arrowhead=none, constraint=false];
}}''')

# Hình 6.2: gói
dot('H6_2_goi', f'''digraph G {{ {G} rankdir=TB; nodesep=0.5; ranksep=0.6; {N} {E} edge [style=dashed, label="«use»", fontsize=8];
node [shape=tab, style=filled, fillcolor="{PALE}"];
api [label="api (cudan, thuphi, taikhoan, live)\\n15 REST controller, ApiExceptionHandler,\\nLiveService (SSE)", fillcolor="{LIGHT}"];
tongquan [label="tongquan\\nsố liệu trang chủ"];
thuphi [label="thuphi\\nentity, truyvan, repo, dto, service\\nKhoanThu, KyThu, LanNop, NopTienService, LuatThuPhi"];
cudan [label="cudan\\nentity, truyvan, repo, dto, service\\nCanHo, Ho, NhanKhau, TraCuuService, LuatCuDan"];
taikhoan [label="taikhoan\\nentity, truyvan, repo, dto, service\\nTaiKhoan, VaiTroEntity, NhatKyKiemToan"];
cauhinh [label="cauhinh (phần lõi)\\ndb: DbGateway, KiemTraCuoi, DieuTietDeadlock, @TheoLuat\\nbaomat: JWT, @YeuCauQuyen, BoKiemTraQuyen\\ncache: ChotCache, RedisCacheConfig, NhipNghe"];
chung [label="chung (không phụ thuộc gói khác)\\nThucThe, BangEntity, PhanTrang, SoTien,\\nXuatExcel, LoiCsdl, rangbuoc"]; demo [label="khoitao.DuLieuMau\\n(chỉ chạy ở hồ sơ demo)", fillcolor="#FDF3E1", color="{ACC}"];
api -> thuphi; api -> tongquan; api -> cudan; api -> taikhoan;
tongquan -> cudan; tongquan -> taikhoan;
thuphi -> cudan [label="«use» Hộ, Căn hộ"]; thuphi -> taikhoan [label="«use» nhật ký, tên người thu"]; cudan -> taikhoan [label="«use» nhật ký"];
thuphi -> cauhinh [label="«use» DbGateway"]; cudan -> cauhinh; taikhoan -> cauhinh; cauhinh -> chung;
demo -> thuphi [color="{ACC}"];
}}''')

# Hình 6.3: lớp thiết kế nhóm thu phí
def cls(n, attrs, ops, st=''):
    a = '\\l'.join(attrs) + '\\l' if attrs else ' '
    o = '\\l'.join(ops) + '\\l' if ops else ' '
    s = f'«{st}»\\n' if st else ''
    return f'{n} [shape=record, style=filled, fillcolor="{PALE}", label="{{{s}{n}|{a}|{o}}}"];'
dot('H6_3_lop_thiet_ke_thu_phi', f'''digraph G {{ {G} rankdir=TB; nodesep=0.4; ranksep=0.6; {N} {E}
{cls('NopTienDongGopApiController', ['- nopTienService'], ['+ ghiNop(form, principal): KetQuaNopDto  «POST /api/nop-tien»', '+ thuPhiCuaHo(hoId): HoThuPhiDto', '+ xacNhanNopTien(id): GiayXacNhanDto'], 'RestController')}
{cls('NopTienService', ['- db: DbGateway', '- quyenSua: QuyenSuaPhieu', '- clock: Clock'], ['+ ghi(f: NopTienForm, nguoiThu): KetQuaGhiNop', '+ huy(id, f, nguoiSua): LanNopDto', '+ dieuChinh(id, f, nguoiSua): LanNopDto', '  «@YeuCauQuyen, @TheoLuat, @UuTien(10)»'], 'service')}
{cls('LuatThuPhi_NopTien', ['d: DaLay', 'f: NopTienForm'], ['«@Luat» dungHoDangChon(): boolean'], 'record')}
{cls('DbGateway', [], ['+ layDeSua(loai, id): T', '+ hoi(cauHoi): T', '+ them(dong): T', '+ lay(can…): DaLay'], 'component')}
{cls('NopTienForm', ['hoId, khoanPhaiThuId', 'maPhien: String (UUID do trình duyệt sinh)', 'soTien «@SoTienHopLe»', 'hinhThuc, nguoiNop, ghiChu'], [])}
{cls('KetQuaGhiNop', ['lanNop: LanNop', 'ghiTrung: boolean'], [], 'record')}
{cls('LanNopTheoMaPhien', ['maPhien: String'], [], 'record, CauHoi')}
{cls('LanNopRepository', [], ['«@TraLoi» findByMaPhien(maPhien): Optional', '«@TraLoi» thongKe(tu, den): List'], 'interface')}
{cls('KhoanPhaiThu', ['- soPhaiThu, soDaThu: BigDecimal', '- trangThai', '- phienBan «@Version»'], ['+ getSoConThieu(): BigDecimal', '+ nop(soTien)', '+ huyGhiNhan(soTien)', '+ dieuChinh(soMoi, lyDo)'], 'entity')}
{cls('LanNop', ['- maPhien: String «unique»', '- soTien: BigDecimal', '- hinhThuc, trangThai', '- nguoiThu, thoiDiem'], ['+ guiLai(moi): LanNop', '+ huy(lyDo, nguoiHuy, luc)'], 'entity')}
NopTienDongGopApiController -> NopTienService; NopTienDongGopApiController -> NopTienForm [style=dashed, label="@RequestBody"]; NopTienService -> KetQuaGhiNop [style=dashed, label="tạo"];
NopTienService -> DbGateway; NopTienService -> LuatThuPhi_NopTien [style=dashed, label="@TheoLuat"]; NopTienService -> LanNopTheoMaPhien [style=dashed, label="hỏi"];
DbGateway -> LanNopRepository [style=dashed, label="tự tìm hàm trả lời"]; LanNopRepository -> LanNopTheoMaPhien [style=dashed, label="@TraLoi", constraint=false];
NopTienService -> KhoanPhaiThu [style=dashed, label="nop()"]; LanNopRepository -> LanNop [style=dashed];
LanNop -> KhoanPhaiThu [label="* … 1", arrowhead=vee];
}}''')

# Hình 6.4: lược đồ CSDL
# Lược đồ sau khi chạy Flyway V1 … V15 (16 bảng).
T = {
 'can_ho': ['PK id', 'ma_can_ho UQ', 'tang', 'dien_tich DECIMAL(8,2)', 'ghi_chu', 'phien_ban'],
 'ho': ['PK id', 'ma_ho UQ', 'FK can_ho_id', 'nguoi_dai_dien', 'so_dien_thoai', 'ngay_lap', 'phien_ban', 'FK chu_ho_id UQ', 'ngay_dong', 'can_ho_dang_o_id UQ'],
 'nhan_khau': ['PK id', 'ma_nhan_khau UQ', 'ho_ten', 'ngay_sinh', 'gioi_tinh', 'so_cccd UQ', 'quan_he_chu_ho', 'FK ho_id', 'trang_thai', 'phien_ban'],
 'bien_dong': ['PK id', 'FK nhan_khau_id', 'FK ho_id', 'loai', 'ngay_hieu_luc', 'dia_diem', 'nguoi_ghi', 'thoi_diem_ghi'],
 'tam_tru_tam_vang': ['PK id', 'FK nhan_khau_id', 'FK ho_id', 'loai', 'tu_ngay', 'den_ngay', 'dia_diem', 'ly_do', 'nguoi_ghi', 'thoi_diem_ghi', 'ngay_dung'],
 'khoan_thu': ['PK id', 'ma_khoan_thu UQ', 'ten_khoan_thu', 'loai', 'cach_tinh', 'don_gia DECIMAL(15,2)', 'ghi_chu', 'nguoi_tao', 'thoi_diem_tao', 'ngung_ap_dung', 'phien_ban'],
 'don_gia_khoan_thu': ['PK khoan_thu_id', 'PK hieu_luc_tu', 'don_gia', 'nguoi_dat', 'thoi_diem_dat'],
 'dot_dong_gop': ['PK id', 'FK khoan_thu_id', 'ten_dot', 'ngay_bat_dau', 'ngay_ket_thuc', 'nguoi_mo'],
 'ky_thu': ['PK id', 'FK khoan_thu_id', 'nam', 'thang', 'don_gia', 'cach_tinh', 'han_nop', 'nguoi_lap', 'thoi_diem_lap', 'da_chot', 'nguoi_chot', 'thoi_diem_chot', 'UQ(khoan_thu_id, nam, thang)'],
 'khoan_phai_thu': ['PK id', 'FK ky_thu_id', 'FK ho_id', 'dien_tich', 'so_phai_thu DECIMAL(15,0)', 'so_da_thu DECIMAL(15,0)', 'trang_thai', 'ly_do', 'so_tinh_ban_dau', 'ly_do_dieu_chinh', 'phien_ban', 'UQ(ky_thu_id, ho_id)'],
 'lan_nop': ['PK id', 'ma_phien UQ', 'FK khoan_phai_thu_id', 'so_tien DECIMAL(15,0)', 'nguoi_nop', 'nguoi_thu', 'thoi_diem IX', 'ghi_chu', 'chu_ho_luc_thu', 'ten_nguoi_thu', 'hinh_thuc', 'trang_thai', 'ly_do_huy', 'nguoi_huy', 'thoi_diem_huy', 'so_lan_in'],
 'dong_gop': ['PK id', 'ma_phien UQ', 'FK dot_dong_gop_id', 'FK ho_id', 'so_tien DECIMAL(15,0)', 'nguoi_dong', 'nguoi_thu', 'thoi_diem IX', 'ghi_chu', 'chu_ho_luc_thu', 'ten_nguoi_thu', 'hinh_thuc', 'trang_thai', 'ly_do_huy', 'nguoi_huy', 'thoi_diem_huy', 'so_lan_in'],
 'tai_khoan': ['PK id', 'ten_dang_nhap UQ', 'mat_khau (BCrypt)', 'ho_ten', 'vai_tro', 'hoat_dong', 'so_dien_thoai', 'phien_ban', 'phien_ban_xac_thuc'],
 'vai_tro': ['PK id', 'ma_vai_tro UQ', 'ten_vai_tro', 'quyen_chuoi (bang:r|w|e)', 'mac_dinh', 'phien_ban'],
 'nhat_ky_kiem_toan': ['PK id', 'thoi_diem', 'nguoi_thuc_hien', 'hanh_dong', 'doi_tuong', 'chi_tiet'],
 'cong_ghi': ['PK ten'],
}
def tbl(n, cols):
    rows = ''.join(f'<TR><TD ALIGN="LEFT" PORT="{c.split()[1] if c.startswith(("PK","FK")) else ""}"><FONT POINT-SIZE="9">{"<B>" + c + "</B>" if c.startswith("PK") else ("<I>" + c + "</I>" if c.startswith("FK") else c)}</FONT></TD></TR>' for c in cols)
    return f'{n} [shape=plain, label=<<TABLE BORDER="1" CELLBORDER="0" CELLSPACING="0" CELLPADDING="3" COLOR="{NAVY}"><TR><TD BGCOLOR="{LIGHT}"><B>{n}</B></TD></TR>{rows}</TABLE>>];'
fk = [('bien_dong', 'ho'), ('bien_dong', 'nhan_khau'), ('don_gia_khoan_thu', 'khoan_thu'), ('dong_gop', 'dot_dong_gop'), ('dong_gop', 'ho'), ('dot_dong_gop', 'khoan_thu'), ('ho', 'can_ho'), ('khoan_phai_thu', 'ho'), ('khoan_phai_thu', 'ky_thu'), ('ky_thu', 'khoan_thu'), ('lan_nop', 'khoan_phai_thu'), ('nhan_khau', 'ho'), ('tam_tru_tam_vang', 'ho'), ('tam_tru_tam_vang', 'nhan_khau')]
dot('H6_4_luoc_do_csdl', f'''digraph G {{ {G} rankdir=LR; nodesep=0.25; ranksep=0.7; {N} {E} edge [arrowhead=crow, arrowtail=tee, dir=both];
''' + '\n'.join(tbl(n, c) for n, c in T.items()) + '\n' + '\n'.join(f'{b} -> {a};' for a, b in fk)
    + f'\nvai_tro -> tai_khoan [style=dashed, label="ma_vai_tro = vai_tro", fontsize=8];'
    + '\nnhan_khau -> ho [style=dashed, label="chu_ho_id", fontsize=8, constraint=false, arrowhead=tee];\n}')

# Hình 6.5: sơ đồ chuyển màn hình
dot('H6_5_chuyen_man_hinh', f'''digraph G {{ {G} rankdir=LR; nodesep=0.18; ranksep=0.45; {N} {E}
node [shape=box, style="rounded,filled", fillcolor="{PALE}", fontsize=9];
dn [label="LoginPage\\n(Đăng nhập)"]; tc [label="DashboardPage\\n(menu theo quyền perm:bảng:r|w|e)", fillcolor="{LIGHT}"];
ch [label="CanHoPage\\n(Căn hộ)"]; ho [label="HoListPage\\n(tìm, thêm hộ)"]; hoct [label="HoDetailPage\\n(nhân khẩu, biến động, tạm trú,\\nđổi chủ hộ, tách, nhập, đóng hộ)"]; tra [label="TraCuuPage\\n(Tra cứu cư dân)"]; xls1 [label="Tệp .xlsx", shape=note];
kt [label="KhoanThuPage\\n(khoản thu, đơn giá, lập kỳ,\\nchốt sổ, mở đợt)"]; nt [label="NopTienPage\\n(ghi nộp, đóng góp,\\nhủy, điều chỉnh phiếu)", fillcolor="{LIGHT}"]; xn [label="Phiếu xác nhận\\n(In / Lưu PDF)"];
cn [label="CongNoPage\\n(Hộ còn thiếu)"]; tk [label="ThongKePage\\n(Thống kê thực thu)"]; xls2 [label="Tệp .xlsx", shape=note]; taik [label="TaiKhoanPage\\n(tài khoản, vai trò)"]; canhan [label="CaNhanPage\\n(Thông tin cá nhân)"]; nk [label="NhatKyPage\\n(Nhật ký kiểm toán)"]; tbp [label="Phiếu thông báo phí\\n(In)"];
dn -> tc [label="JWT hợp lệ"]; tc -> ch; tc -> ho -> hoct; tc -> tra; tra -> xls1 [label="Xuất Excel (nhan_khau:e)"]; tc -> kt;
tc -> nt; nt -> xn [label="Xem phiếu"]; nt -> nt [label="lỗi 400: báo dưới ô"];
tc -> cn; cn -> tbp; tc -> nk; tc -> tk; tk -> xls2 [label="Xuất Excel (lan_nop:e, dong_gop:e)"]; tc -> taik; tc -> canhan; tc -> dn [label="401 / Đăng xuất", style=dashed];
}}''')

# Hình 6.7: triển khai
dot('H6_7_trien_khai', f'''digraph G {{ {G} rankdir=LR; nodesep=0.35; ranksep=0.7; {N} {E}
node [shape=box3d, style=filled, fillcolor="{PALE}"];
br [label="«device» Trình duyệt\\n(máy trong mạng nội bộ BQT)"];
subgraph cluster_may {{ label="«device» Máy chủ BQT – Docker Compose (docker-compose.yml)"; style=rounded; color="{GREY}"; fontcolor="{NAVY}";
  ng [label="«container» nginx:1.27\\ncổng 80: tệp frontend/dist,\\n/api/** → app (least_conn, 30 req/s)", shape=box, style="rounded,filled", fillcolor="{LIGHT}"];
  app [label="«container» app × 2\\nbluemoon.jar, Java 21\\n(Dockerfile, cổng 8080)", shape=box, style="rounded,filled", fillcolor="{LIGHT}"];
  my [label="«container» mysql:8.4\\nCSDL bluemoon (Flyway)", shape=cylinder];
  rd [label="«container» redis:7\\ncache + Pub/Sub SSE", shape=cylinder]; }}
subgraph cluster_dev {{ label="Chạy thử trên một máy (không Docker)"; style="rounded,dashed"; color="{GREY}"; fontcolor="{NAVY}";
  jar [label="«artifact» bluemoon.jar\\n(đóng gói -Pstandalone: kèm giao diện)\\nH2 ./data/bluemoon.mv.db", shape=box, style="rounded,filled", fillcolor="{PALE}"];
  vite [label="«artifact» npm run dev\\n(Vite :5173, proxy /api)", shape=note]; }}
br -> ng [label="HTTP :80"]; ng -> app [label="HTTP :8080"]; app -> my [label="JDBC :3306"]; app -> rd [label=":6379"];
vite -> jar [label="/api → :8080", style=dashed];
}}''')

# Hình 5.1: biểu đồ trình tự UC-011 (vẽ bằng neato với tọa độ cố định)
P = ['Thủ quỹ', ':NopTienPage\n(React)', ':NopTienDongGop\nApiController', ':NopTienService', ':DbGateway', 'p: KhoanPhaiThu\n(entity)']
X = [0.8 + i * 2.35 for i in range(len(P))]
TOP = 21.4
ve, y, dem = [], [TOP - 1.3], [0]
def diem(x, yy):
    dem[0] += 1
    ve.append(f'd{dem[0]} [shape=point, width=0.001, label="", pos="{x * 72:.1f},{yy * 36:.1f}!"];')
    return f'd{dem[0]}'
def duong(x0, y0, x1, y1, kieu):
    a, b = diem(x0, y0), diem(x1, y1)
    ve.append(f'{a} -> {b} [{kieu}];')
def chu(x, yy, t, them=''):
    dem[0] += 1
    t = t.replace('"', '\\"')
    ve.append(f'c{dem[0]} [shape=plaintext, fontsize=10, margin=0, height=0.1, width=0.1, label="{t}", pos="{x * 72:.1f},{yy * 36:.1f}!", {them}];')
def msg(a, b, t, ret=False, dy=0.95, self_=False):
    yy = y[0]
    if self_:
        x = X[a] + 0.25
        duong(X[a], yy, x, yy, 'arrowhead=none'); duong(x, yy, x, yy - 0.4, 'arrowhead=none'); duong(x, yy - 0.4, X[a], yy - 0.4, '')
        chu(X[a] + 0.35 + len(t) * 0.036, yy - 0.18, t, 'style=filled, fillcolor=white, color=white')
    else:
        duong(X[a], yy, X[b], yy, 'style=dashed' if ret else '')
        chu((X[a] + X[b]) / 2, yy + 0.27, t, 'style=filled, fillcolor=white, color=white')
    y[0] -= dy
def frame(y0, y1, label, guard, x0=X[1] - 1.05, x1=X[-1] + 1.0):
    k = f'arrowhead=none, color="{ACC}", penwidth=1.3'
    duong(x0, y0, x1, y0, k); duong(x1, y0, x1, y1, k); duong(x1, y1, x0, y1, k); duong(x0, y1, x0, y0, k)
    chu(x0 + 0.27, y0 - 0.22, label, f'shape=box, style=filled, fillcolor="#FDF3E1", color="{ACC}", margin="0.09,0.03"')
    chu(x0 + 0.7 + len(guard) * 0.036, y0 - 0.24, guard, 'fontcolor="#5b4a1f", style=filled, fillcolor=white, color=white')
msg(0, 1, '1: chọn khoản phải thu của hộ'); msg(1, 1, '2: maPhien = crypto.randomUUID(), điền sẵn số còn thiếu', self_=True)
msg(1, 0, '3: hiển thị form', ret=True); msg(0, 1, '4: nhập số tiền, bấm Lưu')
msg(1, 2, '5: POST /api/nop-tien {maPhien, soTien} + JWT'); msg(2, 3, '6: ghi(form, nguoiThu)  [quyền, @Valid, giao dịch]')
msg(3, 4, '7: layDeSua(KhoanPhaiThu, id)  [giữ dòng, xét luật]'); msg(4, 3, 'p', ret=True)
msg(3, 4, '8: hoi(LanNopTheoMaPhien(maPhien))'); msg(4, 3, 'Optional<LanNop>', ret=True)
y0 = y[0] + 0.3; y[0] -= 0.45; msg(3, 2, 'KetQuaGhiNop(lanNopCu, ghiTrung = true)', ret=True); msg(2, 1, '201 {ghiTrung: true} → "đã được lưu trước đó"', ret=True, dy=1.05)
frame(y0, y[0] + 0.55, 'alt', '[7a. mã phiên đã có: nhánh US-011]', x0=X[1] - 1.05)
y0 = y[0] + 0.3; y[0] -= 0.6
msg(3, 5, '9: nop(soTien)'); msg(5, 3, 'NghiepVuException(soTien, "Số tiền vượt số còn thiếu (…)")', ret=True)
msg(2, 1, '400 {thongBao, loi.soTien} → báo dưới ô, giữ dữ liệu', ret=True, dy=1.05)
frame(y0, y[0] + 0.55, 'alt', '[8b. vượt số còn thiếu, hoặc kỳ đã chốt sổ]', x0=X[1] - 1.05)
y[0] -= 0.25
msg(3, 5, '10: nop(soTien)  [soDaThu += soTien]'); msg(3, 4, '11: them(new LanNop(maPhien, p, …))')
msg(3, 2, 'KetQuaGhiNop(lanNop, ghiTrung = false)', ret=True); msg(2, 1, '201 {lanNop (DTO), ghiTrung: false}; sau commit phát SSE', ret=True)
cuoi = y[0] + 0.35
song = [f'v{i} [shape=box, style="rounded,filled", fillcolor="{"white" if i == 0 else LIGHT}", width=1.95, height=0.6, fixedsize=true, label="{p}", pos="{x * 72:.1f},{TOP * 36:.1f}!"];'
        for i, (x, p) in enumerate(zip(X, [q.replace(chr(10), '\\n') for q in P]))]
truc = []
for x in X:
    dau, dem[0] = len(ve), dem[0]
    duong(x, TOP - 0.6, x, cuoi, f'style=dashed, arrowhead=none, color="{GREY}", penwidth=0.8')
    truc += ve[dau:]; del ve[dau:]
chu((X[0] + X[-1]) / 2, cuoi - 0.5, 'Bước 7–11 nằm trong một giao dịch CSDL: lỗi ở bất kỳ bước nào thì không ghi gì (US-010 AC4).\\nNhánh 8a (số tiền ≤ 0, không phải số) bị @Valid chặn ngay ở bước 6, trả 400 như nhánh 8b.', f'fontcolor="{NAVY}"')
src = OUT / 'H5_1_trinh_tu_uc011.dot'
src.write_text(f'digraph G {{ {G} splines=line; {N} {E}\n' + '\n'.join(truc + song + ve) + '\n}', encoding='utf-8')
subprocess.run(['neato', '-n', '-Tpng', '-Gdpi=170', str(src), '-o', str(OUT / 'H5_1_trinh_tu_uc011.png')], check=True)
print('ok H5_1')

# Hình 6.6 cần matplotlib; không có thì giữ ảnh đang có.
try:
    import matplotlib
except ImportError:
    raise SystemExit('bỏ qua H6_6: máy không có matplotlib')
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, Rectangle
plt.rcParams['font.family'] = 'Arial'

# Hình 6.6: bản phác thảo màn hình Ghi nộp tiền
fig, ax = plt.subplots(figsize=(9, 6.2)); ax.set_xlim(0, 90); ax.set_ylim(0, 62); ax.axis('off')
ax.add_patch(Rectangle((1, 1), 88, 60, fill=False, ec=NAVY, lw=1.5)); ax.add_patch(Rectangle((1, 55), 88, 6, fc=NAVY, ec=NAVY))
ax.text(4, 58, 'BlueMoon   Trang chủ  Hộ  Khoản thu  Nộp tiền  Hộ còn thiếu  Thống kê          [người dùng]  [Đăng xuất]', color='white', fontsize=8.5, va='center')
ax.text(4, 51, 'Ghi nộp tiền', fontsize=13, weight='bold', color='#222')
ax.add_patch(Rectangle((4, 38), 82, 10, fc=PALE, ec=GREY, lw=0.8))
for i, (k, v) in enumerate([('Hộ', 'H004 – A301'), ('Khoản', 'Phí dịch vụ, tháng 12/2026'), ('Phải thu', '647.500 đ'), ('Còn thiếu', '447.500 đ')]):
    ax.text(6 + i * 20, 45.5, k, fontsize=7.5, color=GREY); ax.text(6 + i * 20, 41.5, v, fontsize=9, weight='bold')
def o(x, yy, w, lab, ph, err=None):
    ax.text(x, yy + 5.2, lab, fontsize=8.5, weight='bold'); ax.add_patch(Rectangle((x, yy), w, 4, fill=False, ec='#B91C1C' if err else GREY, lw=1.1)); ax.text(x + 1, yy + 2, ph, fontsize=8, color=GREY, va='center')
    if err: ax.text(x, yy - 2.2, err, fontsize=7.8, color='#B91C1C')
o(4, 26, 38, '(1) Số tiền (đồng) *', '447.500', '(3) Số tiền vượt số còn thiếu (447.500 đ)'); o(48, 26, 38, 'Người nộp', 'Phan Đức Long')
o(4, 13, 82, 'Ghi chú', 'VD: tiền mặt, chuyển khoản')
ax.add_patch(FancyBboxPatch((4, 4), 16, 5, boxstyle='round,pad=0.3', fc=NAVY, ec=NAVY)); ax.text(12, 6.5, '(2) Lưu', color='white', ha='center', va='center', fontsize=9.5)
ax.add_patch(FancyBboxPatch((24, 4), 16, 5, boxstyle='round,pad=0.3', fc='white', ec=NAVY)); ax.text(32, 6.5, 'Quay lại', color=NAVY, ha='center', va='center', fontsize=9.5)
ax.text(46, 6.5, 'maPhien (ẩn) – UUID tạo khi mở form', fontsize=8, color=GREY, va='center', style='italic')
fig.savefig(OUT / 'H6_6_phac_thao_ghi_nop.png', dpi=160, bbox_inches='tight'); plt.close(fig); print('ok H6_6')
