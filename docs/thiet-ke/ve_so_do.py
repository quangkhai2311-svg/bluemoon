"""Sinh các sơ đồ bổ sung (DFD, WBS, trạng thái, hoạt động). Chạy: python3 docs/thiet-ke/ve_so_do.py (cần Graphviz `dot`).
Cùng bảng màu với docs/bao-cao/hinh/ve_hinh.py để dùng chung trong báo cáo.
"""
import subprocess
from pathlib import Path

OUT = Path(__file__).with_name("so-do")
OUT.mkdir(exist_ok=True)
F = "Arial"
NAVY, LIGHT, PALE, GREY, ACC, RED = "#1F3A5F", "#DCEBF5", "#F4F8FB", "#6B7280", "#B7791F", "#B91C1C"
G = f'fontname="{F}"; fontsize=11; bgcolor="white"; pad=0.25;'
N = f'node [fontname="{F}", fontsize=10, color="{NAVY}", penwidth=1.2];'
E = f'edge [fontname="{F}", fontsize=8.5, color="{NAVY}", fontcolor="#333333", arrowsize=0.7];'
TT = f'labelloc=t; fontsize=14; fontcolor="{NAVY}";'


def dot(name, body):
    src = OUT / f"{name}.dot"
    src.write_text(body, encoding="utf-8")
    subprocess.run(["dot", "-Tpng", "-Gdpi=160", str(src), "-o", str(OUT / f"{name}.png")], check=True)
    subprocess.run(["dot", "-Tsvg", str(src), "-o", str(OUT / f"{name}.svg")], check=True)
    print("ok", name)


# Ký hiệu DFD (Gane–Sarson): tác nhân ngoài = hộp đậm, tiến trình = hộp bo góc có số, kho = hộp hở một bên.
EXT = f'shape=box, style="filled", fillcolor="{LIGHT}", penwidth=1.6, margin="0.15,0.08"'
PROC = f'shape=box, style="rounded,filled", fillcolor="white", penwidth=1.6, margin="0.18,0.1"'
STORE = f'shape=record, style="filled", fillcolor="{PALE}", color="{GREY}"'


def proc(i, ten):
    return f'<<table border="0" cellspacing="0" cellpadding="3"><tr><td><b>{i}</b></td></tr><hr/><tr><td>{ten}</td></tr></table>>'


# ---------------------------------------------------------------- DFD mức 0 (ngữ cảnh)
dot("DFD_0_ngu_canh", f'''digraph G {{ {G} {TT} label="DFD mức 0 – Biểu đồ ngữ cảnh hệ thống BlueMoon\\n ";
rankdir=LR; nodesep=0.5; ranksep=1.6; {N} {E}
node [{EXT}];
cd [label="Cán bộ cư dân"]; tp [label="Cán bộ thu phí"]; tq [label="Thủ quỹ"];
qt [label="Quản trị viên"]; bqt [label="Thành viên BQT\\n(mọi vai trò)"];
cq [label="Cơ quan chức năng"]; dan [label="Cư dân / hộ gia đình"];
sys [{PROC}, label={proc("0", "Hệ thống quản lý<br/>thu phí BlueMoon")}, fontsize=12, width=2.2, height=1.4];
{{rank=same; cd; tp; tq;}}
{{rank=same; qt; bqt; cq; dan;}}
cd -> sys [label="căn hộ, hộ, nhân khẩu,\\nchuyển đến/đi, tạm trú/tạm vắng,\\ntiêu chí tra cứu"];
sys -> cd [label="hồ sơ hộ, kết quả tra cứu,\\ntệp Excel danh sách"];
tp -> sys [label="khoản thu, đơn giá, cách tính,\\nđợt đóng góp, yêu cầu lập kỳ"];
sys -> tp [label="số phải thu từng hộ,\\nhộ chưa lập được"];
tq -> sys [label="lần nộp (hộ, số tiền, người nộp),\\nkhoản đóng góp"];
sys -> tq [label="phiếu ghi nhận NT-/DG-,\\ngiấy xác nhận, báo lỗi"];
sys -> qt [dir=back, label="tài khoản mới, vai trò,\\nkhóa / mở khóa"];
sys -> qt [label="danh sách tài khoản"];
sys -> bqt [dir=back, label="đăng nhập, đổi mật khẩu,\\nkỳ / khoảng ngày cần xem"];
sys -> bqt [label="hộ còn thiếu, thống kê thực thu\\n(Excel), thông tin cá nhân"];
sys -> cq [label="danh sách hộ, nhân khẩu,\\ntạm trú, tạm vắng (Excel)", style=dashed];
sys -> dan [label="giấy xác nhận giao dịch\\n(qua thủ quỹ)", style=dashed];
}}''')

# ---------------------------------------------------------------- DFD mức 1
dot("DFD_1_tong_the", f'''digraph G {{ {G} {TT} label="DFD mức 1 – Phân rã tiến trình 0\\n ";
rankdir=LR; nodesep=0.32; ranksep=1.0; {N} {E}
node [{EXT}];
cd [label="Cán bộ cư dân"]; tp [label="Cán bộ thu phí"]; tq [label="Thủ quỹ"]; qt [label="Quản trị viên"];
bqt [label="Thành viên BQT"]; cq [label="Cơ quan\\nchức năng"];
node [{PROC}];
p1 [label={proc("1.0", "Quản lý cư dân")}]; p2 [label={proc("2.0", "Quản lý khoản thu<br/>và lập kỳ thu")}];
p3 [label={proc("3.0", "Ghi nhận thu tiền")}]; p4 [label={proc("4.0", "Theo dõi công nợ<br/>và thống kê")}];
p5 [label={proc("5.0", "Xác thực và<br/>quản lý tài khoản")}];
node [{STORE}];
d1 [label="{{D1|can_ho}}"]; d2 [label="{{D2|ho}}"]; d3 [label="{{D3|nhan_khau, bien_dong,\\ntam_tru_tam_vang}}"];
d4 [label="{{D4|khoan_thu, don_gia_khoan_thu,\\ndot_dong_gop}}"]; d5 [label="{{D5|ky_thu, khoan_phai_thu}}"];
d6 [label="{{D6|lan_nop}}"]; d7 [label="{{D7|dong_gop}}"]; d8 [label="{{D8|tai_khoan, vai_tro,\\nnhat_ky_kiem_toan}}"];
{{rank=same; cd; tp; tq; qt;}}
{{rank=same; p1; p2; p3; p5;}}
{{rank=same; d1; d2; d3; d4; d5; d6; d7; d8;}}
{{rank=same; bqt; cq;}}
cd -> p1 [label="hồ sơ, biến động"]; p1 -> cd [label="hồ sơ hộ, tra cứu"];
p1 -> cq [label="Excel danh sách", style=dashed];
p1 -> d1 [label="căn hộ, diện tích"]; p1 -> d2 [label="hộ"]; p1 -> d3 [label="nhân khẩu, biến động"];
d3 -> p1 [label="trạng thái cư trú", style=dotted];
tp -> p2 [label="khoản thu, đơn giá,\\nyêu cầu lập kỳ"]; p2 -> tp [label="số phải thu"];
d1 -> p2 [label="diện tích"]; d2 -> p2 [label="danh sách hộ"];
p2 -> d4 [label="khoản thu, đợt"]; p2 -> d5 [label="kỳ, phải thu\\n(chụp đơn giá)"];
tq -> p3 [label="lần nộp, đóng góp"]; p3 -> tq [label="phiếu, giấy xác nhận"];
d5 -> p3 [label="số còn thiếu"]; p3 -> d5 [label="cộng số đã thu"];
d4 -> p3 [label="đợt đang mở"]; p3 -> d6 [label="lần nộp + mã phiên"]; p3 -> d7 [label="đóng góp"];
d5 -> p4 [label="phải thu, đã thu"]; d6 -> p4 [label="lần nộp theo ngày"]; d7 -> p4 [label="đóng góp theo ngày"];
bqt -> p4 [label="kỳ, khoảng ngày"]; p4 -> bqt [label="hộ còn thiếu,\\nthống kê (Excel)"];
qt -> p5 [label="tài khoản, vai trò"]; p5 -> qt [label="danh sách tài khoản"];
bqt -> p5 [label="đăng nhập,\\nđổi mật khẩu"];
p5 -> d8 [label="tài khoản\\n(mật khẩu băm)"]; d8 -> p5 [label="vai trò, quyền", style=dotted];
}}''')

# ---------------------------------------------------------------- DFD mức 2 cho tiến trình 3.0
# Vị trí cố định (neato -n); tác nhân Thủ quỹ được vẽ lặp (*) cạnh từng nhóm tiến trình cho đỡ chéo dây.
def at(x, y):
    return f'pos="{x * 72},{y * 72}!"'


def kho(ma, ten):
    return (f'shape=plain, label=<<table border="1" color="{GREY}" cellborder="1" cellspacing="0" cellpadding="6" '
            f'bgcolor="{PALE}"><tr><td><b>{ma}</b></td><td>{ten}</td></tr></table>>')


def dot_n(name, body):
    src = OUT / f"{name}.dot"
    src.write_text(body, encoding="utf-8")
    for fmt, extra in (("png", ["-Gdpi=160"]), ("svg", [])):
        subprocess.run(["neato", "-n", f"-T{fmt}", *extra, str(src), "-o", str(OUT / f"{name}.{fmt}")], check=True)
    print("ok", name)


dot_n("DFD_2_ghi_nhan_thu_tien", f"""digraph G {{ {G} {TT} label="DFD mức 2 – Phân rã tiến trình 3.0 Ghi nhận thu tiền\\n ";
splines=true; {N} {E}
node [{EXT}, width=1.3];
tq1 [label="Thủ quỹ *", {at(0, 10.8)}]; tq2 [label="Thủ quỹ *", {at(0, 6.5)}]; tq3 [label="Thủ quỹ *", {at(0, 2)}];
dan [label="Cư dân", {at(10, -1.0)}];
node [{PROC}, width=2.3];
p31 [label={proc("3.1", "Mở form ghi nộp,<br/>sinh mã phiên (UUID)")}, {at(4.6, 12)}];
p32 [label={proc("3.2", "Khóa khoản phải thu,<br/>kiểm tra mã phiên")}, {at(4.6, 9.6)}];
p33 [label={proc("3.3", "Kiểm tra số tiền<br/>(&gt; 0, ≤ số còn thiếu)")}, {at(4.6, 7.2)}];
p34 [label={proc("3.4", "Ghi lần nộp, cộng số<br/>đã thu (1 giao dịch)")}, {at(4.6, 4.8)}];
p35 [label={proc("3.5", "Ghi đóng góp<br/>tự nguyện")}, {at(4.6, 2.4)}];
p36 [label={proc("3.6", "Xuất giấy<br/>xác nhận")}, {at(4.6, 0)}];
d5 [{kho("D5", "khoan_phai_thu")}, {at(10, 10.8)}]; d6 [{kho("D6", "lan_nop")}, {at(10, 6.6)}];
d5b [{kho("D5", "khoan_phai_thu *")}, {at(10, 4.4)}]; d4 [{kho("D4", "dot_dong_gop")}, {at(10, 3.0)}];
d7 [{kho("D7", "dong_gop")}, {at(10, 1.6)}]; d6b [{kho("D6", "lan_nop *")}, {at(10, 0.4)}];
note [shape=plaintext, fontsize=9, fontcolor="{GREY}", label="* cùng một tác nhân / kho, vẽ lặp cho dễ đọc", {at(0.6, -1.4)}];
tq1 -> p31 [xlabel="chọn hộ, khoản  "]; p31 -> tq1 [label="form + mã phiên"];
d5 -> p31 [label="số còn thiếu"];
tq1 -> p32 [label="số tiền, người nộp,\\nmã phiên"];
p32 -> tq1 [label="mã phiên đã có:\\n\\"đã lưu trước đó\\"", color="{ACC}", fontcolor="{ACC}"];
d5 -> p32 [label="khóa dòng"]; d6 -> p32 [label="cùng mã phiên?"];
p32 -> p33 [label="mã phiên mới"];
p33 -> tq2 [label="lỗi cạnh ô,\\ngiữ dữ liệu", color="{RED}", fontcolor="{RED}"];
p33 -> p34 [label="hợp lệ"];
p34 -> d6 [label="lần nộp\\n(ma_phien UNIQUE)"]; p34 -> d5b [label="số đã thu mới"];
p34 -> tq2 [label="phiếu NT-…"];
tq3 -> p35 [label="đợt, hộ, số tiền,\\nmã phiên"]; p35 -> tq3 [label="phiếu DG-…"];
d4 -> p35 [label="thời gian đợt"]; p35 -> d7 [label="đóng góp"];
d6b -> p36 [label="lần nộp"]; d7 -> p36 [label="đóng góp"]; tq3 -> p36 [label="mã giao dịch"];
p36 -> dan [label="giấy xác nhận\\n(số tiền bằng chữ)"];
}}""")

# ---------------------------------------------------------------- WBS
WBS = [
    ("1", "Quản lý dự án", ["1.1 Product Backlog, kế hoạch phát hành", "1.2 Sprint Planning, Sprint Backlog ×3",
                             "1.3 Họp, Sprint Review, Retrospective", "1.4 Burndown, sổ rủi ro",
                             "1.5 Quy ước Git, PR, CI"]),
    ("2", "Phân tích yêu cầu", ["2.1 Thu thập 20 yêu cầu thô", "2.2 5 epic, 10 feature", "2.3 18 user story, 60 AC",
                                "2.4 Use case, đặc tả UC-011", "2.5 Yêu cầu phi chức năng"]),
    ("3", "Thiết kế", ["3.1 Kiến trúc, biểu đồ gói", "3.2 Lớp, trình tự", "3.3 CSDL 16 bảng",
                       "3.4 Giao diện, chuyển màn hình", "3.5 Triển khai"]),
    ("4", "Xây dựng (58 SP)", ["4.1 E1 Cư dân: US-001…007 (21 SP)", "4.2 E2 Khoản thu, kỳ thu: US-008, 009 (8 SP)",
                               "4.3 E3 Thu phí: US-010…013 (12 SP)", "4.4 E4 Công nợ, thống kê: US-014, 015 (8 SP)",
                               "4.5 E5 Tài khoản: US-016…018 (9 SP)"]),
    ("5", "Kiểm thử", ["5.1 Test tự động theo AC", "5.2 Đo NFR: hiệu năng, quyền", "5.3 Chạy test trên MySQL",
                       "5.4 UAT lần 1, lần 2", "5.5 Quản lý lỗi"]),
    ("6", "Triển khai", ["6.1 Dữ liệu mẫu, chay-demo.bat", "6.2 Gói cài Windows", "6.3 Phát hành theo sprint"]),
    ("7", "Tài liệu", ["7.1 Báo cáo project", "7.2 Slide, kịch bản demo", "7.3 README, hướng dẫn chạy",
                       "7.4 Nhật ký sử dụng AI"]),
]


def ve_wbs(name, tieu_de, goc, muc):
    """Cây WBS: gốc -> thanh ngang -> các nhánh cấp 1 -> hộp liệt kê cấp 2."""
    body = []
    for ma, ten, con in muc:
        body.append(f'w{ma} [label="{ten}", style="filled", fillcolor="{LIGHT}", penwidth=1.5];')
        rows = "".join(f'<tr><td align="left">{c}</td></tr>' for c in con)
        body.append(f'c{ma} [shape=plain, label=<<table border="1" color="{GREY}" cellborder="0" cellspacing="0" '
                    f'cellpadding="4" bgcolor="{PALE}">{rows}</table>>];')
        body.append(f"j{ma} -> w{ma}; w{ma} -> c{ma} [arrowhead=none, style=dashed, color=\"{GREY}\"];")
    js = ["j" + m[0] for m in muc]
    dot(name, f'''digraph G {{ {G} {TT} label="{tieu_de}\\n ";
rankdir=TB; nodesep=0.18; ranksep=0.3; splines=line; {N} {E}
node [shape=box, fontsize=10];
root [label="{goc}", style="filled", fillcolor="{NAVY}", fontcolor="white", fontsize=12, margin="0.25,0.1"];
edge [arrowhead=none];
node [shape=point, width=0.01, height=0.01, label=""];
{'; '.join(js)};
node [shape=box];
{chr(10).join(body)}
{{rank=same; {'; '.join(js)};}}
{' -> '.join(js)};
root -> {js[len(js) // 2]};
}}''')


ve_wbs("WBS_BlueMoon", "WBS – Cấu trúc phân rã công việc dự án BlueMoon v1.0 (theo sản phẩm)",
       "BlueMoon v1.0\\nPhần mềm quản lý thu phí chung cư\\n3 sprint × 2 tuần · 58 SP",
       [(m, f"{m}  {t}", c) for m, t, c in WBS])

# WBS theo sprint: lịch và user story lấy từ kế hoạch phát hành (báo cáo mục 3.2, Bảng Sprint Backlog).
WBS_SPRINT = [
    ("1", "1  Sprint 1\\n16/11 – 27/11 · 17 SP", [
        "1.1 Sprint Planning, Sprint Backlog (16/11)", "1.2 US-016 Đăng nhập (2 SP)",
        "1.3 US-017 Tài khoản, phân quyền (5 SP)", "1.4 US-001 Quản lý căn hộ (3 SP)", "1.5 US-002 Thêm hộ (2 SP)",
        "1.6 US-004 Thêm nhân khẩu (2 SP)", "1.7 US-005 Chuyển đến, chuyển đi (3 SP)", "1.8 Gói cài Windows, CI",
        "1.9 Test theo AC; demo 16 bước", "1.10 Review, Retrospective (27/11)"]),
    ("2", "2  Sprint 2\\n30/11 – 11/12 · 22 SP", [
        "2.1 Sprint Planning, Sprint Backlog (30/11)", "2.2 US-008 Khoản thu, đợt đóng góp (3 SP)",
        "2.3 US-009 Lập kỳ, tính phải thu (5 SP)", "2.4 US-010 Ghi lần nộp (5 SP)",
        "2.5 US-011 Chống ghi trùng (3 SP)", "2.6 US-003 Tìm, sửa hộ (3 SP)", "2.7 US-006 Tạm trú, tạm vắng (3 SP)",
        "2.8 Test theo AC", "2.9 UAT lần 1 – mốc M1 (11/12)", "2.10 Review, Retrospective (11/12)"]),
    ("3", "3  Sprint 3\\n14/12 – 25/12 · 19 SP", [
        "3.1 Sprint Planning, Sprint Backlog (14/12)", "3.2 US-012 Đóng góp tự nguyện (2 SP)",
        "3.3 US-014 Lọc hộ còn thiếu (5 SP)", "3.4 US-015 Thống kê thực thu (3 SP)",
        "3.5 US-007 Tra cứu, xuất DS cư dân (5 SP)", "3.6 US-013 Xuất xác nhận (2 SP)",
        "3.7 US-018 Đổi mật khẩu, cá nhân (2 SP)", "3.8 Test theo AC; đo NFR-002", "3.9 Chạy test trên MySQL",
        "3.10 Review, Retrospective (25/12)"]),
    ("4", "4  Kết thúc dự án\\n28/12 – 30/12", [
        "4.1 UAT lần 2 – mốc M2 (28/12)", "4.2 Sửa lỗi sau UAT", "4.3 Phát hành v1.0, bàn giao",
        "4.4 Báo cáo project", "4.5 Slide, video demo"]),
    ("5", "5  Xuyên suốt dự án", [
        "5.1 Product Backlog, kế hoạch phát hành", "5.2 Burndown, sổ rủi ro", "5.3 Quy ước Git, PR, review",
        "5.4 Nhật ký sử dụng AI", "5.5 Biên bản họp"]),
]
ve_wbs("WBS_theo_sprint", "WBS – Cấu trúc phân rã công việc theo sprint (Scrum, 3 sprint × 2 tuần)",
       "BlueMoon v1.0\\n16/11 – 30/12/2026 · 58 SP", WBS_SPRINT)

# ---------------------------------------------------------------- Biểu đồ trạng thái
ST = f'shape=box, style="rounded,filled", fillcolor="{PALE}", margin="0.15,0.08"'
dot("TT_trang_thai", f'''digraph G {{ {G} {TT} label="Biểu đồ trạng thái (UML) – Khoản phải thu, Kỳ thu, Phiếu thu, Hộ, Nhân khẩu, Tài khoản\\n ";
rankdir=LR; nodesep=0.45; ranksep=0.7; compound=true; {N} {E}
node [{ST}];
subgraph cluster_kpt {{ label="KhoanPhaiThu (thuphi/entity/KhoanPhaiThu.java)"; style="rounded,dashed"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=11;
  s0 [shape=circle, label="", width=0.2, style=filled, fillcolor="{NAVY}"];
  clap [label="Chưa lập được\\n(soPhaiThu = null, có lý do)"];
  thieu [label="Đã lập – còn thiếu\\n0 ≤ soDaThu < soPhaiThu"];
  du [label="Đã nộp đủ\\nsoDaThu = soPhaiThu"];
  s0 -> clap [label="lập kỳ\\n[căn hộ thiếu diện tích]"];
  s0 -> thieu [label="lập kỳ\\n[có diện tích] / phải thu =\\ndiện tích × đơn giá"];
  clap -> thieu [label="lập lại kỳ\\n[đã bổ sung diện tích]"];
  thieu -> thieu [label="ghi nộp [số tiền < còn thiếu]"];
  thieu -> du [label="ghi nộp\\n[số tiền = còn thiếu]"];
  du -> thieu [label="hủy phiếu [kỳ chưa chốt]"];
  thieu -> du [label="điều chỉnh giảm, miễn\\n[số mới = đã thu]"];
  du -> du [label="ghi nộp / từ chối\\n\\"đã nộp đủ\\"", color="{RED}", fontcolor="{RED}"];
}}
subgraph cluster_ky {{ label="KyThu (thuphi/entity/KyThu.java)"; style="rounded,dashed"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=11;
  k0 [shape=circle, label="", width=0.2, style=filled, fillcolor="{NAVY}"];
  kmo [label="Đang mở\\n(thu, sửa, hủy phiếu được)"]; kchot [label="Đã chốt sổ\\n(không đổi được phiếu nào)"]; k1 [shape=doublecircle, label="", width=0.14, style=filled, fillcolor="{NAVY}"];
  k0 -> kmo [label="lập kỳ"]; kmo -> kchot [label="chốt sổ"]; kchot -> kmo [label="mở chốt\\n[Quản trị viên]"]; kmo -> k1 [label="hủy kỳ lập nhầm\\n[chưa có phiếu thu]"];
}}
subgraph cluster_ph {{ label="LanNop, DongGop (thuphi/entity)"; style="rounded,dashed"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=11;
  l0 [shape=circle, label="", width=0.2, style=filled, fillcolor="{NAVY}"];
  hl [label="Hợp lệ"]; dh [label="Đã hủy\\n(giữ lại phiếu, có lý do)"];
  l0 -> hl [label="ghi nộp, đóng góp"]; hl -> hl [label="in phiếu / bản sao", style=dashed]; hl -> dh [label="hủy, hoặc điều chỉnh\\n(sinh phiếu mới thay thế)"];
}}
subgraph cluster_ho {{ label="Ho (cudan/entity/Ho.java)"; style="rounded,dashed"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=11;
  h0 [shape=circle, label="", width=0.2, style=filled, fillcolor="{NAVY}"];
  hmo [label="Đang ở"]; hd2 [label="Đã đóng\\n(chỉ xem lại lịch sử)"];
  h0 -> hmo [label="thêm hộ / tách hộ"]; hmo -> hd2 [label="đóng hộ, nhập vào hộ khác\\n[không còn nợ]"];
}}
subgraph cluster_nk {{ label="NhanKhau (cudan/entity/NhanKhau.java)"; style="rounded,dashed"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=11;
  n0 [shape=circle, label="", width=0.2, style=filled, fillcolor="{NAVY}"];
  o [label="Đang ở"]; di [label="Đã chuyển đi"];
  n0 -> o [label="thêm nhân khẩu /\\nchuyển đến"];
  o -> di [label="chuyển đi\\n(ghi biến động)"];
  di -> o [label="chuyển đến lại\\n(cùng mã nhân khẩu)"];
  o -> o [label="tạm trú / tạm vắng\\n(trạng thái phụ theo ngày)", style=dashed];
}}
subgraph cluster_tk {{ label="TaiKhoan (taikhoan/entity/TaiKhoan.java)"; style="rounded,dashed"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=11;
  t0 [shape=circle, label="", width=0.2, style=filled, fillcolor="{NAVY}"];
  hd [label="Hoạt động"]; kh [label="Bị khóa\\n(không đăng nhập được)"];
  t0 -> hd [label="quản trị viên đăng ký"];
  hd -> kh [label="khóa\\n[không tự khóa mình]"];
  kh -> hd [label="mở khóa"];
  hd -> hd [label="đổi vai trò / đổi mật khẩu", style=dashed];
}}
}}''')

# ---------------------------------------------------------------- Biểu đồ hoạt động ghi nộp
ACT = f'shape=box, style="rounded,filled", fillcolor="{PALE}", margin="0.15,0.06"'
DEC = f'shape=diamond, style="filled", fillcolor="{LIGHT}", fontsize=9, margin="0.02,0.02"'
dot("HD_ghi_nop_phi", f'''digraph G {{ {G} {TT} label="Biểu đồ hoạt động (UML) – UC-011 Ghi nhận nộp phí\\n(NopTienDongGopApiController → NopTienService.ghi)\\n ";
rankdir=TB; newrank=true; nodesep=0.35; ranksep=0.3; {N} {E}
node [{ACT}];
subgraph cluster_tq {{ label="Thủ quỹ"; style="rounded"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=12;
  st [shape=circle, label="", width=0.22, style=filled, fillcolor="{NAVY}"];
  a1 [label="Tìm hộ, chọn khoản còn thiếu"];
  a3 [label="Nhập số tiền, người nộp,\\nghi chú; bấm Lưu"];
  a9 [label="Xem phiếu NT-…"];
  dx [{DEC}, label="In xác\\nnhận?"];
  a10 [label="Xuất giấy xác nhận\\n(ChungTuService)"];
  en [shape=doublecircle, label="", width=0.16, style=filled, fillcolor="{NAVY}"];
}}
subgraph cluster_ht {{ label="Hệ thống"; style="rounded,filled"; fillcolor="#FAFAFA"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=12;
  a2 [label="Sinh mã phiên UUID,\\nđiền sẵn số còn thiếu"];
  a4 [label="Khóa dòng khoản phải thu\\n(db.layDeSua)"];
  d1 [{DEC}, label="Mã phiên\\nđã có?"];
  a5 [label="Báo \\"đã được lưu trước đó\\",\\nhiện lại phiếu cũ", fillcolor="#FDF3E1", color="{ACC}"];
  d2 [{DEC}, label="Số tiền > 0\\nvà ≤ còn thiếu?"];
  a6 [label="Báo lỗi cạnh ô,\\ngiữ dữ liệu đã nhập", fillcolor="#FDECEC", color="{RED}"];
  a7 [label="Cộng số đã thu;\\nghi LanNop (ma_phien UNIQUE)"];
  d3 [{DEC}, label="Lỗi CSDL?"];
  a8 [label="Hoàn tác giao dịch,\\nkhông ghi gì", fillcolor="#FDECEC", color="{RED}"];
}}
st -> a1 -> a2 -> a3 -> a4 -> d1;
{{rank=same; a5; d2;}}
d1 -> a5 [label="[có]"]; d1 -> d2 [label="[không]"];
d2 -> a6 [label="[không]"];
{{rank=same; a7; a6;}} a7 -> a6 [style=invis]; a6 -> a3 [constraint=false];
d2 -> a7 [label="[có]"]; a7 -> d3;
d3 -> a8 [label="[có]"]; a8 -> a3 [constraint=false];
d3 -> a9 [label="[không]"]; a5:w -> a9:n;
a9 -> dx; dx -> a10 [label="[có]"]; dx -> en [label="[không]"]; a10 -> en;
}}''')
