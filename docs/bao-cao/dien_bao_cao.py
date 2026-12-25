"""Điền template báo cáo IT3180 bằng dữ liệu dự án BlueMoon (Nhóm 31).

Chạy:  python dien_bao_cao.py <template.docx> <output.docx>
Nhóm 31 chỉ có một thành viên. MSSV, email, lớp và các câu trả lời cá nhân đọc từ rieng.json cạnh tệp này (không commit);
thiếu khóa nào thì chỗ đó in chữ xám {{…}} để điền tay.
Số liệu: kết quả `mvn test`, Vitest và mã nguồn ngày 25/12/2026.
"""
import copy
import json
import os
import re
import sys

from docx import Document
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from docx_tool import (renumber_seq, fill_grey, fill_table, multi, put_image, remove, set_cell, set_cols,  # noqa: E402
                       set_header, set_para, set_seq, clone_after, table_of)

SRC, OUT = sys.argv[1], sys.argv[2]
HINH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "hinh")
doc = Document(SRC)
T = [None] + doc.tables
PS = doc.paragraphs
cur = 0


def P(prefix):
    global cur
    for i in range(cur, len(PS)):
        if PS[i].text.startswith(prefix):
            cur = i + 1
            return PS[i]._p
    raise KeyError(prefix)


def img(n, name, **kw):
    put_image(T[n], os.path.join(HINH, name), **kw)


# Bản sao gốc để nhân bản hình 7.x và phiếu cá nhân 11.4
FIG_TBL = copy.deepcopy(T[75]._tbl)
FIG_CAP = copy.deepcopy(T[75]._tbl.getnext())
SHEET_CAP = copy.deepcopy(T[107]._tbl.getprevious())
SHEET_TBL = copy.deepcopy(T[107]._tbl)

KHAI = "Trịnh Quang Khải"
RIENG = {}
if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), "rieng.json")):
    RIENG = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "rieng.json"), encoding="utf-8"))


def R(khoa, trong):
    return RIENG.get(khoa) or "{{" + trong + "}}"


MSSV, EMAIL, LOP = R("mssv", "MSSV"), R("email", "Email"), R("lop", "Lớp")
MUC = R("muc_sprint12", "0–3")  # mức dùng AI của phần làm ở Sprint 1, 2
NK = R("nk_sprint12", "AI-…")
KO = "Không có người thứ hai"


def bang_ai(n, rows):
    """Bảng nguồn gốc cuối mỗi chương: nhóm một người nên cột Người rà soát giống nhau ở mọi dòng."""
    fill_table(T[n], [[r[0], r[1].replace(KHAI + "; " + KHAI, KHAI), KO] + r[3:] for r in rows])


REPO = "https://github.com/quangkhai2311-svg/bluemoon"
CLAUDE = "Claude Code (Claude Opus 5.5)"
CLAUDE56 = "Claude Code (Claude Opus 5.6)"  # từ 22/12/2026
CODEX = "Codex"
BAN = "nhánh main ngày 25/12/2026"
ASTRA = "Astra 6.3"
NEON = "Neon"

# ---------------------------------------------------------------- Bìa
hp = P("Học phần:")
fill_grey(P("Nhóm\t"), "31")
fill_grey(P("Mã lớp học\t"), R("lop_hoc_phan", "Mã lớp"))
de_tai = copy.deepcopy(hp)
set_para(de_tai, "Đề tài: Phần mềm quản lý thu phí chung cư BlueMoon")
hp.addnext(de_tai)
fill_table(T[1], [
    ["1", KHAI, MSSV, EMAIL, LOP],
])

# ---------------------------------------------------------------- Thông tin sản phẩm nộp
fill_table(T[4], [
    ["1", "Repository mã nguồn và tài liệu", REPO, "Công khai"],
    ["2", "Phiên bản nộp", "Nhánh main, bản 0.3.0-sprint3", "Ngày chốt: 25/12/2026. Mọi số liệu trong báo cáo đếm trên bản này; "
     "chưa gắn tag v0.3.0"],
    ["3", "Bản demo", "Chạy cục bộ theo Bảng 9.3 (hồ sơ demo) hoặc Docker Compose", "Chưa có bản chạy công khai trên mạng"],
    ["4", "Video demo", R("video", "Link hoặc \"Không có\""), "2 phút 30 giây, có thuyết minh và phụ đề"],
    ["5", "Slide trình bày", "BlueMoon_Slide_Nhom31_v3.pptx", ""],
    ["6", "Checklist sản phẩm", "20261_IT3180_Nhom_31_Checklist.xlsx", "Bản tổng hợp ở Phụ lục F"],
    ["7", "Bảng quản lý công việc", "Sprint Backlog: BlueMoon_Sprint1_Backlog.xlsx, BlueMoon_Sprint2_Backlog.xlsx, "
     "docs/sprint-3/BlueMoon_Sprint3_Backlog.xlsx", "Công cụ: Microsoft Excel, GitHub"],
])
DEMO_MK = "Ghi trong README, mục \"Chạy bản demo\""
fill_table(T[5], [
    ["Quản trị viên", "admin", "Đặt khi cài (HUONG_DAN_CAI_DAT.md, mục 3)", "Tài khoản: tạo, gán vai trò, khóa"],
    ["Cán bộ cư dân", "canbo", DEMO_MK, "Hộ, nhân khẩu; Tra cứu cư dân, Xuất Excel"],
    ["Cán bộ thu phí", "canbothu", DEMO_MK, "Khoản thu, lập kỳ; Hộ còn thiếu"],
    ["Thủ quỹ", "thuquy", DEMO_MK, "Nộp tiền, đóng góp, giấy xác nhận"],
    ["Chỉ xem", "xem", DEMO_MK, "Thống kê thực thu; thử sửa dữ liệu bị từ chối"],
])

# ---------------------------------------------------------------- Cam kết
fill_grey(P("Chúng tôi, các thành viên nhóm"), "31")
set_para(P("Tình trạng sử dụng AI trong dự án"), "Tình trạng sử dụng AI trong dự án: ☒ Có sử dụng  ☐ Không sử dụng")
fill_table(T[6], [
    ["1", KHAI, MSSV, "Thành viên duy nhất, giữ mọi vai trò", "", "{{dd/mm/yyyy}}"],
])

# ---------------------------------------------------------------- Lời nói đầu
multi(P("[Nội dung lời nói đầu]"), [
    "Ban quản trị chung cư BlueMoon đang quản lý cư dân và thu phí bằng Excel và tin nhắn. Thông tin hộ dễ lệch khi có người "
    "chuyển đi, chuyển đến; số phải thu dễ tính nhầm; một hộ nộp nhiều lần thì dễ bị ghi sót hoặc ghi trùng; cuối kỳ phải "
    "đối chiếu bằng tay. Nhóm 31 chọn bài toán này cho project học phần IT3180 vì nó có đủ các phần của một phần mềm nghiệp vụ "
    "thật: dữ liệu cư dân, quy tắc tính tiền, giao dịch tiền và phân quyền.",
    "Nhóm 31 chỉ có một thành viên; chữ \"nhóm\" trong báo cáo này chỉ thành viên đó. Dự án làm theo Scrum rút gọn với ba sprint hai tuần (16/11 – 25/12/2026). Yêu cầu được khai phá thành 20 yêu cầu thô, chuẩn hóa "
    "thành 5 epic, 10 feature, 18 user story và 60 tiêu chí chấp nhận viết theo Given/When/Then. Mỗi tiêu chí chấp nhận có "
    "ít nhất một test tự động mang tên tiêu chí đó. Phần mềm gồm REST API Java 21, Spring Boot 4 chạy trên H2 hoặc MySQL "
    "và giao diện web React 19.",
    "Tại phiên bản nộp, cả 18 user story (58 story point) đã có mã nguồn và 60/60 tiêu chí chấp nhận có test đạt. Trên H2, 592 "
    "test phía máy chủ không có test nào hỏng (581 đạt, 11 bỏ qua vì cần MySQL, Redis hoặc chạy dài) và 114 test giao diện đều đạt. "
    "Trên MySQL 8.4 còn 1 trong 592 test chưa đạt (mục 8.5). Yêu cầu hiệu năng NFR-002 đạt 100/100 lần dưới 2 giây với 500 hộ và 12.000 giao dịch.",
    "Phần mềm phát triển theo ba giai đoạn: Sprint 1 – 3 làm đủ 18 user story; ngày 19 – 21/12 chuyển sang REST API (JWT, phân quyền "
    "động theo bảng) và giao diện React, tách tầng trong từng module; từ 22 đến 25/12 bổ sung nghiệp vụ (chủ hộ, tách, nhập, đóng hộ; "
    "hủy, điều chỉnh phiếu; đơn giá theo tháng; chốt sổ kỳ; nhật ký kiểm toán) và gom việc khóa dữ liệu, xét luật, kiểm quyền về một "
    "cổng DbGateway.",
    "Các giới hạn được ghi rõ trong báo cáo: Ban quản trị trong dự án là vai giả lập nên quy tắc thu, đơn giá do nhóm tự quy định; dự án một người nên không có người thứ "
    "hai review mã; chưa cài thử trên máy Windows thật; phần lớn mã nguồn từ Sprint 3 do công cụ AI viết (khai "
    "báo ở Chương 10).",
])

# ---------------------------------------------------------------- Thuật ngữ
fill_table(T[7], [
    ["AC", "Acceptance Criteria", "Tiêu chí chấp nhận của một user story, viết theo Given/When/Then"],
    ["AI", "Artificial Intelligence", "Trí tuệ nhân tạo; trong báo cáo chỉ các công cụ AI tạo sinh như Claude Code"],
    ["API", "Application Programming Interface", "Giao diện lập trình ứng dụng"],
    ["BCrypt", "", "Hàm băm mật khẩu có muối dùng để lưu mật khẩu tài khoản"],
    ["BQT", "Ban quản trị", "Ban quản trị chung cư BlueMoon"],
    ["CI", "Continuous Integration", "Tích hợp liên tục; ở đây là GitHub Actions chạy mvn test"],
    ["CRC", "Class-Responsibility-Collaborator", "Thẻ mô tả lớp, trách nhiệm và lớp cộng tác"],
    ["CSDL", "Cơ sở dữ liệu", "H2 (chạy thử) hoặc MySQL (dùng thật)"],
    ["DoD", "Definition of Done", "Định nghĩa hoàn thành"],
    ["DTO", "Data Transfer Object", "Đối tượng chỉ chứa dữ liệu trả về cho giao diện, đọc thẳng bằng truy vấn"],
    ["ERD", "Entity Relationship Diagram", "Biểu đồ thực thể liên kết"],
    ["Flyway", "", "Công cụ tạo và nâng cấp lược đồ CSDL theo các tệp SQL đánh số V1 … V15"],
    ["JWT", "JSON Web Token", "Chuỗi ký số chứng nhận người đã đăng nhập, gửi kèm mỗi yêu cầu API"],
    ["JPA", "Jakarta Persistence API", "Chuẩn ánh xạ đối tượng Java sang bảng CSDL, dùng qua Spring Data JPA"],
    ["Khoản phải thu", "", "Số tiền một hộ phải nộp cho một khoản thu bắt buộc trong một kỳ"],
    ["Kỳ thu", "", "Một tháng thu của một khoản thu bắt buộc; lúc lập kỳ hệ thống tính khoản phải thu của từng hộ"],
    ["Lần nộp", "", "Một lần hộ nộp tiền cho một khoản phải thu; một khoản phải thu có thể nộp nhiều lần"],
    ["Mã phiên", "", "Mã duy nhất sinh khi mở form ghi tiền, dùng để nhận ra lần lưu lặp lại"],
    ["MoSCoW", "Must, Should, Could, Won't", "Thang ưu tiên của Product Backlog"],
    ["NFR", "Non-Functional Requirement", "Yêu cầu phi chức năng"],
    ["PBI", "Product Backlog Item", "Một mục trong Product Backlog"],
    ["PR", "Pull Request", "Yêu cầu hợp nhất mã nguồn"],
    ["RBAC", "Role-Based Access Control", "Phân quyền theo vai trò; ở đây quyền ghi theo bảng dạng bang:r/w/e"],
    ["REST API", "", "Giao diện lập trình qua HTTP, trao đổi JSON; giao diện React gọi /api/**"],
    ["SP", "Story point", "Đơn vị ước lượng độ lớn tương đối của user story"],
    ["SPA", "Single-Page Application", "Ứng dụng web một trang; giao diện React đổi màn hình mà không tải lại trang"],
    ["UAT", "User Acceptance Test", "Kiểm thử chấp nhận theo kịch bản nghiệp vụ, đứng ở vai người dùng (BQT)"],
    ["UC", "Use case", "Ca sử dụng"],
    ["UML", "Unified Modeling Language", "Ngôn ngữ mô hình hóa thống nhất"],
    ["US", "User story", "Câu chuyện người dùng"],
])

# ================================================================ CHƯƠNG 1
multi(P("[Đoạn giới thiệu chương"), "Chương này trình bày bài toán quản lý thu phí ở chung cư BlueMoon theo cách hiểu của nhóm, "
      "tầm nhìn và mục tiêu đo được của sản phẩm, phạm vi phiên bản 1.0 và các bên liên quan. Các mục tiêu ở Bảng 1.2 "
      "được đối chiếu lại ở phần Kết luận.")
multi(P("[Nội dung của nhóm]"), [
    "Chung cư BlueMoon có các hộ ở theo căn hộ; mỗi tháng Ban quản trị thu phí dịch vụ theo diện tích căn hộ, một số khoản "
    "cố định theo hộ, và thỉnh thoảng mở đợt đóng góp tự nguyện (ví dụ quỹ khuyến học). BQT cũng phải cung cấp danh sách "
    "hộ, nhân khẩu, tạm trú, tạm vắng khi cơ quan chức năng yêu cầu.",
    "Hiện trạng: mọi việc làm trên Excel và tin nhắn (kịch bản AS-01 … AS-06, Bảng 2.3). Nhóm thấy bốn khó khăn có căn cứ "
    "từ đề bài và từ phần đóng vai thủ quỹ, cư dân: (1) thông tin hộ lệch khi đổi người ở; (2) tính nhầm số phải thu do sai "
    "diện tích, đơn giá hoặc lập trùng kỳ; (3) hộ nộp nhiều lần thì dễ ghi sót, ghi trùng (RAW-008, RAW-014); (4) khoản tự "
    "nguyện dễ bị hiểu là nợ (RAW-013) và đối chiếu cuối kỳ làm bằng tay, chậm.",
    "Nhu cầu: một phần mềm nội bộ cho các thành viên BQT, mỗi người dùng đúng chức năng theo nhiệm vụ, giữ được lịch sử "
    "cư trú và lịch sử từng lần nộp, tính đúng số phải thu và cho biết ngay hộ nào còn thiếu, tổng thực thu bao nhiêu.",
])
fill_table(T[8], [
    ["Dành cho (khách hàng, người dùng mục tiêu)", "Ban quản trị chung cư BlueMoon: cán bộ cư dân, cán bộ thu phí, thủ quỹ, "
     "trưởng ban"],
    ["Những người đang gặp vấn đề hoặc có nhu cầu", "Phải quản lý cư dân và thu phí bằng Excel, dễ tính nhầm, ghi trùng, "
     "khó đối chiếu và khó trả lời cơ quan chức năng"],
    ["Sản phẩm là (tên, loại sản phẩm)", "BlueMoon, phần mềm web nội bộ quản lý cư dân và thu phí chung cư"],
    ["Mang lại giá trị chính", "Biết chắc mỗi hộ phải nộp bao nhiêu, đã nộp bao nhiêu, còn thiếu bao nhiêu; hồ sơ cư dân "
     "nhất quán, tra cứu và xuất được ngay"],
    ["Khác với cách làm hoặc sản phẩm hiện có", "Excel không chặn được nhập sai, ghi trùng, không phân quyền và không giữ "
     "lịch sử thay đổi"],
    ["Điểm nổi bật của sản phẩm", "Số phải thu tự tính và chụp lại đơn giá lúc lập kỳ; bấm lưu nhiều lần vẫn chỉ ghi một "
     "lần nộp; đóng góp tự nguyện không tạo nợ; phân quyền theo chức năng"],
])
fill_grey(P("Tuyên bố tầm nhìn"), "Dành cho Ban quản trị chung cư BlueMoon đang phải quản lý cư dân và thu phí bằng Excel, "
          "BlueMoon là phần mềm web nội bộ giúp biết chắc từng hộ phải nộp, đã nộp và còn thiếu bao nhiêu, đồng thời giữ hồ "
          "sơ cư dân nhất quán. Khác với bảng tính, BlueMoon tự tính số phải thu, chặn ghi trùng tiền và chỉ cho mỗi người "
          "làm đúng việc của mình.")
fill_table(T[9], [
    ["MT-01", "Quản lý đủ hồ sơ hộ, nhân khẩu và biến động cư trú; xuất được danh sách khi cơ quan chức năng yêu cầu",
     "Số AC của Epic E1 (US-001 … US-007) có test đạt", "23/23 AC đạt"],
    ["MT-02", "Tính đúng số phải thu của từng hộ theo diện tích và đơn giá của kỳ",
     "Test US-009 với số cụ thể; so với sổ thu phí độc lập trong test mô hình (MoHinhThuPhiTest)", "100% khoản phải thu đúng công thức, sai lệch 0 đ"],
    ["MT-03", "Ghi đủ mọi lần nộp tiền, không ghi trùng, không mất",
     "Test lưu lặp, 4 lần lưu đồng thời, lỗi giữa chừng (US-010, US-011)", "0 lần nộp bị ghi trùng hoặc mất"],
    ["MT-04", "Tra cứu, lọc hộ nhanh và đúng quyền",
     "NFR-002: đo 100 lần tìm, lọc với 500 hộ, 12.000 giao dịch; NFR-001: test quyền cho 5 vai trò",
     "≥ 95/100 lần ≤ 2 giây; mọi thao tác trái quyền bị từ chối"],
])
fill_table(T[10], [
    ["Quản lý cư dân (E1)", "Căn hộ, hộ, nhân khẩu, chuyển đến, chuyển đi, tạm trú, tạm vắng; tra cứu, xuất danh sách",
     "v1.0", "Đề bài; RAW-001 … RAW-003, RAW-017, RAW-018"],
    ["Quản lý khoản thu (E2)", "Khoản thu bắt buộc, đợt đóng góp tự nguyện, lập kỳ và tính số phải thu", "v1.0",
     "Đề bài; RAW-004 … RAW-006"],
    ["Thu phí (E3)", "Ghi từng lần nộp, chống ghi trùng, ghi đóng góp, giấy xác nhận", "v1.0", "RAW-007 … RAW-009, RAW-013, RAW-014"],
    ["Tra cứu, thống kê (E4)", "Hộ còn thiếu theo kỳ, thống kê thực thu theo khoản và thời gian", "v1.0", "RAW-010, RAW-011, RAW-016"],
    ["Bảo mật truy cập (E5)", "Đăng nhập, tài khoản và phân quyền, thông tin cá nhân", "v1.0", "RAW-012, RAW-015, RAW-019, RAW-020"],
    ["Phí gửi xe; thu hộ điện, nước, internet", "Xe máy 70.000 đ, ô tô 1.200.000 đ/xe/tháng; các khoản thu hộ", "v2.0",
     "Kịch bản viễn cảnh VS-04, VS-05 (gợi mở v2.0)"],
    ["Thanh toán điện tử; nhập liệu ban đầu", "Kết nối ngân hàng, ví; nhập dữ liệu cư dân có sẵn", "Ngoài phạm vi",
     "Nhóm quyết định, lý do: ngoài khả năng kiểm thử trong học phần; nhập liệu là việc của BQT (tuyên ngôn dự án)"],
])
fill_grey(P("Phạm vi thực hiện trong học phần"), "Phiên bản 1.0 với năm epic E1 … E5, gồm 18 user story; nhóm cam kết hoàn "
          "thành trong ba sprint, từ 16/11 đến 25/12/2026.")
fill_grey(P("Nền tảng"), "Ứng dụng web chạy trên một máy trong văn phòng BQT, người dùng mở bằng trình duyệt; Java 21, "
          "Spring Boot 4 (REST API), giao diện React 19, CSDL H2 hoặc MySQL. Lý do lựa chọn ở mục 6.1.")
fill_table(T[11], [
    ["1", "Đơn giá giả lập: phí dịch vụ 7.000 đ/m², phí vệ sinh 30.000 đ/hộ", "Đề bài không cho đơn giá",
     "Chỉ phải nhập lại đơn giá trong phần mềm; không phải sửa mã nguồn", "Nhóm quy định cho dự án"],
    ["2", "Mỗi căn hộ có tối đa một hộ đang ở", "Đề bài không nói rõ", "Phải đổi quan hệ căn hộ – hộ thành 1 – n",
     "Nhóm quy định cho dự án"],
    ["3", "Kỳ thu theo tháng; số phải thu làm tròn đến đồng", "Đề bài không nêu chu kỳ và cách làm tròn",
     "Phải thêm loại kỳ (quý, năm)", "Nhóm quy định cho dự án"],
    ["4", "Không nhận số tiền nộp vượt số còn thiếu", "Đề bài không nêu quy tắc nộp thừa",
     "Phải thêm số dư chuyển kỳ sau", "Nhóm quy định cho dự án"],
    ["5", "Đóng góp tự nguyện không tạo khoản phải thu, không tính nợ", "RAW-013 (đóng vai cư dân)",
     "Báo cáo công nợ sai bản chất", "Nhóm quy định; đã thử ở UAT lần 2 (bước 9)"],
])
fill_grey(P("Ràng buộc"), "Ba sprint hai tuần, từ 16/11 đến 25/12/2026; một thành viên làm song song với lịch học; ngân sách giả "
          "định 100.000.000 đ; không dùng dữ liệu cá nhân của người thật; phải chạy được trên máy Windows của BQT.")
fill_table(T[12], [
    ["Trưởng BQT (vai giả lập: Ông Nguyễn Văn C)", "Không trực tiếp sử dụng", "Phạm vi, chi phí, nghiệm thu", "Cao",
     "Đóng vai theo tuyên ngôn dự án"],
    ["Kế toán BQT (vai giả lập: Bà Phạm Thị A)", "Trực tiếp sử dụng", "Quy tắc thu, đơn giá, số liệu khớp sổ sách", "Cao",
     "Đóng vai; nguồn của quy tắc thu và AC"],
    ["Thủ quỹ", "Trực tiếp sử dụng", "Ghi nhanh, không ghi trùng, biết ngay hộ còn thiếu", "Cao", "Đóng vai (RAW-006, 008, 014, 016)"],
    ["Cán bộ cư dân, cán bộ thu phí", "Trực tiếp sử dụng", "Hồ sơ cư dân nhất quán; lập kỳ không nhầm", "Trung bình", "Đóng vai"],
    ["Cư dân", "Không trực tiếp sử dụng", "Có xác nhận để đối chiếu; không bị tính nợ khoản tự nguyện", "Trung bình",
     "Đóng vai (RAW-009, RAW-013)"],
    ["Cơ quan chức năng (công an phường)", "Không trực tiếp sử dụng", "Danh sách nhân khẩu, tạm trú, tạm vắng đúng, đủ",
     "Thấp", "Đọc đề bài (RAW-017)"],
])
fill_grey(P("[Nhận xét: bên nào"), "Trong kịch bản, kế toán BQT nắm quy tắc thu, trưởng BQT nắm phạm vi và chi phí. Có hai lợi ích có thể xung đột: thủ quỹ muốn thao tác nhanh, ít bước kiểm tra, còn kế toán muốn chặn "
          "mọi sai lệch (ví dụ nộp vượt số còn thiếu); nhóm chọn chặn sai lệch nhưng điền sẵn số còn thiếu để vẫn nhanh. "
          "Mọi thành viên BQT đều là vai giả lập của học phần, không có khách hàng thật.")
bang_ai(13, [
    ["Phân tích bối cảnh và bài toán (1.1)", KHAI, KO, MUC, NK, "BlueMoon_4.1_Tuyen_ngon_du_an.xlsx"],
    ["Tầm nhìn và mục tiêu sản phẩm (1.2)", KHAI, KO, MUC, NK, "Tuyên ngôn dự án, mục Mục tiêu"],
    ["Phạm vi, giả định, ràng buộc (1.3)", KHAI, KO, MUC, NK, "Tuyên ngôn dự án, mục Phạm vi, Ràng buộc"],
    ["Phân tích các bên liên quan (1.4)", KHAI, KO, MUC, NK, "Tuyên ngôn dự án, mục 3"],
    ["Viết lại nội dung chương 1 trong báo cáo", CLAUDE + ", " + KHAI + " điều khiển", KO, "3",
     "AI-006", "docs/bao-cao/dien_bao_cao.py"],
])
fill_grey(P("[Nhận xét hai đến ba câu]"), "Nội dung chương lấy từ tuyên ngôn dự án do nhóm lập; phần trình bày trong báo cáo "
          "do AI soạn lại (AI-006). Năm giả định ở mục 1.3 là quy định của nhóm vì đề bài không nêu.")

# ================================================================ CHƯƠNG 2
multi(P("[Đoạn giới thiệu chương"), "Chương này đi từ nguồn yêu cầu đến Product Backlog: 20 yêu cầu thô, hai kịch bản "
      "hiện trạng và viễn cảnh, quy trình thu phí, 5 epic, 10 feature, 18 user story với 60 tiêu chí chấp nhận và ma trận "
      "truy vết hai chiều.")
fill_table(T[14], [
    ["1", "Đọc đề bài và biểu mẫu thu phí", "Đọc tài liệu", "05/10 – 09/10/2026", KHAI,
     "14 yêu cầu thô: RAW-001 … 005, 007, 011, 012, 017 … 020", "BlueMoon_1_Khai_pha_yeu_cau.xlsx, sheet Raw Log"],
    ["2", "Đóng vai thủ quỹ thu tiền một kỳ", "Đóng vai", "12/10 – 16/10/2026", KHAI,
     "RAW-006, RAW-008, RAW-016; nhu cầu ẩn RAW-014 (bấm lưu hai lần)", "Sheet Wish List"],
    ["3", "Đóng vai cư dân nhận thông báo phí", "Đóng vai", "12/10 – 16/10/2026", KHAI,
     "RAW-009 (cần xác nhận); nhu cầu ẩn RAW-013 (khoản từ thiện không phải nợ)", "Sheet Wish List"],
    ["4", "Đóng vai BQT đối chiếu cuối kỳ; đọc quy định bảo vệ dữ liệu cá nhân", "Đóng vai, đọc tài liệu",
     "19/10 – 23/10/2026", KHAI, "RAW-010, RAW-015; NFR-001, NFR-002", "Sheet NFR thô"],
])
fill_grey(P("[Nhận xét: hoạt động nào"), "Mọi vai do một người tự đóng, chưa phỏng vấn người thật. Đóng vai thủ quỹ mang lại nhiều thông tin nhất, gồm cả nhu cầu ẩn chống ghi trùng "
          "đã trở thành US-011. Đơn giá và cách xử lý hộ nộp thừa không có trong đề bài nên nhóm tự quy định "
          "(giả định 1 và 4 ở mục 1.3).")
RAW = [
    ("RAW-001", "Quản lý thông tin hộ gia đình.", "Đề bài"),
    ("RAW-002", "Biết nhân khẩu trong từng hộ.", "Đề bài"),
    ("RAW-003", "Theo dõi chuyển đến, chuyển đi, tạm trú, tạm vắng.", "Đề bài"),
    ("RAW-004", "Quản lý các khoản phí và đóng góp.", "Đề bài"),
    ("RAW-005", "Phân biệt khoản bắt buộc và tự nguyện.", "Đề bài"),
    ("RAW-006", "Tôi muốn biết ngay hộ này phải nộp bao nhiêu trong kỳ.", "Đóng vai thủ quỹ"),
    ("RAW-007", "Ghi nhận hộ đã đóng phí.", "Đề bài"),
    ("RAW-008", "Có hộ đóng hai lần mới đủ, tôi muốn giữ từng lần nộp.", "Đóng vai thủ quỹ"),
    ("RAW-009", "Tôi cần xác nhận để đối chiếu số tiền đã nộp.", "Đóng vai cư dân"),
    ("RAW-010", "Tôi muốn tìm các hộ còn thiếu theo từng kỳ.", "Đóng vai BQT"),
    ("RAW-011", "Thống kê tình hình thu.", "Đề bài"),
    ("RAW-012", "Đăng nhập và đổi mật khẩu.", "Đề bài"),
    ("RAW-013", "Đừng tính khoản từ thiện tôi không tham gia thành nợ.", "Đóng vai cư dân"),
    ("RAW-014", "Bấm lưu hai lần thì đừng ghi thành hai lần nộp.", "Đóng vai thủ quỹ"),
    ("RAW-015", "Chỉ người được phân quyền mới được xem, xuất hoặc sửa dữ liệu.", "Đóng vai BQT; quy định bảo vệ dữ liệu"),
    ("RAW-016", "Tìm hộ phải nhanh.", "Đóng vai thủ quỹ"),
    ("RAW-017", "Cung cấp thông tin hộ, nhân khẩu, tạm trú, tạm vắng cho cơ quan chức năng khi được yêu cầu.", "Đề bài"),
    ("RAW-018", "Phí dịch vụ, phí quản lý tính theo diện tích căn hộ.", "Đề bài"),
    ("RAW-019", "Quản lý thông tin cá nhân của tài khoản.", "Đề bài"),
    ("RAW-020", "Đăng ký tài khoản; chỉ truy cập được bằng tài khoản đã được cung cấp.", "Đề bài"),
]
NOTE = {"RAW-013": "Nhu cầu ẩn", "RAW-014": "Nhu cầu ẩn", "RAW-015": "Thành NFR-001", "RAW-016": "Thành NFR-002 (ngưỡng nhóm đề xuất)"}
fill_table(T[15], [[c, m, n, "Chấp nhận", NOTE.get(c, "")] for c, m, n in RAW])
fill_grey(P("Kịch bản hiện trạng ("), "Đầu tháng, cán bộ thu phí mở file Excel, chép danh sách hộ từ sheet cư dân, nhân diện "
          "tích với đơn giá cho từng hộ; nếu căn hộ vừa đổi người ở thì danh sách có thể đã lệch. BQT nhắn tin thông báo, "
          "khoản tự nguyện ghi chung với khoản bắt buộc. Hộ đến nộp, thủ quỹ gõ số tiền vào một ô; hộ nộp làm hai lần thì "
          "phải cộng tay, có lúc gõ hai lần cùng một khoản. Cuối tháng, thủ quỹ và BQT lọc bằng tay để tìm hộ còn thiếu.")
fill_grey(P("Kịch bản viễn cảnh ("), "Cán bộ thu phí chọn khoản thu, bấm lập kỳ tháng 12; hệ thống tự tính số phải thu theo "
          "diện tích hiện tại và đánh dấu hộ thiếu diện tích. Thủ quỹ tìm hộ theo mã, mở khoản còn thiếu, số tiền được điền "
          "sẵn; bấm Lưu một hay nhiều lần cũng chỉ có một lần nộp, và in được giấy xác nhận có mã giao dịch. Đóng góp tự nguyện "
          "ghi riêng theo đợt. Cuối tháng, BQT mở trang Hộ còn thiếu và trang Thống kê là có số liệu.")
fill_table(T[16], [
    ["Cập nhật hộ, nhân khẩu (AS-01 / VS-02)", "Sửa Excel, dễ lệch khi đổi người ở", "Ghi biến động, giữ lịch sử",
     "RAW-001 … RAW-003"],
    ["Cung cấp thông tin cho cơ quan chức năng (AS-02 / VS-03)", "Lọc, tổng hợp bằng tay", "Tra cứu theo tiêu chí, xuất Excel",
     "RAW-017"],
    ["Lập khoản thu theo kỳ (AS-03 / VS-04)", "Nhân tay, dễ nhầm, dễ lập trùng", "Tự tính, lập lại không trùng",
     "RAW-006, RAW-018"],
    ["Thông báo khoản cần nộp (AS-04 / VS-01)", "Khoản tự nguyện dễ hiểu là bắt buộc", "Tách loại bắt buộc / tự nguyện",
     "RAW-005, RAW-013"],
    ["Thu tiền (AS-05 / VS-05, VS-06)", "Dễ sót hoặc ghi trùng", "Ghi từng lần, chặn ghi trùng, giấy xác nhận",
     "RAW-007 … RAW-009, RAW-014"],
    ["Đối chiếu, tổng hợp (AS-06 / VS-07)", "Lọc bằng tay, chậm", "Hộ còn thiếu, thống kê thực thu",
     "RAW-010, RAW-011, RAW-016"],
])
fill_grey(P("[Giới thiệu các quy trình"), "Nhóm mô hình hóa quy trình thu phí theo kỳ vì đây là nghiệp vụ có tiền, có nhiều "
          "người tham gia và chứa ba rủi ro lớn nhất của dự án (tính sai, ghi trùng, mất lần nộp). Quy trình quản lý cư dân "
          "là cập nhật dữ liệu đơn giản nên không vẽ riêng.")
img(17, "H2_1_quy_trinh_thu_phi.png", max_h=19)
fill_grey(P("Hình 2.1"), "thu phí theo kỳ")
fill_grey(P("[Giải thích biểu đồ"), "Quy trình bắt đầu khi cán bộ thu phí lập kỳ. Điểm quyết định đầu tiên là hộ có diện "
          "tích hay không: thiếu diện tích thì đánh dấu \"chưa lập được\" thay vì ghi 0 đ. Ở làn thủ quỹ, hệ thống kiểm tra "
          "mã phiên trước: đã lưu thì báo \"đã được lưu trước đó\" và không ghi thêm; sau đó kiểm tra số tiền: không hợp lệ "
          "hoặc vượt số còn thiếu thì báo lỗi và cho nhập lại. Kết quả là lần nộp được ghi, số còn thiếu giảm, và cán bộ BQT "
          "lọc được hộ còn thiếu cuối kỳ.")
fill_table(T[18], [
    ["Lập kỳ thu (US-009)", "Khoản thu (cách tính, đơn giá), tháng, năm; danh sách hộ và diện tích căn hộ",
     "Theo diện tích: phải thu = diện tích × đơn giá, làm tròn đến đồng; cố định: = đơn giá. Bỏ qua hộ đã có khoản trong kỳ; "
     "hộ thiếu diện tích đánh dấu chưa lập được. Chụp lại diện tích, đơn giá vào khoản phải thu",
     "Kỳ thu và khoản phải thu từng hộ. Ví dụ 75,5 m² × 7.000 đ = 528.500 đ"],
    ["Ghi nộp tiền (US-010, US-011)", "Khoản phải thu, số tiền, người nộp, ghi chú, mã phiên",
     "Khóa dòng khoản phải thu; mã phiên đã có thì trả lần nộp cũ; kiểm tra 0 < số tiền ≤ còn thiếu; cộng số đã thu và "
     "ghi lần nộp trong một giao dịch",
     "Lần nộp mã NT-xxxxxx; số còn thiếu mới. Ví dụ phải thu 476.000 đ, nộp 300.000 đ, còn thiếu 176.000 đ"],
    ["Lọc hộ còn thiếu (US-014)", "Tháng, năm, khoản thu (tùy chọn)",
     "Lấy khoản phải thu của các kỳ trong tháng có số đã thu < số phải thu; cộng tổng còn thiếu",
     "Danh sách hộ, khoản, phải thu, đã nộp, còn thiếu; tổng. Demo tháng 12/2026: 6 hộ, 2.522.600 đ"],
    ["Thống kê thực thu (US-015)", "Từ ngày, đến ngày",
     "Cộng lần nộp và đóng góp có thời điểm từ 00:00 ngày đầu đến hết ngày cuối, nhóm theo khoản, tách bắt buộc / tự nguyện",
     "Bảng thực thu theo khoản, tổng từng loại, file Excel"],
])
EPIC = [
    ("E1 Quản lý cư dân", "F01 Căn hộ", "Danh mục căn hộ và diện tích", "RAW-018"),
    ("E1 Quản lý cư dân", "F02 Hồ sơ hộ", "Thêm, tìm, sửa hộ", "RAW-001, RAW-016"),
    ("E1 Quản lý cư dân", "F03 Nhân khẩu", "Thêm nhân khẩu, ghi biến động cư trú", "RAW-002, RAW-003"),
    ("E1 Quản lý cư dân", "F04 Tra cứu cư dân", "Tra cứu, xuất danh sách cư dân", "RAW-002, RAW-017"),
    ("E2 Quản lý khoản thu", "F05 Khoản thu và kỳ thu", "Tạo khoản thu, mở đợt đóng góp, tính số phải thu theo kỳ",
     "RAW-004 … RAW-006, RAW-018"),
    ("E3 Thu phí", "F06 Ghi nhận và xác nhận thu", "Ghi từng lần nộp, chống ghi trùng, ghi đóng góp, xuất xác nhận",
     "RAW-004, 005, 007, 008, 009, 013, 014"),
    ("E4 Tra cứu, thống kê", "F07 Công nợ và thống kê", "Lọc hộ còn thiếu theo kỳ, tổng thực thu theo khoản, thời gian",
     "RAW-005, RAW-010, RAW-011, RAW-016"),
    ("E5 Bảo mật truy cập", "F08 Đăng nhập", "Đăng nhập, chặn truy cập khi chưa đăng nhập", "RAW-012, RAW-015, RAW-020"),
    ("E5 Bảo mật truy cập", "F09 Đăng ký tài khoản và phân quyền", "Đăng ký tài khoản, gán quyền, khóa tài khoản",
     "RAW-015, RAW-020"),
    ("E5 Bảo mật truy cập", "F10 Tài khoản cá nhân", "Đổi mật khẩu, sửa thông tin cá nhân", "RAW-012, RAW-019"),
]
fill_table(T[19], [list(e) for e in EPIC])
US = [
    ("US-001", "F01", "Là cán bộ cư dân, tôi muốn quản lý danh mục căn hộ kèm diện tích, để làm căn cứ gắn hộ và tính phí.",
     "AC1: Given mã căn hộ chưa có, When lưu căn hộ với diện tích lớn hơn 0, Then căn hộ có trong danh mục.\nAC2: Given mã căn hộ đã có hoặc diện tích ≤ 0, When lưu, Then từ chối.\nAC3: Given căn hộ đã có, When sửa diện tích, Then các kỳ lập sau dùng diện tích mới, kỳ đã lập không đổi."),
    ("US-002", "F02", "Là cán bộ cư dân, tôi muốn thêm hộ gắn với căn hộ và người đại diện, để tra đúng hộ khi thu phí.",
     "AC1: Given căn hộ có trong danh mục và mã hộ chưa có, When lưu hộ kèm người đại diện, Then tạo hộ gắn căn hộ đó.\nAC2: Given mã hộ đã có, When lưu, Then từ chối, báo trùng.\nAC3: Given thiếu mã hộ, căn hộ hoặc người đại diện, When lưu, Then từ chối, chỉ ra trường thiếu."),
    ("US-003", "F02", "Là cán bộ cư dân, tôi muốn tìm và sửa thông tin hộ, để hồ sơ hộ luôn đúng.",
     "AC1: Given hộ tồn tại, When tìm theo mã hộ hoặc căn hộ, Then hiện đúng hộ đó.\nAC2: Given không hộ nào khớp, When tìm, Then báo không tìm thấy.\nAC3: Given hộ tồn tại, When sửa người đại diện và lưu, Then thông tin hộ được cập nhật.\nAC4: Given đang sửa hộ, When xóa trống trường bắt buộc rồi lưu, Then từ chối, giữ dữ liệu cũ.\nAC5: Given dữ liệu theo NFR-002, When đo 100 lần tìm hộ, Then đạt ngưỡng của NFR-002."),
    ("US-004", "F03", "Là cán bộ cư dân, tôi muốn thêm nhân khẩu vào hộ, để biết ai đang sống ở đó.",
     "AC1: Given hộ tồn tại, When thêm nhân khẩu đủ thông tin, Then lưu vào hộ.\nAC2: Given thiếu họ tên hoặc ngày sinh sai (tương lai, không tồn tại), When lưu, Then từ chối.\nAC3: Given mã nhân khẩu đã có, When thêm, Then từ chối."),
    ("US-005", "F03", "Là cán bộ cư dân, tôi muốn ghi chuyển đến, chuyển đi, để biết ai đang ở trong hộ.",
     "AC1: Given người đang ở hộ, When ghi chuyển đi, Then không còn trong danh sách đang ở, vẫn giữ lịch sử.\nAC2: Given hộ tồn tại, When ghi chuyển đến, Then người đó có trong danh sách hộ.\nAC3: Given đã ghi biến động, When xem lịch sử, Then thấy loại biến động, ngày hiệu lực, người ghi."),
    ("US-006", "F03", "Là cán bộ cư dân, tôi muốn ghi tạm trú, tạm vắng có thời hạn, để biết trạng thái cư trú hiện tại.",
     "AC1: Given nhân khẩu có hồ sơ, When ghi tạm trú có ngày bắt đầu và kết thúc, Then trong khoảng đó hiển thị Tạm trú.\nAC2: Given nhân khẩu đang thuộc hộ, When ghi tạm vắng có ngày bắt đầu và kết thúc, Then trong khoảng đó hiển thị Tạm vắng, vẫn thuộc hộ cũ.\nAC3: Given ngày kết thúc trước ngày bắt đầu, When lưu, Then từ chối."),
    ("US-007", "F04", "Là cán bộ cư dân, tôi muốn tra cứu và xuất danh sách hộ, nhân khẩu, tạm trú, tạm vắng, để cung cấp cho cơ quan chức năng khi được yêu cầu.",
     "AC1: Given có tiêu chí lọc (hộ, căn hộ, họ tên, loại cư trú), When tra cứu, Then hiện đúng các nhân khẩu khớp tiêu chí.\nAC2: Given danh sách đã lọc, When xuất file, Then file có đúng các dòng và cột đang hiển thị.\nAC3: Given không ai khớp tiêu chí, When tra cứu, Then báo không tìm thấy."),
    ("US-008", "F05", "Là cán bộ thu phí, tôi muốn tạo khoản thu bắt buộc hoặc mở đợt đóng góp tự nguyện, để áp đúng chính sách thu.",
     "AC1: Given mã khoản thu chưa có, When tạo và chọn bắt buộc hoặc tự nguyện, Then lưu đúng loại.\nAC2: Given đơn giá âm, When lưu, Then từ chối.\nAC3: Given mã khoản thu trùng, When lưu, Then từ chối.\nAC4: Given khoản thu tự nguyện, When mở đợt với ngày bắt đầu và ngày kết thúc, Then đợt nhận đóng góp trong khoảng thời gian đó."),
    ("US-009", "F05", "Là cán bộ thu phí, tôi muốn tính số phải thu từng hộ theo kỳ, để không tính nhầm, thu trùng.",
     "AC1: Given hộ có diện tích và khoản thu có đơn giá, When lập kỳ, Then số phải thu bằng diện tích × đơn giá.\nAC2: Given hộ đã có khoản trong kỳ, When lập lại, Then không tạo trùng.\nAC3: Given hộ thiếu diện tích, When lập kỳ, Then đánh dấu chưa lập được, không ghi 0 đ."),
    ("US-010", "F06", "Là thủ quỹ, tôi muốn ghi từng lần hộ nộp tiền, để biết đã thu và còn thiếu.",
     "AC1: Given hộ còn thiếu tiền trong kỳ, When ghi một lần nộp, Then số còn thiếu giảm đúng bằng số vừa nộp.\nAC2: Given số tiền ≤ 0 hoặc không phải số, When lưu, Then từ chối.\nAC3: Given hộ đã có lần nộp, When xem lịch sử, Then thấy hộ, khoản, kỳ, số tiền, người thu, thời điểm.\nAC4: Given đang ghi một lần nộp, When việc lưu bị lỗi giữa chừng, Then không lần nộp nào được ghi và số còn thiếu giữ nguyên.\nAC5: Given số tiền vượt số còn thiếu, When lưu, Then từ chối."),
    ("US-011", "F06", "Là thủ quỹ, tôi muốn hệ thống không ghi thêm khi tôi bấm lưu lại cùng một lần nộp, để không ghi trùng tiền.",
     "AC1: Given lần nộp đã lưu, When bấm lưu lại cùng lần nộp đó, Then không ghi thêm, số đã thu không đổi.\nAC2: Given hai lần nộp khác nhau cùng số tiền, When lưu lần lượt, Then ghi đủ cả hai."),
    ("US-012", "F06", "Là thủ quỹ, tôi muốn ghi khoản đóng góp tự nguyện, để thống kê mà không tạo nợ.",
     "AC1: Given đợt đóng góp đang mở, When ghi số tiền hộ đóng, Then lưu theo hộ và đợt.\nAC2: Given hộ không tham gia, When xem nợ, Then hộ không bị tính nợ.\nAC3: Given số tiền ≤ 0, When lưu, Then từ chối.\nAC4: Given đợt đóng góp đã kết thúc, When ghi đóng góp, Then từ chối."),
    ("US-013", "F06", "Là thủ quỹ, tôi muốn xuất xác nhận giao dịch, để cư dân đối chiếu.",
     "AC1: Given giao dịch đã lưu, When xuất xác nhận, Then có mã giao dịch, hộ, khoản, số tiền, ngày, người thu.\nAC2: Given xác nhận đã xuất, When xuất lại, Then giữ nguyên mã và số tiền, không tạo giao dịch mới."),
    ("US-014", "F07", "Là cán bộ BQT, tôi muốn lọc hộ còn thiếu theo kỳ, để nhắc đúng hộ.",
     "AC1: Given hộ mới nộp một phần, When lọc, Then hiện hộ đó với số còn thiếu bằng số phải nộp trừ số đã nộp.\nAC2: Given hộ đã nộp đủ, When lọc, Then không hiện.\nAC3: Given không hộ nào thiếu, When lọc, Then báo không có hộ còn thiếu.\nAC4: Given dữ liệu theo NFR-002, When đo 100 lần lọc, Then đạt ngưỡng của NFR-002."),
    ("US-015", "F07", "Là cán bộ BQT, tôi muốn xem tổng thực thu theo khoản và thời gian, để báo cáo.",
     "AC1: Given các giao dịch trong khoảng chọn, When thống kê, Then tổng thực thu bằng tổng các giao dịch đó.\nAC2: Given giao dịch ngoài khoảng chọn, When thống kê, Then không cộng.\nAC3: Given có cả phí bắt buộc và đóng góp tự nguyện, When thống kê, Then tách riêng hai loại."),
    ("US-016", "F08", "Là thành viên BQT, tôi muốn đăng nhập bằng tài khoản được cấp, để dùng hệ thống.",
     "AC1: Given tài khoản đang hoạt động và đúng mật khẩu, When đăng nhập, Then vào được hệ thống.\nAC2: Given sai mật khẩu, When đăng nhập, Then từ chối, không nói sai ở trường nào.\nAC3: Given chưa đăng nhập, When mở bất kỳ chức năng nào, Then yêu cầu đăng nhập."),
    ("US-017", "F09", "Là quản trị viên, tôi muốn đăng ký tài khoản và gán quyền cho từng thành viên BQT, để mỗi người chỉ dùng chức năng theo nhiệm vụ.",
     "AC1: Given tên đăng nhập chưa có, When đăng ký tài khoản và chọn vai trò, Then tài khoản đăng nhập được với quyền của vai trò đó.\nAC2: Given tài khoản chỉ có quyền xem, When sửa dữ liệu, Then từ chối.\nAC3: Given tài khoản không có quyền xem, xuất hồ sơ cư dân, When yêu cầu, Then từ chối.\nAC4: Given tài khoản đang hoạt động, When quản trị viên khóa tài khoản, Then tài khoản không đăng nhập được nữa."),
    ("US-018", "F10", "Là thành viên BQT, tôi muốn đổi mật khẩu và sửa thông tin cá nhân, để bảo vệ và giữ đúng thông tin tài khoản.",
     "AC1: Given đúng mật khẩu cũ, mật khẩu mới 8–64 ký tự, nhập lại khớp, When lưu, Then lần đăng nhập sau chỉ mật khẩu mới dùng được.\nAC2: Given sai mật khẩu cũ, nhập lại không khớp hoặc mật khẩu mới ngoài 8–64 ký tự, When lưu, Then từ chối.\nAC3: Given đang đăng nhập, When sửa họ tên, số điện thoại và lưu, Then thông tin cá nhân được cập nhật."),
]
fill_table(T[20], [[u[0], u[1], u[2], re.sub(r"(^|\n)(AC\d+):", r"\1**\2:**", u[3])] for u in US])
BACKLOG = [
    ("US-016", "Đăng nhập", "Must", 2, "–", "Mọi chức năng cần đăng nhập (RAW-020)", 1),
    ("US-017", "Đăng ký tài khoản, phân quyền", "Must", 5, "US-016", "Điều kiện của NFR-001; tách quyền từ đầu", 1),
    ("US-001", "Quản lý căn hộ", "Must", 3, "–", "Diện tích là căn cứ tính phí", 1),
    ("US-002", "Thêm hộ", "Must", 2, "US-001", "Thu phí theo hộ", 1),
    ("US-004", "Thêm nhân khẩu", "Must", 2, "US-002", "Hồ sơ cư dân cốt lõi", 1),
    ("US-005", "Ghi chuyển đến, chuyển đi", "Must", 3, "US-004", "Giữ hồ sơ hộ đúng (khó khăn 1)", 1),
    ("US-008", "Tạo khoản thu, mở đợt đóng góp", "Must", 3, "US-017", "Đầu vào của lập kỳ", 2),
    ("US-009", "Tính số phải thu", "Must", 5, "US-001, US-002, US-008", "Rủi ro tính sai (RR-02)", 2),
    ("US-010", "Ghi lần nộp", "Must", 5, "US-009", "Nghiệp vụ chính, có tiền", 2),
    ("US-011", "Chống ghi trùng lần nộp", "Must", 3, "US-010", "Rủi ro ghi trùng (RR-03)", 2),
    ("US-003", "Tìm, sửa hộ", "Should", 3, "US-002", "Cần cho thu phí nhanh (NFR-002)", 2),
    ("US-006", "Ghi tạm trú, tạm vắng", "Should", 3, "US-004", "Có cách làm tạm bằng ghi chú", 2),
    ("US-012", "Ghi đóng góp tự nguyện", "Must", 2, "US-008", "Đóng góp không được thành nợ (RAW-013)", 3),
    ("US-014", "Lọc hộ còn thiếu", "Must", 5, "US-010", "Mục đích chính của BQT khi đối chiếu", 3),
    ("US-015", "Thống kê thực thu", "Must", 3, "US-010, US-012", "Báo cáo thu cho BQT", 3),
    ("US-007", "Tra cứu, xuất danh sách cư dân", "Should", 5, "US-004, US-006", "Chỉ dùng khi cơ quan chức năng yêu cầu", 3),
    ("US-013", "Xuất xác nhận", "Should", 2, "US-010, US-012", "Cư dân có thể đối chiếu bằng phiếu ghi nhận", 3),
    ("US-018", "Đổi mật khẩu, thông tin cá nhân", "Should", 2, "US-016", "Quản trị viên đặt lại được mật khẩu thay thế", 3),
]
fill_table(T[21], [[str(i + 1), "PBI-%03d" % (i + 1), b[0], b[1], b[2], "%d SP" % b[3], b[4],
                    b[5] + " (Sprint %d)" % b[6]] for i, b in enumerate(BACKLOG)])
fill_grey(P("[Phương pháp ước lượng"), "Ước lượng bằng story point theo dãy 1, 2, 3, 5, 8, so tương đối với US-016 (2 SP). "
          "Ước lượng một lần khi lập kế hoạch đầu tiên, tổng 58 SP; một người ước lượng nên không có Planning Poker. Sau Sprint 1, velocity thực tế 17 SP được dùng "
          "để kiểm tra khối lượng Sprint 2 (22 SP) và Sprint 3 (19 SP). Không có mục nào ở mức Could hay Won't vì các yêu "
          "cầu v2.0 đã được đưa ra ngoài phạm vi từ tuyên ngôn dự án.")
TRACE = [("RAW-001", "E1", "F02", "US-002 (AC1–AC3), US-003 (AC1–AC4)"), ("RAW-002", "E1", "F03, F04", "US-004 (AC1–AC3), US-007 (AC1)"),
         ("RAW-003", "E1", "F03", "US-005 (AC1–AC3), US-006 (AC1–AC3)"), ("RAW-004", "E2, E3", "F05, F06", "US-008 (AC1–AC4), US-012 (AC3–AC4)"),
         ("RAW-005", "E2, E3, E4", "F05, F06, F07", "US-008 (AC1), US-012 (AC1–AC2), US-015 (AC3)"),
         ("RAW-006", "E2", "F05", "US-009 (AC1–AC3)"), ("RAW-007", "E3", "F06", "US-010 (AC1–AC5)"),
         ("RAW-008", "E3", "F06", "US-010 (AC1, AC3)"), ("RAW-009", "E3", "F06", "US-013 (AC1–AC2)"),
         ("RAW-010", "E4", "F07", "US-014 (AC1–AC3)"), ("RAW-011", "E4", "F07", "US-015 (AC1–AC3)"),
         ("RAW-012", "E5", "F08, F10", "US-016 (AC1–AC2), US-018 (AC1–AC2)"), ("RAW-013", "E3", "F06", "US-012 (AC2)"),
         ("RAW-014", "E3", "F06", "US-011 (AC1–AC2)"), ("RAW-015", "E5", "F08, F09", "US-016 (AC3), US-017 (AC2–AC3); NFR-001"),
         ("RAW-016", "E1, E4", "F02, F07", "US-003 (AC5), US-014 (AC4); NFR-002"), ("RAW-017", "E1", "F04", "US-007 (AC1–AC3)"),
         ("RAW-018", "E1, E2", "F01, F05", "US-001 (AC1–AC3), US-009 (AC1, AC3)"), ("RAW-019", "E5", "F10", "US-018 (AC3)"),
         ("RAW-020", "E5", "F08, F09", "US-016 (AC1, AC3), US-017 (AC1, AC4)")]
fill_table(T[22], [list(t) + ["Đã có user story"] for t in TRACE])
fill_table(T[23], [
    ["Yêu cầu thô được chấp nhận nhưng chưa có user story", "Không có (20/20 yêu cầu thô đều có user story)"],
    ["User story không xuất phát từ yêu cầu thô nào", "Không có (18/18 user story đều có cột RAW). NFR-003 (quyền xuất danh "
     "sách cư dân) do nhóm tách ra từ RAW-015 ở Sprint 3"],
    ["Yêu cầu bị loại hoặc mâu thuẫn và cách xử lý", "Không loại yêu cầu nào. Phí gửi xe và các khoản thu hộ (gợi mở ở "
     "VS-04, VS-05) đưa sang v2.0; thanh toán điện tử ngoài phạm vi. Người quyết định: " + KHAI + " (PM), ghi trong tuyên "
     "ngôn dự án"],
])
bang_ai(24, [
    ["Hoạt động khai phá (2.1)", KHAI, KO, MUC, NK, "BlueMoon_1_Khai_pha_yeu_cau.xlsx"],
    ["Yêu cầu thô, kịch bản (2.2)", KHAI, KO, MUC, NK, "Sheet Wish List, As-Is, Visionary"],
    ["Biểu đồ hoạt động, phân tích IPO (2.3)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-004",
     "docs/bao-cao/hinh/H2_1_quy_trinh_thu_phi.dot"],
    ["Epic, feature, user story, tiêu chí chấp nhận (2.4)", "Claude Opus 5.5, " + KHAI + " điều khiển", KO, "3", "AI-012",
     "BlueMoon_2_Epic_User_Story.xlsx"],
    ["Product Backlog (2.5)", KHAI, KO, MUC, NK, "Sheet Product Backlog"],
    ["Ma trận truy vết (2.6)", KHAI, KO, MUC, NK, "Sheet Traceability Matrix"],
])
fill_grey(P("[Nhận xét hai đến ba câu]"), "Các file yêu cầu (RAW, US, AC) được lập trước Sprint 1; user story và AC do AI viết từ "
          "20 yêu cầu thô (AI-012). Biểu đồ hoạt động Hình 2.1 do AI vẽ (AI-004); khi kiểm tra bằng mắt thì thấy đường "
          "\"Báo lỗi\" cắt qua ô \"Ghi lần nộp\" và đã cho vẽ lại.")

# ================================================================ CHƯƠNG 3
multi(P("[Đoạn giới thiệu chương"), "Chương này trình bày kế hoạch của dự án: vai trò, nhịp làm việc Scrum, "
      "kế hoạch ba sprint, quy ước repository, rủi ro và quy ước dùng AI. Kết quả thực tế so với kế hoạch ở Chương 11.")
fill_table(T[25], [
    [KHAI, "Product Owner, Scrum Master, Developer", "Toàn bộ: yêu cầu, kế hoạch, thiết kế, mã nguồn, kiểm thử, tài liệu",
     "Mọi sản phẩm của dự án", "Không có"],
])
fill_grey(P("[Căn cứ phân vai"), "Nhóm chỉ có một thành viên nên một người giữ mọi vai trò. Các file kế hoạch vẫn ghi việc theo vai (BA, "
          "Dev, Tester) để tách loại công việc, không phải để chỉ nhiều người. Hệ quả: không có người dự phòng và không có người thứ "
          "hai kiểm tra chéo; phần này được bù bằng test tự động, CI và việc cho AI rà soát lại mã.")
fill_table(T[26], [
    ["Lập kế hoạch sprint (Sprint Planning)", "Thứ Hai đầu sprint theo lịch (16/11, 30/11, 14/12)",
     "Chốt mục tiêu, chọn user story, chia task ≤ 3 giờ", "Sheet Sprint Backlog, Lịch sprint"],
    ["Cập nhật tiến độ (Daily Scrum hoặc tương đương)", "Không họp vì chỉ có một người; cập nhật khi xong task",
     "Đổi trạng thái task, ghi giờ còn lại", "Trạng thái task, Burndown"],
    ["Sơ kết sprint (Sprint Review)", "Thứ Sáu cuối sprint (27/11, 11/12, 25/12); UAT 11/12 và 25/12",
     "Chạy lại theo kịch bản, ghi phần đạt và chưa đạt", "Sheet Sprint Review, Kịch bản UAT"],
    ["Rút kinh nghiệm (Sprint Retrospective)", "Sau Sprint Review, 30 phút", "Làm tốt, chưa tốt, sẽ thử",
     "Sheet Retrospective"],
])
fill_grey(P("Công cụ và kênh trao đổi"), "Sprint Backlog, Burndown và báo cáo tuần trong file Excel từng sprint; mã nguồn, "
          "Pull Request và CI trên GitHub; không có kênh trao đổi nội bộ vì chỉ có một thành viên.")
DOD = [
    ("CI (test H2, MySQL + Redis, Docker, giao diện) xanh trước khi phát hành", "Trạng thái GitHub Actions"),
    ("Mọi AC của story có test tự động mang tên AC và chạy qua", "docs/kiem-thu/Ma_tran_AC_Test.xlsx, sinh từ kết quả chạy test"),
    ("Báo lỗi bằng tiếng Việt, đúng ô nhập sai, không mất dữ liệu đã nhập", "Thử trên trình duyệt; test kiểm tra tên ô"),
    ("Đúng phân quyền (NFR-001); xuất file chỉ cho người có nhiệm vụ (NFR-003)", "Test phân quyền cho 5 vai trò"),
    ("Tiền tính bằng đồng, làm tròn đến đồng; báo cáo cộng đúng từng giao dịch", "Test với số cụ thể"),
    ("Đã thử trên trình duyệt: luồng thành công và ít nhất một luồng lỗi", "Ghi vào Sprint Backlog"),
    ("Chạy được trên cả H2 và MySQL", "Chạy mvn test với cấu hình MySQL"),
    ("Phần có AI hỗ trợ đã ghi nhật ký AI", "Phụ lục A"),
]
fill_table(T[27], [[str(i + 1), a, b, KHAI] for i, (a, b) in enumerate(DOD)])
fill_table(T[28], [
    ["1", "16/11 – 27/11", "BQT đăng nhập đúng quyền; cán bộ cư dân quản lý được căn hộ, hộ, nhân khẩu, chuyển đến, chuyển đi",
     "PBI-001 … PBI-006", "17 SP, 19 AC", "Demo 16 bước: đăng nhập, phân quyền, căn hộ, hộ, nhân khẩu"],
    ["2", "30/11 – 11/12", "Lập kỳ tính đúng số phải thu; thủ quỹ ghi được từng lần nộp, không ghi trùng",
     "PBI-007 … PBI-012", "22 SP, 22 AC", "UAT lần 1 (mốc M1, 11/12), kịch bản 22 bước"],
    ["3", "14/12 – 25/12", "BQT biết hộ nào còn thiếu và tổng thực thu; thủ quỹ ghi đóng góp, xuất xác nhận; tra cứu, xuất "
     "danh sách cư dân", "PBI-013 … PBI-018", "19 SP, 19 AC", "UAT lần 2 (mốc M2), kịch bản 23 bước, chạy 25/12"],
])
fill_grey(P("[Cách xác định khối lượng"), "Một người, khoảng 50 giờ mỗi sprint hai tuần theo Sprint Backlog; khối "
          "lượng mỗi sprint giữ ở 17–22 SP và 50–55 giờ task. Story Must làm trước để nếu trễ chỉ dời story Should.")
fill_grey(P("Bảng 3.4"), "3")
TASKS = [
    ("T01", "Chung", "Nhận biên bản UAT lần 1, lập danh sách lỗi và yêu cầu thay đổi", "PM, BA", "1,5", "–"),
    ("T02", "Chung", "Sửa lỗi UAT lần 1 (giữ chỗ)", "Dev backend, Dev giao diện", "4", "T01"),
    ("T03", "US-012", "Bảng đóng góp; chỉ nhận trong thời gian đợt, số tiền > 0, mã phiên duy nhất", "Dev backend", "2,5", "–"),
    ("T04", "US-012", "Trang đợt đóng góp: form ghi, tổng đã nhận, danh sách", "Dev giao diện", "2,5", "T03"),
    ("T05", "US-012", "Kiểm thử AC1–AC4; ngày cuối đợt; lưu lại cùng form", "Tester", "1,5", "T04"),
    ("T06", "US-013", "Mã giao dịch NT-/DG-; số tiền bằng chữ", "Dev backend", "1,5", "–"),
    ("T07", "US-013", "Giấy xác nhận in được; chỉ người thu tiền xuất được", "Dev giao diện", "2", "T06"),
    ("T08", "US-013", "Kiểm thử AC1–AC2, số tiền bằng chữ, phân quyền", "Tester", "1", "T07"),
    ("T09", "US-014", "Lọc khoản phải thu còn thiếu theo tháng, năm, khoản thu", "Dev backend", "2", "–"),
    ("T10", "US-014", "Trang Hộ còn thiếu", "Dev giao diện", "2", "T09"),
    ("T11", "US-014", "Kiểm thử AC1–AC3; đo hiệu năng AC4", "Tester", "1,5", "T10"),
    ("T12", "US-015", "Cộng thực thu theo khoản trong khoảng ngày, tách bắt buộc / tự nguyện", "Dev backend", "2", "T03"),
    ("T13", "US-015", "Trang Thống kê thực thu, xuất Excel", "Dev giao diện", "2", "T12, T16"),
    ("T14", "US-015", "Kiểm thử AC1–AC3, ngày sai, file Excel", "Tester", "1", "T13"),
    ("T15", "US-007", "Tra cứu nhân khẩu theo hộ, căn hộ, họ tên, loại cư trú hôm nay", "Dev backend", "3", "–"),
    ("T16", "US-007", "Ghi file .xlsx không thêm thư viện", "Dev backend", "2", "–"),
    ("T17", "US-007", "Trang Tra cứu cư dân, nút Xuất Excel theo quyền", "Dev giao diện", "2", "T15, T16"),
    ("T18", "US-007", "Kiểm thử AC1–AC3, ký tự đặc biệt, quyền xuất", "Tester", "2", "T17"),
    ("T19", "US-018", "Đổi mật khẩu, sửa họ tên, số điện thoại", "Dev backend", "1,5", "–"),
    ("T20", "US-018", "Trang Thông tin cá nhân", "Dev giao diện", "1", "T19"),
    ("T21", "US-018", "Kiểm thử AC1–AC3, biên 7/8/64/65 ký tự", "Tester", "1", "T20"),
    ("T22", "Chung", "Quyền xuất danh sách cư dân (NFR-003)", "Dev backend", "1", "–"),
    ("T23", "Chung", "Dữ liệu demo, README, phiên bản 0.3.0, kịch bản UAT lần 2", "BA", "2", "T03 … T22"),
    ("T24", "Chung", "Chạy toàn bộ test trên MySQL", "Tester", "1", "T05 … T21"),
    ("T25", "Chung", "Đọc lại mã Sprint 3 và PR Sprint 2 (không có người thứ hai)", "Cả nhóm", "3", "T24"),
    ("T26", "Chung", "Cài bản 0.3.0 trên máy Windows", "Tester", "1,5", "T23"),
    ("T27", "Chung", "Chạy kịch bản UAT lần 2", "BA, Tester", "1", "T23"),
    ("T28", "Chung", "Sơ kết sprint, rút kinh nghiệm", "Cả nhóm", "2", "T25"),
    ("T29", "US-010", "Phát sinh: mã giao dịch không xuống dòng ở lịch sử nộp tiền", "Dev giao diện", "0,5", "–"),
]
fill_table(T[29], [["T3-" + t[0][1:], t[1], t[2], KHAI, t[4], t[5]] for t in TASKS])
fill_grey(P("Link repository"), REPO)
put_tree = T[30]
set_cell(put_tree._tbl.find(qn("w:tr")).find(qn("w:tc")), "\n".join([
    "bluemoon/",
    "├─ src/main/java/vn/edu/hust/bluemoon/",
    "│  ├─ api/        15 REST controller chia theo cudan/, thuphi/, taikhoan/; live/ (SSE); lỗi JSON",
    "│  ├─ cauhinh/    db/ (DbGateway, KiemTraCuoi, @TheoLuat), baomat/ (JWT, @YeuCauQuyen), cache/",
    "│  ├─ chung/      ThucThe, BangEntity, Chuoi, PhanTrang, SoTien, XuatExcel; rangbuoc/",
    "│  ├─ cudan/      entity/ truyvan/ repo/ dto/ service/: căn hộ, hộ, nhân khẩu, tạm trú, tra cứu (E1)",
    "│  ├─ thuphi/     entity/ truyvan/ repo/ dto/ service/: khoản thu, kỳ, nộp tiền, đóng góp, công nợ (E2–E4)",
    "│  ├─ taikhoan/   entity/ truyvan/ repo/ dto/ service/: tài khoản, vai trò, cá nhân (E5)",
    "│  ├─ tongquan/   số liệu trang chủ",
    "│  └─ khoitao/    DuLieuMau (dữ liệu demo)",
    "├─ src/main/resources/db/migration/  Flyway V1 … V15",
    "├─ src/test/java/...               81 tệp có test (592 test), đặt tên theo AC",
    "├─ frontend/    React 19 + Vite: 13 trang, api.js gắn JWT; 114 test Vitest",
    "├─ Dockerfile, docker-compose.yml, nginx/   triển khai bằng Docker",
    "├─ phat-hanh/   dong-goi.sh đóng gói jar kèm giao diện và các tệp .bat cho Windows",
    "├─ scripts/     sao lưu, khôi phục CSDL",
    "├─ docs/        ham/ (hợp đồng hàm), kiem-thu/ (ma trận AC – test), thiet-ke/, sprint-1 … 3/, bao-cao/",
    "├─ .github/workflows/kiem-thu.yml  CI: test H2, MySQL + Redis, Docker, giao diện",
    "├─ CLAUDE.md, QUY_TAC_THIET_KE.md   quy tắc viết mã",
    "├─ README.md, HUONG_DAN_CAI_DAT.md",
    "└─ pom.xml      Maven, phiên bản 0.3.0-sprint3",
]), mono=True)
fill_table(T[31], [
    ["Nhánh chính", "main là bản nộp; việc lớn làm trên nhánh riêng rồi gộp", "main"],
    ["Đặt tên nhánh", "sprintN/<mô-tả-ngắn>, mỗi task hoặc nhóm task một nhánh", "sprint2/thu-phi, sprint3/bao-cao-tra-cuu, kien-truc/chua-co-15-gateway"],
    ["Thông điệp commit", "Tiếng Việt, nêu user story hoặc phần được sửa", "US-011: mở lại nút Lưu khi quay lại trang ghi nộp bằng nút Back"],
    ["Pull request", "Dùng ở Sprint 2; từ Sprint 3 đẩy thẳng vì không có người review, CI chạy sau mỗi lần đẩy", "quangkhai2311-svg/bluemoon#1 (Sprint 2)"],
    ["Rà soát và hợp nhất", "Không có người thứ hai để review; thay bằng test, CI và rà soát bằng AI", "AI-009, AI-011, AI-013, AI-016"],
    ["Đánh dấu phiên bản", "Tag vX.Y.Z-sprintN cuối mỗi sprint, kèm gói cài đặt ở Releases", "v0.1.0-sprint1, v0.2.0-sprint2"],
    ["Ghi nhận phần có AI hỗ trợ", "Phụ lục A; commit có AI viết ghi dòng Co-Authored-By", "Commit 65d976f, 94d72fd"],
])
fill_grey(P("Tích hợp liên tục"), "GitHub Actions (.github/workflows/kiem-thu.yml) chạy bốn việc sau mỗi lần đẩy mã: "
          "test trên H2, test trên MySQL 8.4 với Redis 7, dựng Docker, test và dựng giao diện. Lần chạy tự động ngày 25/12 trên main hỏng ở hai việc test máy chủ vì BUG-036, BUG-037; hai lỗi đã sửa và kiểm lại trong Docker (Linux).")
RISK = [
    ("RR-01", "BQT đổi quy tắc thu hoặc chậm chốt đơn giá sau khi đã chốt backlog", "Trung bình", "Cao",
     "Chốt AC của US-008 … US-011 trước Sprint 2; đơn giá nhập trong phần mềm, không viết cứng",
     "Ghi thành yêu cầu thay đổi, đánh giá tác động rồi mới nhận vào sprint", KHAI),
    ("RR-02", "Tính sai số phải thu do diện tích, đơn giá nhập sai hoặc thiếu", "Trung bình", "Cao",
     "Chặn diện tích ≤ 0, đơn giá âm; test dữ liệu biên; chụp lại đơn giá lúc lập kỳ",
     "Sửa đơn giá, lập kỳ mới; kỳ đã lập giữ nguyên để truy vết", KHAI),
    ("RR-03", "Ghi trùng hoặc mất một lần nộp khi lưu lỗi hay bấm lưu nhiều lần", "Trung bình", "Cao",
     "Một giao dịch CSDL; khóa dòng; mã phiên duy nhất; test lưu lặp, đồng thời, lỗi giữa chừng",
     "Đối chiếu lịch sử lần nộp với sổ thủ quỹ, sửa bằng bút toán ghi thêm", KHAI),
    ("RR-04", "Bận học, thi; việc dồn cuối sprint, không có người dự phòng", "Cao", "Trung bình",
     "Chia task ≤ 3 giờ, bắt đầu ngay ngày đầu sprint; làm story Must trước",
     "Dời story Should sang sprint sau; dùng khoản dự phòng", KHAI),
    ("RR-05", "Lộ thông tin cá nhân của cư dân do phân quyền xem, xuất chưa chặt", "Thấp", "Cao",
     "Phân quyền theo chức năng; quyền xuất riêng (NFR-003); test cho 5 vai trò",
     "Khóa tài khoản liên quan, sửa quyền, báo BQT", KHAI),
    ("RR-06", "Dùng mã nguồn, tài liệu do AI sinh mà không hiểu hoặc không kiểm chứng", "Trung bình", "Cao",
     "Quy ước 3.6: ghi nhật ký; test theo AC viết từ đặc tả; mỗi hàm có hợp đồng trong docs/ham",
     "Đọc lại, bỏ hoặc viết lại phần không giải thích được", KHAI),
]
fill_table(T[32], [list(r) for r in RISK])
fill_grey(P("Công cụ được sử dụng"), "Claude Code (Claude Opus 5.5, từ 22/12 là 5.6), dùng dạng tác tử (agent) chạy trên máy cá nhân, có quyền đọc, sửa mã nguồn và "
          "chạy lệnh; " + ASTRA + ", " + NEON + " và Codex dùng ở một số đợt sửa mã (Bảng 10.1).")
fill_table(T[33], [
    ["Yêu cầu", "Gợi ý câu hỏi khai phá, soát AC thiếu trường hợp ngoại lệ", "Quyết định phạm vi, ưu tiên; thay lời BQT",
     "Đối chiếu với nguồn RAW"],
    ["Phân tích, thiết kế", "Vẽ biểu đồ từ đặc tả đã có; gợi ý phương án", "Chọn công nghệ, kiến trúc",
     "Đối chiếu từng bước với đặc tả và mã nguồn"],
    ["Mã nguồn", "Viết mã theo user story và AC đã chốt", "Gộp mã khi không ai giải thích được",
     "Chạy toàn bộ test, thử trên trình duyệt, rà soát bằng công cụ AI khác"],
    ["Kiểm thử", "Viết test từ AC, dữ liệu thử", "Tự quyết kết quả mong đợi khác AC",
     "So test với AC; cố ý làm hỏng mã để xem test có bắt được"],
    ["Tài liệu, báo cáo", "Soạn bản nháp từ dữ liệu dự án", "Tự điền ý kiến cá nhân",
     "Đọc lại, đối chiếu số liệu với kết quả chạy"],
])
fill_grey(P("Quy định chung"), "Mỗi lần dùng AI có ảnh hưởng tới sản phẩm ghi một dòng nhật ký (Phụ lục A) trong ngày; "
          "không đưa dữ liệu cá nhân thật, mật khẩu, khóa truy cập vào AI; người dùng AI chịu trách nhiệm như phần mình tự viết.")
bang_ai(34, [
    ["Tổ chức, quy trình, định nghĩa hoàn thành (3.1, 3.2)", KHAI, KO, MUC, NK, "Sheet Definition of Done các sprint"],
    ["Kế hoạch sprint, Sprint Backlog (3.3)", KHAI, KO, MUC, NK, "BlueMoon_Sprint1/2_Backlog.xlsx"],
    ["Sprint Backlog Sprint 3", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-003", "docs/sprint-3/BlueMoon_Sprint3_Backlog.xlsx"],
    ["Cấu trúc và quy ước repository (3.4)", KHAI, KO, MUC, NK, "README.md, mục Quy ước làm việc"],
    ["Phân tích rủi ro (3.5)", KHAI, KO, MUC, NK, "BlueMoon_4.3_Ke_hoach_quan_ly_rui_ro.xlsx"],
    ["Quy ước sử dụng AI (3.6)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-006", "Mục 3.6"],
])
fill_grey(P("[Nhận xét hai đến ba câu]"), "Sprint Backlog Sprint 3 do AI lập từ kế hoạch dự án và cập nhật theo kết quả chạy "
          "test (AI-003). Quy ước 3.6 được viết lại khi làm báo cáo, không có văn bản riêng từ đầu dự án.")

# ================================================================ CHƯƠNG 4
multi(P("[Đoạn giới thiệu chương"), "Chương này mô tả hệ thống làm gì: 5 tác nhân, 15 use case, đặc tả chi tiết use case "
      "cốt lõi UC-011 Ghi nhận nộp phí, quy tắc nghiệp vụ, phân quyền và yêu cầu phi chức năng.")
fill_table(T[35], [
    ["1", "Thành viên BQT", "Tác nhân tổng quát của mọi người dùng có tài khoản", "Đăng nhập, đổi mật khẩu, sửa thông tin cá nhân"],
    ["2", "Quản trị viên", "Người quản lý tài khoản của BQT", "Tạo tài khoản, gán vai trò, khóa tài khoản; có mọi quyền"],
    ["3", "Cán bộ cư dân", "Người giữ hồ sơ cư dân", "Quản lý căn hộ, hộ, nhân khẩu, biến động; tra cứu, xuất danh sách"],
    ["4", "Cán bộ thu phí", "Người lập chính sách thu", "Tạo khoản thu, mở đợt đóng góp, lập kỳ; xem hộ còn thiếu"],
    ["5", "Thủ quỹ", "Người nhận tiền", "Ghi lần nộp, ghi đóng góp, xuất giấy xác nhận; xem công nợ, thống kê"],
    ["6", "Chỉ xem (thành viên BQT khác)", "Người theo dõi", "Xem hồ sơ, thu phí, thống kê; không sửa được gì"],
])
fill_grey(P("[Quan hệ giữa các tác nhân"), "Quản trị viên, Cán bộ cư dân, Cán bộ thu phí, Thủ quỹ và Chỉ xem đều là "
          "Thành viên BQT (quan hệ tổng quát hóa), nên đều dùng được UC-001 và UC-003. Cán bộ thu phí và Thủ quỹ được tách "
          "thành hai tác nhân để người lập khoản thu khác người nhận tiền.")
UC = [
    ("UC-001", "Đăng nhập", "Vào hệ thống bằng tài khoản được cấp", "Thành viên BQT", "US-016", "Thấp"),
    ("UC-002", "Quản lý tài khoản, phân quyền", "Tạo tài khoản, gán vai trò, khóa", "Quản trị viên", "US-017", "Trung bình"),
    ("UC-003", "Đổi mật khẩu, thông tin cá nhân", "Tự đổi mật khẩu, họ tên, điện thoại", "Thành viên BQT", "US-018", "Thấp"),
    ("UC-004", "Quản lý căn hộ", "Danh mục căn hộ và diện tích", "Cán bộ cư dân", "US-001", "Thấp"),
    ("UC-005", "Quản lý hộ", "Thêm, tìm, sửa hộ", "Cán bộ cư dân", "US-002, US-003", "Trung bình"),
    ("UC-006", "Quản lý nhân khẩu, chuyển đến, chuyển đi", "Thêm nhân khẩu, ghi biến động", "Cán bộ cư dân", "US-004, US-005", "Trung bình"),
    ("UC-007", "Ghi tạm trú, tạm vắng", "Ghi có thời hạn, trạng thái cư trú hôm nay", "Cán bộ cư dân", "US-006", "Trung bình"),
    ("UC-008", "Tra cứu, xuất danh sách cư dân", "Lọc nhân khẩu, xuất Excel", "Cán bộ cư dân", "US-007", "Trung bình"),
    ("UC-009", "Quản lý khoản thu, đợt đóng góp", "Khoản bắt buộc, tự nguyện, đợt", "Cán bộ thu phí", "US-008", "Trung bình"),
    ("UC-010", "Lập kỳ thu", "Tính số phải thu từng hộ", "Cán bộ thu phí", "US-009", "Cao"),
    ("UC-011", "Ghi nhận nộp phí", "Ghi từng lần nộp, chống ghi trùng", "Thủ quỹ", "US-010, US-011", "Cao"),
    ("UC-012", "Ghi đóng góp tự nguyện", "Ghi theo hộ và đợt", "Thủ quỹ", "US-012", "Trung bình"),
    ("UC-013", "Xuất xác nhận giao dịch", "Giấy xác nhận có mã giao dịch", "Thủ quỹ", "US-013", "Thấp"),
    ("UC-014", "Lọc hộ còn thiếu", "Theo kỳ, theo khoản thu", "Cán bộ thu phí, Thủ quỹ", "US-014", "Trung bình"),
    ("UC-015", "Thống kê thực thu", "Theo khoản, khoảng thời gian, xuất Excel", "Thành viên BQT có quyền xem thu phí", "US-015", "Trung bình"),
]
fill_table(T[36], [list(u) for u in UC])
img(37, "H4_1_use_case_tong_quan.png", max_h=20)
fill_grey(P("[Giải thích: phân nhóm"), "Use case chia theo ba module: cư dân (UC-004 … UC-008) của Cán bộ cư dân, thu phí "
          "(UC-009 … UC-015) của Cán bộ thu phí và Thủ quỹ, tài khoản (UC-001 … UC-003). Đăng nhập là tiền điều kiện nên "
          "không nối «include» với các use case khác. Quan hệ cần chú ý: UC-013 Xuất xác nhận «extend» UC-011 và UC-012, "
          "chỉ xảy ra khi thủ quỹ chọn in.")
img(38, "H4_2_phan_ra_uc011.png", max_h=12)
fill_grey(P("Hình 4.2"), "UC-011 Ghi nhận nộp phí")
fill_grey(P("[Giải thích: vì sao"), "UC-011 là use case phức tạp nhất và chứa ba mục đích người dùng khác nhau: tìm khoản "
          "phải thu của hộ, ghi một lần nộp, xem lịch sử nộp. Chống ghi trùng không phải mục đích riêng của người dùng nên "
          "được mô tả bằng nhánh 7a trong đặc tả, không tách thành use case.")
fill_grey(P("Bảng 4.3"), "UC-011 Ghi nhận nộp phí")
fill_table(T[39], [
    ["Mã, tên use case", "UC-011 Ghi nhận nộp phí"],
    ["Tác nhân chính", "Thủ quỹ (Quản trị viên cũng thực hiện được)"],
    ["User story liên quan", "US-010, US-011"],
    ["Mô tả", "Thủ quỹ ghi một lần hộ nộp tiền cho một khoản phải thu; hệ thống giảm số còn thiếu và không bao giờ ghi trùng "
     "cùng một lần nộp"],
    ["Tiền điều kiện", "Thủ quỹ đã đăng nhập; kỳ thu đã lập và khoản phải thu của hộ còn thiếu tiền"],
    ["Quy tắc nghiệp vụ áp dụng", "QT-04, QT-05, QT-06, QT-07"],
    ["Hậu điều kiện khi thành công", "Có một lần nộp mới mã NT-xxxxxx; số đã thu tăng đúng số vừa nộp; trạng thái khoản "
     "phải thu cập nhật (Đã nộp đủ khi còn thiếu bằng 0)"],
    ["Hậu điều kiện khi không thành công", "Không có lần nộp nào được ghi; số đã thu, số còn thiếu giữ nguyên"],
])
fill_table(T[40], [
    ["1", "Thủ quỹ", "Mở Nộp tiền, chọn hộ, bấm \"Ghi nộp\" ở khoản phải thu còn thiếu"],
    ["2", "Hệ thống", "Tạo mã phiên mới cho form (trình duyệt sinh UUID), điền sẵn số còn thiếu và tên người đại diện"],
    ["3", "Hệ thống", "Hiển thị form cùng phải thu, đã thu, còn thiếu và các lần đã nộp"],
    ["4", "Thủ quỹ", "Nhập số tiền, người nộp, ghi chú; bấm \"Lưu giao dịch nộp tiền\""],
    ["5", "Hệ thống", "Nhận yêu cầu và mở một giao dịch CSDL"],
    ["6", "Hệ thống", "Khóa dòng khoản phải thu để không ai ghi cùng lúc"],
    ["7", "Hệ thống", "Kiểm tra mã phiên chưa được dùng"],
    ["8", "Hệ thống", "Kiểm tra số tiền là số nguyên đồng, lớn hơn 0 và không vượt số còn thiếu"],
    ["9", "Hệ thống", "Cộng số đã thu, cập nhật trạng thái khoản phải thu"],
    ["10", "Hệ thống", "Ghi lần nộp (mã phiên, số tiền, người nộp, người thu, thời điểm); kết thúc giao dịch"],
    ["11", "Hệ thống", "Báo \"Đã ghi nhận nộp …\", cập nhật bảng công nợ và lịch sử; phiếu thu xem được ngay"],
])
fill_table(T[41], [
    ["1a", "Hộ không có khoản nào còn thiếu", "Không hiện nút \"Ghi nộp\"", "Kết thúc"],
    ["4a", "Thủ quỹ bấm \"Hủy\"", "Đóng form, không ghi gì", "Kết thúc"],
    ["7a", "Mã phiên đã có (yêu cầu bị gửi lại: bấm đúp, mạng chập chờn)", "Không ghi thêm; trả lần nộp cũ, báo \"Giao dịch "
     "này đã được ghi nhận trước đó\"", "Kết thúc"],
    ["8a", "Số tiền trống, ≤ 0, không phải số hoặc có phần lẻ", "Báo lỗi cạnh ô Số tiền, giữ dữ liệu đã nhập", "Bước 4"],
    ["8b", "Số tiền vượt số còn thiếu", "Báo \"Số tiền vượt số còn thiếu (…)\" cạnh ô, giữ dữ liệu", "Bước 4"],
    ["10a", "CSDL lỗi giữa chừng", "Hoàn tác cả giao dịch: không có lần nộp, số còn thiếu giữ nguyên; báo lỗi", "Kết thúc"],
])
fill_grey(P("Bảng 4.4"), "UC-011")
fill_table(T[42], [
    ["1", "Số tiền", "Số tiền hộ nộp lần này (đồng)", "Có", "Số nguyên đồng; chấp nhận \"500.000\", \"500,000\", \"500 000\"; "
     "0 < số tiền ≤ số còn thiếu", "300.000"],
    ["2", "Người nộp", "Họ tên người mang tiền đến", "Không", "Tối đa 100 ký tự; điền sẵn người đại diện", "Đỗ Quang Huy"],
    ["3", "Ghi chú", "Hình thức nộp, ghi chú khác", "Không", "Tối đa 255 ký tự", "Chuyển khoản, nộp trước một phần"],
    ["4", "Mã phiên (ẩn)", "Mã sinh khi mở form", "Có", "UUID 36 ký tự, duy nhất trong CSDL", "3f2b…-…"],
    ["5", "Khoản phải thu (ẩn)", "Khoản của hộ trong kỳ đang ghi", "Có", "Tồn tại và thuộc kỳ đã lập", "H002 – Phí dịch vụ tháng 12/2026"],
])
QT = [
    ("QT-01", "Diện tích căn hộ phải lớn hơn 0; mã căn hộ, mã hộ, mã nhân khẩu không trùng", "Diện tích 0 m² bị từ chối",
     "Đề bài", "UC-004 … UC-006"),
    ("QT-02", "Số phải thu = diện tích × đơn giá, làm tròn đến đồng; hoặc đơn giá cố định mỗi hộ",
     "75,5 m² × 7.000 đ = 528.500 đ; phí vệ sinh 30.000 đ/hộ", "Đề bài (RAW-018)", "UC-010"),
    ("QT-03", "Diện tích, đơn giá được chụp lại lúc lập kỳ; sửa sau chỉ áp dụng cho kỳ lập sau",
     "Sửa A201 từ 75,5 lên 80 m²: kỳ 12 giữ 528.500 đ", "Nhóm đề xuất (US-001 AC3)", "UC-004, UC-010"),
    ("QT-04", "Không nhận số tiền ≤ 0, không phải số hoặc có phần lẻ đồng", "\"7.5\" bị từ chối, không hiểu thành 75",
     "Nhóm đề xuất", "UC-011, UC-012"),
    ("QT-05", "Không nhận số tiền nộp vượt số còn thiếu", "Còn thiếu 647.500 đ, nộp 1.000.000 đ bị từ chối",
     "Giả định số 4", "UC-011"),
    ("QT-06", "Mỗi lần mở form ghi tiền có một mã phiên; lưu lại cùng mã phiên không ghi thêm",
     "Bấm Lưu hai lần: một lần nộp", "RAW-014", "UC-011, UC-012"),
    ("QT-07", "Lần nộp và số đã thu ghi trong cùng một giao dịch; lịch sử chỉ ghi thêm, không sửa, không xóa",
     "Lỗi giữa chừng: không có gì được ghi", "Nhóm đề xuất (US-010 AC4)", "UC-006, UC-011"),
    ("QT-08", "Đóng góp tự nguyện chỉ nhận trong thời gian đợt (tính cả ngày cuối) và không tạo khoản phải thu",
     "Đợt kết thúc 31/12: ngày 31/12 vẫn nhận, 01/01 từ chối", "RAW-013; giả định số 5", "UC-012, UC-014"),
    ("QT-09", "Thống kê cộng giao dịch có thời điểm từ 00:00 ngày đầu đến hết ngày cuối, tách bắt buộc và tự nguyện",
     "01/12 – 18/12/2026: bắt buộc 977.500 đ, tự nguyện 300.000 đ", "Nhóm đề xuất", "UC-015"),
    ("QT-10", "Người lập khoản thu, kỳ thu khác người ghi nhận tiền", "Cán bộ thu phí không ghi nộp được",
     "Nhóm đề xuất (kiểm soát chéo)", "UC-009 … UC-011"),
    ("QT-11", "Mật khẩu dài 8–64 ký tự, lưu bằng BCrypt; đổi mật khẩu phải nhập đúng mật khẩu hiện tại",
     "Mật khẩu 7 hoặc 65 ký tự bị từ chối", "Nhóm đề xuất", "UC-002, UC-003"),
]
fill_table(T[43], [list(q) for q in QT])
set_cols(T[44], [2471, 1320, 1320, 1320, 1320, 1320])
set_header(T[44], ["Chức năng", "Quản trị viên", "Cán bộ cư dân", "Cán bộ thu phí", "Thủ quỹ", "Chỉ xem"])
fill_table(T[44], [
    ["Căn hộ, hộ, nhân khẩu, biến động, tạm trú (UC-004 … UC-007)", "Toàn quyền", "Toàn quyền", "Chỉ xem", "Chỉ xem", "Chỉ xem"],
    ["Tra cứu cư dân (UC-008)", "Toàn quyền", "Toàn quyền", "Chỉ xem", "Chỉ xem", "Chỉ xem"],
    ["Xuất danh sách cư dân ra Excel (NFR-003)", "Toàn quyền", "Toàn quyền", "Không", "Không", "Không"],
    ["Khoản thu, đợt đóng góp, lập kỳ (UC-009, UC-010)", "Toàn quyền", "Không", "Toàn quyền", "Chỉ xem", "Chỉ xem"],
    ["Ghi nộp tiền, ghi đóng góp (UC-011, UC-012)", "Toàn quyền", "Không", "Chỉ xem", "Toàn quyền", "Chỉ xem"],
    ["Xuất giấy xác nhận (UC-013)", "Toàn quyền", "Không", "Không", "Toàn quyền", "Không"],
    ["Hộ còn thiếu, thống kê thực thu (UC-014, UC-015)", "Toàn quyền", "Không", "Chỉ xem", "Chỉ xem", "Chỉ xem"],
    ["Quản lý tài khoản (UC-002)", "Toàn quyền", "Không", "Không", "Không", "Không"],
    ["Đổi mật khẩu, thông tin cá nhân (UC-003)", "Của mình", "Của mình", "Của mình", "Của mình", "Của mình"],
])
fill_table(T[45], [
    ["NFR-001", "Bảo mật", "Chỉ người được phân quyền mới xem, sửa dữ liệu; chưa đăng nhập thì không mở được trang nào",
     "100% thao tác trái quyền bị từ chối (mã 401 khi chưa đăng nhập, 403 khi thiếu quyền)", "Sprint1ApiTest, "
     "RbacDongVaRollbackTest; GoiApiNgauNhienTest gọi mọi API bằng JWT của từng vai trò, so với bảng quyền"],
    ["NFR-002", "Hiệu năng", "Tìm hộ, lọc hộ còn thiếu, thống kê phải nhanh",
     "≥ 95/100 lần phản hồi ≤ 2 giây với 500 hộ và 12.000 giao dịch", "HieuNangTest (100 lần mỗi chức năng); HieuNangThucTeTest qua Tomcat thật"],
    ["NFR-003", "Bảo mật", "Xuất danh sách cư dân ra file chỉ dành cho người có nhiệm vụ",
     "Chỉ vai trò có quyền nhan_khau:e xuất được; vai trò khác không thấy nút và nhận 403 khi gọi thẳng",
     "Sprint23ApiTest (bước 8), TraCuuCuDanTest"],
    ["NFR-004", "Tin cậy", "Không mất, không ghi trùng tiền",
     "0 lần nộp trùng khi lưu lặp hoặc 4 yêu cầu đồng thời; lỗi giữa chừng không ghi gì", "GiaoDichNopTienTest, XungDotDongThoiTest; MoHinhThuPhiTest so với sổ thu phí độc lập"],
    ["NFR-005", "Dễ dùng", "Báo lỗi bằng tiếng Việt cạnh ô nhập sai, không mất dữ liệu đã nhập",
     "100% lỗi nhập liệu hiện cạnh ô", "API trả {thongBao, loi} theo từng ô (ThuPhiTest, CaNhanTest); UAT lần 2, bước 7, 20, 21"],
    ["NFR-006", "Triển khai", "Chạy trên máy Windows của BQT, CSDL H2 hoặc MySQL",
     "Cài và chạy được trên Windows 10/11 có Java 21; toàn bộ test đạt trên MySQL", "Cài thử trên máy Windows; mvn test với MySQL"],
])
fill_grey(P("[Căn cứ chọn"), "NFR-001, NFR-002 đến từ yêu cầu thô RAW-015, RAW-016; ngưỡng 500 hộ và 12.000 giao dịch ứng "
          "với khoảng một năm thu phí của tòa nhà 24 tầng. NFR-003 tách ra khi làm US-007. NFR-004 … NFR-006 do nhóm đề xuất "
          "từ rủi ro RR-03 và từ yêu cầu bàn giao bộ cài cho Windows trong tuyên ngôn dự án.")
bang_ai(46, [
    ["Danh sách tác nhân, use case (4.1)", KHAI, KO, MUC, NK, "Bảng 4.1, 4.2"],
    ["Biểu đồ use case (4.2)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-004",
     "docs/bao-cao/hinh/H4_1_use_case_tong_quan.dot, H4_2_phan_ra_uc011.dot"],
    ["Đặc tả use case UC-011 (4.3)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-006", "Đối chiếu với NopTienService.ghi"],
    ["Quy tắc nghiệp vụ, phân quyền (4.4)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-006", "README.md; VaiTroService"],
    ["Yêu cầu phi chức năng (4.5)", KHAI, KO, MUC, NK, "Sheet NFR thô"],
])
fill_grey(P("[Nhận xét hai đến ba câu]"), "Đặc tả UC-011 được AI viết lại từ mã nguồn đã có, nên nó mô tả đúng hành vi hiện tại "
          "nhưng có nguy cơ hợp thức hóa cả điểm chưa hợp lý (ví dụ QT-05 không nhận nộp thừa). Nhánh 7a, 8b "
          "được kiểm bằng test tự động (Bảng 8.3).")

# ================================================================ CHƯƠNG 5
multi(P("[Đoạn giới thiệu chương"), "Chương này xây dựng mô hình khái niệm: lớp phân tích theo use case, biểu đồ trình tự "
      "của UC-011, biểu đồ lớp phân tích và ERD mức khái niệm.")
fill_table(T[47], [
    ["UC-010 Lập kỳ thu", "Màn hình khoản thu, kỳ thu", "Điều khiển lập kỳ", "Khoản thu, Kỳ thu, Khoản phải thu, Hộ, Căn hộ"],
    ["UC-011 Ghi nhận nộp phí", "Màn hình ghi nộp", "Điều khiển ghi nộp", "Khoản phải thu, Lần nộp, Kỳ thu, Hộ"],
    ["UC-012 Ghi đóng góp", "Màn hình đợt đóng góp", "Điều khiển đóng góp", "Đợt đóng góp, Đóng góp, Hộ"],
    ["UC-013 Xuất xác nhận", "Giấy xác nhận", "Điều khiển xác nhận", "Lần nộp, Đóng góp"],
    ["UC-014 Lọc hộ còn thiếu", "Màn hình hộ còn thiếu", "Điều khiển công nợ", "Khoản phải thu, Kỳ thu, Hộ"],
    ["UC-015 Thống kê thực thu", "Màn hình thống kê", "Điều khiển thống kê", "Lần nộp, Đóng góp, Khoản thu"],
    ["UC-008 Tra cứu cư dân", "Màn hình tra cứu", "Điều khiển tra cứu", "Nhân khẩu, Hộ, Căn hộ, Tạm trú tạm vắng"],
])
fill_grey(P("Kết quả hợp nhất"), "\"Khoản phải thu\" xuất hiện ở UC-010, UC-011, UC-014 với các tên khác nhau trong đặc tả "
          "(\"số phải nộp\", \"công nợ\"); nhóm thống nhất một lớp Khoản phải thu giữ số phải thu, số đã thu, còn thiếu là "
          "giá trị tính được. \"Giao dịch\" ở UC-013, UC-015 không thành lớp riêng mà là Lần nộp hoặc Đóng góp, vì hai loại "
          "có quy tắc khác nhau (QT-05, QT-08).")
img(48, "H5_1_trinh_tu_uc011.png", max_h=21)
fill_grey(P("Hình 5.1"), "UC-011 Ghi nhận nộp phí")
fill_grey(P("[Giải thích: các thông điệp"), "Thông điệp 1–4 ứng với bước 1–4 của luồng chính ở mục 4.3; mã phiên được trình duyệt sinh "
          "(crypto.randomUUID) khi mở form. Thông điệp 5 là yêu cầu POST /api/nop-tien kèm JWT; thông điệp 6–11 nằm trong "
          "một giao dịch CSDL. Khung alt thứ nhất là nhánh 7a (mã phiên đã có), khung thứ hai là nhánh "
          "8a, 8b. Quy tắc QT-04 (số tiền sai dạng) được kiểm bằng @Valid ngay khi vào hàm service; QT-06 ở thông điệp 8, "
          "sau khi đã giữ dòng khoản phải thu; QT-05 ở thông điệp 9, do chính KhoanPhaiThu từ chối. Service không biết "
          "Repository, chỉ hỏi DbGateway; giao diện chỉ nhận DTO, không làm việc với lớp thực thể.")
img(49, "H5_2_lop_phan_tich.png", max_h=19)
fill_grey(P("[Giải thích các quan hệ quan trọng"), "Khoản phải thu là lớp trung tâm: mỗi Kỳ thu có nhiều Khoản phải thu, "
          "mỗi Hộ có nhiều Khoản phải thu nhưng mỗi cặp (kỳ, hộ) chỉ có một. Lần nộp chỉ gắn với Khoản phải thu; Đóng góp "
          "gắn với Đợt đóng góp và Hộ, không qua Khoản phải thu, nhờ vậy hộ không tham gia không bị tính nợ. Hộ có hai quan hệ với "
          "Nhân khẩu: các thành viên, và một chủ hộ.")
img(50, "H5_3_erd_khai_niem.png", max_h=16)
fill_table(T[51], [
    ["Căn hộ - Hộ", "1 - n", "Theo thời gian có nhiều hộ, nhưng tối đa một hộ đang ở (giả định 2); hộ cũ được đóng, không xóa"],
    ["Hộ - Nhân khẩu (chủ hộ)", "0..1 - 1", "Chủ hộ là một nhân khẩu trong hộ; một người không làm chủ hai hộ"],
    ["Hộ - Nhân khẩu", "1 - n", "Một hộ có nhiều nhân khẩu; nhân khẩu chuyển đi vẫn giữ để truy vết"],
    ["Nhân khẩu - Biến động", "1 - n", "Lịch sử chuyển đến, chuyển đi chỉ ghi thêm (QT-07)"],
    ["Nhân khẩu - Tạm trú tạm vắng", "1 - n", "Nhiều đợt tạm trú, tạm vắng, không chồng thời gian"],
    ["Khoản thu - Đơn giá", "1 - n", "Mỗi mức giá có tháng bắt đầu hiệu lực; kỳ thu chụp lại giá của tháng đó"],
    ["Khoản thu - Kỳ thu", "1 - n", "Khoản bắt buộc lập một kỳ mỗi tháng"],
    ["Kỳ thu - Khoản phải thu - Hộ", "1 - n, n - 1", "Mỗi cặp (kỳ, hộ) có đúng một khoản phải thu (US-009 AC2)"],
    ["Khoản phải thu - Lần nộp", "1 - n", "Một khoản có thể nộp nhiều lần (RAW-008)"],
    ["Khoản thu - Đợt đóng góp", "1 - n", "Khoản tự nguyện mở nhiều đợt"],
    ["Đợt đóng góp - Đóng góp - Hộ", "1 - n, n - 1", "Hộ có thể đóng nhiều lần trong một đợt"],
])
bang_ai(52, [
    ["Lớp phân tích (5.1)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-006", "Bảng 5.1"],
    ["Biểu đồ trình tự UC-011 (5.2)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-004",
     "docs/bao-cao/hinh/ve_hinh.py"],
    ["Biểu đồ lớp phân tích (5.3)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-004",
     "H5_2_lop_phan_tich.dot"],
    ["ERD và mô tả quan hệ (5.4)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-004",
     "H5_3_erd_khai_niem.dot"],
])
fill_grey(P("[Nhận xét hai đến ba câu]"), "Các biểu đồ chương 5 được vẽ sau khi đã có mã nguồn (vẽ ngược từ mã), không phải "
          "trước khi lập trình như quy trình chuẩn (xem mục 11.6). Khi đối chiếu biểu đồ trình tự với "
          "đặc tả, nhãn khung alt đầu tiên bị đè lên thông điệp trả về và đã được vẽ lại.")

# ================================================================ CHƯƠNG 6
multi(P("[Đoạn giới thiệu chương"), "Chương này trình bày các quyết định thiết kế: công nghệ và kiến trúc, mẫu thiết kế, "
      "lớp chi tiết của module thu phí, CSDL, REST API, giao diện và triển khai. Mọi tên lớp, bảng ở đây đều có trong "
      "mã nguồn.")
fill_table(T[53], [
    ["Chạy trên máy Windows của BQT", "Ràng buộc (tuyên ngôn)", "Chạy được: file jar + Java 21, mở bằng trình duyệt",
     "Chạy được: bộ cài desktop"],
    ["Nhiều người dùng cùng lúc (thủ quỹ, cán bộ)", "NFR-004", "Có sẵn: một máy chủ, nhiều trình duyệt",
     "Khó: mỗi máy một bản, phải dùng chung CSDL qua mạng"],
    ["Phân quyền theo chức năng", "NFR-001, NFR-003", "Spring Security + JWT; quyền theo bảng đổi được lúc chạy",
     "Tự viết kiểm tra quyền trong từng màn hình"],
    ["Giao dịch, khóa dòng khi ghi tiền", "NFR-004, RR-03", "@Transactional, khóa dòng của JPA, gom ở DbGateway",
     "Tự quản lý giao dịch JDBC"],
    ["Kiểm thử tự động theo AC", "DoD", "MockMvc gọi REST API bằng JWT, kiểm tra cả quyền", "Khó tự động hóa giao diện"],
    ["Năng lực nhóm", "Năng lực nhóm", "Đã học Java ở các học phần trước; Spring mới với nhóm", "Đã học Java Swing/JavaFX cơ bản"],
])
set_header(T[53], [None, None, "Phương án 1: Web (Spring Boot REST + React)", "Phương án 2: Desktop JavaFX + CSDL dùng chung"])
fill_grey(P("Quyết định"), "Ứng dụng web chạy trên máy chủ cục bộ của BQT. Phía máy chủ là REST API Java 21, Spring Boot 4.1.1 "
          "(Web MVC, Security, Data JPA), xác thực bằng JWT; giao diện là ứng dụng một trang React 19 (Vite) gọi /api/**. "
          "CSDL H2 lưu ra file khi chạy thử và MySQL khi dùng thật, lược đồ do Flyway tạo. Kiến trúc nguyên khối nhiều tầng "
          "(REST controller → Service → DbGateway → Repository), tổ chức gói theo nghiệp vụ. Phiên bản đầu (Sprint 1 – 3) "
          "dùng Thymeleaf dựng trang phía máy chủ; ngày 19 – 20/12/2026 dự án chuyển sang REST API + React. Ngày 21/12 mỗi "
          "module nghiệp vụ được tách thành các gói một chiều. Từ 22/12 service không còn biết Repository: nó đặt câu hỏi "
          "(record CauHoi) cho DbGateway, còn Repository khai @TraLoi cho câu hỏi đó. KienTrucTest làm hỏng build nếu một tầng "
          "gọi vượt tầng ngay dưới nó.")
fill_grey(P("Lý do và điểm chấp nhận"), "Phương án web đáp ứng nhiều người dùng cùng lúc và cho phép kiểm thử cả phân quyền "
          "bằng MockMvc. Tách REST API khỏi giao diện cho phép chạy nhiều bản máy chủ sau nginx, cập nhật trực tiếp qua SSE "
          "và kiểm thử API độc lập. Điểm đánh đổi: hai phần (Java và Node) có quy trình build riêng; bản phát hành cho Windows "
          "dùng hồ sơ -Pstandalone để đóng gói cả giao diện vào một tệp jar, còn bản Docker dùng nginx; máy BQT phải cài "
          "Java 21 (hoặc Docker). DbGateway thêm một tầng, đổi lại người viết nghiệp vụ không phải tự lo khóa, thứ tự khóa, "
          "chạy lại khi deadlock hay xóa cache.")
img(54, "H6_1_thanh_phan.png", max_h=16)
img(55, "H6_2_goi.png", max_h=14)
fill_table(T[56], [
    ["Giao diện: frontend/src/pages/*.jsx (React)", "Hiển thị, gọi API qua api.js (gắn JWT), báo lỗi cạnh ô",
     "REST API"],
    ["REST API: gói api (*ApiController)", "Nhận JSON, gọi service, trả DTO; ApiExceptionHandler đổi lỗi thành JSON theo ô",
     "Service (không gọi Repository, DbGateway)"],
    ["Nghiệp vụ: *Service, Luat*", "Quy tắc nghiệp vụ. Khai báo bằng annotation: @YeuCauQuyen (quyền), @Valid (dữ liệu gửi "
     "lên), @TheoLuat (luật dựa vào dữ liệu đang giữ)", "DbGateway, câu hỏi (truyvan), entity, dto"],
    ["Cổng dữ liệu: cauhinh.db.DbGateway", "Kiểm quyền theo bảng; giữ các dòng cần dùng theo một thứ tự chung; xét luật; "
     "kiểm tra lại dữ liệu đã đọc trước khi commit", "Repository (tìm theo @TraLoi)"],
    ["Truy cập dữ liệu: *Repository", "Truy vấn JPA, DTO projection, truy vấn thống kê; mỗi hàm trả lời một câu hỏi", "Entity"],
    ["Thực thể: entity (Ho, KhoanPhaiThu, LanNop…)", "Dữ liệu và thao tác không được phép làm sai (KhoanPhaiThu.nop)",
     "Gói chung (SoTien)"],
    ["Gói nghiệp vụ cudan, thuphi, taikhoan", "Ba module theo epic", "thuphi → cudan → taikhoan (nhật ký); không có chiều ngược lại"],
    ["chung, cauhinh, tongquan, khoitao", "Tiện ích, ràng buộc nhập liệu; phần lõi; số liệu trang chủ; dữ liệu demo",
     "chung không phụ thuộc gói nào khác; cauhinh chỉ phụ thuộc chung; khoitao.DuLieuMau phụ thuộc mọi module"],
])
fill_table(T[57], [
    ["Singleton", "Có (framework)", "Mọi @Service, @Repository, @Controller", "Spring tạo một thể hiện dùng chung; lớp không "
     "giữ trạng thái theo người dùng"],
    ["REST + SPA (tách client – server)", "Có (framework)", "Gói api trả JSON; frontend React", "Giao diện và nghiệp vụ "
     "phát triển, kiểm thử, triển khai riêng"],
    ["Proxy / AOP", "Có (nhóm tự thiết kế)", "KiemTraQuyenAspect, KiemTraNhapLieuAspect, ChayLuatAspect, "
     "ThuLaiKhiDeadlockAspect, TuDongXoaCacheAspect", "Thân hàm service chỉ còn nghiệp vụ; quyền, kiểm tra, chạy lại và xóa "
     "cache áp dụng giống nhau cho mọi hàm"],
    ["Facade / Mediator", "Có (nhóm tự thiết kế)", "DbGateway và các record CauHoi, Lenh; Repository khai @TraLoi",
     "Service không phụ thuộc Repository; thêm câu hỏi mới không phải sửa cổng"],
    ["CQRS rút gọn (DTO đọc)", "Có (nhóm tự thiết kế)", "LanNopDto, PhaiThuDto, HoDto…, truy vấn select new",
     "Đọc không nạp thực thể, tránh lỗi lazy và N+1; ghi vẫn qua thực thể"],
    ["Optimistic lock", "Có (framework)", "@Version phien_ban trên 7 entity (CanHo, Ho, NhanKhau, KhoanThu, KhoanPhaiThu, TaiKhoan, VaiTroEntity)", "Hai người sửa cùng lúc: người "
     "sau bị từ chối thay vì ghi đè"],
    ["Repository", "Có (framework)", "15 *Repository kế thừa JpaRepository",
     "Tách truy vấn khỏi nghiệp vụ; đổi H2 ↔ MySQL không phải sửa service"],
    ["Strategy", "Không", "CachTinh (THEO_DIEN_TICH, THEO_HO) và một nhánh if trong KyThuService",
     "Chỉ có hai cách tính nên chưa tách lớp; sẽ áp dụng khi thêm phí gửi xe ở v2.0"],
    ["Observer", "Có, chỉ để báo giao diện", "DbGateway phát DaLuu sau commit, LiveService nghe và đẩy SSE", "Số đã thu vẫn "
     "cập nhật trong cùng giao dịch (QT-07); sự kiện chỉ báo các trình duyệt khác tải lại"],
    ["Khóa lũy đẳng (idempotency key)", "Có (nhóm tự thiết kế)", "NopTienForm.maPhien, LanNop.maPhien UNIQUE, "
     "NopTienService.ghi; DongGop tương tự", "Bấm lưu lặp, gửi lại, gửi đồng thời đều chỉ ghi một lần (US-011)"],
    ["Value Object", "Có (nhóm tự thiết kế)", "SoTien (đọc, định dạng, đọc bằng chữ), MaGiaoDich (NT-/DG-)",
     "Một chỗ duy nhất xử lý tiền, tránh \"7.5\" bị hiểu thành 75"],
    ["Một nguồn sự thật (SSOT) cho bảng, cột, quyền", "Có (nhóm tự thiết kế)", "14 entity implements ThucThe; BangEntity đọc "
     "@Table, @Column(length); @YeuCauQuyen(ghi = CanHo.class); @ToiDaTrim(entity, field)", "Tên bảng trong quyền và độ dài "
     "tối đa khi kiểm tra không gõ tay nữa; đổi @Column là kiểm tra đổi theo; BangEntityDoDaiCotTest đối chiếu 25 chỗ dùng"],
    ["Phân trang keyset, ghi luồng", "Có (nhóm tự thiết kế)", "PhanTrang (tối đa 200 dòng), Slice<PhaiThuDto>; "
     "TraCuuService.duyet (id > sauId); XuatExcel ghi theo luồng; KhoanPhaiThuBatchRepository", "RAM không tăng theo số "
     "hộ khi xem công nợ, xuất Excel, lập kỳ (lô 200 hộ, JDBC batchUpdate rồi entityManager.clear)"],
])
fill_grey(P("[Trình bày chi tiết một mẫu"), "Khóa lũy đẳng. Vấn đề: thủ quỹ bấm Lưu hai lần, hoặc mạng chập chờn làm trình "
          "duyệt gửi lại cùng một yêu cầu và Excel trước đây ghi thành hai lần nộp (RAW-014). Cách làm: khi mở form, "
          "trang NopTienPage sinh một UUID (crypto.randomUUID) làm mã phiên và gửi kèm POST /api/nop-tien; cột "
          "lan_nop.ma_phien có ràng buộc UNIQUE. "
          "NopTienService.ghi giữ dòng khoản phải thu (db.layDeSua) rồi tìm lần nộp theo mã phiên: nếu đã có thì "
          "trả lại lần nộp cũ với cờ ghiTrung; nếu cùng mã phiên mà nội dung khác thì từ chối (409). Lợi ích: an toàn cả khi hai yêu cầu đến cùng lúc (test 4 luồng đồng thời). "
          "Chi phí: thêm một cột, một chỉ mục và một lần truy vấn mỗi lần lưu.")
fill_table(T[58], [
    ["Màn hình ghi nộp", "frontend NopTienPage.jsx", "Sinh mã phiên, gửi JSON, hiện lỗi theo ô"],
    ["API ghi nộp", "NopTienDongGopApiController, NopTienForm", "POST /api/nop-tien; trả DTO và cờ ghiTrung"],
    ["Điều khiển ghi nộp", "NopTienService", "Giao dịch @Transactional; trả KetQuaGhiNop (lanNop, ghiTrung)"],
    ["Khoản phải thu", "KhoanPhaiThu, KhoanPhaiThuRepository", "Chụp diện tích, đơn giá; nop() từ chối số vượt còn thiếu, kỳ đã chốt"],
    ["Lần nộp", "LanNop, LanNopRepository", "maPhien UNIQUE; không sửa, không xóa; hủy thì đánh dấu và ghi lý do"],
    ["Điều khiển lập kỳ", "KyThuService", "Chọn cách tính theo CachTinh"],
    ["Đóng góp, Đợt đóng góp", "DongGop, DotDongGop, DongGopService", "Không liên kết Khoản phải thu"],
    ["Điều khiển công nợ, thống kê", "CongNoService, ThongKeService, DongThongKe", "Truy vấn tổng hợp ở Repository"],
])
fill_grey(P("Bảng 6.3"), "NopTienService")
fill_table(T[59], [
    ["Nhận NopTienForm (mã phiên do trình duyệt sinh), kiểm quyền khoan_phai_thu:w, lan_nop:w", "BoKiemTraQuyen, DbGateway"],
    ["Ghi một lần nộp trong một giao dịch, giữ dòng khoản phải thu", "DbGateway (layDeSua, them)"],
    ["Nhận ra lần lưu lặp lại theo mã phiên, trả lần nộp cũ", "Câu hỏi LanNopTheoMaPhien, KetQuaGhiNop"],
    ["Kiểm tra số tiền (QT-04, QT-05), gom lỗi theo ô", "@SoTienHopLe trên form, LuatThuPhi.NopTien, KhoanPhaiThu.nop"],
    ["Hủy, điều chỉnh phiếu có lý do, đúng người và đúng ngày", "QuyenSuaPhieu, NhatKyKiemToanService"],
    ["Cập nhật số đã thu; ghi người thu, thời điểm", "KhoanPhaiThu, Clock"],
])
img(60, "H6_3_lop_thiet_ke_thu_phi.png", max_h=19)
fill_grey(P("Hình 6.3"), "thu phí")
fill_grey(P("[Giải thích các quyết định"), "Kiểm tra được đặt ở ba nơi theo thứ nó dựa vào: chỉ dựa vào dữ liệu gửi lên thì là "
          "annotation trên form; dựa vào dữ liệu trong CSDL thì là hàm @Luat trong LuatThuPhi, được xét ngay khi DbGateway đã "
          "giữ các dòng; thao tác mà bản thân đối tượng không được làm sai thì nằm trong entity (KhoanPhaiThu.nop). Nhờ vậy "
          "thân hàm NopTienService.ghi chỉ còn các bước nghiệp vụ. Thời gian lấy từ Clock tiêm vào, nên test đặt được ngày "
          "cố định.")
img(61, "H6_4_luoc_do_csdl.png", max_h=19)
fill_grey(P("Điểm khác so với ERD"), "Lược đồ có 16 bảng do Flyway V1 … V15 tạo, Hibernate chỉ kiểm tra (ddl-auto=validate). So với ERD "
          "có thêm bảng kỹ thuật: tai_khoan, vai_tro (tai_khoan.vai_tro lưu mã vai trò, không đặt khóa ngoại để vai trò tạo "
          "được lúc chạy), nhat_ky_kiem_toan, cong_ghi (tên các hàng đợi ghi). Bảy bảng có phien_ban cho khóa lạc quan. ho có "
          "chu_ho_id (UNIQUE), ngay_dong và can_ho_dang_o_id (UNIQUE) để CSDL tự chặn hai hộ cùng ở một căn. don_gia_khoan_thu "
          "giữ giá theo tháng hiệu lực; ky_thu chụp lại don_gia, cach_tinh và có da_chot; khoan_phai_thu chụp dien_tich, giữ "
          "so_tinh_ban_dau khi điều chỉnh; lan_nop, dong_gop chụp tên chủ hộ, người thu, có trạng thái và lý do hủy. Các bảng "
          "giao dịch có ma_phien UNIQUE và chỉ mục theo thoi_diem; tiền dùng DECIMAL(15,0), diện tích DECIMAL(8,2).")
fill_grey(P("Bảng 6.4"), "lan_nop")
fill_table(T[62], [
    ["id", "BIGINT", "Có", "Khóa chính, tự tăng", "Số thứ tự, sinh mã NT-xxxxxx", "2"],
    ["ma_phien", "VARCHAR(36)", "Có", "UNIQUE", "Mã phiên của form ghi nộp", "UUID"],
    ["khoan_phai_thu_id", "BIGINT", "Có", "Khóa ngoại → khoan_phai_thu.id", "Khoản được nộp", "4"],
    ["so_tien", "DECIMAL(15,0)", "Có", "> 0, ≤ còn thiếu (kiểm tra ở mã nguồn)", "Số tiền nộp, đơn vị đồng", "300000"],
    ["nguoi_nop", "VARCHAR(100)", "Không", "", "Người mang tiền đến", "Đỗ Quang Huy"],
    ["nguoi_thu", "VARCHAR(50)", "Có", "", "Tên đăng nhập của người ghi", "thuquy"],
    ["ten_nguoi_thu", "VARCHAR(100)", "Không", "Thêm ở V4", "Họ tên người thu lúc ghi (chụp lại)", "Hoàng Thị Em"],
    ["chu_ho_luc_thu", "VARCHAR(100)", "Không", "Thêm ở V4", "Người đại diện hộ lúc ghi (chụp lại)", "Đỗ Quang Huy"],
    ["thoi_diem", "DATETIME", "Có", "Chỉ mục ix_lan_nop_thoi_diem", "Thời điểm ghi, lấy từ Clock", "2026-12-18 20:14"],
    ["ghi_chu", "VARCHAR(255)", "Không", "", "Ghi chú", "Nộp trước một phần"],
    ["hinh_thuc", "VARCHAR", "Có", "Tiền mặt hoặc chuyển khoản", "Hình thức nộp", "TIEN_MAT"],
    ["trang_thai", "VARCHAR", "Có", "Hợp lệ hoặc đã hủy", "Phiếu hủy không tính vào số đã thu", "HOP_LE"],
    ["ly_do_huy, nguoi_huy, thoi_diem_huy", "VARCHAR, VARCHAR, DATETIME", "Không", "Chỉ có khi đã hủy", "Vết hủy phiếu", ""],
    ["so_lan_in", "INT", "Có", "", "Từ lần in thứ hai phiếu ghi là bản sao", "1"],
])
fill_table(T[63], [
    ["QT-01 Mã căn hộ, mã hộ, mã nhân khẩu không trùng", "UNIQUE trên cột mã", "@KhongTrung trên form, báo lỗi tiếng Việt cạnh ô"],
    ["QT-06 Không ghi trùng lần nộp", "UNIQUE lan_nop.ma_phien, dong_gop.ma_phien", "Tìm theo mã phiên trước khi ghi"],
    ["US-009 AC2 Mỗi (kỳ, hộ) một khoản phải thu", "UNIQUE (ky_thu_id, ho_id)", "Lập lại chỉ bổ sung hộ chưa có"],
    ["QT-05 Không nộp vượt số còn thiếu", "CHECK trên khoan_phai_thu (V8)", "Giữ dòng rồi so sánh trong KhoanPhaiThu.nop"],
    ["QT-07 Lần nộp và số đã thu cùng giao dịch", "Giao dịch CSDL", "@Transactional trên NopTienService.ghi"],
    ["Hai người sửa cùng một hộ, căn hộ, tài khoản", "Cột phien_ban", "@Version và phiên bản đang xem; người lưu sau bị từ chối (400)"],
    ["Mỗi căn hộ tối đa một hộ đang ở; một người không làm chủ hai hộ", "UNIQUE ho.can_ho_dang_o_id, ho.chu_ho_id", "LuatCuDan"],
    ["Hai người tạo cùng một mã cùng lúc", "UNIQUE trên cột mã", "Người sau được tự chạy lại và nhận đúng câu báo trùng mã"],
    ["Quyết định dựa vào bảng khác mà bảng đó vừa đổi", "–", "KiemTraCuoi đọc lại trước commit; đổi thì rollback và chạy lại (tối đa 3 lần)"],
    ["Độ dài chuỗi không vượt cột", "VARCHAR(n)", "@ToiDaTrim đọc n từ @Column(length), trả 400 thay vì 500"],
])
fill_table(T[64], [
    ["POST", "/api/auth/login; GET /api/auth/me", "Đăng nhập lấy JWT (60 phút); thông tin và quyền của mình",
     "Mọi người; mọi vai trò", "UC-001"],
    ["GET, POST, PUT", "/api/tai-khoan, /{id}/mat-khau, /api/vai-tro; GET /api/nhat-ky", "Tài khoản, đặt lại mật khẩu, vai trò "
     "và chuỗi quyền; nhật ký kiểm toán", "Quản trị viên", "UC-002"],
    ["GET, POST, PUT", "/api/can-ho, /api/ho, /api/ho/{id}/nhan-khau, /tam-tru", "Căn hộ, hộ, nhân khẩu, biến động, "
     "tạm trú, tạm vắng", "Xem: mọi vai trò; ghi: Cán bộ cư dân", "UC-004 … UC-007"],
    ["POST, PUT", "/api/ho/{id}/chu-ho, /tach, /nhap, /dong, /chuyen-den", "Đổi chủ hộ, tách, nhập, đóng hộ, chuyển đến",
     "Cán bộ cư dân", "UC-005, UC-006"],
    ["GET", "/api/nhan-khau, /api/nhan-khau/xuat, /api/ho/xuat", "Tra cứu, xuất Excel cư dân", "Xem: mọi vai trò; xuất: nhan_khau:e",
     "UC-008"],
    ["GET, POST, PUT", "/api/khoan-thu, /{id}/don-gia, /{id}/xem-truoc, /{id}/ky, /{id}/dot; /api/ky-thu/{id}/lap-lai, /chot, "
     "/huy", "Khoản thu, đơn giá theo tháng, xem trước, lập kỳ, chốt sổ, hủy kỳ lập nhầm, mở đợt",
     "Ghi: Cán bộ thu phí; mở lại kỳ đã chốt: Quản trị viên", "UC-009, UC-010"],
    ["POST", "/api/nop-tien; /{id}/huy, /{id}/dieu-chinh", "Ghi, hủy, điều chỉnh một lần nộp (JSON có maPhien)",
     "Thủ quỹ (khoan_phai_thu:w, lan_nop:w)", "UC-011"],
    ["POST", "/api/dong-gop; /{id}/huy", "Ghi, hủy đóng góp", "Thủ quỹ", "UC-012"],
    ["GET, POST", "/api/xac-nhan/nop-tien/{id}, /dong-gop/{id}; …/in", "Giấy xác nhận, đếm số lần in", "Xem: vai trò đọc được lan_nop, dong_gop; in: Thủ quỹ", "UC-013"],
    ["GET", "/api/cong-no, /cong-no/xuat; /api/thong-bao-phi/ho/{id}", "Hộ còn thiếu; phiếu thông báo phí", "Vai trò đọc được khoan_phai_thu; "
     "xuất: Quản trị viên", "UC-014"],
    ["GET", "/api/thong-ke, /thong-ke/xuat, /thong-ke/tinh-hinh", "Thống kê; xuất Excel; tình hình thu từng kỳ",
     "Xem: vai trò đọc được phần thu phí; xuất: lan_nop:e, dong_gop:e", "UC-015"],
    ["GET, PUT", "/api/ca-nhan, /thong-tin, /mat-khau", "Thông tin cá nhân, đổi mật khẩu", "Mọi vai trò", "UC-003"],
    ["POST, GET", "/api/live/ticket, /api/live", "Luồng SSE báo thay đổi dữ liệu, mở bằng vé ngắn hạn", "Mọi vai trò", "–"],
])
fill_grey(P("Mô tả chi tiết API"), "Mọi yêu cầu (trừ đăng nhập) gửi header Authorization: Bearer <JWT>; dữ liệu vào và ra là JSON. "
          "Ví dụ POST /api/nop-tien: vào {khoanPhaiThuId, maPhien, soTien, nguoiNop, ghiChu}; thành công trả 201 với lần "
          "nộp (DTO) và ghiTrung; lỗi nghiệp vụ trả 400 {thongBao, loi: {soTien: …}} để giao diện hiện cạnh ô; thiếu quyền "
          "403; chưa đăng nhập hoặc JWT hết hạn 401; không tìm thấy hoặc sai đường dẫn 404, sai phương thức 405 (đều có "
          "thongBao); trùng mã, sửa trên bản cũ trả 400; tranh chấp khóa hoặc gửi lại mã phiên với nội dung khác 409; lỗi khác 500. Danh sách dài nhận page, size (tối đa "
          "200 dòng). Quyền viết dạng bang:r|w|e, khai báo bằng @YeuCauQuyen(doc = …, ghi = …, xuat = …) trỏ tới lớp entity "
          "và kiểm bởi KiemTraQuyenAspect trước khi mở giao dịch; DbGateway kiểm lại khi đọc, ghi. Không dùng CSRF vì không "
          "dùng cookie phiên.")
img(65, "H6_5_chuyen_man_hinh.png", max_h=17)
img(66, "H6_6_phac_thao_ghi_nop.png", max_h=12)
fill_grey(P("Hình 6.6"), "Ghi nộp tiền")
fill_grey(P("Bảng 6.6"), "Ghi nộp tiền")
fill_table(T[67], [
    ["Thông tin hộ, khoản, kỳ", "Nhãn", "Mã hộ, người đại diện, khoản thu, kỳ", "Chỉ đọc", "Bước 3"],
    ["Phải thu, đã thu, còn thiếu", "Nhãn", "Số tiền định dạng 647.500 đ", "Chỉ đọc", "Bước 3"],
    ["Số tiền nộp (đồng) *", "Ô nhập", "Điền sẵn số còn thiếu", "Bắt buộc; lỗi hiện ngay dưới ô, viền đỏ, giữ giá trị đã gõ", "Bước 4, 8a, 8b"],
    ["Người nộp, Ghi chú", "Ô nhập", "Điền sẵn người đại diện", "Không bắt buộc; tối đa 100 / 255 ký tự", "Bước 4"],
    ["Lưu lần nộp", "Nút", "Mã phiên ẩn", "Bấm đúp hoặc gửi lại dùng cùng mã phiên nên chỉ ghi một lần", "Bước 4, 7a"],
    ["Hủy", "Nút", "", "Đóng form, không ghi gì", "4a"],
    ["Các lần đã nộp", "Bảng", "Mã GD, thời điểm, số tiền, người nộp, người thu", "Mã giao dịch không xuống dòng", "Bước 3"],
])
img(68, "H6_7_trien_khai.png", max_h=12)
fill_table(T[69], [
    ["nginx 1.27 (container)", "Tệp tĩnh frontend/dist; chuyển /api/** tới app", "Cổng vào duy nhất, cân bằng tải, "
     "giới hạn 30 yêu cầu/giây", "Cổng 80 trong mạng nội bộ"],
    ["app × 2 (container)", "Java 21, bluemoon.jar (Spring Boot 4.1.1, Tomcat nhúng)", "REST API", "Cổng 8080 nội bộ Docker"],
    ["CSDL", "MySQL 8.4 (container) hoặc H2 (file data/ khi chạy thử)", "Lưu dữ liệu", "MySQL: cổng 3306; H2: cùng tiến trình"],
    ["Redis 7 (container, tùy chọn)", "Cache và Pub/Sub", "Dùng chung cache, sự kiện SSE giữa các bản app", "Cổng 6379"],
    ["Máy người dùng", "Trình duyệt Chrome, Edge, Firefox bản mới", "Giao diện React", "HTTP tới nginx cổng 80"],
    ["GitHub", "Repository, GitHub Actions, Releases", "Mã nguồn, CI, phát hành gói zip", "HTTPS"],
])
bang_ai(70, [
    ["Lựa chọn công nghệ, kiến trúc (6.1)", KHAI, KO, "0", "–", "pom.xml, README.md, QUY_TAC_THIET_KE.md"],
    ["Mẫu thiết kế, thiết kế lớp (6.2, 6.3)", CLAUDE56 + ", " + KHAI + " điều khiển", KO, "3", "AI-013", "NopTienService.java, LuatThuPhi.java, DbGateway.java"],
    ["Thiết kế cơ sở dữ liệu (6.4): V1 – V4", KHAI + "; " + ASTRA + ", " + NEON, KO, "2", "AI-008, AI-010", "db/migration"],
    ["Thiết kế cơ sở dữ liệu (6.4): V5 – V15", CLAUDE56 + ", " + KHAI + " điều khiển", KO, "3", "AI-013, AI-016", "db/migration"],
    ["Thiết kế API, giao diện, triển khai (6.5 – 6.7)", KHAI + "; " + ASTRA + ", " + NEON, KO, "2", "AI-008", "Gói api/; frontend/src/pages/; docker-compose.yml"],
    ["Các biểu đồ Hình 6.1 … 6.7 trong báo cáo", CLAUDE + ", " + KHAI + " điều khiển", KO, "3",
     "AI-004, AI-014", "docs/bao-cao/hinh/"],
])
fill_grey(P("[Nhận xét hai đến ba câu]"), "Quyết định công nghệ và kiến trúc (REST + React, JWT, quyền theo bảng, tách tầng, một nguồn sự thật cho bảng và "
          "cột) do người làm dự án đưa ra, không dùng AI; AI chỉ sinh mã theo các quyết định đó. Các biểu đồ trong chương "
          "được AI vẽ ngược từ mã nguồn, lần gần nhất ngày 25/12. Bản 21/12 còn phụ thuộc hai chiều giữa cauhinh và các gói "
          "nghiệp vụ; bản hiện tại không còn phụ thuộc vòng (Hình 6.2), và KienTrucTest canh điều này. Phần lõi được Claude "
          "Code viết là chính (AI-013, AI-014).")

# ================================================================ CHƯƠNG 7
multi(P("[Đoạn giới thiệu chương"), "Chương này trình bày công cụ, cách tổ chức mã nguồn và các chức năng đã xây dựng ở "
      "phiên bản nộp, kèm ảnh chụp từ bản demo có dữ liệu giả lập.")
fill_table(T[71], [
    ["Ngôn ngữ lập trình", "Java", "21", "https://openjdk.org", "Bản LTS; record, text block giúp mã ngắn"],
    ["Framework phía máy chủ", "Spring Boot (Web MVC, Security, Data JPA, AOP, Cache)", "4.1.1",
     "https://spring.io/projects/spring-boot", "Đủ cho REST API, bảo mật, giao dịch; nhiều tài liệu"],
    ["Giao diện", "React, Vite", "React 19; Vite 7", "https://react.dev", "Ứng dụng một trang, máy chủ phát triển có proxy /api"],
    ["Cơ sở dữ liệu", "H2; MySQL", "Theo Spring Boot 4.1.1; MySQL 8+", "https://h2database.com, https://www.mysql.com",
     "H2 chạy thử không cần cài; MySQL khi dùng thật"],
    ["Thư viện chính", "Hibernate (JPA), BCrypt, JJWT, Flyway, Caffeine, Bean Validation", "Theo Spring Boot 4.1.1", "https://hibernate.org",
     "Ánh xạ đối tượng, băm mật khẩu, JWT, nâng cấp lược đồ, cache RAM, kiểm tra form. File .xlsx tự ghi"],
    ["Kiểm tra số điện thoại", "Google libphonenumber", "8.13.55", "https://github.com/google/libphonenumber",
     "Kiểm tra số theo chuẩn từng quốc gia, mặc định VN"],
    ["Triển khai", "Docker Compose, nginx, MySQL 8.4, Redis 7", "–", "https://docs.docker.com/compose",
     "Chạy 2 bản máy chủ sau nginx; Redis tùy chọn"],
    ["Kiểm thử", "JUnit 5, Spring Security Test (MockMvc); Vitest, Testing Library", "Theo Spring Boot 4.1.1; package.json", "https://junit.org",
     "Test theo AC, gọi REST API bằng JWT; test giao diện"],
    ["Quản lý phiên bản, công việc", "Git, GitHub, GitHub Actions; Microsoft Excel", "–", REPO, "PR, CI, Releases; Sprint Backlog"],
    ["Vẽ biểu đồ, thiết kế giao diện", "Graphviz, matplotlib", "Graphviz 14; matplotlib 3", "https://graphviz.org",
     "Biểu đồ sinh từ mã nguồn văn bản, sửa và vẽ lại được"],
    ["Công cụ AI", "Claude Code; Codex; Astra; Neon", "Claude Opus 5.5, 5.6; Astra 6.3; Codex, Neon: " + R("ban_codex_neon", "phiên bản"), "https://claude.com/claude-code",
     "Sinh mã, viết test, rà soát lỗi; xem Chương 10"],
])
fill_table(T[72], [
    ["Module cư dân", "src/main/java/vn/edu/hust/bluemoon/cudan", "Căn hộ, hộ, nhân khẩu, biến động, tạm trú, tra cứu",
     "UC-004 … UC-008"],
    ["Module thu phí", "src/main/java/vn/edu/hust/bluemoon/thuphi", "Khoản thu, kỳ thu, nộp tiền, đóng góp, xác nhận, công nợ, "
     "thống kê", "UC-009 … UC-015"],
    ["Module tài khoản", "src/main/java/vn/edu/hust/bluemoon/taikhoan", "Tài khoản, vai trò, quyền, thông tin cá nhân",
     "UC-001 … UC-003"],
    ["REST API", "src/main/java/vn/edu/hust/bluemoon/api", "15 REST controller trong api/cudan, api/thuphi, api/taikhoan; "
     "ApiExceptionHandler; api/live (SSE)",
     "Mọi UC"],
    ["Bảo mật, cấu hình", "src/main/java/vn/edu/hust/bluemoon/cauhinh", "db/ (DbGateway, KiemTraCuoi, DieuTietDeadlock, ChayLuatAspect), "
     "baomat/ (JWT, @YeuCauQuyen, KiemTraQuyenAspect), cache/ (Caffeine L1, Redis L2, ChotCache), Clock", "Mọi UC"],
    ["Tiện ích chung", "src/main/java/vn/edu/hust/bluemoon/chung", "ThucThe, BangEntity, Chuoi, PhanTrang, SoTien, XuatExcel; rangbuoc/ "
     "(@SoTienHopLe, @ToiDaTrim, @SoDienThoaiHopLe dùng libphonenumber, @NgayHopLe); DuLieuMau ở gói khoitao",
     "Mọi UC"],
    ["Giao diện", "frontend/src", "13 trang React, api.js (gắn JWT, xử lý 401, mất mạng), styles.css", "Mọi UC"],
    ["Lược đồ CSDL", "src/main/resources/db/migration", "V1 tạo 12 bảng; V2 vai_tro; V4 cột chụp tên trên phiếu; V5 nhật ký "
     "kiểm toán; V6, V7 hủy phiếu, chốt sổ; V8 ràng buộc số đã thu; V10, V11 chủ hộ, đơn giá theo tháng; V12 CCCD không trùng; "
     "V13 cong_ghi; V3, V9, V14, V15 cột phiên bản", "Mọi UC"],
    ["Kiểm thử", "src/test/java/vn/edu/hust/bluemoon", "81 tệp có test; test giao diện ở frontend/src/__tests__ (12 tệp)", "Mọi UC"],
])
fill_table(T[73], [
    ["Đặt tên", "Tên lớp, biến, phương thức bằng tiếng Việt không dấu theo nghiệp vụ (KhoanPhaiThu, dieuChinh); test đặt theo AC "
     "(AC5_vuotSoConThieuThiTuChoi)", "Bảng AC – test sinh từ tên test"],
    ["Định dạng mã", "Định dạng mặc định của IntelliJ IDEA, 4 dấu cách, dòng ≤ 140 ký tự", "Đọc lại khi sửa"],
    ["Chú thích", "Javadoc ngắn ở chỗ có quy tắc nghiệp vụ, ghi mã US/AC liên quan", "Đọc lại khi sửa"],
    ["Xử lý lỗi", "Lỗi nghiệp vụ gắn tên ô; service không ném NghiepVuException mà khai luật bằng annotation, mọi lỗi báo một lần",
     "ApiExceptionHandler trả {thongBao, loi}; test kiểm tra tên ô"],
    ["Thông tin cấu hình, bí mật", "Mật khẩu MySQL, mật khẩu admin đọc từ biến môi trường (DB_PASSWORD, "
     "BLUEMOON_ADMIN_PASSWORD), khóa ký JWT từ BLUEMOON_JWT_SECRET (không đặt thì sinh ngẫu nhiên); không commit",
     ".gitignore bỏ data/, .env, node_modules/"],
])
fill_grey(P("Điểm khác so với thiết kế ban đầu"), "Thêm vai trò Cán bộ thu phí ở Sprint 2 để tách người lập kỳ với người "
          "thu tiền; thêm quyền xuất danh sách cư dân (NFR-003) ở Sprint 3; thêm mã giao dịch NT-/DG- tạo từ số thứ tự thay "
          "vì lưu cột riêng. Ngày 19 – 20/12/2026: bỏ Thymeleaf, chuyển sang REST API + React; vai trò thành bảng vai_tro với "
          "chuỗi quyền theo bảng (tạo vai trò mới không cần sửa mã); thêm DbGateway, cache, khóa lạc quan, Flyway và Docker. "
          "Ngày 21/12/2026: tách mỗi module thành entity/dto/repo/service; thay @PreAuthorize bằng @YeuCauQuyen trỏ tới lớp "
          "entity; độ dài tối đa đọc từ @Column; phân trang công nợ, kỳ thu, tài khoản; xuất Excel theo luồng; lập kỳ theo lô; "
          "Flyway V4 chụp tên chủ hộ, người thu vào phiếu. Từ 22 đến 25/12/2026: thêm chủ hộ là nhân khẩu, tách, nhập, đóng hộ; "
          "hủy, điều chỉnh phiếu có lý do; đơn giá theo tháng; chốt sổ kỳ; phiếu thông báo phí; nhật ký kiểm toán; service đặt "
          "câu hỏi cho DbGateway thay vì gọi Repository; luật nghiệp vụ khai báo bằng @TheoLuat.")
fill_table(T[74], [
    ["UC-001 Đăng nhập", "LoginPage.jsx", KHAI + "; " + ASTRA + ", " + NEON + " (AI-008)", "api/taikhoan/AuthApiController, cauhinh/baomat/JwtService, "
     "JwtAuthFilter"],
    ["UC-002 Tài khoản, phân quyền", "TaiKhoanPage.jsx", KHAI + "; " + ASTRA + ", " + NEON + " (AI-008)", "api/taikhoan/TaiKhoanApiController, "
     "VaiTroApiController, taikhoan/VaiTroService"],
    ["UC-003 Thông tin cá nhân", "CaNhanPage.jsx", "Claude Code (AI-001)", "api/CaNhanApiController, taikhoan/CaNhanService"],
    ["UC-004 … UC-007 Cư dân", "CanHoPage, HoListPage, HoDetailPage, SuaHo", KHAI + "; Claude Code (AI-013, AI-016)", "api/CanHoApiController, "
     "HoApiController, CuDanMoRongApiController; cudan/HoService, NhanKhauService, TamTruService"],
    ["UC-008 Tra cứu, xuất cư dân", "TraCuuPage.jsx", "Claude Code (AI-001)", "cudan/TraCuuService, chung/XuatExcel"],
    ["UC-009, UC-010 Khoản thu, lập kỳ", "KhoanThuPage.jsx", KHAI + "; Claude Code (AI-013)", "api/KhoanThuApiController, thuphi/KyThuService"],
    ["UC-011 Ghi nhận nộp phí", "NopTienPage.jsx", KHAI + "; Claude Code (AI-013)", "api/NopTienDongGopApiController, thuphi/NopTienService"],
    ["UC-012 Đóng góp", "NopTienPage.jsx", "Claude Code (AI-001)", "thuphi/DongGopService"],
    ["UC-013 Xác nhận", "NopTienPage.jsx (phiếu thu)", "Claude Code (AI-001)", "api/NopTienDongGopApiController (xac-nhan)"],
    ["UC-014 Hộ còn thiếu", "CongNoPage.jsx", "Claude Code (AI-001)", "api/CongNoThongKeApiController, thuphi/CongNoService"],
    ["UC-015 Thống kê", "ThongKePage.jsx", "Claude Code (AI-001)", "thuphi/ThongKeService"],
])
fill_grey(P("[Tên chức năng 1]"), "Ghi nhận nộp phí và xác nhận giao dịch")
img(75, "A_ghi_nop_loi.png")
fig71 = T[75]._tbl.getnext()
fill_grey(fig71, "Ghi nộp tiền (giao diện React): số tiền vượt số còn thiếu bị API trả 400, lỗi hiện dưới ô")
last = clone_after(fig71, FIG_TBL, FIG_CAP)
put_image(table_of(last.getprevious(), T[75]), os.path.join(HINH, "A_xac_nhan.png"), max_h=13)
fill_grey(last, "Giấy xác nhận thu tiền NT-000004 sau khi ghi nộp 300.000 đ")
set_seq(last, 2)
fill_grey(P("Use case, người dùng"), "UC-011, UC-013; Thủ quỹ")
fill_grey(P("Tình huống minh họa"), "Hộ H003 (Bùi Thị Hạnh) có phí dịch vụ tháng 12/2026 phải thu 597.100 đ, chưa nộp. "
          "Thủ quỹ nhập 900.000 đ: API trả 400 và giao diện báo \"Số tiền vượt số còn thiếu (597.100 đ)\" dưới ô, giữ số đã "
          "gõ (Hình 7.1). Thủ quỹ sửa thành 300.000 đ: hệ thống ghi lần nộp, còn thiếu 297.100 đ; bấm Phiếu thu hiện giấy "
          "xác nhận (Hình 7.2) để in hoặc lưu PDF.")
fill_grey(P("Cách xử lý trường hợp ngoại lệ"), "Gửi lại cùng yêu cầu (bấm đúp, mạng chập chờn): mã phiên đã dùng nên API trả lần nộp cũ "
          "với ghiTrung = true, không ghi thêm. Vai trò không có quyền lan_nop:w gọi POST /api/nop-tien nhận 403; JWT hết "
          "hạn nhận 401 và giao diện quay về trang đăng nhập.")
fill_grey(P("Điểm kỹ thuật đáng chú ý"), "Hai yêu cầu cùng mã phiên đến cùng lúc vẫn chỉ ghi một lần nhờ khóa dòng "
          "PESSIMISTIC_WRITE trước khi tìm mã phiên (NopTienService.ghi gọi db.layDeSua); khóa chờ tối đa 3 giây. Gặp "
          "deadlock hoặc dữ liệu vừa đổi thì thao tác rollback rồi tự chạy lại, tối đa 3 lần, vẫn không xong mới trả 409. "
          "Mất mạng lúc đang ghi thì giao diện giữ mã phiên cũ để hỏi lại, không ghi lần hai. Sau commit, LiveService phát "
          "sự kiện SSE để trình duyệt khác tự tải lại.")
fill_grey(P("[Tên chức năng 2]"), "Hộ còn thiếu và thống kê thực thu")
p_ttt = P("[Trình bày tương tự]")
last = clone_after(p_ttt.getprevious(), FIG_TBL, FIG_CAP)
put_image(table_of(last.getprevious(), T[75]), os.path.join(HINH, "A_cong_no.png"))
fill_grey(last, "Hộ còn thiếu tháng 12/2026: 6 hộ, tổng 2.222.600 đ")
set_seq(last, 3)
last = clone_after(last, FIG_TBL, FIG_CAP)
put_image(table_of(last.getprevious(), T[75]), os.path.join(HINH, "A_thong_ke.png"))
fill_grey(last, "Thống kê thực thu 01/12 – 25/12/2026, tách phí bắt buộc và đóng góp tự nguyện")
set_seq(last, 4)
multi(p_ttt, [
    "**Use case, người dùng:** UC-014, UC-015; Cán bộ thu phí, Thủ quỹ, Chỉ xem.",
    "**Tình huống minh họa:** sau lần nộp ở Hình 7.2, lọc tháng 12/2026: 6 hộ còn thiếu, tổng 2.222.600 đ; H002 phí dịch "
    "vụ phải thu 476.000 đ, đã nộp 300.000 đ, còn thiếu 176.000 đ; H001 đã nộp đủ phí dịch vụ nên không có dòng đó "
    "(Hình 7.3). Thống kê từ 01/12 đến 25/12/2026: phí bắt buộc 1.277.500 đ, đóng góp tự nguyện 300.000 đ, 6 giao dịch "
    "(Hình 7.4).",
    "**Cách xử lý trường hợp ngoại lệ:** tháng chưa lập kỳ báo \"Chưa lập kỳ thu nào cho tháng …\"; không hộ nào thiếu báo "
    "\"Không có hộ còn thiếu\"; đến ngày trước từ ngày báo \"Đến ngày phải từ ngày bắt đầu trở đi\". Hộ không tham gia "
    "đóng góp không xuất hiện trong danh sách nợ vì đóng góp không tạo khoản phải thu.",
    "**Điểm kỹ thuật đáng chú ý:** tổng hợp bằng truy vấn GROUP BY trong Repository thay vì tải từng giao dịch lên bộ nhớ; "
    "với 500 hộ, 12.000 giao dịch, lọc hộ còn thiếu có trung vị dưới 1 ms, thống kê cả năm trung vị 9 ms (H2, 25/12). Khoảng ngày tính từ 00:00 ngày đầu tới trước 00:00 ngày sau "
    "ngày cuối, nên giao dịch lúc 23:59 ngày cuối vẫn được cộng. File Excel do XuatExcel tự ghi các tệp XML của định dạng .xlsx thẳng vào luồng nén ZIP của phản hồi HTTP (không dùng thư viện Apache POI), đọc dữ liệu theo lô 200 dòng bằng keyset (id > sauId) nên RAM không tăng theo số dòng.",
])
fill_grey(P("Thời điểm đếm"), ["25/12/2026", BAN])
fill_table(T[76], [
    ["Màn hình giao diện", "13", "Tệp frontend/src/pages/*Page.jsx", "4.456 dòng JS, JSX (không tính test, CSS)"],
    ["API (nếu có)", "15 controller, 77 đường dẫn", "Lớp @RestController; đếm @Get/Post/Put/DeleteMapping", "Bảng 6.5"],
    ["Bảng hoặc cấu trúc dữ liệu", "16", "Bảng do Flyway V1 … V15 tạo; 14 lớp @Entity", "Hình 6.4"],
    ["Tệp kiểm thử tự động", "81 tệp, 592 test; giao diện 12 tệp, 114 test", "Báo cáo surefire và Vitest", "16.175 dòng Java"],
    ["Tài liệu", "9", "README, HUONG_DAN_CAI_DAT, CLAUDE.md, QUY_TAC_THIET_KE, 3 file Sprint Backlog, ma trận AC – test, báo cáo này",
     "Chưa tính docs/ham, file yêu cầu, kế hoạch"],
    ["Dòng mã nguồn (tham khảo)", "16.230 dòng", "Đếm mọi dòng của 244 tệp .java trong src/main (wc -l)", "Chưa tính frontend"],
])
fill_grey(P("[Nhận xét: phần nào"), "Hai phần lớn nhất là module thu phí (59 trong 244 tệp) và phần lõi cauhinh (60 tệp). Thu phí chứa giao "
          "dịch tiền, mã phiên và các truy vấn tổng hợp; phần lõi lo kiểm quyền, khóa, chạy lại và cache cho mọi module. Dòng "
          "test xấp xỉ dòng mã chính (16.175 so với 16.230), vì phần đồng thời cần nhiều test ngẫu nhiên.")
bang_ai(77, [
    ["Sprint 1: đăng nhập, tài khoản, căn hộ, hộ, nhân khẩu", KHAI, KO, MUC, NK, "Commit 5ca75fe, 0ea4cd0"],
    ["Sprint 2: tìm, sửa hộ; tạm trú; khoản thu, lập kỳ, ghi nộp, chống ghi trùng", KHAI, KO, MUC,
     NK, "PR quangkhai2311-svg/bluemoon#1 (32d9dbd)"],
    ["Sprint 3: US-007, US-012, US-013, US-014, US-015, US-018 (xử lý và giao diện)", CLAUDE + ", " + KHAI + " điều khiển",
     KO, "3", "AI-001", "Commit 6cbc685"],
    ["Tái cấu trúc REST API, JWT, phân quyền động, React, Docker (19 – 20/12)", KHAI + "; mã sinh bằng " + ASTRA + ", " + NEON,
     KO, "2", "AI-008", "Commit 6cbc685; gói api, cauhinh; frontend/"],
    ["Rà soát chất lượng mã (19 – 20/12)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-009", "ApiExceptionHandler, SecurityConfig"],
    ["Tái cấu trúc lần hai: tách tầng, một nguồn sự thật, phân trang, xuất Excel theo luồng, lập kỳ theo lô (21/12)",
     KHAI + "; rà soát lỗi bằng " + ASTRA, KO, "2", "AI-010", "Commit 4756a4b; QUY_TAC_THIET_KE.md"],
    ["Chủ hộ, tách, nhập, đóng hộ; hủy, điều chỉnh phiếu; đơn giá theo tháng; chốt sổ; nhật ký; DbGateway, luật khai báo (22 – 24/12)",
     CLAUDE56 + ", " + KHAI + " điều khiển", KO, "3", "AI-013", "Commit 9b961c8 … 8807610"],
    ["Kiểm tra lần đọc trước commit, chốt cache; hoàn thiện giao diện, hai luật về ngày; sửa CI (25/12)",
     CLAUDE56 + "; " + CODEX + " (một phần); " + KHAI + " điều khiển", KO, "3", "AI-014 … AI-016", "Commit 65d976f"],
])
fill_grey(P("[Nhận xét ba đến năm câu]"), "Toàn bộ mã nguồn Sprint 3 do Claude Code viết theo yêu cầu \"làm Sprint 3\" của "
          + KHAI + " (mức 3, AI-001). Cách kiểm chứng đã làm: chạy toàn bộ test (gồm hồi quy Sprint 1, 2), đo hiệu năng "
          "theo NFR-002 và thử từng chức năng trên trình duyệt với bản demo. Hai đợt tái cấu trúc (19 – 20/12 và 21/12) do "
          "theo kiến trúc tự quyết định trước, phần mã sinh bằng Astra 6.3 và Neon (mức 2, AI-008, "
          "AI-010). Phần từ 22 đến 25/12, gồm cả phần lõi DbGateway, do Claude Code viết theo yêu cầu và quyết định của " + KHAI +
          " (mức 3, AI-013 … AI-016). Dự án một người nên không có người thứ hai review; điểm yếu này được bù bằng test, CI trên bốn môi "
          "trường và rà soát chéo giữa các công cụ AI, nhưng không thay được một người đọc mã độc lập.")

# ================================================================ CHƯƠNG 8
multi(P("[Đoạn giới thiệu chương"), "Chương này trình bày kế hoạch, dữ liệu, thiết kế test case và kết quả kiểm thử tại phiên "
      "bản nộp: 60/60 AC có test đạt, không test nào hỏng trên H2, 1 trong 592 test chưa đạt trên MySQL, NFR-002 đạt; "
      "UAT lần 2 đạt 20/20 bước chạy qua HTTP.")
fill_table(T[78], [
    ["Phạm vi kiểm thử", "18 user story, 60 AC; NFR-001 … NFR-004; phân quyền 5 vai trò; dữ liệu demo"],
    ["Ngoài phạm vi và lý do", "Kiểm thử tải nhiều người dùng (BQT chỉ vài người dùng); trình duyệt cũ; bảo mật mạng "
     "(chạy trong mạng nội bộ)"],
    ["Mức kiểm thử", "Tích hợp (service với CSDL H2 thật); API (MockMvc gọi /api/** bằng JWT, kèm phân quyền); Đồng thời "
     "(nhiều luồng; thao tác ngẫu nhiên so với mô hình độc lập); Giao diện (Vitest); Hệ thống (Tomcat thật, trình duyệt, UAT)"],
    ["Môi trường và công cụ", "JUnit 5, Spring Boot Test, MockMvc, Vitest; H2 trong bộ nhớ; MySQL 8.4 khi chạy riêng; GitHub Actions (Linux); "
     "macOS, JDK 21"],
    ["Tiêu chí bắt đầu", "Story đã code xong, build qua; AC đã chốt"],
    ["Tiêu chí kết thúc", "100% AC có test đạt; 0 lỗi Nghiêm trọng chưa sửa; NFR-002 đạt; toàn bộ test đạt trên H2 và MySQL; "
     "UAT đạt mọi bước"],
    ["Phân công", KHAI + " chốt AC và yêu cầu kiểu test; test viết từ AC, phần từ Sprint 3 do AI viết (Bảng 8.9)"],
])
fill_table(T[79], [
    ["Dữ liệu test tự tạo", "Mỗi lớp test tự tạo căn hộ, hộ, khoản thu cần dùng", "Mọi test chức năng",
     "Tạo trong @BeforeEach, xóa trong @AfterEach; CSDL H2 trong bộ nhớ, lược đồ do Flyway tạo", "src/test/resources/application.properties"],
    ["Dữ liệu demo", "12 căn hộ, 6 hộ (H001 … H006), 14 nhân khẩu, 3 khoản thu, kỳ tháng hiện tại, vài lần nộp, 1 đợt đóng "
     "góp, tài khoản 4 vai trò", "Thử trên trình duyệt, UAT, ảnh chụp", "DuLieuMau (profile demo); xóa data/demo để nạp lại",
     "khoitao/DuLieuMau.java"],
    ["Dữ liệu hiệu năng", "500 hộ, 12.000 lần nộp; mỗi hộ thứ 4 nộp một nửa", "NFR-002", "Sinh trong HieuNangTest",
     "HieuNangTest.java"],
    ["Trường hợp đặc biệt", "Ký tự %, _ trong ô tìm; tên tiếng Việt có dấu; số tiền \"7.5\", \"500 000\"; mật khẩu 7/8/64/65 ký "
     "tự; ngày cuối đợt", "Test biên", "Viết trong từng test", "TraCuuCuDanTest, ThuPhiTest, CaNhanTest, DongGopTest"],
])
fill_grey(P("[Nêu các kỹ thuật"), "Phân vùng tương đương cho số tiền (âm, 0, hợp lệ, vượt còn thiếu, không phải số); giá trị "
          "biên cho mật khẩu (7, 8, 64, 65 ký tự), số tiền (bằng đúng số còn thiếu), ngày (ngày cuối đợt đóng góp, 23:59 ngày "
          "cuối khoảng thống kê); bảng quyết định cho phân quyền (vai trò × bảng × r/w/e); kiểm thử chuyển trạng thái cho "
          "khoản phải thu (Chưa nộp → Nộp một phần → Đã nộp đủ); kiểm thử đồng thời (4 luồng gửi cùng lúc) cho chống ghi "
          "trùng; đoán lỗi cho ký tự đặc biệt trong ô tìm. Ngoài ra có ba kiểu test tìm lỗi mới: thao tác ngẫu nhiên so với một "
          "sổ tính độc lập trong bộ nhớ, chạy song song so với chạy lần lượt, và gọi ngẫu nhiên mọi API qua HTTP.")
fill_grey(P("Bảng 8.3"), "UC-011")
fill_table(T[80], [
    ["TC-011-01 Chức năng", "US-010 AC1; luồng chính", "H002 phải thu 476.000 đ, chưa nộp", "Ghi nộp 300.000 đ",
     "Còn thiếu 176.000 đ; có lần nộp mới", "Đạt"],
    ["TC-011-02 Chức năng", "US-010 AC2; nhánh 8a", "Khoản còn thiếu", "Lần lượt 0, -50.000, \"abc\", \"7.5\"",
     "Từ chối cả 4, không ghi", "Đạt"],
    ["TC-011-03 Chức năng", "US-010 AC3", "Đã có lần nộp", "Xem lịch sử nộp", "Có hộ, khoản, kỳ, số tiền, người thu, thời điểm",
     "Đạt"],
    ["TC-011-04 Tích hợp", "US-010 AC4; nhánh 10a", "CSDL bị làm lỗi khi ghi lần nộp", "Ghi nộp", "Không có lần nộp; còn "
     "thiếu giữ nguyên", "Đạt"],
    ["TC-011-05 Chức năng", "US-010 AC5; nhánh 8b", "Còn thiếu 647.500 đ", "Ghi nộp 1.000.000 đ", "Từ chối, báo vượt số còn thiếu",
     "Đạt"],
    ["TC-011-06 Tích hợp", "US-010 AC5", "Còn thiếu 500.000 đ", "Hai lần nộp 300.000 đ đến cùng lúc", "Chỉ một lần được ghi",
     "Đạt"],
    ["TC-011-07 Chức năng", "US-011 AC1; nhánh 7a", "Lần nộp đã lưu", "Gửi lại cùng mã phiên", "Không ghi thêm, số đã thu không đổi",
     "Đạt"],
    ["TC-011-08 Chức năng", "US-011 AC2", "Khoản còn thiếu", "Hai lần nộp khác mã phiên, cùng 100.000 đ", "Ghi đủ cả hai",
     "Đạt"],
    ["TC-011-09 Tích hợp", "US-011; nhánh 7a", "Form vừa mở", "4 yêu cầu cùng mã phiên đến cùng lúc", "Một lần nộp",
     "Đạt"],
    ["TC-011-10 API", "US-010, US-013; luồng chính", "JWT của thủ quỹ; kỳ 12/2026 đã lập", "POST /api/nop-tien 200.000 đ, "
     "người nộp khác chủ hộ; GET giấy xác nhận", "201; giấy xác nhận ghi đúng chủ hộ và người nộp", "Đạt"],
    ["TC-011-11 Chức năng", "US-011", "Khoản còn thiếu", "Ghi nộp không có mã phiên", "Từ chối, không ghi", "Đạt"],
    ["TC-011-12 Tích hợp", "NFR-001", "Vai trò thiếu quyền ghi", "Gọi lệnh ghi qua DbGateway", "Bị chặn, giao dịch tự "
     "rollback, không ghi", "Đạt"],
])
fill_table(T[81], [
    ["Luồng chính", "TC-011-01, TC-011-03, TC-011-10"],
    ["1a Hộ không còn thiếu", "Chưa có test tự động"],
    ["4a Hủy", "Chưa có test tự động"],
    ["7a Mã phiên đã có", "TC-011-07, TC-011-09 (thiếu mã phiên: TC-011-11)"],
    ["8a Số tiền không hợp lệ", "TC-011-02"],
    ["8b Vượt số còn thiếu", "TC-011-05, TC-011-06"],
    ["10a Lỗi CSDL giữa chừng", "TC-011-04"],
])
fill_table(T[82], [
    ["KB-01", "Thu phí trọn một kỳ", "UC-010, UC-011, UC-013, UC-014",
     "Lập kỳ tháng 12 → ghi nộp một phần cho H002 → xuất xác nhận → lọc hộ còn thiếu",
     "H002 còn thiếu 176.000 đ; giấy xác nhận 300.000 đ; H002 có trong danh sách còn thiếu",
     "Đạt khi thử trên giao diện 25/12 và ở UAT lần 2"],
    ["KB-02", "Lưu lặp không ghi trùng", "UC-011", "Ghi nộp → bấm Lưu lần nữa", "Không ghi thêm, lịch sử không thêm dòng",
     "Đạt (ThuPhiTest, GiaoDichNopTienTest; thử trên trình duyệt)"],
    ["KB-03", "Đóng góp không tạo nợ", "UC-009, UC-012, UC-014", "Mở đợt khuyến học → H005 đóng 150.000 đ → xem Hộ còn thiếu",
     "DG-… được ghi; H006 không đóng nhưng không có dòng nợ quỹ khuyến học", "Đạt khi thử trên trình duyệt và ở UAT lần 2"],
    ["KB-04", "Báo cáo thực thu cuối tháng", "UC-011, UC-012, UC-015", "Thống kê 01/12 – hôm nay → Xuất Excel",
     "Tách bắt buộc / tự nguyện; file khớp trang", "Đạt khi thử trên trình duyệt và ở UAT lần 2"],
    ["KB-05", "Cung cấp danh sách cư dân", "UC-008", "Cán bộ cư dân lọc H001 → Xuất Excel; thủ quỹ gọi /api/nhan-khau/xuat",
     "File 3 dòng, 11 cột (thêm Số CCCD); thủ quỹ bị từ chối", "Đạt (TraCuuCuDanTest, Sprint23ApiTest; UAT lần 2)"],
])
fill_table(T[83], [
    ["NFR-001", "100% thao tác trái quyền bị từ chối", "Gọi REST API bằng JWT của từng vai trò; thu hồi quyền, khóa "
     "tài khoản lúc đang chạy (MockMvc)", "Trái quyền nhận 403; chưa đăng nhập, JWT sai hoặc tài khoản bị khóa nhận 401; "
     "thu hồi quyền có hiệu lực ngay; lệnh ghi trái quyền bị chặn và rollback", "Đạt",
     "Sprint1ApiTest, RbacDongVaRollbackTest"],
    ["NFR-002", "≥ 95/100 lần ≤ 2 giây", "500 hộ, 12.000 lần nộp; 100 lần mỗi thao tác gọi service; thêm 200 yêu cầu HTTP "
     "đồng thời (20 người dùng ảo) qua Tomcat thật; H2, MacBook, 25/12/2026", "100/100 lần ≤ 2 giây. Trung vị: tìm hộ < 1 ms; "
     "lọc hộ còn thiếu < 1 ms; thống kê cả năm 9 ms (p95 15 ms, chậm nhất 20 ms). Qua HTTP: 200/200 thành công, khoảng "
     "2.900 yêu cầu/giây, p50 5 ms, p95 17 ms (số đổi nhẹ giữa các lần chạy)",
     "Đạt", "HieuNangTest, HieuNangThucTeTest (in kết quả ra màn hình)"],
    ["NFR-003", "Chỉ người có nhiệm vụ xuất được", "Gọi /api/nhan-khau/xuat, /api/thong-ke/xuat bằng vai trò không có "
     "quyền e", "Vai trò Chỉ xem nhận 403 khi xuất dù xem được; vai trò có quyền e tải được; tệp xuất khớp trang", "Đạt", "Sprint23ApiTest, GoiApiNgauNhienTest"],
    ["NFR-004", "0 lần nộp trùng, lỗi giữa chừng không ghi gì", "4 luồng gửi cùng mã phiên; CSDL bị làm lỗi giữa chừng",
     "1 lần nộp; không có lần nộp nào khi lỗi", "Đạt", "GiaoDichNopTienTest, XungDotDongThoiTest"],
    ["NFR-005", "100% lỗi nhập liệu hiện cạnh ô", "Test kiểm tra lỗi gắn đúng tên ô; thử form ghi nộp trên giao diện React",
     "API trả lỗi theo ô; giao diện hiện dưới ô. Chưa khảo sát người dùng thật", "Đạt một phần", "ThuPhiTest, CaNhanTest; Vitest; thử tay 25/12"],
    ["NFR-006", "Chạy trên Windows; test đạt trên MySQL", "Cài trên máy Windows; mvn test với MySQL 8.4 (Docker), 25/12/2026",
     "MySQL 8.4: 592 test, 586 đạt, 5 bỏ qua, 1 không đạt (TronThaoTacTest cố ý dồn mọi thao tác ghi vào rất ít dòng: 5 đến 16 lần deadlock trong khoảng 1.000 thao tác tùy lần chạy, vượt ngưỡng cho phép 1%; GoiApiNgauNhienTest lần đầu mới chạm 47/74 API vì máy tải nặng, chạy riêng lại thì đạt). Windows: chưa có máy để đo", "Chưa đạt (Windows)", "T3-24, T3-26"],
])
fill_grey(P("Phiên bản được kiểm thử"), [BAN, "25/12/2026"])
fill_table(T[84], [
    ["Đơn vị", "Tự động (JUnit thuần, không Spring)", "161", "161", "0", "0", "0"],
    ["Chức năng", "Tự động (service + H2)", "187", "186", "0", "0", "1"],
    ["API", "Tự động (MockMvc hoặc HTTP thật, JWT)", "118", "117", "0", "0", "1"],
    ["Tích hợp", "Tự động (đồng thời, giao dịch, cache, nâng cấp CSDL, hiệu năng)", "126", "117", "0", "0", "9"],
    ["Giao diện", "Tự động (Vitest, Testing Library)", "114", "114", "0", "0", "0"],
    ["Kịch bản", "Script gọi HTTP trên bản demo (UAT lần 2)", "20", "20", "0", "0", "0"],
    ["Tổng", "", "726", "715", "0", "0", "11"],
])
fill_grey(P("Minh chứng"), "target/surefire-reports sau khi chạy mvn test ngày 25/12/2026 trên H2 (\"Tests run: 592, Failures: 0, Errors: 0, "
          "Skipped: 11\"); npx vitest run (114/114); docs/kiem-thu/Ma_tran_AC_Test.xlsx nối từng AC với test và kết quả")
fill_grey(P("[Nhận xét: phần chưa đạt"), "11 test bỏ qua khi chạy trên H2 vì cần Redis thật (4), cần MySQL hoặc chỉ dùng để đo, chạy dài "
          "(7). MySQL 8.4: 592 test, 586 đạt, 5 bỏ qua, 1 không đạt (TronThaoTacTest cố ý dồn mọi thao tác ghi vào rất ít dòng: 5 đến 16 lần deadlock trong khoảng 1.000 thao tác tùy lần chạy, vượt ngưỡng cho phép 1%; GoiApiNgauNhienTest lần đầu mới chạm 47/74 API vì máy tải nặng, chạy riêng lại thì đạt). Lần chạy tự động ngày 25/12 trên main hỏng ở hai việc test máy chủ vì BUG-036, BUG-037; hai lỗi đã sửa và kiểm lại trong Docker (Linux). Số test tăng từ 215 (21/12) lên 592 vì thêm nghiệp vụ mới, test đồng thời và test ngẫu nhiên. Đối chiếu "
          "Bảng 8.1, tiêu chí kết thúc còn thiếu một test trên MySQL. UAT lần 2 (docs/kiem-thu/chay_uat_lan_2.py) do Claude Code viết script và chạy qua HTTP trên bản demo mới nạp, không phải người dùng thật bấm: lần đầu 17/20 bước đạt, lộ ra BUG-038 và hai bước kịch bản đã cũ (thêm cột Số CCCD; người có quyền đọc được xem phiếu); sau khi sửa lỗi và cập nhật kịch bản thì đạt 20/20. Bước 8, 16 là test tự động; bước 23 không áp dụng. Chưa đo độ phủ mã.")
fill_table(T[85], [
    ["BUG-001", "Gửi form khi không có quyền thì ra lỗi 405 thay vì trang báo không có quyền. Tái hiện: đăng nhập Chỉ xem, "
     "gửi POST sửa hộ", "Test tự động (Sprint 1)", "Trung bình", "Cấu hình chuyển hướng lỗi quyền chưa xử lý POST",
     "Sửa SecurityConfig, thêm test", "Đã sửa"],
    ["BUG-002", "Ghi được biến động có ngày trước biến động gần nhất", "Test tự động (Sprint 1)", "Trung bình",
     "Thiếu quy tắc thứ tự ngày", "Thêm kiểm tra và test", "Đã sửa"],
    ["BUG-003", "Test phụ thuộc ngày hệ thống, chạy ngày khác thì sai", "Chạy test (Sprint 1)", "Nhẹ", "Dùng LocalDate.now()",
     "Tiêm Clock, test đặt ngày cố định", "Đã sửa"],
    ["BUG-004", "Ô tìm hộ dùng ký tự thoát \\ trong LIKE: đúng trên H2, hỏng trên MySQL", "Chạy test trên MySQL (Sprint 2)",
     "Trung bình", "MySQL coi \\ là ký tự thoát của chuỗi", "Đổi ký tự thoát sang \"!\"", "Đã sửa"],
    ["BUG-005", "Nút Lưu bị khóa khi bấm Back về trang ghi nộp", "Thử trên trình duyệt (Sprint 2)", "Trung bình",
     "Trình duyệt giữ trạng thái khóa nút từ bộ nhớ đệm", "Mở lại nút khi trang hiện lại (commit 870c69a)", "Đã sửa"],
    ["BUG-006", "Mã giao dịch NT-… xuống dòng trong bảng lịch sử nộp tiền", "Thử trên trình duyệt (Sprint 3)", "Nhẹ",
     "Cột hẹp, không có nowrap", "CSS td.ma { white-space: nowrap } (T29)", "Đã sửa"],
    ["BUG-007", "Test CaNhanTest so sánh chuỗi \"Hoàng Thị Em\" với HTML trả về nên luôn sai", "Chạy test (Sprint 3)", "Nhẹ",
     "Test do AI viết không tính tới việc Thymeleaf mã hóa ký tự có dấu thành &agrave;", "Đổi điều kiện kiểm tra", "Đã sửa"],
    ["BUG-008", "GET /api/khoan-thu/{id} của khoản tự nguyện trả 500", "Rà soát mã (20/12)", "Trung bình",
     "Đọc danh sách đợt (LAZY) ngoài giao dịch", "Đọc trong giao dịch", "Đã sửa"],
    ["BUG-009", "Lỗi 500 hoặc 400 do Spring sinh bị đổi thành 401, giao diện tự đăng xuất", "Rà soát mã (20/12)", "Trung bình",
     "Đường dẫn /error chưa được cho phép", "Cho phép /error và luồng ERROR", "Đã sửa"],
    ["BUG-010", "Tài khoản Chỉ xem xuất được Excel thống kê", "Rà soát mã (20/12)", "Trung bình", "/api/thong-ke/xuat không "
     "kiểm quyền e", "Thêm @PreAuthorize lan_nop:e, dong_gop:e; test bước 8", "Đã sửa"],
    ["BUG-011", "Giấy xác nhận ghi tên người nộp vào ô Chủ hộ", "Rà soát mã (20/12)", "Nhẹ", "Lấy nhầm trường", "Lấy người đại "
     "diện của hộ", "Đã sửa"],
    ["BUG-012", "Hai người tạo cùng mã căn hộ hoặc mã khoản thu cùng lúc: một người nhận 500 thay vì báo trùng mã",
     "Rà soát mã (20/12)", "Nhẹ", "Lỗi UNIQUE của CSDL rơi vào nhánh lỗi chung", "ApiExceptionHandler đổi lỗi trùng khóa "
     "(SQLState 23505, mã 1062) thành 409", "Đã sửa (21/12)"],
    ["BUG-013", "Nhập chuỗi dài hơn cột (mã căn hộ > 20 ký tự, họ tên > 100, ghi chú > 255…) hoặc diện tích vượt DECIMAL(8,2) "
     "trả 500 thay vì báo lỗi ở ô; 10 test biên hỏng", "Test biên tự động (AI-011, 21/12)", "Trung bình",
     "Service không kiểm tra độ dài; CSDL từ chối và lỗi rơi vào nhánh 500", "Thêm @ToiDaTrim, KiemTra.toiDa đọc độ dài từ "
     "@Column; BangEntityDoDaiCotTest đối chiếu", "Đã sửa (21/12)"],
    ["BUG-014", "Đường dẫn không tồn tại (404) và sai phương thức (405) trả thân rỗng thay vì JSON {thongBao}",
     "Test biên tự động (AI-011, 21/12)", "Nhẹ", "ApiExceptionHandler chỉ áp cho gói api nên không bắt lỗi khi chưa tìm "
     "được controller", "Xử lý NoResourceFoundException, HttpRequestMethodNotSupportedException", "Đã sửa (21/12)"],
    ["BUG-015", "Số \"hộ chưa lập được khoản thu\" đếm theo số dòng thay vì số hộ; giao diện không cảnh báo khi số này > 0",
     "Rà soát mã (AI-010, 21/12)", "Trung bình", "Dùng count(k) thay vì count(distinct k.ho.id); thiếu nhánh hiển thị",
     "Đếm theo hộ; thêm cảnh báo soChuaLapDuoc", "Đã sửa (21/12)"],
    ["BUG-016", "Bộ lọc ngày trên giao diện lệch một ngày vào đầu ngày", "Rà soát mã (AI-010, 21/12)", "Nhẹ",
     "Dùng toISOString() nên ngày bị đổi sang giờ UTC", "Định dạng ngày theo giờ địa phương", "Đã sửa (21/12)"],
    ["BUG-017", "Danh sách công nợ và dòng tổng tiền có thể lệch nhau khi có người ghi nộp đúng lúc đang xem",
     "Rà soát mã (AI-010, 21/12)", "Trung bình", "Hai câu SQL đọc rời nhau ở mức READ_COMMITTED",
     "Gộp một truy vấn hoặc đọc trong giao dịch REPEATABLE_READ", "Đã sửa (21/12)"],
    ["BUG-018", "Kết quả của lần lọc cũ đến sau ghi đè kết quả mới; sự kiện SSE áp vào bộ lọc đang gõ dở",
     "Rà soát mã (AI-010, 21/12)", "Trung bình", "Giao diện React không hủy yêu cầu cũ",
     "Hook useTrangBaoCao dùng AbortController, tách bộ lọc đang nhập với bộ lọc đã xác nhận", "Đã sửa (21/12)"],
    ["BUG-019", "Danh sách công nợ, kỳ thu, tài khoản trả toàn bộ dòng một lần; trang cuối dựa vào điều kiện "
     "\"đủ 100 dòng\"", "Rà soát mã (AI-010, 21/12)", "Trung bình", "API chưa phân trang", "PhanTrang (tối đa 200 dòng), "
     "Slice<PhaiThuDto> đọc thừa một dòng để biết còn trang sau", "Đã sửa (21/12)"],
    ["BUG-020", "Sửa họ tên, số điện thoại của mình thì bị đăng xuất", "Gọi API ngẫu nhiên (24/12)", "Trung bình",
     "JWT dùng chung cột phiên bản với hồ sơ", "Tách cột phien_ban_xac_thuc (V14)", "Đã sửa (24/12)"],
    ["BUG-021", "Kỳ lập khi chưa có hộ nào thì mất khỏi bảng tình hình thu", "So với mô hình thu phí (24/12)", "Nhẹ",
     "Truy vấn đi từ khoản phải thu thay vì từ kỳ", "Đổi sang left join từ kỳ", "Đã sửa (24/12)"],
    ["BUG-022", "Một hộ có thể có hai người ghi là \"Chủ hộ\"", "So với mô hình cư dân (24/12)", "Trung bình",
     "Thêm, chuyển đến, tách hộ không xét chủ hộ hiện có", "Luật chung cho mọi thao tác ghi người", "Đã sửa (24/12)"],
    ["BUG-023", "Nhiều máy chủ cùng khởi động trên CSDL trống làm hỏng lược đồ", "Khởi động 3 tiến trình thật (24/12)", "Nghiêm trọng",
     "Máy sau tưởng bảng đang tạo dở là CSDL đời cũ", "Giữ khóa tới khi Flyway chạy xong", "Đã sửa (24/12)"],
    ["BUG-024", "Tài khoản bị khóa vẫn dùng được tới 32 giây ở máy chủ khác khi Redis lỗi", "Tắt Redis lúc đang chạy (24/12)",
     "Nghiêm trọng", "Lệnh xóa cache bị lỡ thì bỏ luôn", "Gửi lại tới khi được; mất nhịp Redis thì không dùng cache", "Đã sửa (24/12)"],
    ["BUG-025", "Lập kỳ trên MySQL trộn diện tích cũ với mới khi có người sửa căn hộ cùng lúc", "Song song so với lần lượt (24/12)",
     "Nghiêm trọng", "Câu khóa dòng không khóa bảng nạp kèm", "Lập kỳ đọc thường, KiemTraCuoi so lại trước commit", "Đã sửa (24/12)"],
    ["BUG-026", "Màn hình hộ không còn hiện hạn tạm trú (US-006 AC1, AC2)", "Phá từng điều kiện truy vấn (24/12)", "Trung bình",
     "Mất khi chuyển sang React; chỉ còn test gọi service", "Thêm GET /api/ho/{id}/cu-tru và cột Cư trú", "Đã sửa (24/12)"],
    ["BUG-027", "Rớt mạng thoáng qua thì bị đẩy ra trang đăng nhập, mất biểu mẫu đang nhập", "Thử giao diện khi rớt mạng (24/12)",
     "Trung bình", "Mọi lỗi của /auth/me đều coi là hết phiên", "Chỉ 401 mới đăng xuất; thêm nút Thử lại", "Đã sửa (24/12)"],
    ["BUG-028", "Mất mạng khi đang ghi tiền rồi tải lại trang thì có thể ghi trùng", "Rà soát tình huống mất mạng (24/12)", "Nghiêm trọng",
     "Trang tải lại sinh mã phiên mới", "Giữ mã phiên chưa có kết quả và hỏi lại (choKetQua.js)", "Đã sửa (24/12)"],
    ["BUG-029", "Năm trang báo \"Không tìm thấy\", \"Chưa có…\" khi đang tải hoặc khi mất mạng", "Viết test cho US-007 AC3, US-003 AC2 (25/12)",
     "Trung bình", "Danh sách chưa tải xong bị coi là danh sách rỗng", "Chỉ báo trống khi máy chủ đã trả danh sách rỗng", "Đã sửa (25/12)"],
    ["BUG-030", "Trên MySQL, một thao tác thỉnh thoảng gặp deadlock cả 3 lần và người dùng nhận 409", "TronThaoTacTest (24, 25/12)", "Nhẹ",
     "Nhiều thao tác khóa cùng bảng theo thứ tự khác nhau khi tải dồn dập", "Đã rollback sạch, bấm lại là được; giữ mức thử lại 3 lần", "Còn mở"],
    ["BUG-031", "Hộ có khoản \"chưa lập được\" trong kỳ đã chốt thì không đóng được tới khi mở chốt", "Rà soát mã (25/12)", "Nhẹ",
     "Khoản chưa có số tiền vẫn bị tính là còn nợ", "Mở chốt kỳ, xử lý khoản đó rồi đóng hộ", "Còn mở"],
    ["BUG-032", "Lệnh đọc, ghi qua DbGateway được cho qua khi không có ai đăng nhập", "Rà soát mã (25/12)", "Nghiêm trọng",
     "Chưa đăng nhập bị hiểu là tác vụ nội bộ", "Từ chối mặc định; tác vụ lúc khởi động chạy qua PhienHeThong", "Đã sửa (25/12)"],
    ["BUG-033", "Người chuyển đến ghi được ngày trước khi hộ thành lập; sửa được ngày sinh thành sau ngày chuyển đến", "Thử trên giao diện (25/12)",
     "Trung bình", "Thiếu luật so với ngày lập hộ và biến động đầu tiên", "Thêm hai @Luat trong LuatCuDan và test", "Đã sửa (25/12)"],
    ["BUG-034", "Quản trị viên không xem được chi tiết /actuator/health; test không phát hiện vì dùng tệp cấu hình riêng", "Rà soát mã (25/12)", "Nhẹ",
     "Bộ lọc JWT bỏ qua /actuator; thiếu khai vai trò được xem", "Sửa bộ lọc, cấu hình; test nạp cấu hình thật", "Đã sửa (25/12)"],
    ["BUG-035", "Rớt kết nối thì màn hình không tự cập nhật nữa", "Rà soát giao diện (25/12)", "Trung bình",
     "Trình duyệt nối lại bằng vé SSE đã dùng nên bị từ chối", "Xin vé mới mỗi lần nối lại (api.js)", "Đã sửa (25/12)"],
    ["BUG-036", "Trên Linux, người mạng chậm tải tệp Excel lớn nhận tệp bị cụt", "CI trên GitHub (25/12), tái hiện trong Docker", "Trung bình",
     "Linux nới bộ đệm gửi quá lớn nên Tomcat tưởng máy khách đã ngừng nhận", "Giới hạn bộ đệm gửi 256 KB (BoDemGui)", "Đã sửa (25/12)"],
    ["BUG-037", "4 test hỏng trên CI dù đạt ở máy cá nhân", "CI trên GitHub (25/12)", "Nhẹ", "Hai lớp test chỉ dọn hai bảng nên vướng dữ liệu của lớp chạy "
     "trước", "Dọn đủ mọi bảng nghiệp vụ trước và sau mỗi test (DonCsdl)", "Đã sửa (25/12)"],
    ["BUG-038", "Tra cứu và tệp Excel không có nơi đến của người đã chuyển đi", "UAT lần 2, bước 2 (25/12)", "Trung bình",
     "Câu truy vấn chỉ lấy địa điểm của đợt tạm trú", "Lấy thêm nơi đến từ biến động chuyển đi gần nhất; test mô hình so cả nơi đến", "Đã sửa (25/12)"],
    ["BUG-039", "Máy chủ trả 201 nhưng thiếu phiếu thì trang xóa mã phiên, tải lại là không gửi lại được đúng lần đó", "Codex rà soát (25/12)", "Nghiêm trọng",
     "Xóa mã trước khi kiểm tra phiếu", "Chỉ xóa khi phiếu khớp loại, khoản, số tiền (choKetQua.js)", "Đã sửa (25/12)"],
    ["BUG-040", "Mất phản hồi khi đánh dấu lượt in thì in được hai bản gốc của một phiếu", "Codex rà soát (25/12)", "Trung bình",
     "Bỏ qua lỗi rồi vẫn gọi in", "Chưa xác nhận được lượt in thì không in; người chỉ xem in ra bản sao", "Đã sửa (25/12)"],
    ["BUG-041", "Đổi kỳ ở trang Hộ còn thiếu vẫn để phiếu báo phí của kỳ cũ", "Codex rà soát (25/12)", "Trung bình",
     "Phiếu không gắn với bảng đang xem", "Đóng phiếu, hủy yêu cầu cũ khi bảng đổi", "Đã sửa (25/12)"],
    ["BUG-042", "So phiên bản khi ID tìm sau khi khóa báo lỗi lập trình; cache không nhận tên bảng có schema hoặc dấu nháy", "Codex rà soát (25/12)", "Nhẹ",
     "Hai trường hợp chưa hàm nào dùng tới", "So theo ID thật của từng yêu cầu; đọc đúng tên bảng, không rõ thì không cất cache", "Đã sửa (25/12)"],
    ["BUG-043", "Lập kỳ nạp mọi hộ đang ở vào bộ nhớ nên RAM tăng theo số hộ", "Codex rà soát (25/12)", "Nhẹ",
     "Nạp nguyên entity hộ và căn hộ trong khi chỉ cần ba giá trị", "Chỉ đọc ID, mã căn, diện tích, không thêm khóa: 1.200 hộ còn 2 entity thay vì 2.402", "Đã sửa (25/12)"],
])
fill_grey(P("[Nhận xét: loại lỗi"), "Lỗi hay gặp nhất là khác biệt môi trường (H2 với MySQL, trình duyệt giữ bộ nhớ đệm, "
          "ngày hệ thống), phát hiện được nhờ chạy test trên CSDL thật và thử trên trình duyệt chứ không phải nhờ test đơn "
          "vị. BUG-007 là lỗi trong mã test do AI sinh, phát hiện ngay khi chạy test. BUG-008 … BUG-012 tìm được khi rà soát "
          "sau tái cấu trúc bằng cách chạy bản demo trên CSDL tạm và gọi API đồng thời, không phải nhờ bộ test. BUG-013, "
          "BUG-014 do bộ test biên viết thêm phát hiện (12 test hỏng); BUG-015 … BUG-019 tìm được khi rà soát lần hai, phần "
          "lớn là lỗi đọc dữ liệu đồng thời và lỗi giao diện bất đồng bộ mà test đơn vị khó bắt. Từ 22/12 dự án chuyển sang test "
          "tự sinh thao tác và so với mô hình độc lập; hơn 40 lỗi được tìm ra theo cách này, bảng chỉ ghi những lỗi đáng kể. BUG-036, BUG-037 "
          "chỉ lộ ra trên máy Linux của CI; BUG-038 chỉ lộ khi chạy kịch bản UAT; BUG-039 … BUG-043 do Codex tìm khi rà soát bản đã đẩy lên.")
fill_table(T[86], [
    ["1", "Toàn bộ AC của 18 user story", "88 test khác nhau (Ma_tran_AC_Test.xlsx)", "Sau mỗi lần sửa", "60/60 AC đạt, 25/12/2026"],
    ["2", "Chống ghi trùng, lỗi giữa chừng", "TC-011-04, 06, 07, 09; XungDotDongThoiTest; HoiQuyThuPhiTest", "Sau mỗi lần sửa", "Đạt, 25/12/2026"],
    ["3", "Lỗi đã sửa BUG-001 … BUG-029, BUG-032 … BUG-043", "Test tương ứng trong CuDanTest, ThuPhiTest, Sprint1ApiTest, Sprint23ApiTest, "
     "RangBuocDauVaoApiTest, HoiQuyThuPhiTest, HoiQuySuaLoiTest; Vitest", "Sau mỗi lần sửa",
     "Đạt, 25/12/2026; BUG-005, 006, 007 không còn áp dụng (giao diện cũ đã bỏ); BUG-030, 031 còn mở"],
    ["4", "Chạy trên MySQL", "Toàn bộ test với cấu hình MySQL", "Trước khi gắn tag", "25/12/2026: MySQL 8.4: 592 test, 586 đạt, 5 bỏ qua, 1 không đạt (TronThaoTacTest cố ý dồn mọi thao tác ghi vào rất ít dòng: 5 đến 16 lần deadlock trong khoảng 1.000 thao tác tùy lần chạy, vượt ngưỡng cho phép 1%; GoiApiNgauNhienTest lần đầu mới chạm 47/74 API vì máy tải nặng, chạy riêng lại thì đạt)."],
    ["5", "Kịch bản UAT", "KB-01 … KB-05", "Trước khi gắn tag", "25/12/2026: đạt 20/20 bước (docs/kiem-thu/UAT_lan_2_ket_qua.txt)"],
])
bang_ai(87, [
    ["Kế hoạch, dữ liệu kiểm thử (8.1, 8.2)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-006", "Bảng 8.1; DuLieuMau.java, HieuNangTest.java"],
    ["Thiết kế test case UC-011 (8.3)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-006", "ThuPhiTest, GiaoDichNopTienTest"],
    ["Mã kiểm thử tự động Sprint 1, 2", KHAI, KO, MUC, NK, "CuDanTest, ThuPhiTest"],
    ["Mã kiểm thử tự động Sprint 3", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-002",
     "CongNoThongKeTest, TraCuuCuDanTest, CaNhanTest"],
    ["Mã kiểm thử API, đồng thời, cache (19 – 20/12)", ASTRA + ", " + KHAI + " điều khiển", KO, "3",
     "AI-008", "Sprint1ApiTest, Sprint23ApiTest, RbacDongVaRollbackTest, XungDotDongThoiTest, CacheCaffeineTest, HieuNangThucTeTest"],
    ["Rà soát lỗi lần hai, test hồi quy (21/12)", ASTRA + ", " + KHAI + " điều khiển", KO, "3", "AI-010",
     "BUG-015 … BUG-019; HoiQuyThuPhiTest, BangEntityDoDaiCotTest, ThoiHanCacheTest"],
    ["Test biên, test tiện ích (21/12)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-011",
     "TienIchThuanTest, RangBuocDauVaoApiTest; BUG-013, BUG-014"],
    ["Test ngẫu nhiên, đồng thời, mất mạng, nâng cấp CSDL, giao diện; ma trận AC – test (22 – 25/12)", CLAUDE56 + ", " + KHAI + " điều khiển", KO, "3",
     "AI-013, AI-014, AI-016", "MoHinhThuPhiTest, MoHinhCuDanTest, SongSongVaLanLuotTest, GoiApiNgauNhienTest; docs/kiem-thu"],
    ["Kiểm thử phi chức năng, báo cáo lỗi, hồi quy (8.4, 8.6, 8.7)", CLAUDE56 + ", " + KHAI + " điều khiển", KO, "3", "AI-013, AI-014", "HieuNangTest; Bảng 8.7, 8.8"],
])
fill_grey(P("[Nhận xét hai đến ba câu]"), "Phần lớn test và việc rà soát lỗi do AI làm (Claude Code ở Sprint 3, Astra 6.3 ở hai "
          "đợt tái cấu trúc). Test Sprint 3 do AI viết cùng lúc với mã chức năng (AI-002), nên có nguy cơ test chỉ "
          "kiểm tra đúng điều mã đang làm thay vì điều AC yêu cầu. Cách giảm nguy cơ này từ 22/12: cố ý làm hỏng từng luật nghiệp vụ, từng điều kiện "
          "truy vấn để xem test có đỏ, và so kết quả với mô hình độc lập. Việc này vẫn do AI làm, không có người thứ hai kiểm tra lại.")

# ================================================================ CHƯƠNG 9
multi(P("[Đoạn giới thiệu chương"), "Chương này mô tả gói bàn giao, môi trường, cách cài đặt trên Windows và hướng dẫn sử "
      "dụng cho hai công việc thường gặp, viết cho người của BQT không biết lập trình. Có hai cách cài: gói zip chạy bằng "
      "tệp .bat trên một máy Windows, hoặc Docker Compose cho máy chủ nhiều người dùng.")
fill_grey(P("Phiên bản:"), ["0.3.0-sprint3", "nhánh main", "25/12/2026"])
fill_table(T[88], [
    ["1", "Mã nguồn", REPO, "Nhánh main"],
    ["2", "Bản đã build hoặc bộ cài (nếu có)", "phat-hanh/dong-goi.sh tạo bluemoon-<phiên bản>.zip; Dockerfile, docker-compose.yml, nginx/", "Zip gồm jar kèm giao diện, 3 tệp "
     ".bat, hướng dẫn. Gói 0.3.0 chưa đính vào Releases; hai bản đã phát hành là v0.1.0, v0.2.0"],
    ["3", "Tập lệnh tạo cơ sở dữ liệu và dữ liệu thử", "src/main/resources/db/migration", "Flyway V1 … V15 tạo bảng khi chạy; "
     "dữ liệu demo nạp bằng hồ sơ demo (DuLieuMau)"],
    ["4", "Tệp cấu hình mẫu", "src/main/resources/application*.properties, .env.example", "H2 (mặc định), demo, mysql; mật khẩu đọc từ "
     "biến môi trường"],
    ["5", "Tài liệu", "README.md, HUONG_DAN_CAI_DAT.md, docs/", "Cài đặt, sử dụng, Sprint Backlog, báo cáo, slide"],
])
fill_grey(P("Chức năng có trong phiên bản"), "Tài khoản: đăng nhập (JWT), tạo tài khoản, tạo vai trò và gán quyền theo bảng, khóa, đổi mật khẩu. Cư dân: "
          "căn hộ, hộ, chủ hộ, tách, nhập, đóng hộ, nhân khẩu, chuyển đến, chuyển đi, tạm trú, tạm vắng, tra cứu và xuất Excel. "
          "Thu phí: khoản thu, đơn giá theo tháng, đợt đóng góp, lập kỳ, chốt sổ, ghi nộp, hủy và điều chỉnh phiếu, ghi đóng "
          "góp, giấy xác nhận, phiếu thông báo phí. Báo cáo: hộ còn thiếu, thống kê thực thu, tình hình thu, xuất Excel. Quản "
          "trị: nhật ký kiểm toán.")
fill_grey(P("Hạn chế đã biết"), "Đơn giá trong dữ liệu demo do nhóm quy định; chưa cài thử trên Windows (NFR-006); "
          "trên MySQL khi tải dồn dập, một thao tác có thể báo bận và phải bấm lại (BUG-030); hộ có khoản chưa lập được trong kỳ đã "
          "chốt thì phải mở chốt mới đóng được (BUG-031); chưa xử lý nộp thừa (QT-05); cụm Docker mới chạy HTTP; chưa thử in phiếu "
          "trên nhiều trình duyệt.")
fill_table(T[89], [
    ["Hệ điều hành", "Windows 10/11 64-bit, macOS hoặc Linux", "macOS (máy của " + KHAI + ")", "Chưa thử trên Windows"],
    ["Phần cứng", "CPU 2 nhân, RAM 4 GB, 500 MB đĩa trống", "MacBook (Apple Silicon)", ""],
    ["Phần mềm nền", "Java 21 (cách A, gói zip); hoặc Docker Desktop (cách B)", "JDK 21, Maven 3.9, Node.js",
     "Node.js chỉ cần khi tự build từ mã nguồn"],
    ["Cơ sở dữ liệu", "H2 có sẵn; hoặc MySQL 8 trở lên; MySQL 8.4 trong Docker", "H2; MySQL 8.4 (Docker)", "Khuyến nghị MySQL khi dùng thật"],
    ["Mạng, cổng kết nối", "Cách A: cổng 8080; cách B: cổng 80", "localhost:8080",
     "Đổi cổng API bằng --server.port"],
    ["Phía người dùng", "Chrome, Edge hoặc Firefox bản mới", "Trình duyệt dựa trên Chromium", ""],
])
fill_table(T[90], [
    ["1", "Cài JDK 21 (Windows x64, tệp .msi) với lựa chọn mặc định", "java -version in 21 trở lên", "Không nhận lệnh java: mở lại cửa sổ lệnh"],
    ["2", "Giải nén bluemoon-<phiên bản>.zip vào một thư mục cố định, ví dụ D:\\BlueMoon", "Có bluemoon.jar và 3 tệp .bat", ""],
    ["3", "Nhấp đúp chay-bluemoon.bat (hoặc chay-demo.bat để thử dữ liệu mẫu), đợi dòng \"Started BlueMoonApplication\"",
     "Cửa sổ đen hiện mật khẩu admin một lần ở lần chạy đầu", "Port 8080 was already in use: đóng bản đang chạy, hoặc thêm --server.port=8081"],
    ["4", "Mở http://localhost:8080, đăng nhập admin, đổi mật khẩu ngay", "Thấy trang Tổng quan BlueMoon", ""],
    ["5", "Tạo tài khoản cho từng thành viên BQT theo vai trò; không dùng chung admin", "Thành viên đăng nhập được", ""],
    ["6", "Dùng thật: cài MySQL 8 trở lên, chạy chay-mysql.bat; sao lưu theo mục 5 của HUONG_DAN_CAI_DAT.md", "CSDL bluemoon được tạo tự động",
     "Access denied: sai mật khẩu MySQL, chạy lại"],
    ["B", "Máy chủ nhiều người dùng: cp .env.example .env, điền 4 giá trị, chạy docker compose up -d --build --wait", "Mở http://<địa chỉ máy chủ> "
     "thấy trang đăng nhập", "Thiếu biến trong .env: compose dừng và báo; cổng 80 đang bận: tắt phần mềm đang dùng"],
])
fill_table(T[91], [
    ["Người thực hiện, không tham gia viết hướng dẫn", "Chưa có: nhóm một thành viên, chưa nhờ được người ngoài"],
    ["Môi trường", "Chưa thử trên Windows"],
    ["Thời gian hoàn thành", "–"],
    ["Bước gặp khó khăn", "Chưa ghi nhận được vì chưa thực hiện (task T3-26)"],
])
fill_grey(P("Đối tượng và phạm vi sử dụng"), "Thành viên BQT chung cư BlueMoon dùng để quản lý hồ sơ cư dân và thu phí hằng "
          "tháng; không dùng để thanh toán trực tuyến, không dùng cho cư dân tự đăng nhập.")
fill_grey(P("[Tên công việc 1]"), "Tra cứu và xuất danh sách cư dân")
fill_grey(P("Người thực hiện"), "Cán bộ cư dân")
fill_grey(P("Trước khi bắt đầu"), "Đã đăng nhập bằng tài khoản Cán bộ cư dân; biết tiêu chí cơ quan chức năng yêu cầu.")
multi(P("[Thao tác]"), [
    "Bấm \"Tra cứu\" trên thanh menu.",
    "Nhập một hoặc nhiều tiêu chí: mã hộ, mã căn hộ, một phần họ tên, loại cư trú; bấm \"Lọc danh sách\".",
    "Kiểm tra danh sách; bấm \"Xuất Excel\" để tải file có đúng các dòng, cột đang hiển thị.",
])
remove(P("[Thao tác]"))
fill_grey(P("Kết quả"), "Danh sách nhân khẩu khớp tiêu chí, kèm loại cư trú tính đến hôm nay, thời hạn tạm trú, tạm vắng "
          "(Hình 9.1); file .xlsx tải về máy.")
fill_grey(P("Lưu ý"), "Không ai khớp thì danh sách trống; bấm \"Xóa lọc\" để làm lại. Kết quả chia trang, dùng nút Trang sau. "
          "Không thấy nút Xuất Excel nghĩa là tài khoản không có quyền xuất; nhờ quản trị viên kiểm tra vai trò.")
img(92, "A_tra_cuu.png")
fill_grey(P("Hình 9.1"), "Tra cứu cư dân, đăng nhập bằng Thủ quỹ nên không có nút Xuất Excel")
fill_grey(P("[Tên công việc 2]"), "Ghi nhận một lần nộp tiền")
multi(P("[Trình bày tương tự]"), [
    "**Người thực hiện:** Thủ quỹ.",
    "**Trước khi bắt đầu:** cán bộ thu phí đã lập kỳ thu của tháng; có mã hộ hoặc tên người đại diện.",
    "**Các bước:** (1) bấm \"Nộp tiền\", chọn hộ trong ô Hộ gia đình (ví dụ H003); (2) ở khoản còn thiếu, bấm \"Ghi nộp\"; "
    "(3) kiểm tra số tiền được điền sẵn, sửa nếu hộ chỉ nộp một phần, nhập người nộp và ghi chú; (4) bấm \"Lưu giao dịch "
    "nộp tiền\"; (5) trong bảng Lịch sử nộp tiền, bấm \"Phiếu thu\" rồi \"In phiếu\" nếu cư dân cần.",
    "**Kết quả:** thông báo \"Đã ghi nhận nộp …\", số còn thiếu của hộ giảm đúng số vừa nộp; các máy khác đang mở trang "
    "tự cập nhật.",
    "**Lưu ý:** số tiền gõ được \"500.000\", \"500,000\" hoặc \"500 000\"; không nhận số lẻ như \"7.5\" và không nhận số lớn "
    "hơn số còn thiếu (lỗi hiện dưới ô, Hình 7.1). Lỡ bấm Lưu hai lần cũng chỉ có một lần nộp. Ghi nhầm thì hủy hoặc điều chỉnh phiếu và ghi lý do; phiếu cũ vẫn được giữ.",
])
fill_table(T[93], [
    ["Hình thức", "Chỉ chạy cục bộ"],
    ["Địa chỉ hoặc tệp", "Chạy chay-demo.bat (Bảng 9.3) rồi mở http://localhost:8080"],
    ["Thời gian duy trì", "Mã nguồn giữ trên GitHub, không giới hạn"],
    ["Tài khoản thử", "Xem phần Thông tin sản phẩm nộp"],
    ["Dữ liệu có sẵn", "12 căn hộ, 6 hộ H001 … H006, 14 nhân khẩu, 3 khoản thu (phí dịch vụ 7.000 đ/m², phí vệ sinh 30.000 đ/hộ, "
     "quỹ khuyến học), kỳ thu tháng hiện tại, vài lần nộp, đợt \"Khuyến học năm học 2026–2027\""],
    ["Điểm khác so với bản cài đặt đầy đủ", "CSDL demo lưu riêng ở data/demo; có sẵn tài khoản 4 vai trò; đơn giá giả lập"],
    ["Cách khôi phục dữ liệu ban đầu", "Tắt phần mềm, xóa tệp data/demo.mv.db, chạy lại với hồ sơ demo"],
    ["Video demo", R("video", "Link hoặc \"Không có\"")],
])
bang_ai(94, [
    ["Gói bàn giao (9.1)", KHAI + "; " + ASTRA + ", " + NEON, KO, "2", "AI-008", "Dockerfile, docker-compose.yml"],
    ["Yêu cầu môi trường, hướng dẫn cài đặt (9.2, 9.3)", KHAI + "; " + CLAUDE56, KO, "2", "AI-013", "HUONG_DAN_CAI_DAT.md"],
    ["Cài đặt thử trên máy khác (9.3)", "Chưa thực hiện", KO, "0", "–", "Task T3-26"],
    ["Hướng dẫn sử dụng (9.4)", CLAUDE + ", " + KHAI + " điều khiển", KO, "3", "AI-006", "Mục 9.4"],
    ["Bản demo (9.5)", KHAI + "; " + CLAUDE, KO, "3", "AI-001", "DuLieuMau.java"],
])
fill_grey(P("[Nhận xét hai đến ba câu]"), "Hướng dẫn cài đặt chưa được người khác cài thử trên máy Windows, nên chưa "
          "đạt yêu cầu \"người khác cài được mà không cần hỏi nhóm\".")

# ================================================================ CHƯƠNG 10
multi(P("[Đoạn giới thiệu chương"), "Chương này tổng hợp việc dùng AI từ nhật ký ở Phụ lục A. Phần đã ghi nhận đầy đủ là "
      "phiên làm việc với Claude Code (18 – 25/12/2026). Dự án dùng bốn công cụ: Claude (Claude Opus 5.5) viết user story, tiêu chí "
      "chấp nhận và mã Sprint 3; Astra 6.3 và Neon sinh mã trong hai đợt tái cấu trúc, Astra 6.3 còn viết test và rà soát "
      "lỗi; Codex sửa một phần mã ngày 25/12. Phần lõi từ 22/12 do Claude Code (Claude Opus 5.6) viết theo yêu cầu của " + KHAI + ".")
fill_table(T[95], [
    ["Claude Code", "Claude Opus 5.5", "Tác tử (agent): đọc, sửa tệp, chạy lệnh, mở trình duyệt", KHAI,
     "Viết mã, test Sprint 3; Sprint Backlog Sprint 3; vẽ biểu đồ; soạn báo cáo, slide; rà soát mã sau tái cấu trúc",
     "18 – 21/12/2026"],
    ["Claude Code", "Claude Opus 5.6", "Tác tử (agent)", KHAI, "Nghiệp vụ mở rộng, phần lõi DbGateway, tìm và sửa lỗi, test ngẫu nhiên, "
     "giao diện, ma trận AC – test, biểu đồ, báo cáo, slide (AI-013, AI-014, AI-016)", "22 – 25/12/2026"],
    ["Codex", R("ban_codex", "Phiên bản, mô hình"), "Tác tử (agent)", KHAI, "Sửa mã theo rà soát (AI-015)", "25/12/2026"],
    ["Claude", "Claude Opus 5.5", "Trò chuyện", KHAI, "Viết user story, tiêu chí chấp nhận (AI-012)", "Trước Sprint 1"],
    ["Astra", "Astra 6.3", R("kieu_astra", "Kiểu dùng"), KHAI, "Sinh mã theo kiến trúc đã chọn; viết test; rà soát, tìm lỗi (AI-008, AI-010)",
     "19 – 21/12/2026"],
    ["Neon", R("ban_neon", "Phiên bản"), R("kieu_neon", "Kiểu dùng"), KHAI, "Sinh mã (AI-008, AI-010)", "19 – 21/12/2026"],
])
fill_grey(P("[Lý do chọn công cụ"), "Claude Code được chọn ở Sprint 3 vì làm việc trực tiếp trên repository: chạy được "
          "mvn test, mở bản demo trên trình duyệt để tự kiểm tra, nên kết quả kiểm chứng được ngay bằng test. Dùng "
          "nhiều công cụ để công cụ này rà soát mã do công cụ kia sinh: Claude Code rà soát mã của Astra, Neon (AI-009, AI-011) và của Codex "
          "(AI-015).")
fill_table(T[96], [
    ["Khai phá yêu cầu", R("ai_khai_pha", "Có dùng AI không, để làm gì"), "Đóng vai các bên, chốt 20 RAW", MUC, NK],
    ["Kế hoạch, tổ chức", "Lập Sprint Backlog Sprint 3, kịch bản UAT lần 2 từ kế hoạch và kết quả test", "Giao việc, giữ thứ tự ưu tiên", "3", "AI-003"],
    ["Đặc tả, phân tích", "Viết user story, tiêu chí chấp nhận từ yêu cầu thô; viết lại đặc tả UC-011, lớp phân tích từ mã nguồn", "Chốt 20 RAW và phạm vi",
     "3", "AI-012, AI-006"],
    ["Thiết kế", "Vẽ biểu đồ từ mã nguồn; đề xuất và viết phần lõi DbGateway", "Quyết định công nghệ, kiến trúc (không dùng AI); đặt yêu cầu và chọn "
     "phương án cho phần lõi", "3", "AI-004, AI-013, AI-014"],
    ["Xây dựng", "Sinh mã: 6 user story Sprint 3 (Claude Opus 5.5); hai đợt tái cấu trúc (Astra 6.3, Neon); nghiệp vụ mở rộng, phần lõi, giao diện (Claude Opus 5.6)",
     "Ra yêu cầu, chọn hoặc bác phương án, thử trên giao diện và báo lỗi", "3 (Sprint 3 và 22 – 25/12); 2 (tái cấu trúc)", "AI-001, AI-005, AI-008, AI-010, AI-013 … AI-016"],
    ["Kiểm thử", "Viết test, rà soát tìm lỗi, test biên, test ngẫu nhiên", "Đặt yêu cầu về kiểu test (không viết test chỉ để qua)", "3",
     "AI-002, AI-008 … AI-011, AI-013, AI-014, AI-016"],
    ["Tài liệu, triển khai", "Soạn báo cáo, slide, checklist từ dữ liệu dự án", "Điền phần cá nhân, ký cam kết", "3", "AI-006, AI-007, AI-014, AI-016"],
])
fill_table(T[97], [
    ["1. AI hỗ trợ", "0", "Không ghi nhận lần nào"],
    ["2. Cùng thực hiện", "2 (AI-008, AI-010)", "Hai đợt tái cấu trúc: tự quyết định kiến trúc, AI sinh mã"],
    ["3. AI thực hiện chính", "14 (AI-001 … AI-007, AI-009, AI-011 … AI-016)",
     "User story, AC; mã nguồn, test Sprint 3; phần lõi và nghiệp vụ mở rộng; giao diện; báo cáo; biểu đồ"],
])
fill_grey(P("Công việc nhóm chủ động không dùng AI"), "Quyết định kiến trúc, công nghệ và hướng hai đợt tái cấu trúc đầu; chọn phạm vi, thứ tự ưu tiên "
          "backlog; quyết định bỏ hay giữ phương án AI đề xuất (ví dụ bỏ 15 lớp gateway chỉ chuyển tiếp lời gọi, không dùng API nội bộ của Hibernate).")

fill_grey(P("[Giới thiệu các tình huống"), "Hai tình huống dưới đây đều xảy ra trong phiên làm Sprint 3 ngày 18/12/2026. Tình "
          "huống 1 là lần AI cho kết quả sai; tình huống 2 cho thấy lỗi chỉ phát hiện được khi nhìn kết quả tận mắt.")
fill_grey(P("Bảng 10.3"), ["1", "Test do AI viết so sánh sai chuỗi HTML"])
fill_table(T[98], [
    ["Mã nhật ký, người sử dụng", "AI-002, " + KHAI],
    ["Bối cảnh, mục đích", "Viết test cho US-018 (thông tin cá nhân) cùng lúc với mã chức năng"],
    ["Prompt chính", "\"làm sprint 3 trước rồi điền cả 2\" (yêu cầu chung cho cả sprint)"],
    ["Kết quả AI đưa ra", "CaNhanTest kiểm tra trang có chuỗi \"Hoàng Thị Em\""],
    ["Vấn đề hoặc giá trị mang lại", "Test luôn sai vì Thymeleaf mã hóa chữ có dấu trong thuộc tính value thành "
     "Ho&agrave;ng; AI đã giả định sai cách hiển thị HTML"],
    ["Cách phát hiện, kiểm chứng", "Chạy toàn bộ mvn test: 1 test hỏng"],
    ["Cách xử lý", "AI đổi điều kiện sang kiểm tra \"Thủ quỹ\" và \"thuquy1\"; sau đó 123/123 test đạt (ngày 18/12). Test này đã "
     "được viết lại khi bỏ Thymeleaf"],
    ["Bài học", "Test do AI viết phải được chạy và đọc lại; sửa test cho \"xanh\" có thể làm yếu điều cần kiểm tra"],
])
fill_grey(P("Bảng 10.4"), ["2", "Lỗi hiển thị chỉ thấy khi nhìn tận mắt"])
fill_table(T[99], [
    ["Mã nhật ký, người sử dụng", "AI-004, AI-005, " + KHAI],
    ["Bối cảnh, mục đích", "Vẽ biểu đồ cho báo cáo; chụp màn hình bản demo"],
    ["Prompt chính", "Như AI-002; AI tự đề xuất bước tự kiểm tra bằng cách xem ảnh"],
    ["Kết quả AI đưa ra", "Biểu đồ trình tự, biểu đồ hoạt động; ảnh chụp các trang mới"],
    ["Vấn đề hoặc giá trị mang lại", "Biểu đồ trình tự có nhãn khung alt đè lên thông điệp; biểu đồ hoạt động có đường "
     "\"Báo lỗi\" cắt qua ô; trang lịch sử nộp tiền làm mã NT-… xuống dòng. Test tự động không bắt được loại lỗi này"],
    ["Cách phát hiện, kiểm chứng", "Xem ảnh xuất ra và ảnh chụp trình duyệt"],
    ["Cách xử lý", "Vẽ lại hai biểu đồ; thêm CSS nowrap cho cột mã (task T29)"],
    ["Bài học", "Với giao diện và tài liệu hình, phải nhìn kết quả cuối, không chỉ đọc mã sinh ra nó"],
])
fill_table(T[100], [
    ["Yêu cầu", "AI thêm yêu cầu không ai đưa ra", "Đối chiếu từng US với RAW (Bảng 2.8)", KHAI, "18/18 user story có nguồn RAW"],
    ["Đặc tả, biểu đồ", "Vẽ ngược từ mã, hợp thức hóa điểm sai; chữ đè nhau", "Đối chiếu với AC và mã nguồn; xem ảnh",
     KHAI + ", Claude Code tự xem ảnh", "AI-004: chữ đè, đường cắt ô"],
    ["Thiết kế", "Thiết kế trái quy ước kiến trúc", "KienTrucTest làm hỏng build khi gọi vượt tầng; đọc lại sơ đồ tầng", KHAI, "AI-013: 15 lớp gateway chỉ chuyển tiếp lời gọi, đã bỏ"],
    ["Mã nguồn", "Mã chạy nhưng sai quy tắc, khó hiểu", "592 + 114 test; rà soát chéo bằng công cụ khác với công cụ sinh "
     "mã; chạy bản demo, gọi API đồng thời; CI", KHAI,
     "AI-009: BUG-008 … 012; AI-011: 12 test biên hỏng (BUG-013, 014); AI-010: BUG-015 … 019; AI-013 … 016: BUG-020 … 043"],
    ["Test, dữ liệu thử", "Test kiểm tra theo mã thay vì theo AC", "Đọc test theo AC; làm hỏng mã thử", KHAI,
     "AI-002: điều kiện so sánh sai; AI-013: làm hỏng từng luật, từng điều kiện truy vấn rồi xem test có đỏ"],
    ["Tài liệu", "Số liệu không khớp phiên bản; tự điền phần cá nhân", "Đối chiếu với surefire, git log; để trống phần cá nhân",
     KHAI, "AI-016: báo cáo cũ viết cho năm người và số liệu ngày 20/12, đã viết lại"],
])
fill_table(T[101], [
    ["Ghi nhật ký AI trong ngày", "Một phần", "Từ 18/12 có nhật ký; trước đó chỉ ghi lại được AI-012"],
    ["Mọi phần có AI được người khác review", "Không", "Nhóm một thành viên; thay bằng rà soát chéo giữa các công cụ AI (AI-009, AI-011, AI-015), test và CI"],
    ["Không đưa dữ liệu thật, mật khẩu vào AI", "Đầy đủ", "Chỉ dùng dữ liệu giả lập, mật khẩu demo đã công khai trong README"],
    ["Người dùng AI giải thích được phần AI làm", R("giai_thich_muc", "Đầy đủ / Một phần / Không"), R("giai_thich", "Đã đọc tới đâu, phần nào giải thích được")],
])
fill_grey(P("Lợi ích"), "Hoàn thành mã và test của 6 user story Sprint 3 (19 SP) trong một ngày, kèm số liệu đo hiệu năng và "
          "Sprint Backlog cập nhật theo kết quả test thật (AI-001 … AI-003); AI tự chạy test và tự xem ảnh nên phát hiện được "
          "lỗi của chính nó (AI-002, AI-004). Cho AI tự tìm lỗi bằng thao tác ngẫu nhiên phát hiện hơn 40 lỗi mà test theo AC "
          "không thấy (AI-013).")
fill_grey(P("Hạn chế"), "Khối lượng sinh ra lớn hơn khả năng đọc của một người trong cùng ngày: từ 22 đến 25/12 mã phía máy chủ tăng hơn gấp đôi (7.761 lên "
          "16.230 dòng) (AI-013, AI-014). Tài liệu được viết sau khi có mã, nên đặc tả và biểu đồ mô tả cái đã làm thay vì định hướng việc làm "
          "(AI-004, AI-006).")
fill_table(T[102], [
    ["Viết mã theo AC đã chốt, kèm test", "Quyết định phạm vi, quy tắc thu, cách xử lý nộp thừa", "AI-001; giả định 4"],
    ["Vẽ biểu đồ từ đặc tả, mã nguồn", "Phát hành khi CI còn đỏ", "AI-004; AI-016"],
    ["Tổng hợp số liệu từ kết quả test, git", "Điền ý kiến, bài học cá nhân", "AI-006"],
])
fill_grey(P("Ảnh hưởng tới việc học"), R("viec_hoc", "Điều học được nhờ AI, kỹ năng chưa vững vì phụ thuộc AI, kế hoạch khắc phục"))
fill_grey(P("Nếu làm lại dự án"), "Giao AI từng user story nhỏ và đọc lại ngay trong ngày thay vì cả sprint một lần; viết đặc "
          "tả và vẽ biểu đồ trước khi cho AI viết mã; ghi nhật ký AI từ Sprint 1.")

# ================================================================ CHƯƠNG 11
multi(P("[Đoạn giới thiệu chương"), "Chương này so sánh kết quả với kế hoạch ở Chương 3, mức độ hoàn thành từng user story, "
      "đóng góp cá nhân và bài học về quy trình.")
fill_table(T[103], [
    ["1", "PBI-001 … 006, 17 SP, 50,5 giờ", "6/6 story, 17 SP; 54,5 giờ; 32 test", "+4 giờ",
     "Phát sinh gói cài đặt Windows, CI, sửa 2 lỗi. Code dồn vào một commit 18/11, chưa qua PR → Sprint 2 dùng nhánh và PR"],
    ["2", "PBI-007 … 012, 22 SP, 50 giờ", "6/6 story, 22 SP; 51 giờ; 79 test", "+1 giờ; tuần đầu không có tiến độ",
     "30/11 – 04/12 không có commit, code dồn vào 05/12; đơn giá do nhóm tự quy định → Sprint 3 chia task ≤ 3 giờ"],
    ["3", "PBI-013 … 018, 19 SP, 51 giờ", "6/6 story có code và test (18/12); 123 test, sau tái cấu trúc 20/12 còn 106, "
     "21/12 lên 215, 25/12 là 592 test và 114 test giao diện; T3-24 (MySQL) đã chạy; T3-27 (UAT lần 2) đã chạy; còn T3-26 (Windows)",
     "Lặp lại: 14 – 17/12 không có commit", "Mã Sprint 3 do AI viết trong một ngày; cài thử Windows chưa làm được vì không có máy"],
])
fill_grey(P("Thay đổi về phạm vi"), "Không thêm, bớt user story. Thêm vai trò Cán bộ thu phí (quyết định ở Sprint 2, tách "
          "người lập kỳ với người thu tiền) và yêu cầu NFR-003 (Sprint 3, tách từ RAW-015). Việc phát sinh T29 (mã giao dịch "
          "xuống dòng) nhận vào Sprint 3. Ngoài kế hoạch: ngày 19 – 20/12 chuyển sang REST API + React, phân quyền động theo "
          "bảng và triển khai Docker; không đổi user story nhưng làm thay đổi cách cài đặt (Chương 9). Từ 22 đến 25/12 thêm nghiệp vụ suy ra từ yêu cầu "
          "thô: chủ hộ, tách, nhập, đóng hộ; hủy, điều chỉnh phiếu; đơn giá theo tháng; chốt sổ; thông báo phí; nhật ký. Các "
          "phần này chưa có user story riêng trong Product Backlog.")
STATUS = {1: ("Hoàn thành", ""), 2: ("Hoàn thành", ""),
          3: ("Hoàn thành", "Đạt mọi AC và UAT lần 2")}
ACN = {"US-001": 3, "US-002": 3, "US-003": 5, "US-004": 3, "US-005": 3, "US-006": 3, "US-007": 3, "US-008": 4, "US-009": 3,
       "US-010": 5, "US-011": 2, "US-012": 4, "US-013": 2, "US-014": 4, "US-015": 3, "US-016": 3, "US-017": 4, "US-018": 3}
rows = []
for b in sorted(BACKLOG, key=lambda x: x[6]):
    st, note = STATUS[b[6]]
    n = ACN[b[0]]
    rows.append([str(b[6]), b[0] + " / PBI-%03d" % (BACKLOG.index(b) + 1), b[1], b[2], st, "%d/%d" % (n, n), note])
fill_table(T[104], rows)
fill_table(T[105], [
    ["Must", "13", "13", "0", "0"],
    ["Should", "5", "5", "0", "0"],
    ["Could", "0", "0", "0", "0"],
])
FULL = [
    ("RAW-018", "US-001", "UC-004", "CanHo, KyThuService", "cudan/CanHoService", "CuDanTest; ThuPhiTest"),
    ("RAW-001", "US-002, US-003", "UC-005", "Ho, HoService", "cudan/HoService", "CuDanTest, US003_TimSuaHo; HieuNangTest"),
    ("RAW-002", "US-004", "UC-006", "NhanKhau", "cudan/NhanKhauService", "CuDanTest"),
    ("RAW-003", "US-005, US-006", "UC-006, UC-007", "BienDong, TamTruTamVang", "cudan/BienDongHoService, SoBienDong, TamTruService",
     "CuDanTest, US006_TamTruTamVang; BienDongHoTest"),
    ("RAW-017", "US-007", "UC-008", "TraCuuService, XuatExcel", "cudan/TraCuuService", "TraCuuCuDanTest"),
    ("RAW-004, RAW-005", "US-008", "UC-009", "KhoanThu, DotDongGop", "thuphi/KhoanThuService", "ThuPhiTest"),
    ("RAW-006", "US-009", "UC-010", "KyThu, KhoanPhaiThu", "thuphi/KyThuService", "ThuPhiTest"),
    ("RAW-007, RAW-008", "US-010", "UC-011", "NopTienService, LanNop", "thuphi/NopTienService",
     "ThuPhiTest; GiaoDichNopTienTest"),
    ("RAW-014", "US-011", "UC-011", "Mã phiên (Bảng 6.2)", "thuphi/NopTienService", "ThuPhiTest; GiaoDichNopTienTest"),
    ("RAW-013", "US-012", "UC-012", "DongGop, DongGopService", "thuphi/DongGopService", "DongGopTest"),
    ("RAW-009", "US-013", "UC-013", "MaGiaoDich, SoTien", "thuphi/ChungTuService", "HoiQuyThuPhiTest (US013_AC1); Sprint23ApiTest (bước 4)"),
    ("RAW-010", "US-014", "UC-014", "CongNoService", "thuphi/CongNoService", "CongNoThongKeTest; HieuNangTest"),
    ("RAW-011", "US-015", "UC-015", "ThongKeService, DongThongKe", "thuphi/ThongKeService", "CongNoThongKeTest"),
    ("RAW-020, RAW-015", "US-016", "UC-001", "JwtService, SecurityConfig", "cauhinh/baomat/JwtAuthFilter", "Sprint1ApiTest"),
    ("RAW-015, RAW-020", "US-017", "UC-002", "TaiKhoan, VaiTroEntity, QuyenChuoi", "taikhoan/TaiKhoanService, VaiTroService",
     "Sprint1ApiTest; RbacDongVaRollbackTest"),
    ("RAW-012, RAW-019", "US-018", "UC-003", "CaNhanService", "taikhoan/CaNhanService", "CaNhanTest"),
]
fill_table(T[106], [list(f) + ["Đạt mọi AC"] for f in FULL])

# Phiếu cá nhân: một thành viên
fill_grey(T[107]._tbl.getprevious(), KHAI)
fill_table(T[107], [
    ["Họ tên, MSSV, vai trò", KHAI + ", " + MSSV + ", thành viên duy nhất, giữ mọi vai trò"],
    ["Sản phẩm phụ trách chính", "Toàn bộ dự án: 18 user story, 15 use case, mã nguồn, kiểm thử, tài liệu"],
    ["Phần tự thực hiện", R("tu_lam", "Phần tự làm, tự quyết định mà không dùng AI")],
    ["Phần có AI hỗ trợ", "Mức 2: hai đợt tái cấu trúc (AI-008, AI-010). Mức 3: user story, AC (AI-012), mã và test Sprint 3 (AI-001, AI-002), nghiệp vụ "
     "mở rộng, phần lõi, giao diện (AI-013 … AI-016), biểu đồ và tài liệu (AI-004, AI-006, AI-007)"],
    ["Cách kiểm chứng phần có AI", "592 test máy chủ và 114 test giao diện; chạy trên MySQL và CI Linux; làm hỏng mã để xem test có đỏ; thử tay trên trình "
     "duyệt. Đã phát hiện 43 lỗi đáng kể (Bảng 8.7)"],
    ["Khó khăn đã giải quyết", R("kho_khan", "Một đến hai vấn đề, cách giải quyết")],
    ["Đóng góp cho người khác", "Không áp dụng (nhóm một thành viên)"],
    ["Minh chứng", "29 commit không tính commit gộp; PR quangkhai2311-svg/bluemoon#1; nhật ký AI ở Phụ lục A"],
    ["Điểm chưa làm tốt", R("chua_tot", "Tự đánh giá")],
    ["Phần sẵn sàng trình bày khi vấn đáp", R("van_dap", "Ba đến năm nội dung có thể giải thích chi tiết")],
])
fill_grey(P("[Mỗi thành viên có một phiếu riêng]"), "Nhóm một thành viên nên chỉ có một phiếu.")
set_cols(T[108], [2871, 6200])
set_header(T[108], ["Nội dung", KHAI])
fill_table(T[108], [
    ["Yêu cầu, đặc tả", "20 yêu cầu thô, 18 user story, 60 AC, 15 use case"],
    ["Phân tích, thiết kế", "Kiến trúc, 16 bảng, 13 biểu đồ của báo cáo"],
    ["Xây dựng", "244 tệp Java, 77 API, 13 trang React"],
    ["Kiểm thử", "592 test máy chủ, 114 test giao diện"],
    ["Quản lý, tài liệu, triển khai", "3 Sprint Backlog, báo cáo, slide, checklist, hướng dẫn cài đặt, Docker, CI"],
    ["Số lần dùng AI theo mức 1 / 2 / 3", "0 / 2 / 14"],
    ["Số commit (không tính commit hợp nhất)", "29 (tài khoản git \"tqk\")"],
    ["Số PR tạo / rà soát", "1 / 0"],
])
fill_grey(P("[Nhận xét về sự phân bổ"), "Mọi commit đều từ một tài khoản. Số commit ít so với khối lượng vì việc thường dồn vào một ngày rồi "
          "commit một lần (ví dụ 18/11, 05/12, 25/12), nên lịch sử git không cho thấy từng bước làm.")
fill_table(T[109], [[KHAI, "Không áp dụng", "–", "–", "–", "–", "100%"]])
fill_grey(P("Cách thống nhất"), "Không áp dụng: nhóm một thành viên nên không có đánh giá chéo.")
fill_grey(P("Ý kiến khác"), "Không có.")
fill_table(T[110], [
    ["Điều làm tốt, nên giữ", "Cả ba sprint", "Mỗi AC có test mang tên AC; chạy test trên CSDL thật; đo NFR-002 ngay khi làm",
     "Bắt được BUG-001, 002, 004 trước khi demo; 60/60 AC có test"],
    ["Điều chưa tốt, cần thay đổi", "Tuần đầu Sprint 2 và Sprint 3", "Chia task ≤ 3 giờ, nhận việc ngày đầu sprint, commit nhỏ "
     "hằng ngày", "Chưa cải thiện: Sprint 3 vẫn dồn việc vào 18/12 và 25/12"],
    ["Điều chưa tốt, cần thay đổi", "Từ Sprint 3", "Đẩy lên GitHub sớm để CI Linux chạy sau mỗi phần thay vì dồn cuối", "Lần đẩy 25/12 lộ hai lỗi chỉ có trên CI (BUG-036, BUG-037)"],
    ["Điều chưa tốt, cần thay đổi", "Cả dự án", "Tìm một người ngoài dự án dùng thử phần mềm sớm hơn",
     "Chưa thực hiện: UAT lần 2 chạy bằng script, chưa có người ngoài bấm thử"],
])
fill_table(T[111], [
    ["RR-01 BQT đổi quy tắc, chậm chốt đơn giá", "Không", "BQT là vai giả lập, nhóm tự quy định quy tắc và đơn giá; "
     "đơn giá nhập trong phần mềm nên đổi cũng không phải sửa mã"],
    ["RR-02 Tính sai số phải thu", "Không", "Chặn dữ liệu sai, test với số cụ thể và so với sổ thu phí độc lập trong test mô hình"],
    ["RR-03 Ghi trùng, mất lần nộp", "Không", "Phòng ngừa bằng thiết kế (mã phiên, giao dịch, khóa dòng) và test đồng thời"],
    ["RR-04 Bận học, dồn việc", "Có", "Sprint 2, 3 đều có tuần không commit; bù bằng làm dồn một ngày và dùng AI. "
     "Hiệu quả thấp vì việc đọc lại mã bị dồn theo"],
    ["RR-05 Lộ thông tin cư dân", "Không", "Phân quyền theo chức năng, NFR-003, test cho 5 vai trò"],
    ["RR-06 Dùng mã AI không kiểm chứng", "Có một phần", "Mã Sprint 3 và mọi phần sau đó đã chạy test và thử "
     "trên trình duyệt nhưng không có người thứ hai review"],
])
fill_grey(P("[Nhận xét: quy ước nào"), "Quy ước không được tuân thủ đầy đủ là làm đều hằng ngày và commit nhỏ: việc dồn vào cuối sprint nên lỗi chỉ có trên CI được phát hiện "
          "muộn. Kế hoạch ban đầu viết theo quy trình nhiều người (PR có review, họp hằng ngày) không hợp với nhóm một người; nếu làm lại nên thay "
          "bằng CI bắt buộc và một người ngoài đọc mã theo từng mốc.")

# ================================================================ KẾT LUẬN
multi(P("[Một đến hai đoạn]"), [
    "Nhóm đã xây dựng BlueMoon phiên bản 1.0 với đủ 18 user story (58 SP) trong ba sprint: quản lý cư dân, khoản thu và kỳ "
    "thu, ghi nộp tiền chống ghi trùng, đóng góp tự nguyện, giấy xác nhận, hộ còn thiếu, thống kê và phân quyền theo vai "
    "trò. Phiên bản cuối gồm REST API (JWT, phân quyền động theo bảng) và giao diện React, đóng gói được thành tệp jar "
    "hoặc Docker. 60/60 tiêu chí chấp nhận có test đạt; 592 test máy chủ (11 bỏ qua) và 114 test giao diện không có test hỏng "
    "trên H2; 1 trong 592 test chưa đạt trên MySQL; NFR-002 đạt với 500 hộ và 12.000 giao dịch.",
    "Về quy trình, nhóm áp dụng Scrum với Sprint Backlog, Definition of Done, Burndown và kịch bản UAT bám theo AC; ba rủi ro "
    "lớn nhất ở phần thu tiền được xử lý bằng thiết kế và test.",
])
fill_table(T[112], [
    ["MT-01", "Quản lý đủ hồ sơ cư dân, xuất được danh sách", "23/23 AC của E1 có test đạt; xuất Excel đúng từng ô", "Đạt",
     "Mục 7.3, 8.5"],
    ["MT-02", "Tính đúng số phải thu", "Test US-009 đạt với số cụ thể; MoHinhThuPhiTest so từng khoản với sổ độc lập, lệch 0 đ. Đơn giá là số nhóm quy định", "Đạt", "Mục 8.3, 8.5"],
    ["MT-03", "Không ghi trùng, không mất lần nộp", "0 lần nộp trùng ở lưu lặp, 4 luồng đồng thời, mất mạng giữa chừng; lỗi giữa chừng không ghi gì",
     "Đạt", "Mục 8.4 (NFR-004)"],
    ["MT-04", "Tra cứu nhanh, đúng quyền", "100/100 lần ≤ 2 giây; mọi thao tác trái quyền bị từ chối; số đo trên H2, "
     "máy cá nhân", "Đạt", "Mục 8.4"],
])
fill_grey(P("[Các hạn chế quan trọng"), "Không có khách hàng thật: BQT là vai giả lập, đơn giá do nhóm quy định; chưa cài trên Windows; trên MySQL một thao tác thỉnh thoảng báo bận khi tải dồn dập (BUG-030); mã nguồn từ Sprint 3 trở đi phần lớn do AI viết và không có "
          "người thứ hai review; chưa đo độ phủ mã; chưa xử lý nộp thừa; các biểu đồ phân tích, thiết kế được vẽ sau khi có mã.")
fill_grey(P("[Đề xuất gắn với hạn chế"), "Trước khi bàn giao: nhờ người ngoài đọc mã, ưu tiên NopTienService và DbGateway; cài thử trên Windows theo "
          "HUONG_DAN_CAI_DAT.md; xử lý BUG-030, BUG-031. Phiên bản 2.0: phí gửi xe, thu "
          "hộ điện, nước, internet (dùng mẫu Strategy cho cách tính); số dư chuyển kỳ khi hộ nộp thừa.")

# ================================================================ TÀI LIỆU THAM KHẢO
p_ref = P("[1] [Tác giả]")
multi(p_ref, [
    "[1] I. Sommerville, Software Engineering, 10th ed. Boston: Pearson, 2016.",
    "[2] K. Schwaber and J. Sutherland, \"The Scrum Guide,\" Nov. 2020. [Online]. Available: https://scrumguides.org. "
    "[Accessed: 18/12/2026].",
    "[3] VMware Tanzu, \"Spring Boot Reference Documentation.\" [Online]. Available: https://docs.spring.io/spring-boot/. "
    "[Accessed: 18/12/2026].",
    "[4] VMware Tanzu, \"Spring Security Reference.\" [Online]. Available: https://docs.spring.io/spring-security/reference/. "
    "[Accessed: 18/12/2026].",
    "[5] Meta Open Source, \"React Documentation.\" [Online]. Available: https://react.dev. [Accessed: 20/12/2026].",
    "[6] Chính phủ nước CHXHCN Việt Nam, Nghị định 13/2023/NĐ-CP về bảo vệ dữ liệu cá nhân, 17/4/2023.",
    "[7] Graphviz, \"Graphviz Documentation.\" [Online]. Available: https://graphviz.org/documentation/. [Accessed: 18/12/2026].",
    "[8] M. Jones, J. Bradley and N. Sakimura, \"JSON Web Token (JWT),\" RFC 7519, IETF, May 2015.",
], op=lambda e, t: set_para(e, t))
remove(P("[2] [Tác giả"))

# ================================================================ PHỤ LỤC A
fill_grey(P("Tổng số lần sử dụng được ghi"), ["16 (AI-001 … AI-016)",
                                               "không công khai (hội thoại lưu trên máy cá nhân)"])
LOG = [
    ("AI-001", "Xây dựng: mã nguồn 6 user story Sprint 3 (US-007, 012, 013, 014, 015, 018)",
     "Viết mã chức năng Sprint 3", "\"lam sprint 3 truoc roi dien ca 2\"",
     "Khoảng 30 tệp Java, 6 trang Thymeleaf, sửa SecurityConfig, VaiTro, Quyen, DuLieuMau",
     "Giữ; trang Thymeleaf đã bỏ ở AI-008", "123 test; thử từng trang trên bản demo; đo NFR-002",
     "3; nhánh sprint3/bao-cao-tra-cuu"),
    ("AI-002", "Kiểm thử: CongNoThongKeTest, XacNhanWebTest, TraCuuCuDanTest, CaNhanTest; sửa HieuNangTest, ThuPhiWebTest, "
     "BaoMatTest", "Viết test theo AC Sprint 3", "Như AI-001", "44 test mới, test hiệu năng lọc hộ còn thiếu, thống kê",
     "Sửa 1 test so sánh sai chuỗi HTML (Bảng 10.3); test giao diện đã thay ở AI-008", "Chạy toàn bộ: 123/123 đạt (18/12)",
     "3; src/test/java"),
    ("AI-003", "Kế hoạch: Sprint Backlog Sprint 3, kịch bản UAT lần 2, theo dõi rủi ro",
     "Lập file sprint 3 cùng dạng Sprint 1, 2", "Như AI-001", "docs/sprint-3/BlueMoon_Sprint3_Backlog.xlsx (29 task, 23 bước UAT)",
     "Giữ; cột Phụ trách ghi theo vai trò", "Sheet Kiểm thử AC sinh từ surefire", "3; docs/sprint-3/BlueMoon_Sprint3_Backlog.xlsx"),
    ("AI-004", "Thiết kế, tài liệu: 13 biểu đồ (Hình 2.1 … 6.7)", "Vẽ biểu đồ cho báo cáo", "Như AI-001",
     "Tệp .dot và ảnh PNG, ve_hinh.py", "Vẽ lại 2 hình bị chữ đè, đường cắt ô", "Xem từng ảnh; đối chiếu với mã nguồn",
     "3; docs/bao-cao/hinh"),
    ("AI-005", "Xây dựng: sửa hiển thị mã giao dịch (T29)", "Sửa lỗi thấy khi chụp màn hình", "Như AI-001",
     "CSS td.ma nowrap, thêm class ở 3 trang", "Giữ", "Chụp lại trang trên trình duyệt", "3; app.css"),
    ("AI-006", "Tài liệu: báo cáo này", "Điền template báo cáo từ dữ liệu dự án", "Như AI-001",
     "Nội dung các chương; để trống phần cá nhân", "Viết lại toàn bộ ở AI-014, AI-016 vì số liệu cũ",
     "Đối chiếu số liệu với surefire, git log, file xlsx", "3; docs/bao-cao/dien_bao_cao.py"),
    ("AI-007", "Tài liệu: slide trình bày", "Điền mẫu slide từ dữ liệu dự án", "Như AI-001", "Slide trình bày",
     "Viết lại ở AI-014, AI-016", "Xem từng slide sau khi xuất ảnh", "3; docs/bao-cao"),
]
LOG2 = [
    ("AI-008, 19 – 20/12/2026, " + KHAI, "Xây dựng, kiểm thử: chuyển sang REST API, JWT, phân quyền động, DbGateway, "
     "cache, Flyway, React, Docker; viết lại test", ASTRA + ", " + NEON, "Sinh mã theo kiến trúc đã chọn; viết "
     "lại test cho REST API (Astra 6.3)", R("prompt_008", "Prompt chính"),
     "Gói api, cauhinh mới; frontend/; db/migration; 106 test; TONG_KET_SUA_DOI.md",
     "Kiến trúc tự quyết định trước khi sinh mã; mã sinh ra được sửa tiếp ở AI-010",
     "mvn test 106/106; " + CLAUDE + " rà soát (AI-009)", "2; commit 6cbc685"),
    ("AI-009, 19 – 20/12/2026, " + KHAI, "Kiểm thử, tài liệu: rà soát chất lượng mã sau tái cấu trúc; cập nhật báo cáo, "
     "biểu đồ, ảnh chụp", CLAUDE, "Đánh giá mã mới; sửa báo cáo theo mã hiện tại", "\"kiem tra chat luong code hien tai\"; "
     "\"sua lai bao cao va push\"", "Danh sách lỗi BUG-008 … BUG-012; bản báo cáo này; Hình 5.1, 6.1 … 6.7; ảnh Hình 7.1 … 9.1",
     "Sửa BUG-008 … 011; BUG-012 sửa ở AI-010", "Chạy bản demo trên CSDL tạm, gọi API đồng thời, mvn test; xem từng ảnh",
     "3; docs/bao-cao"),
    ("AI-010, 21/12/2026, " + KHAI, "Xây dựng, kiểm thử: tái cấu trúc lần hai (tách tầng entity/dto/repo/service, ThucThe, "
     "@YeuCauQuyen, BangEntity, phân trang, xuất Excel theo luồng, lập kỳ theo lô, Flyway V4); rà soát lỗi, test hồi quy",
     ASTRA + " (rà soát, test); " + ASTRA + ", " + NEON + " (sinh mã)", "Tìm lỗi đồng thời, lỗi giao diện bất đồng bộ; sinh "
     "mã theo quy tắc thiết kế đã đặt ra", R("prompt_010", "Prompt chính"), "Danh sách lỗi BUG-015 … BUG-019; HoiQuyThuPhiTest, "
     "BangEntityDoDaiCotTest, ThoiHanCacheTest; commit 4756a4b", "Tự quyết định hướng tái cấu trúc và cách sửa", "mvn test 215/215 (21/12/2026)", "2; commit 4756a4b"),
    ("AI-011, 21/12/2026, " + KHAI, "Kiểm thử: test giá trị biên qua API và test tiện ích; so sánh với các dự án cùng đề tài", CLAUDE,
     "Tìm chỗ chưa có test; đánh giá mã so với các nhóm", "\"tao them test\"; \"so sanh chat luong hien tai cua code so voi "
     "nhom khac\"", "TienIchThuanTest (72 test), RangBuocDauVaoApiTest (26 test); bảng so sánh",
     "Giữ cả 98 test; BỎ kết luận ban đầu của AI rằng phần mềm thiếu lịch sử giá và nhật ký thao tác (AI chỉ tìm theo từ "
     "khóa), sửa lại sau khi đọc lược đồ CSDL", "Trước khi sửa: 12 test hỏng (BUG-013, 014); sau commit 4756a4b: 215/215",
     "3; src/test/java"),
    ("AI-012, trước Sprint 1, " + KHAI, "Yêu cầu: 5 epic, 18 user story, 60 tiêu chí chấp nhận Given/When/Then",
     "Claude Opus 5.5", "Chuẩn hóa 20 yêu cầu thô thành user story, AC", R("prompt_012", "Prompt chính"), "BlueMoon_2_Epic_User_Story.xlsx",
     "Giữ cả 18 user story", "Đối chiếu từng US với RAW (Bảng 2.8)", "3; BlueMoon_2_Epic_User_Story.xlsx"),
    ("AI-013, 22 – 24/12/2026, " + KHAI, "Xây dựng, kiểm thử: chủ hộ, tách, nhập, đóng hộ; hủy, điều chỉnh phiếu; đơn giá theo tháng; "
     "DbGateway lo khóa, thứ tự khóa, chạy lại; luật khai báo; tìm và sửa lỗi bằng test ngẫu nhiên", CLAUDE56,
     "Bổ sung nghiệp vụ theo RAW, US; để service chỉ còn nghiệp vụ; tìm lỗi ngoài các test theo AC",
     "\"bat ky cai gi suy ra duoc tu raw thi cu cho vao\"; \"tang service bay gio da thuan logic chua?\"; yêu cầu tự tìm lỗi qua đêm, không viết "
     "test chỉ để qua", "Commit 9b961c8 … 8807610; hơn 40 lỗi được ghi lại (BUG-020 … BUG-028 là phần đáng kể); Flyway V5 … V15",
     "BỎ 15 lớp gateway theo từng bảng vì chỉ chuyển tiếp lời gọi; BỎ cách dùng API nội bộ của Hibernate; giữ mức thử lại 3 lần",
     "Chạy đủ bộ test trên H2 và MySQL; làm hỏng từng luật, từng điều kiện truy vấn để xem test có đỏ",
     "3; Commit 9b961c8 … 8807610"),
    ("AI-014, 25/12/2026, " + KHAI, "Kiểm thử, thiết kế, tài liệu: thêm test cho AC còn thiếu, ma trận AC – test, giảm tham số hàm, vẽ lại "
     "biểu đồ, cập nhật báo cáo", CLAUDE56, "Đối chiếu bài làm với checklist nộp bài", "\"ok bay gio thi se phai lam not viec trong cai "
     "checklist\"", "docs/kiem-thu/Ma_tran_AC_Test.xlsx; khong-tim-thay.test.jsx; Hình 5.1 … 6.7; báo cáo bản 2",
     "Giữ test và biểu đồ; báo cáo viết lại ở AI-016", "Test mới tìm ra BUG-029; mvn test, vitest; so từng biểu đồ với mã", "3; docs/kiem-thu, docs/bao-cao"),
    ("AI-015, 25/12/2026, " + KHAI, "Xây dựng: sửa mã theo rà soát", CODEX + " " + R("ban_codex", "phiên bản"), "Sửa các điểm tìm được khi rà soát mã",
     R("prompt_015", "Prompt chính"), "Hai bản vá, gộp trong commit 65d976f", "Giữ sau khi rà soát lại", CLAUDE56 + " đọc lại và chạy lại test", "3; commit 65d976f"),
    ("AI-016, 25/12/2026, " + KHAI, "Xây dựng, kiểm thử, tài liệu: hoàn thiện giao diện; hai luật về ngày; quyền xem /actuator; sửa lỗi CI; viết lại báo cáo, slide, "
     "checklist; sửa theo bản rà soát và patch của Codex", CLAUDE56 + "; Codex", "Sửa lỗi thấy khi dùng thử và khi đẩy lên GitHub", "\"bay gio sua cai frontend\"; \"Người chuyển đến được ghi ngày trước khi hộ thành lập; "
     "ngày sinh sửa được thành sau ngày chuyển đến\"; \"bat dau phai sua 3 cai bao cao\"", "Commit 65d976f, 94d72fd; BUG-032 … BUG-043; ba tài liệu nộp",
     "Bỏ toàn bộ nội dung cũ viết cho nhóm năm người. Patch của Codex: nhận phần giao diện, so phiên bản, cache; phần lập kỳ khóa đọc mọi hộ thì thay bằng cách không khóa", "Test mới đỏ trên mã cũ, xanh trên mã mới; tái hiện lỗi CI trong Docker; xem từng trang báo cáo", "3; commit 65d976f"),
]
fill_table(T[113], [[c + ", 18/12/2026, " + KHAI, a, CLAUDE, b, p, k, g, v, m] for c, a, b, p, k, g, v, m in LOG]
           + [[c, a, t, b, p, k, g, v, m] for c, a, t, b, p, k, g, v, m in LOG2]
           )
fill_table(T[114], [
    ["1", KHAI, "Không ghi nhận lần dùng nhỏ nào ngoài các mục ở Bảng A.1", "–", "–"],
])

# ================================================================ PHỤ LỤC B
fill_table(T[115], [
    ["User story và tiêu chí chấp nhận", "Bảng 2.6", "US-001 … US-018 (đủ cả 18)", "Claude Opus 5.5 (AI-012)",
     "Bảng 2.6; BlueMoon_2_Epic_User_Story.xlsx"],
    ["Đặc tả use case", "Bảng 4.3, Bảng 4.4", "UC-011. Các UC khác: Chưa có", "Claude Code (AI-006)", "Mục 4.3"],
    ["Biểu đồ trình tự", "Hình 5.1", "UC-011. Các UC khác: Chưa có", "Claude Code (AI-004)", "Mục 5.2"],
    ["Đặc tả bảng dữ liệu", "Bảng 6.4", "lan_nop; các bảng khác xem Hình 6.4 và lớp @Entity", "Claude Code (AI-006)", "Mục 6.4"],
    ["Danh sách API (nếu có)", "Bảng 6.5", "REST API chính, nhóm theo use case; đủ mọi đường dẫn xem gói api", KHAI + "; " + ASTRA + ", " + NEON + " (AI-008)",
     "Mục 6.5"],
    ["Đặc tả màn hình", "Bảng 6.6", "Ghi nộp tiền. Các màn hình khác: Chưa có", "Claude Code (AI-006)", "Mục 6.6"],
])
fill_grey(P("[Nội dung chi tiết theo thứ tự"), "Chưa viết đặc tả chi tiết cho các use case, màn hình ngoài nghiệp vụ "
          "chính (ghi \"Chưa có\" ở Bảng B.1).")

# ================================================================ PHỤ LỤC C
fill_grey(P("Phiên bản được kiểm thử"), BAN)
fill_table(T[116], [
    ["UC-001, UC-002 (US-016, US-017)", "27", "27", "0", "0", "0", "Astra 6.3 (AI-008); Claude Code (AI-013)", "Sprint1ApiTest, RbacDongVaRollbackTest, KhoiTaoQuanTriTest, GioiHanDangNhapTest, DangNhapSauProxyTest, UyQuyenTaiKhoanTest"],
    ["UC-003 (US-018)", "7", "7", "0", "0", "0", "Claude Code (AI-002)", "CaNhanTest"],
    ["UC-004 … UC-007 (US-001 … US-006)", "60", "60", "0", "0", "0", "Trịnh Quang Khải; Claude Code (AI-013, AI-016)", "CuDanTest, BienDongHoTest, NhapHoTest, MoHinhCuDanTest"],
    ["UC-008 (US-007)", "6", "6", "0", "0", "0", "Claude Code (AI-002, AI-013)", "TraCuuCuDanTest, XuatNhanKhauTest"],
    ["UC-009 … UC-011 (US-008 … US-011)", "62", "61", "0", "0", "1", "Trịnh Quang Khải; Astra 6.3 (AI-010); Claude Code (AI-013, AI-014)", "ThuPhiTest, GiaoDichNopTienTest, HoiQuyThuPhiTest, ChotSoVaSuaPhieuTest, XungDotHuyDieuChinhTest, LapKyNhieuHoTest, RangBuocSoDaThuTest, MoHinhThuPhiTest"],
    ["UC-012 (US-012)", "9", "9", "0", "0", "0", "Claude Code (AI-002)", "DongGopTest"],
    ["UC-013 … UC-015 (US-013 … US-015)", "17", "17", "0", "0", "0", "Claude Code (AI-002); Astra 6.3 (AI-008)", "CongNoThongKeTest, Sprint23ApiTest, NghiepVuMoRongTest, NghiepVuMoRongApiTest"],
    ["Ràng buộc đầu vào, luật nghiệp vụ, tiện ích (mọi UC)", "220", "220", "0", "0", "0", "Claude Code (AI-011, AI-013, AI-016); Astra 6.3 (AI-010)", "RangBuocDauVaoApiTest, DauVaoBienTest, TienIchThuanTest, LuatHiemGapTest, RangBuocLienBangTest, BoSungYeuCauTest, GoiApiNgauNhienTest, HoiQuySuaLoiTest…"],
    ["Đồng thời, khóa, chạy lại (NFR-004)", "108", "107", "0", "0", "1", "Claude Code (AI-013); Astra 6.3 (AI-008)", "KiemTraCuoiTest, QuyTacDongThoiTest, ThuTuKhoaTest, SongSongVaLanLuotTest, TronThaoTacTest, XungDotDongThoiTest, KhoaDongTest, KhoaKyChaTest…"],
    ["NFR-002, cache, nâng cấp CSDL, kiến trúc, mất mạng, dữ liệu demo", "76", "67", "0", "0", "9", "Claude Code (AI-013); Astra 6.3 (AI-008, AI-010)", "HieuNangTest, ChotCacheTest, NangCapCsdlTest, MatRedisThatTest, KienTrucTest, MayKhachMatMangTest…"],
    ["Giao diện (mọi UC)", "114", "114", "0", "0", "0", "Claude Code (AI-013, AI-014, AI-016)", "frontend/src/__tests__"],
    ["Tổng", "706", "695", "0", "0", "11", "", "target/surefire-reports, Vitest (H2, 25/12/2026)"],
])

pc = P("[Nội dung test case theo mẫu")
fill_grey(pc, "Test case UC-011 theo mẫu Bảng 8.3 ở mục 8.3.2; các test còn lại đặt tên theo AC "
          "trong " + REPO + "/tree/main/src/test/java; docs/kiem-thu/Ma_tran_AC_Test.xlsx nối đủ 60 AC với test.")
TC_MAP = [
    ("TC-011-01", "ThuPhiTest.US010_GhiNop.AC1_soConThieuGiamDungBangSoVuaNop"),
    ("TC-011-02", "ThuPhiTest.US010_GhiNop.AC2_soTienKhongDuongHoacKhongPhaiSoThiTuChoi"),
    ("TC-011-03", "ThuPhiTest.US010_GhiNop.AC3_lichSuCoHoKhoanKyTienNguoiThuThoiDiem"),
    ("TC-011-04", "GiaoDichNopTienTest.US010_AC4_loiGiuaChungThiKhongGhiGiVaSoConThieuGiuNguyen"),
    ("TC-011-05", "ThuPhiTest.US010_GhiNop.AC5_vuotSoConThieuThiTuChoi"),
    ("TC-011-06", "GiaoDichNopTienTest.US010_AC5_haiLanNopKhacNhauCungLucKhongVuotSoConThieu"),
    ("TC-011-07", "ThuPhiTest.US011_ChongGhiTrung.AC1_luuLaiCungLanNopKhongGhiThem"),
    ("TC-011-08", "ThuPhiTest.US011_ChongGhiTrung.AC2_haiLanNopKhacNhauCungSoTienDeuDuocGhi"),
    ("TC-011-09", "GiaoDichNopTienTest.US011_haiLanLuuCungLucChiGhiMotLan"),
    ("TC-011-10", "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi (bước 4)"),
    ("TC-011-11", "ThuPhiTest.US011_ChongGhiTrung.thieuMaPhienThiTuChoi"),
    ("TC-011-12", "RbacDongVaRollbackTest.dbGatewayChanGhiTraiQuyenVaTuDongRollback"),
]
multi(pc, [None] + ["%s: %s" % x for x in TC_MAP],
      op=lambda e, t: None if t is None else set_para(e, t))


# ================================================================ PHỤ LỤC D
fill_table(T[117], [
    ["quangkhai2311-svg/bluemoon#1", "05/12/2026", "32d9dbd", "Sprint 2: thu phí, tìm sửa hộ, tạm trú tạm vắng; sprint2/thu-phi",
     KHAI, "Không có (chỉ CI)", "US-003, 006, 008 … 011; BUG-004, BUG-005", MUC + ", " + NK],
    ["Không có PR", "20/12/2026", "6cbc685", "Sprint 3 và chuyển sang REST API + React; sprint3/bao-cao-tra-cuu", KHAI, "Không có",
     "US-007, 012 … 015, 018; BUG-006 … BUG-011", "3, AI-001 … AI-009"],
    ["Không có PR", "21/12/2026", "4756a4b, 00dd930", "Tái cấu trúc lần hai, sửa lỗi rà soát; main", KHAI, "Không có", "BUG-012 … BUG-019", "2, AI-010; 3, AI-011"],
    ["Không có PR", "22 – 24/12/2026", "9b961c8 … 8807610", "Nghiệp vụ mở rộng, DbGateway, test; kien-truc/chua-co-15-gateway", KHAI, "Không có",
     "BUG-020 … BUG-028", "3, AI-013"],
    ["Không có PR", "25/12/2026", "65d976f, 94d72fd, 907b8d8", "Kiểm tra lần đọc, chốt cache, giao diện, quyền, tài liệu; gộp vào main", KHAI, "Không có",
     "BUG-029, BUG-032 … BUG-035", "3, AI-014 … AI-016"],
])
fill_grey(P("Link lịch sử commit"), REPO + "/commits/main")

# ================================================================ PHỤ LỤC E
fill_table(T[118], [
    ["1", "16/11/2026", "Lập kế hoạch Sprint 1", KHAI, "Tự thực hiện", "BlueMoon_Sprint1_Backlog.xlsx"],
    ["2", "27/11/2026", "Sơ kết, rút kinh nghiệm Sprint 1", KHAI, "Tự thực hiện", "Sheet Sprint Review, Retrospective"],
    ["3", "30/11/2026", "Lập kế hoạch Sprint 2", KHAI, "Tự thực hiện", "BlueMoon_Sprint2_Backlog.xlsx"],
    ["4", "11/12/2026", "Sơ kết Sprint 2", KHAI, "Tự thực hiện", "BlueMoon_Sprint2_Backlog.xlsx"],
    ["5", "14/12/2026", "Lập kế hoạch Sprint 3", KHAI, "Tự thực hiện", "docs/sprint-3/BlueMoon_Sprint3_Backlog.xlsx (tệp lập ngày 18/12)"],
    ["6", "25/12/2026", "Sơ kết, rút kinh nghiệm Sprint 3", KHAI, "Tự thực hiện", "Chương 11 của báo cáo này"],
])
fill_table(T[119], [
    ["Buổi họp, ngày, thời gian, hình thức", "Lập kế hoạch Sprint 3, 14/12/2026 theo lịch; nhóm một thành viên nên không có cuộc họp"],
    ["Có mặt, vắng mặt (lý do)", KHAI],
    ["Nội dung thảo luận chính", "Mục tiêu Sprint 3; chọn 6 user story (19 SP); chia 28 task ≤ 3 giờ"],
    ["Quyết định và lý do", "Làm story Must (US-012, 014, 015) trước; thêm quyền xuất danh sách cư dân (NFR-003) để giảm rủi ro lộ dữ liệu"],
    ["Việc cần làm: người phụ trách, thời hạn", "Theo Sprint Backlog Sprint 3 (Bảng 3.4)"],
    ["Vấn đề chưa giải quyết", "Thử trên Windows"],
])

# ================================================================ PHỤ LỤC F
CK = [
    ("Product Vision", "1.2", "Hoàn thành", KHAI, "Bảng 1.1", ""),
    ("Product Backlog", "2.5", "Hoàn thành", KHAI, "BlueMoon_2_Epic_User_Story.xlsx", ""),
    ("Sprint Backlogs", "3.3", "Hoàn thành", KHAI, "3 file Sprint Backlog", "Sprint 3 do AI lập (AI-003)"),
    ("User Stories", "2.4, Phụ lục B", "Hoàn thành", "Claude Opus 5.5", "Bảng 2.6", "18 US, 60 AC (AI-012)"),
    ("Prototype / Wireframe", "6.6", "Hoàn thành", "Claude Code", "Hình 6.5, 6.6; frontend/src/pages", "13 trang chạy được; phác thảo tĩnh chỉ có màn hình ghi nộp"),
    ("UML: Use Case, Activity, Class, Sequence, Component, Package, Deployment", "4.2; 2.3; 5.3 và 6.3; 5.2; 6.1; 6.7",
     "Hoàn thành", "Claude Code", "docs/bao-cao/hinh", "Vẽ sau khi có mã (AI-004)"),
    ("Database ERD", "5.4, 6.4", "Hoàn thành", "Claude Code", "Hình 5.3, 6.4", ""),
    ("Test: kế hoạch, test case, kịch bản, dữ liệu", "8.1, 8.2, 8.3, Phụ lục C", "Hoàn thành", KHAI, "docs/kiem-thu/Ma_tran_AC_Test.xlsx; src/test/java", "60/60 AC có test"),
    ("Báo cáo kiểm thử: kết quả, lỗi, minh chứng, hồi quy", "8.5, 8.6, 8.7", "Một phần", KHAI, "target/surefire-reports",
     "MySQL còn 1 test chưa đạt; chưa thử Windows"),
    ("Design pattern", "6.2", "Hoàn thành", KHAI, "Bảng 6.2", ""),
    ("Increment cuối: ma trận truy vết, hướng dẫn cài đặt, triển khai, demo", "11.2; 9.1, 9.2, 9.3; 7.2; 6.7; 9.5", "Một phần",
     KHAI, "docs/thiet-ke/UserStory_ViTriCode.md; HUONG_DAN_CAI_DAT.md; docker-compose.yml", "Đã gộp vào main; chưa gắn tag v0.3.0, chưa thử Windows, chưa có bản demo công khai"),
    ("Mức độ hoàn thành theo user story, PBI", "11.2", "Hoàn thành", KHAI, "Bảng 11.2", ""),
    ("Tổng hợp nhiệm vụ kỹ thuật", "7.4, 11.4", "Hoàn thành", KHAI, "Bảng 7.3; mục 11.3", ""),
    ("Slide trình bày", "Thông tin sản phẩm nộp", "Hoàn thành", "Claude Code", "BlueMoon_Slide_Nhom31_v3.pptx",
     "AI-007, AI-016"),
    ("Video demo", "9.5", "Hoàn thành", "Claude Code", R("video", "Link hoặc \"Không có\""), "2 phút 30 giây; script điều khiển trình duyệt trên bản demo, giọng đọc máy"),
    ("Nhật ký sử dụng AI", "Chương 10, Phụ lục A", "Hoàn thành", KHAI, "Bảng A.1", "Có đầy đủ từ 18/12"),
    ("Phiếu đóng góp cá nhân", "11.3", "Hoàn thành", KHAI, "Bảng 11.4", ""),
]
fill_table(T[120], [[str(i + 1)] + list(c) for i, c in enumerate(CK)])

for p_ in doc.paragraphs:  # dấu hai chấm của mẫu còn sót sau câu đã có dấu chấm
    rs = [r for r in p_.runs if r.text]
    if len(rs) > 1 and p_.text.rstrip().endswith(".:") and rs[-1].text.strip() == ":":
        rs[-1].text = ""

for sec in doc.sections:
    for ft in (sec.footer, sec.first_page_footer, sec.even_page_footer):
        for t in ft._element.iter(qn("w:t")):
            if t.text and "[Số hiệu nhóm]" in t.text:
                t.text = t.text.replace("[Số hiệu nhóm]", "31")

# ---------------------------------------------------------------- Xóa trang hướng dẫn và chữ hướng dẫn
body = doc.element.body
kids = list(body)
start = next(i for i, e in enumerate(kids) if "".join(e.xpath(".//w:t/text()")).strip() == "HƯỚNG DẪN SỬ DỤNG TEMPLATE")
end = next(i for i, e in enumerate(kids) if i > start and "".join(e.xpath(".//w:t/text()")).strip().startswith("THÔNG TIN SẢN PHẨM NỘP"))
print("Xóa trang hướng dẫn: phần tử", start, "đến", end - 1)
for e in kids[start:end]:
    if e.find(".//" + qn("w:sectPr")) is None:
        body.remove(e)
for p in list(doc.paragraphs):
    if p.style is not None and p.style.name == "Huong dan ngan":
        remove(p._p)

H1 = {doc.styles["Heading 1"].style_id}
renumber_seq(body, H1)

# Số trang trong mục lục: mở bằng Word, cập nhật mục lục (References → Update Table) rồi lưu.

# Mục lục, danh mục hình và bảng: lấy lại tên thật (Word chỉ cập nhật khi người mở bấm đồng ý)
W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"


def chu(p):
    return "".join(t.text or "" for t in p.iter(W + "t"))


dich, so_moi = {}, 990000000
for p_ in [p._p for p in doc.paragraphs if p.style is not None and p.style.name == "Caption"]:  # hình thêm vào chưa có bookmark
    if any(b.get(W + "name").startswith("_Toc") for b in p_.iter(W + "bookmarkStart")):
        continue
    so_moi += 1
    for the in ("bookmarkStart", "bookmarkEnd"):
        e = OxmlElement("w:" + the)
        e.set(W + "id", str(so_moi))
        if the == "bookmarkStart":
            e.set(W + "name", "_Toc%d" % so_moi)
            (p_.find(W + "pPr") if p_.find(W + "pPr") is not None else p_[0]).addnext(e)
        else:
            p_.append(e)
for b in list(body.iter(W + "bookmarkStart")):
    ten = b.get(W + "name")
    if not ten.startswith("_Toc"):
        continue
    if ten in dich:  # hình nhân bản mang theo bookmark của hình gốc
        so_moi += 1
        cu, ten = b.get(W + "id"), "_Toc%d" % so_moi
        p_ = next(b.iterancestors(W + "p"))
        b.set(W + "name", ten)
        b.set(W + "id", str(so_moi))
        for e in p_.iter(W + "bookmarkEnd"):
            if e.get(W + "id") == cu:
                e.set(W + "id", str(so_moi))
    dich[ten] = next(b.iterancestors(W + "p"))
muc = [p._p for p in doc.paragraphs if p.style is not None and p.style.name.lower().startswith(("toc", "table of"))]
co = {}
for m in muc:
    h = m.find(W + "hyperlink")
    neo = h.get(W + "anchor")
    co[neo] = m
    ts = h.findall(W + "r")[0].findall(W + "t")
    cu = chu(m)
    if neo not in dich:
        print("Mục lục trỏ tới chỗ không còn:", cu)
        continue
    moi = chu(dich[neo])
    so_dau = re.match(r"(CHƯƠNG \d+\. |\d+(\.\d+)+\. |Phụ lục [A-F]\. )", cu)
    if so_dau and not moi.startswith(so_dau.group(1)):
        moi = so_dau.group(1) + moi
    chu_r = [r for r in h.findall(W + "r") if r.find(W + "t") is not None][:-1]
    chu_r[0].find(W + "t").text = moi
    for r in chu_r[1:]:
        h.remove(r)
truoc = None
for neo, p_ in dich.items():
    if neo in co:
        truoc = co[neo]
    elif chu(p_).startswith("Hình") and truoc is not None:
        truoc = next(co[n] for n in reversed(list(co)) if chu(co[n]).startswith("Hình 7."))
        them = copy.deepcopy(truoc)
        for e in them.iter(W + "instrText"):
            e.text = re.sub(r"_Toc\d+", neo, e.text)
        h = them.find(W + "hyperlink")
        h.set(W + "anchor", neo)
        next(r for r in h.findall(W + "r") if r.find(W + "t") is not None).find(W + "t").text = chu(p_)
        truoc.addnext(them)
        co = {**{k: v for k, v in co.items()}, neo: them}
for p in doc.paragraphs:
    if "[" in p.text and p.style is not None and p.style.name.lower().startswith(("toc", "table of")):
        print("Còn ngoặc trong mục lục:", p.text)
doc.save(OUT)
print("Đã ghi", OUT)
