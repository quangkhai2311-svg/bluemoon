"""Sinh các hình của báo cáo. Chạy: python3 ve_hinh.py (cần Graphviz `dot` và matplotlib)."""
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
{rec('Ho', ['maHo', 'nguoiDaiDien', 'soDienThoai', 'ngayLap'])}
{rec('NhanKhau', ['maNhanKhau', 'hoTen', 'ngaySinh', 'gioiTinh', 'quanHeChuHo', 'trangThai'])}
{rec('BienDong', ['loai', 'ngayHieuLuc', 'diaDiem', 'nguoiGhi'])}
{rec('TamTruTamVang', ['loai', 'tuNgay', 'denNgay', 'diaDiem', 'lyDo'])}
{rec('KhoanThu', ['maKhoanThu', 'tenKhoanThu', 'loai (bắt buộc / tự nguyện)', 'cachTinh', 'donGia'])}
{rec('DotDongGop', ['tenDot', 'ngayBatDau', 'ngayKetThuc'], 'dangMo(ngay)')}
{rec('KyThu', ['thang', 'nam', 'donGia (chụp lại)', 'cachTinh'])}
{rec('KhoanPhaiThu', ['dienTich (chụp lại)', 'soPhaiThu', 'soDaThu', '/soConThieu', 'trangThai'], 'ghiNhan(soTien)')}
{rec('LanNop', ['maPhien', 'soTien', 'nguoiNop', 'nguoiThu', 'thoiDiem', '/maGiaoDich'])}
{rec('DongGop', ['maPhien', 'soTien', 'nguoiDong', 'nguoiThu', 'thoiDiem', '/maGiaoDich'])}
{rec('TaiKhoan', ['tenDangNhap', 'matKhau (băm)', 'hoTen', 'soDienThoai', 'vaiTro', 'hoatDong'])}
CanHo -> Ho [taillabel="1", headlabel="0..1"]; Ho -> NhanKhau [taillabel="1", headlabel="*"];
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
CanHo [label="Căn hộ"]; Ho [label="Hộ"]; NK [label="Nhân khẩu"]; KT [label="Khoản thu"]; Ky [label="Kỳ thu"]; Dot [label="Đợt đóng góp"]; PT [label="Khoản phải thu"]; TK [label="Tài khoản"];
node [shape=diamond, style=filled, fillcolor="{PALE}", fontsize=9];
r1 [label="ở tại"]; r2 [label="gồm"]; r3 [label="có biến động /\\ntạm trú, tạm vắng"]; r4 [label="lập theo"]; r5 [label="mở"]; r6 [label="phải thu\\ncủa"]; r7 [label="nộp\\n(lần nộp)"]; r8 [label="đóng góp\\nvào"]; r9 [label="ghi nhận\\nbởi"];
CanHo -- r1 [label="1"]; r1 -- Ho [label="0..1"]; Ho -- r2 [label="1"]; r2 -- NK [label="n"]; NK -- r3 [label="1"]; r3 -- NK [label="n (sự kiện)"];
KT -- r4 [label="1"]; r4 -- Ky [label="n"]; KT -- r5 [label="1"]; r5 -- Dot [label="n"];
Ky -- r6 [label="1"]; r6 -- PT [label="n"]; Ho -- r6 [label="1"];
PT -- r7 [label="1"]; r7 -- TK [label="n … 1"]; Ho -- r8 [label="n"]; r8 -- Dot [label="n"]; r8 -- r9 [style=dotted]; r9 -- TK [label="1"];
}}''')

# Hình 6.1: thành phần
dot('H6_1_thanh_phan', f'''digraph G {{ {G} rankdir=TB; nodesep=0.3; ranksep=0.42; {N} {E}
node [shape=component, style=filled, fillcolor="{PALE}"];
br [label="Trình duyệt\\nReact 19 SPA (12 trang, api.js gắn JWT)", shape=box, style="rounded,filled", fillcolor="{LIGHT}"];
ng [label="Nginx / Vite dev server\\n(phục vụ tệp tĩnh, chuyển /api/** tới backend)"];
subgraph cluster_app {{ label="bluemoon.jar (Spring Boot 4.1.1, Tomcat nhúng, cổng 8080)"; style=rounded; color="{GREY}"; fontcolor="{NAVY}";
  sec [label="JwtAuthFilter + SecurityConfig\\n(xác thực JWT, kiểm phiên bản tài khoản)"];
  api [label="REST controller (gói api)\\nJSON, @YeuCauQuyen → KiemTraQuyenAspect"];
  svc [label="Service (cudan, thuphi, taikhoan)\\nquy tắc nghiệp vụ, @Transactional"];
  gw [label="DbGateway\\n(kiểm quyền bảng:r/w/e)"];
  aop [label="AOP: BaoVeTruyCapDbAspect,\\nTuDongXoaCacheAspect"];
  rep [label="Repository (Spring Data JPA)\\nDTO projection, khóa dòng"];
  cache [label="Cache L1 Caffeine (RAM)\\nTAI_KHOAN_AUTH, TONG_QUAN"];
  live [label="LiveService (SSE /api/live)"]; }}
db [label="CSDL quan hệ: H2 (tệp) hoặc MySQL 8\\nlược đồ do Flyway V1–V4 tạo", shape=cylinder, style=filled, fillcolor="{LIGHT}"];
redis [label="Redis (tùy chọn, nhiều máy chủ)\\ncache L2 + Pub/Sub xóa L1, SSE", shape=cylinder, style="filled,dashed", fillcolor="white"];
br -> ng [label="HTTP"]; ng -> sec [label="/api/** JSON\\nAuthorization: Bearer"]; sec -> api; api -> svc; svc -> gw; gw -> rep;
aop -> rep [style=dashed, label="@Before"]; aop -> gw [style=dashed, label="@AfterReturning"]; rep -> db [label="JDBC, SQL"];
sec -> cache [style=dashed, constraint=false]; aop -> cache [style=dashed, label="xóa sau commit"]; api -> live [style=dashed]; live -> br [style=dashed, label="SSE (cập nhật trực tiếp)", constraint=false];
cache -> redis [style=dotted, arrowhead=none]; live -> redis [style=dotted, arrowhead=none, constraint=false];
}}''')

# Hình 6.2: gói
dot('H6_2_goi', f'''digraph G {{ {G} rankdir=TB; nodesep=0.5; ranksep=0.6; {N} {E} edge [style=dashed, label="«use»", fontsize=8];
node [shape=tab, style=filled, fillcolor="{PALE}"];
api [label="api (cudan, thuphi, taikhoan, live)\\n13 REST controller, ApiExceptionHandler,\\nLiveService (SSE)", fillcolor="{LIGHT}"];
cauhinh [label="cauhinh\\ndb: DbGateway, BaoVeTruyCapDbAspect\\nbaomat: JWT, @YeuCauQuyen, KiemTraQuyenAspect\\ncache: CacheConfig, TuDongXoaCacheAspect"];
taikhoan [label="taikhoan\\nentity → dto → repo → service\\nTaiKhoan, VaiTroEntity, CaNhanService"];
cudan [label="cudan\\nentity → dto → repo → service\\nCanHo, Ho, NhanKhau, TraCuuService"]; thuphi [label="thuphi\\nentity → dto → repo → service\\nKhoanThu, KyThu, LanNop, NopTienService"];
chung [label="chung (không phụ thuộc gói khác)\\nThucThe, BangEntity, KiemTra, PhanTrang,\\nSoTien, XuatExcel, rangbuoc"]; demo [label="khoitao.DuLieuMau\\n(chỉ chạy ở hồ sơ demo)", fillcolor="#FDF3E1", color="{ACC}"];
api -> cudan; api -> thuphi; api -> taikhoan; api -> cauhinh [label="«use» @YeuCauQuyen"]; api -> chung;
cudan -> cauhinh [label="«use» DbGateway"]; thuphi -> cauhinh; taikhoan -> cauhinh; cauhinh -> taikhoan [label="«use» entity, nạp tài khoản"]; cauhinh -> cudan [label="«use» entity cần xóa cache"]; cauhinh -> chung;
thuphi -> cudan; thuphi -> chung; cudan -> chung; taikhoan -> chung;
demo -> cudan [color="{ACC}"]; demo -> thuphi [color="{ACC}"]; demo -> taikhoan [color="{ACC}"];
}}''')

# Hình 6.3: lớp thiết kế nhóm thu phí
def cls(n, attrs, ops, st=''):
    a = '\\l'.join(attrs) + '\\l' if attrs else ' '
    o = '\\l'.join(ops) + '\\l' if ops else ' '
    s = f'«{st}»\\n' if st else ''
    return f'{n} [shape=record, style=filled, fillcolor="{PALE}", label="{{{s}{n}|{a}|{o}}}"];'
dot('H6_3_lop_thiet_ke_thu_phi', f'''digraph G {{ {G} rankdir=TB; nodesep=0.4; ranksep=0.6; {N} {E}
{cls('NopTienDongGopApiController', ['- nopTienService', '- lanNopRepo, db: DbGateway', '- liveService'], ['+ ghiNop(form, principal): KetQuaNopDto  «POST /api/nop-tien»', '+ thuPhiCuaHo(hoId): HoThuPhiDto', '+ xacNhanNopTien(id): GiayXacNhanDto'], 'RestController')}
{cls('NopTienService', ['- phaiThuRepo, lanNopRepo', '- db: DbGateway', '- clock: Clock'], ['+ ghi(f: NopTienForm, nguoiThu): KetQuaGhiNop', '  «@YeuCauQuyen ghi: KhoanPhaiThu, LanNop»'], 'service')}
{cls('DbGateway', [], ['+ doc(bang, lenh): T', '+ ghi(bang, lenh): T'], 'component')}
{cls('NopTienForm', ['khoanPhaiThuId', 'maPhien: String (UUID do trình duyệt sinh)', 'soTien, nguoiNop, ghiChu'], [])}
{cls('KetQuaGhiNop', ['lanNop: LanNop', 'ghiTrung: boolean'], [], 'record')}
{cls('KhoanPhaiThuRepository', [], ['+ khoaDeGhi(id): Optional  «PESSIMISTIC_WRITE»', '+ conThieuDto(nam, thang, khoanThuId): List'], 'interface')}
{cls('LanNopRepository', [], ['+ findByMaPhien(maPhien): Optional', '+ layDto(id): Optional (LanNopDto)', '+ thongKe(tu, den): List'], 'interface')}
{cls('KhoanPhaiThu', ['- soPhaiThu: BigDecimal', '- soDaThu: BigDecimal', '- trangThai'], ['+ getSoConThieu(): BigDecimal', '+ ghiNhan(soTien)', '+ isDaLap(): boolean'], 'entity')}
{cls('LanNop', ['- maPhien: String «unique»', '- soTien: BigDecimal', '- nguoiThu, thoiDiem'], ['+ getMaGiaoDich(): String'], 'entity')}
{cls('KiemTra', [], ['+ batBuoc(), neu(), coLoi()', '+ nemNeuCoLoi()'], '')}
NopTienDongGopApiController -> NopTienService; NopTienDongGopApiController -> NopTienForm [style=dashed, label="@RequestBody"]; NopTienService -> KetQuaGhiNop [style=dashed, label="tạo"];
NopTienService -> DbGateway; NopTienDongGopApiController -> DbGateway [style=dashed, label="đọc DTO"];
DbGateway -> KhoanPhaiThuRepository [style=dashed]; DbGateway -> LanNopRepository [style=dashed]; NopTienService -> KiemTra [style=dashed];
KhoanPhaiThuRepository -> KhoanPhaiThu [style=dashed]; LanNopRepository -> LanNop [style=dashed];
LanNop -> KhoanPhaiThu [label="* … 1", arrowhead=vee];
}}''')

# Hình 6.4: lược đồ CSDL
T = {
 'can_ho': ['PK id', 'ma_can_ho UQ', 'tang', 'dien_tich DECIMAL(8,2)', 'ghi_chu', 'phien_ban'],
 'ho': ['PK id', 'ma_ho UQ', 'FK can_ho_id UQ', 'nguoi_dai_dien', 'so_dien_thoai', 'ngay_lap', 'phien_ban'],
 'nhan_khau': ['PK id', 'ma_nhan_khau UQ', 'ho_ten', 'ngay_sinh', 'gioi_tinh', 'so_cccd', 'quan_he_chu_ho', 'FK ho_id', 'trang_thai'],
 'bien_dong': ['PK id', 'FK nhan_khau_id', 'FK ho_id', 'loai', 'ngay_hieu_luc', 'dia_diem', 'nguoi_ghi', 'thoi_diem_ghi'],
 'tam_tru_tam_vang': ['PK id', 'FK nhan_khau_id', 'FK ho_id', 'loai', 'tu_ngay', 'den_ngay', 'ngay_dung', 'dia_diem', 'ly_do', 'nguoi_ghi'],
 'khoan_thu': ['PK id', 'ma_khoan_thu UQ', 'ten_khoan_thu', 'loai', 'cach_tinh', 'don_gia DECIMAL(15,2)', 'nguoi_tao', 'thoi_diem_tao'],
 'dot_dong_gop': ['PK id', 'FK khoan_thu_id', 'ten_dot', 'ngay_bat_dau', 'ngay_ket_thuc', 'nguoi_mo'],
 'ky_thu': ['PK id', 'FK khoan_thu_id', 'nam, thang  UQ(khoan_thu_id, nam, thang)', 'don_gia', 'cach_tinh', 'nguoi_lap', 'thoi_diem_lap'],
 'khoan_phai_thu': ['PK id', 'FK ky_thu_id', 'FK ho_id  UQ(ky_thu_id, ho_id)', 'dien_tich', 'so_phai_thu DECIMAL(15,0)', 'so_da_thu DECIMAL(15,0)', 'trang_thai', 'ly_do'],
 'lan_nop': ['PK id', 'ma_phien UQ', 'FK khoan_phai_thu_id', 'so_tien DECIMAL(15,0)', 'nguoi_nop', 'nguoi_thu', 'ten_nguoi_thu', 'chu_ho_luc_thu', 'thoi_diem IX', 'ghi_chu'],
 'dong_gop': ['PK id', 'ma_phien UQ', 'FK dot_dong_gop_id', 'FK ho_id', 'so_tien DECIMAL(15,0)', 'nguoi_dong', 'nguoi_thu', 'ten_nguoi_thu', 'chu_ho_luc_thu', 'thoi_diem IX', 'ghi_chu'],
 'tai_khoan': ['PK id', 'ten_dang_nhap UQ', 'mat_khau (BCrypt)', 'ho_ten', 'so_dien_thoai', 'vai_tro', 'hoat_dong', 'phien_ban'],
 'vai_tro': ['PK id', 'ma_vai_tro UQ', 'ten_vai_tro', 'quyen_chuoi (bang:r|w|e)', 'mac_dinh'],
}
def tbl(n, cols):
    rows = ''.join(f'<TR><TD ALIGN="LEFT" PORT="{c.split()[1] if c.startswith(("PK","FK")) else ""}"><FONT POINT-SIZE="9">{"<B>" + c + "</B>" if c.startswith("PK") else ("<I>" + c + "</I>" if c.startswith("FK") else c)}</FONT></TD></TR>' for c in cols)
    return f'{n} [shape=plain, label=<<TABLE BORDER="1" CELLBORDER="0" CELLSPACING="0" CELLPADDING="3" COLOR="{NAVY}"><TR><TD BGCOLOR="{LIGHT}"><B>{n}</B></TD></TR>{rows}</TABLE>>];'
fk = [('ho', 'can_ho'), ('nhan_khau', 'ho'), ('bien_dong', 'nhan_khau'), ('bien_dong', 'ho'), ('tam_tru_tam_vang', 'nhan_khau'), ('tam_tru_tam_vang', 'ho'),
      ('dot_dong_gop', 'khoan_thu'), ('ky_thu', 'khoan_thu'), ('khoan_phai_thu', 'ky_thu'), ('khoan_phai_thu', 'ho'), ('lan_nop', 'khoan_phai_thu'),
      ('dong_gop', 'dot_dong_gop'), ('dong_gop', 'ho')]
dot('H6_4_luoc_do_csdl', f'''digraph G {{ {G} rankdir=LR; nodesep=0.25; ranksep=0.7; {N} {E} edge [arrowhead=crow, arrowtail=tee, dir=both];
''' + '\n'.join(tbl(n, c) for n, c in T.items()) + '\n' + '\n'.join(f'{b} -> {a};' for a, b in fk)
    + f'\nvai_tro -> tai_khoan [style=dashed, label="ma_vai_tro = vai_tro", fontsize=8];' + '\n}')

# Hình 6.5: sơ đồ chuyển màn hình
dot('H6_5_chuyen_man_hinh', f'''digraph G {{ {G} rankdir=LR; nodesep=0.18; ranksep=0.45; {N} {E}
node [shape=box, style="rounded,filled", fillcolor="{PALE}", fontsize=9];
dn [label="LoginPage\\n(Đăng nhập)"]; tc [label="DashboardPage\\n(menu theo quyền perm:bảng:r|w|e)", fillcolor="{LIGHT}"];
ch [label="CanHoPage\\n(Căn hộ)"]; ho [label="HoListPage\\n(tìm, thêm hộ)"]; hoct [label="HoDetailPage\\n(nhân khẩu, biến động,\\ntạm trú, tạm vắng)"]; tra [label="TraCuuPage\\n(Tra cứu cư dân)"]; xls1 [label="Tệp .xlsx", shape=note];
kt [label="KhoanThuPage\\n(khoản thu, lập kỳ, mở đợt)"]; nt [label="NopTienPage\\n(ghi nộp, ghi đóng góp)", fillcolor="{LIGHT}"]; xn [label="Phiếu xác nhận\\n(In / Lưu PDF)"];
cn [label="CongNoPage\\n(Hộ còn thiếu)"]; tk [label="ThongKePage\\n(Thống kê thực thu)"]; xls2 [label="Tệp .xlsx", shape=note]; taik [label="TaiKhoanPage\\n(tài khoản, vai trò)"]; canhan [label="CaNhanPage\\n(Thông tin cá nhân)"];
dn -> tc [label="JWT hợp lệ"]; tc -> ch; tc -> ho -> hoct; tc -> tra; tra -> xls1 [label="Xuất Excel (nhan_khau:e)"]; tc -> kt;
tc -> nt; nt -> xn [label="Xem phiếu"]; nt -> nt [label="lỗi 400: báo dưới ô"];
tc -> cn; tc -> tk; tk -> xls2 [label="Xuất Excel (lan_nop:e, dong_gop:e)"]; tc -> taik; tc -> canhan; tc -> dn [label="401 / Đăng xuất", style=dashed];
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
  jar [label="«artifact» bluemoon.jar\\nH2 ./data/bluemoon.mv.db", shape=box, style="rounded,filled", fillcolor="{PALE}"];
  vite [label="«artifact» npm run dev\\n(Vite :5173, proxy /api)", shape=note]; }}
br -> ng [label="HTTP :80"]; ng -> app [label="HTTP :8080"]; app -> my [label="JDBC :3306"]; app -> rd [label=":6379"];
vite -> jar [label="/api → :8080", style=dashed];
}}''')

# Hình 5.1: biểu đồ trình tự UC-011 (matplotlib)
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, Rectangle
plt.rcParams['font.family'] = 'Arial'
P = ['Thủ quỹ', ':NopTienPage\n(React)', ':NopTienDongGop\nApiController', ':NopTienService', ':KhoanPhaiThu\nRepository', ':LanNop\nRepository']
X = [0.8 + i * 2.15 for i in range(len(P))]
fig, ax = plt.subplots(figsize=(13.2, 11.2)); ax.set_xlim(-0.35, X[-1] + 1.1); ax.set_ylim(1.6, 23.3); ax.axis('off')
TOP = 22.3
for x, p in zip(X, P):
    ax.add_patch(FancyBboxPatch((x - 0.95, TOP - 0.5), 1.9, 1.3, boxstyle='round,pad=0.02', fc=LIGHT if p != 'Thủ quỹ' else 'white', ec=NAVY, lw=1.2))
    ax.text(x, TOP + 0.15, p, ha='center', va='center', fontsize=9.5, color=NAVY, weight='bold' if p == 'Thủ quỹ' else 'normal')
    ax.plot([x, x], [2.3, TOP - 0.5], ls=(0, (4, 3)), color=GREY, lw=0.9)
y = [TOP - 1.3]
def msg(a, b, t, ret=False, dy=0.95, self_=False):
    yy = y[0]
    if self_:
        ax.annotate('', xy=(X[a] + 0.08, yy - 0.35), xytext=(X[a] + 0.08, yy), arrowprops=dict(arrowstyle='->', color=NAVY, connectionstyle='bar,fraction=-0.6', lw=1))
        ax.text(X[a] + 0.45, yy - 0.05, t, fontsize=8.6, va='center', color='#111')
    else:
        ax.annotate('', xy=(X[b], yy), xytext=(X[a], yy), arrowprops=dict(arrowstyle='->' if not ret else '->', color=NAVY, lw=1, ls='--' if ret else '-'))
        ax.text((X[a] + X[b]) / 2, yy + 0.12, t, ha='center', va='bottom', fontsize=8.6, color='#111')
    y[0] -= dy
def frame(y0, y1, label, guard, x0=X[1] - 1.05, x1=X[-1] + 1.0):
    ax.add_patch(Rectangle((x0, y1), x1 - x0, y0 - y1, fill=False, ec=ACC, lw=1.1))
    ax.add_patch(Rectangle((x0, y0 - 0.38), 0.55, 0.38, fc='#FDF3E1', ec=ACC, lw=1.1)); ax.text(x0 + 0.27, y0 - 0.19, label, ha='center', va='center', fontsize=8.5, weight='bold')
    ax.text(x0 + 0.65, y0 - 0.2, guard, fontsize=8.5, va='center', style='italic', color='#5b4a1f')
msg(0, 1, '1: chọn khoản phải thu của hộ'); msg(1, 1, '2: maPhien = crypto.randomUUID(), điền sẵn số còn thiếu', self_=True)
msg(1, 0, '3: hiển thị form', ret=True); msg(0, 1, '4: nhập số tiền, bấm Lưu')
msg(1, 2, '5: POST /api/nop-tien {maPhien, soTien} + JWT'); msg(2, 3, '6: ghi(form, nguoiThu)  [@PreAuthorize, @Transactional]')
msg(3, 4, '7: db.ghi(khoaDeGhi(id))  [khóa dòng, PESSIMISTIC_WRITE]'); msg(4, 3, 'p: KhoanPhaiThu', ret=True)
msg(3, 5, '8: db.doc(findByMaPhien(maPhien))'); msg(5, 3, 'Optional<LanNop>', ret=True)
y0 = y[0] + 0.3; y[0] -= 0.45; msg(3, 2, 'KetQuaGhiNop(lanNopCu, ghiTrung = true)', ret=True); msg(2, 1, '201 {ghiTrung: true} → "đã được lưu trước đó"', ret=True, dy=1.05)
frame(y0, y[0] + 0.55, 'alt', '[7a. mã phiên đã có: nhánh US-011]', x0=X[1] - 1.05)
y0 = y[0] + 0.3; y[0] -= 0.6
msg(3, 3, '9: kiểm tra 0 < soTien ≤ p.getSoConThieu()', self_=True, dy=1.0)
msg(3, 2, 'NghiepVuException(soTien, "Số tiền vượt số còn thiếu (…)")', ret=True); msg(2, 1, '400 {thongBao, loi.soTien} → báo dưới ô, giữ dữ liệu', ret=True, dy=1.05)
frame(y0, y[0] + 0.55, 'alt', '[8a. số tiền ≤ 0 / không phải số / vượt số còn thiếu]', x0=X[1] - 1.05)
y[0] -= 0.25
msg(3, 3, '10: p.ghiNhan(soTien)  [soDaThu += soTien]', self_=True); msg(3, 5, '11: db.ghi(saveAndFlush(new LanNop(maPhien, p, …)))')
msg(3, 2, 'KetQuaGhiNop(lanNop, ghiTrung = false)', ret=True); msg(2, 1, '201 {lanNop (DTO), ghiTrung: false}; phát SSE NOP_TIEN', ret=True)
ax.text(X[3], 1.85, 'Bước 6–11 nằm trong một giao dịch CSDL (@Transactional): lỗi ở bất kỳ bước nào thì không ghi gì (US-010 AC4).', ha='center', fontsize=9, color=NAVY)
fig.savefig(OUT / 'H5_1_trinh_tu_uc011.png', dpi=160, bbox_inches='tight'); plt.close(fig); print('ok H5_1')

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
