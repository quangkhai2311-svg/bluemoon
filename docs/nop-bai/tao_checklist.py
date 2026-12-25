"""Điền checklist nộp bài của Nhóm 31 từ mẫu 20261_IT3180_Nhom_XX_Checklist_Template.xlsx.

Chạy:  python tao_checklist.py <mau.xlsx> <ket_qua.xlsx>
Mẫu có sẵn số liệu của nhóm khác: mọi ô đó đều bị xóa trước khi điền. Cột của từng thành viên để trống, nhóm tự khai.
Số liệu: mã nguồn và kết quả test ngày 25/12/2026.
"""
import copy
import sys

import openpyxl
from openpyxl.styles import PatternFill
from openpyxl.utils import get_column_letter as cot

MAU, RA = sys.argv[1:3]
REPO = "https://github.com/quangkhai2311-svg/bluemoon"
KHAI = "Trịnh Quang Khải"
TV = [KHAI, "[Họ tên – BA]", "[Họ tên – Dev backend]", "[Họ tên – Dev giao diện]", "[Họ tên – Tester]"]
CHO = PatternFill("solid", fgColor="FFF2CC")  # ô nhóm phải tự điền
BC = "docs/bao-cao/BlueMoon_Bao_cao_v2.docx"

wb = openpyxl.load_workbook(MAU)


def kieu(tu, toi):
    for a in ("font", "border", "fill", "number_format", "protection", "alignment"):
        setattr(toi, a, copy.copy(getattr(tu, a)))


def don(ws, so_dong):
    """Xóa dữ liệu của nhóm trong mẫu, giữ dòng tiêu đề."""
    for r in ws.iter_rows(min_row=2):
        for c in r:
            c.value = None
            c.comment = None
            c.hyperlink = None
    if ws.max_row > so_dong:
        ws.delete_rows(so_dong + 1, ws.max_row - so_dong)


# ---------------------------------------------------------------- Thành viên
ws = wb["Thành viên & Đóng góp"]
rong = ws.max_column
don(ws, 7)
for c in range(1, rong + 1):
    kieu(ws.cell(6, c), ws.cell(7, c))
    kieu(ws.cell(5, c), ws.cell(6, c))
VAI = ["Trưởng nhóm, Scrum Master", "BA", "Dev backend", "Dev giao diện", "Tester"]
for i, (ten, vai) in enumerate(zip(TV, VAI), start=2):
    ws.cell(i, 1, ten)
    ws.cell(i, 4, vai)
    ws.cell(i, 5, 24 if i == 2 else 0)
    if i == 2:
        ws.cell(i, 2, "tqk (quangkhai2311-svg)")
    for c in range(1, rong + 1):
        if ws.cell(i, c).value is None or str(ws.cell(i, c).value).startswith("["):
            ws.cell(i, c).fill = CHO
ws.cell(1, 7, "Màn hình UI .jsx (tạo mới)")
ws.cell(1, 10, "Báo cáo kiểm thử")
ws.cell(7, 1, "Tổng cộng Nhóm 31")
ws.cell(7, 2, "5 thành viên")
for c in range(5, 11):
    ws.cell(7, c, f"=SUM({cot(c)}2:{cot(c)}6)")
ws.cell(7, 11, "Mọi commit đều từ một tài khoản git nên số commit không phản ánh đóng góp từng người. Tổng của nhóm: 77 API, 13 trang giao "
               "diện, 16 bảng CSDL, 90 tệp test. Commit đếm trên nhánh kien-truc/chua-co-15-gateway (HEAD 8807610), không tính commit gộp PR; "
               "phần sửa ngày 25/12 chưa commit.")

# ---------------------------------------------------------------- Commit, PR
ws = wb["Commits & PRs"]
PR = [
    ("Chưa qua PR", "2026-11-18 … 11-27", "0ea4cd0", "Sprint 1: tài khoản, căn hộ, hộ, nhân khẩu, biến động; gói cài đặt Windows", 3,
     "5ca75fe, 0ea4cd0, e0580fe", "US-001, 002, 004, 005, 016, 017"),
    ("PR #1", "2026-12-05", "32d9dbd", "Sprint 2: thu phí, tìm sửa hộ, tạm trú tạm vắng / sprint2/thu-phi", 5,
     "ef6baa4, 21db6cf, b87d0e8, 870c69a, 2639c5e", "US-003, 006, 008 … 011"),
    ("Chưa qua PR", "2026-12-20", "6cbc685", "Sprint 3; chuyển sang REST API + React", 1, "6cbc685", "US-007, 012 … 015, 018"),
    ("Chưa qua PR", "2026-12-21", "4756a4b", "Tách tầng entity, dto, repo, service; phân trang; sửa lỗi rà soát", 1, "4756a4b", "BUG-012 … BUG-019"),
    ("Chưa qua PR", "2026-12-21", "0cb4cc8", "Nhật ký kiểm toán, giới hạn đăng nhập, CI MySQL + Redis, cache", 4,
     "00dd930, 6411c97, 7e884b1, 0cb4cc8", "NFR-001, NFR-006"),
    ("Chưa qua PR", "2026-12-22", "7e4932b", "Hủy, điều chỉnh phiếu; chốt sổ kỳ thu; thông báo phí; test API và giao diện", 5,
     "9b961c8, 50dbd74, 1935eb1, a4e9ab4, 7e4932b", "US-010, 012, 013, 014"),
    ("Chưa qua PR", "2026-12-22", "afc51e6", "Chỉ có trên main: thêm tầng gateway theo bảng; nhánh kien-truc/chua-co-15-gateway đi theo hướng khác", 1,
     "afc51e6", "KienTrucTest"),
    ("[PR sẽ tạo]", "2026-12-22 … 12-24", "[mã commit gộp]", "DbGateway lo khóa, luật khai báo, tách, nhập, đóng hộ / kien-truc/chua-co-15-gateway", 5,
     "76e35ed, f27431e, 47688d2, 805ff81, 8807610", "NFR-004; BUG-020 … BUG-028"),
    ("[PR sẽ tạo]", "2026-12-25", "[mã commit]", "Test AC còn thiếu, ma trận AC – test, tài liệu nộp bài (chưa commit)", "[…]", "[…]", "BUG-029; checklist nộp bài"),
]
don(ws, len(PR) + 1)
for i, d in enumerate(PR, start=2):
    for c, v in zip((1, 2, 3, 4, 6, 7, 8), d):
        ws.cell(i, c, v)
        if str(v).startswith("["):
            ws.cell(i, c).fill = CHO
    ws.cell(i, 5, KHAI + " (tài khoản git)")

# ---------------------------------------------------------------- Checklist
ws = wb["Checklist"]
dau = {r: (ws.cell(r, 1).value, ws.cell(r, 2).value) for r in range(2, ws.max_row + 1)}
cao = {r: ws.row_dimensions[r].height for r in range(1, ws.max_row + 1)}
N = max(dau)
don(ws, N)
# Mẫu có 4 cột thành viên (F … I), nhóm 31 có 5 người: đẩy Ghi chú, Link sang K, L.
rong_cot = {c: ws.column_dimensions[c].width for c in "IJK"}
for r in range(1, N + 1):
    for toi, tu in ((12, 11), (11, 10), (10, 9)):
        kieu(ws.cell(r, tu), ws.cell(r, toi))
ws.column_dimensions["L"].width, ws.column_dimensions["K"].width, ws.column_dimensions["J"].width = rong_cot["K"], rong_cot["J"], rong_cot["I"]
for i, t in enumerate(TV):
    ws.cell(1, 6 + i, t)
ws.cell(1, 11, "Ghi chú")
ws.cell(1, 12, "Link sản phẩm")

# đầu mục: (yêu cầu, đã xong, ghi chú, vị trí)
D = {
    "Product Vision": (1, 1, "Tầm nhìn, mục tiêu MT-01 … MT-04, phạm vi v1.0 và ngoài phạm vi", BC + " (mục 1.1 – 1.3)"),
    "Product Backlog": (1, 1, "18 PBI ứng với 18 user story, 58 SP; Must 13, Should 5", BC + " (mục 2.5); BlueMoon_2_Epic_User_Story.xlsx"),
    "Sprint Backlogs": (3, 3, "Ba sprint, mỗi sprint có Sprint Backlog, Burndown, kiểm thử AC, kịch bản UAT",
                        "docs/sprint-1, docs/sprint-2, docs/sprint-3 (BlueMoon_SprintN_Backlog.xlsx)"),
    "User Stories": (18, 18, "18 user story, 60 tiêu chí chấp nhận Given/When/Then, từ 20 yêu cầu thô", BC + " (mục 2.4, Bảng 2.6)"),
    "Prototype / Wireframe": (13, 13, "13 trang React chạy được (đếm theo tệp *Page.jsx) và sơ đồ chuyển màn hình. Phác thảo tĩnh trước khi làm chỉ có 1 màn hình "
                              "(Ghi nộp tiền)", "frontend/src/pages/; docs/bao-cao/hinh/H6_5_chuyen_man_hinh.png, H6_6_phac_thao_ghi_nop.png"),
    "UML Diagrams": ("=COUNTIF(C8:C13,\">0\")", "=COUNTIF(D8:D13,\">0\")", "Đủ 6 loại bắt buộc; thêm biểu đồ gói, trạng thái, DFD. Vẽ từ mã, cập nhật 25/12/2026",
                     "docs/bao-cao/hinh/; docs/thiet-ke/so-do/"),
    "Use Case Diagram": (2, 2, "Tổng quan 15 use case; phân rã UC-011", "docs/bao-cao/hinh/H4_1_use_case_tong_quan.png, H4_2_phan_ra_uc011.png"),
    "Activity Diagram": (2, 2, "Quy trình thu phí; UC-011 Ghi nhận nộp phí", "docs/bao-cao/hinh/H2_1_quy_trinh_thu_phi.png; docs/thiet-ke/so-do/HD_ghi_nop_phi.png"),
    "Class Diagram": (2, 2, "Lớp phân tích toàn hệ thống; lớp thiết kế module thu phí", "docs/bao-cao/hinh/H5_2_lop_phan_tich.png, H6_3_lop_thiet_ke_thu_phi.png"),
    "Sequence Diagram": (1, 1, "UC-011 (nghiệp vụ chính). Các use case khác chưa có", "docs/bao-cao/hinh/H5_1_trinh_tu_uc011.png"),
    "Component Diagram": (1, 1, "Kèm biểu đồ gói Hình 6.2", "docs/bao-cao/hinh/H6_1_thanh_phan.png, H6_2_goi.png"),
    "Deployment Diagram": (1, 1, "Docker Compose: nginx, 2 máy chủ ứng dụng, MySQL, Redis", "docs/bao-cao/hinh/H6_7_trien_khai.png"),
    "Database ERD": (2, 2, "ERD khái niệm; lược đồ vật lý 16 bảng, đọc từ CSDL sau khi chạy Flyway V1 … V15", "docs/bao-cao/hinh/H5_3_erd_khai_niem.png, H6_4_luoc_do_csdl.png"),
    "Test": (None, None, "H2: 571 test máy chủ (560 đạt, 11 bỏ qua) và 87 test giao diện đạt. MySQL: 565 test, 559 đạt, 5 bỏ qua, 1 không đạt (BUG-030)",
             "src/test/java; frontend/src/__tests__"),
    "Test plan": (1, 1, "Phạm vi, mức kiểm thử, môi trường, tiêu chí bắt đầu và kết thúc", BC + " (mục 8.1, Bảng 8.1)"),
    "Functional test case": (451, 447, "Đơn vị 171, chức năng 159, API 121. 4 test bỏ qua trên H2 vì cần MySQL hoặc chỉ chạy khi yêu cầu", "src/test/java; docs/kiem-thu/Ma_tran_AC_Test.xlsx"),
    "UI test case": (87, 87, "Vitest, Testing Library; 10 tệp", "frontend/src/__tests__"),
    "Integration test case": (120, 113, "Đồng thời, giao dịch, cache, hiệu năng. 7 test bỏ qua trên H2 vì cần Redis thật, cần MySQL hoặc chỉ chạy khi yêu cầu", "src/test/java"),
    "Test scenario": (5, 5, "KB-01 … KB-05 đã viết, đã thử trên trình duyệt hoặc bằng test. UAT lần 2 (23 bước, 28/12) CHƯA chạy", BC + " (Bảng 8.4); docs/sprint-3/BlueMoon_Sprint3_Backlog.xlsx"),
    "Test data": (4, 4, "Dữ liệu tự tạo trong test; dữ liệu demo; 500 hộ, 12.000 lần nộp; trường hợp biên. Không có dữ liệu cá nhân thật",
                  "src/main/java/vn/edu/hust/bluemoon/khoitao/DuLieuMau.java; HieuNangTest.java; " + BC + " (Bảng 8.2)"),
    "Báo cáo kiểm thử": (1, 1, "Chương 8 của báo cáo", BC + " (Chương 8)"),
    "Test execution report": (1, 1, "Kết quả ngày 25/12/2026 theo loại test và theo use case", BC + " (mục 8.5, Bảng C.1)"),
    "Bug report": (1, 1, "31 lỗi đáng kể: 29 đã sửa, 2 còn mở (BUG-030, BUG-031)", BC + " (Bảng 8.7)"),
    "Evidence": (1, 1, "Ma trận 60 tiêu chí chấp nhận → 88 test, sinh từ kết quả chạy thật", "docs/kiem-thu/Ma_tran_AC_Test.xlsx; Ma_tran_AC_Test.md"),
    "Regression checklist": (1, 1, "5 nhóm kiểm thử lại, có thời điểm và kết quả lần cuối", BC + " (mục 8.7, Bảng 8.8)"),
    "Design pattern": (None, None, "Các mẫu đang có trong mã, kèm lý do chọn", BC + " (mục 6.2, Bảng 6.2)"),
    "Singleton": (1, 1, "Bean mặc định của Spring (15 controller, 23 service…); lớp không giữ trạng thái theo người dùng", "src/main/java/vn/edu/hust/bluemoon"),
    "MVC Architecture": (1, 1, "REST controller → service → DbGateway → repository; giao diện React tách riêng. KienTrucTest canh không gọi vượt tầng",
                         "docs/bao-cao/hinh/H6_1_thanh_phan.png; src/test/java/vn/edu/hust/bluemoon/KienTrucTest.java"),
    "Repository": (15, 15, "14 interface Spring Data JPA và 1 lớp ghi theo lô; mỗi hàm trả lời một câu hỏi (@TraLoi)", "src/main/java/vn/edu/hust/bluemoon/*/repo"),
    "Strategy": (1, 0, "Chưa áp dụng: chỉ có hai cách tính (theo diện tích, theo hộ) nên đang rẽ nhánh trong KyThuService. Dự kiến ở v2.0",
                 "src/main/java/vn/edu/hust/bluemoon/thuphi/entity/CachTinh.java"),
    "Observer": (1, 1, "Sau khi commit, BaoDaLuu phát sự kiện DaLuu; LiveService (@EventListener) đẩy SSE để màn hình khác tải lại",
                 "cauhinh/db/BaoDaLuu.java; api/live/LiveService.java"),
    "Increment cuối": (1, 0, "Mã đã chạy được nhưng CHƯA commit phần 25/12, chưa gộp vào main, chưa gắn tag v0.3.0 và chưa có người review", REPO),
    "Traceability matrix": (1, 1, "RAW → US → use case → thiết kế → mã → test", BC + " (Bảng 11.3); docs/thiet-ke/UserStory_ViTriCode.md"),
    "Deployment Guide": (1, 1, "Cài trên Windows bằng gói zip; Docker Compose cho máy chủ. Chưa có người khác cài thử (T26)", "HUONG_DAN_CAI_DAT.md; README.md"),
    "Source code + Build": (1, 1, "Maven, Vite; GitHub Actions chạy test H2, MySQL + Redis, Docker và giao diện. Lần CI đạt gần nhất trên main: 22/12/2026",
                            REPO + "; .github/workflows/kiem-thu.yml; phat-hanh/dong-goi.sh"),
    "Môi trường Deploy": (1, 1, "Docker Compose hoặc một máy Windows có Java 21. Chưa thử trên Windows thật", "docker-compose.yml; Dockerfile; nginx/; phat-hanh/"),
    "DB + account": (1, 1, "Flyway V1 … V15 tự tạo bảng. Bản demo có sẵn tài khoản 5 vai trò; bản thật tự sinh tài khoản quản trị ở lần chạy đầu",
                     "src/main/resources/db/migration; HUONG_DAN_CAI_DAT.md (mục 3)"),
    "Link demo + account": (1, 0, "Chưa có bản chạy công khai; hiện chạy cục bộ bằng chay-demo.bat", "[Link]"),
    "mức độ hoàn thành theo User Story / PBI": (None, None, "18/18 user story, 60/60 tiêu chí chấp nhận có test đạt", BC + " (Bảng 11.2)"),
    "Sprint 1": (6, 6, "US-001, 002, 004, 005, 016, 017 (17 SP)", "docs/sprint-1/BlueMoon_Sprint1_Backlog.xlsx"),
    "Sprint 2": (6, 6, "US-003, 006, 008 … 011 (22 SP)", "docs/sprint-2/BlueMoon_Sprint2_Backlog.xlsx"),
    "Sprint 3": (6, 6, "US-007, 012 … 015, 018 (19 SP). Đạt mọi tiêu chí chấp nhận, nhưng chưa đủ DoD vì chưa có người review", "docs/sprint-3/BlueMoon_Sprint3_Backlog.xlsx"),
    "Tổng hợp nhiệm vụ kỹ thuật": (None, None, "Đếm trên mã nguồn ngày 25/12/2026", BC + " (Bảng 7.3)"),
    "Xây dựng backend API": (77, 77, "77 đường dẫn trên 15 REST controller", "src/main/java/vn/edu/hust/bluemoon/api"),
    "Xây dựng giao diện UI": (13, 13, "13 trang React", "frontend/src/pages"),
    "Thiết kế cơ sở dữ liệu": (16, 16, "16 bảng, 15 migration", "src/main/resources/db/migration"),
    "Viết tài liệu": (13, 13, "Báo cáo, slide, README, hướng dẫn cài đặt, CLAUDE.md, quy tắc thiết kế, 3 tệp docs/ham, 3 Sprint Backlog, ma trận AC – test", "docs/; README.md"),
    "Kiểm thử": (90, 90, "80 tệp test Java, 10 tệp Vitest", "src/test/java; frontend/src/__tests__"),
    "Slide trình bày": (1, 1, "Bản nháp 21 slide kèm lời nói gợi ý; nhóm còn phải điền MSSV, phần đóng góp và tập trình bày", "docs/bao-cao/BlueMoon_Slide_Nhom31_v2.pptx"),
    "Video demo": (1, 0, "Chưa quay; kịch bản 5 bước ở slide 10", "[Link]"),
}
for r in sorted(dau):
    stt, ten = dau[r]
    if ten == "Sprint 2":
        them = r
    c, d, ghi, link = D.pop(ten)
    ws.cell(r, 1, stt)
    ws.cell(r, 2, ten)
    dien = {3: c, 4: d, 5: f"=IFERROR(D{r}/C{r},0)" if c is not None else None, 11: ghi, 12: link}
    for k, v in dien.items():
        ws.cell(r, k, v)
    if link == "[Link]":
        ws.cell(r, 12).fill = CHO
    if c is not None:
        for k in range(6, 11):
            ws.cell(r, k).fill = CHO
# Mẫu chỉ có hai sprint, nhóm 31 có ba: chèn dòng Sprint 3 ngay sau Sprint 2.
moi = them + 1
gia_tri = [[ws.cell(r, k).value for k in range(1, 13)] for r in range(moi, N + 1)]
for r in range(N, moi - 1, -1):
    for k in range(1, 13):
        kieu(ws.cell(r, k), ws.cell(r + 1, k))
    ws.row_dimensions[r + 1].height = cao.get(r)
for i, h in enumerate(gia_tri):
    r = moi + 1 + i
    for k, v in enumerate(h, start=1):
        ws.cell(r, k, None).value = f"=IFERROR(D{r}/C{r},0)" if k == 5 and v else v
for k in range(1, 13):
    kieu(ws.cell(them, k), ws.cell(moi, k))
c, d, ghi, link = D.pop("Sprint 3")
for k, v in zip(range(1, 13), (None, "Sprint 3", c, d, f"=IFERROR(D{moi}/C{moi},0)", None, None, None, None, None, ghi, link)):
    ws.cell(moi, k).value = v
assert not D, D.keys()
# Màu cột tỷ lệ theo số của nhóm 31: xanh = đủ, vàng = một phần, đỏ = chưa có.
for r in range(2, N + 2):
    ws.row_dimensions[r].height = 32
    c, d = ws.cell(r, 3).value, ws.cell(r, 4).value
    if c is None:
        continue
    nen, chu = ("DCFCE7", "166534") if c == d or str(c).startswith("=") else ("FEF3C7", "92400E") if d else ("FEE2E2", "991B1B")
    o = ws.cell(r, 5)
    o.fill = PatternFill("solid", fgColor=nen)
    f = copy.copy(o.font)
    o.font = openpyxl.styles.Font(name=f.name, size=f.size, bold=True, color=chu)
wb.properties.creator = wb.properties.lastModifiedBy = "Nhóm 31"
wb.save(RA)
print("Đã ghi", RA)
