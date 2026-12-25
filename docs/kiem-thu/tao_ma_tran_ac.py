"""Sinh ma trận 60 tiêu chí chấp nhận (AC) → test tự động từ kết quả chạy test thật.

Chạy từ gốc repo, sau `mvn test` và `npx vitest run --reporter=junit --outputFile=../target/vitest.xml` (trong frontend/):
    python3 docs/kiem-thu/tao_ma_tran_ac.py          (cần openpyxl để ghi tệp .xlsx)
Lời của AC lấy từ docs/bao-cao/dien_bao_cao.py. Test không còn tồn tại, bị bỏ qua hoặc đang đỏ thì dừng và báo, không ghi tệp.
"""
import ast
import glob
import re
import sys
import xml.etree.ElementTree as ET
from datetime import datetime
from pathlib import Path

GOC = Path(__file__).resolve().parents[2]
RA = Path(__file__).parent
CD, TP, GD, CN, TC, CNT, DG = ("CuDanTest", "ThuPhiTest", "GiaoDichNopTienTest", "CaNhanTest", "TraCuuCuDanTest", "CongNoThongKeTest",
                               "DongGopTest")
S1, S23, KTT = "Sprint1ApiTest", "Sprint23ApiTest.luongDayDuSprint2VaSprint3QuaRestApi", "khong-tim-thay.test.jsx"

# (user story, AC) → test. Dấu * ở cuối tên là mọi test có tên bắt đầu như vậy trong lớp.
TEST = {
    ("US-001", 1): [f"{CD}.AC1_luuCanHo*"], ("US-001", 2): [f"{CD}.US001.AC2_*"],
    ("US-001", 3): [f"{CD}.AC3_suaDienTich", f"{TP}.suaDienTichThiKyDaLap*"],
    ("US-002", 1): [f"{CD}.AC1_taoHoGanCanHo"], ("US-002", 2): [f"{CD}.AC2_tuChoiMaHoTrung"], ("US-002", 3): [f"{CD}.AC3_chiRaTungTruongThieu"],
    ("US-003", 1): [f"{CD}.AC1_timTheoMaHoHoacCanHo"], ("US-003", 2): [f"{CD}.AC2_khongKhop*", f"{KTT}.US-003 AC2*"],
    ("US-003", 3): [f"{CD}.AC3_suaNguoiDaiDien"], ("US-003", 4): [f"{CD}.AC4_xoaTrong*"], ("US-003", 5): ["HieuNangTest.NFR002_timHo"],
    ("US-004", 1): [f"{CD}.AC1_themNhanKhauVaoHo"], ("US-004", 2): [f"{CD}.US004.AC2_*"], ("US-004", 3): [f"{CD}.AC3_tuChoiMaNhanKhauTrung"],
    ("US-005", 1): [f"{CD}.AC1_chuyenDi*"], ("US-005", 2): [f"{CD}.US005.AC2_*"],
    ("US-005", 3): [f"{CD}.AC3_lichSu*", "BienDongHoTest.lichSuGhiDung*", "NhapHoTest.lichSuGhi*"],
    ("US-006", 1): [f"{CD}.AC1_trongKhoang*"], ("US-006", 2): [f"{CD}.AC2_tamVang*"], ("US-006", 3): [f"{CD}.AC3_ngayKetThuc*"],
    ("US-007", 1): [f"{TC}.AC1_*"], ("US-007", 2): ["GoiApiNgauNhienTest.tepExcelKhopVoiTrang"],
    ("US-007", 3): [f"{TC}.AC3_*", f"{KTT}.US-007 AC3*"],
    ("US-008", 1): [f"{TP}.AC1_luuDungLoai*"], ("US-008", 2): [f"{TP}.AC2_donGiaAm*"], ("US-008", 3): [f"{TP}.AC3_maTrung*"],
    ("US-008", 4): [f"{TP}.AC4_*"],
    ("US-009", 1): [f"{TP}.US009.AC1_*"], ("US-009", 2): [f"{TP}.AC2_lapLai*"], ("US-009", 3): [f"{TP}.AC3_thieuDienTich*"],
    ("US-010", 1): [f"{TP}.AC1_soConThieu*"], ("US-010", 2): [f"{TP}.AC2_soTien*"], ("US-010", 3): [f"{TP}.AC3_lichSu*"],
    ("US-010", 4): [f"{GD}.US010_AC4*"], ("US-010", 5): [f"{TP}.AC5_*", f"{GD}.US010_AC5*"],
    ("US-011", 1): [f"{TP}.AC1_luuLai*", f"{GD}.US011_*"], ("US-011", 2): [f"{TP}.AC2_haiLanNop*"],
    ("US-012", 1): [f"{DG}.AC1_*"], ("US-012", 2): [f"{DG}.AC2_*"], ("US-012", 3): [f"{DG}.AC3_*"], ("US-012", 4): [f"{DG}.AC4_*"],
    ("US-013", 1): ["HoiQuyThuPhiTest.US013_AC1*"], ("US-013", 2): ["NghiepVuMoRongApiTest.luongThuPhi*", "HoiQuySuaLoiTest.lanNopDaHuy*"],
    ("US-014", 1): [f"{CNT}.AC1_hoNopMotPhan*"], ("US-014", 2): [f"{CNT}.AC2_hoDaNopDu*"],
    ("US-014", 3): [f"{CNT}.AC3_khongHoNao*", f"{KTT}.US-014 AC3*"], ("US-014", 4): ["HieuNangTest.NFR002_locHoConThieu"],
    ("US-015", 1): [f"{CNT}.AC1_tongThucThu*"], ("US-015", 2): [f"{CNT}.AC2_giaoDich*"], ("US-015", 3): [f"{CNT}.AC3_tachRieng*"],
    ("US-016", 1): [f"{S1}.US016_*"], ("US-016", 2): [f"{S1}.US016_*"],
    ("US-016", 3): [f"{S1}.US016_*", "GoiApiNgauNhienTest.khongDangNhapThi*"],
    ("US-017", 1): [f"{S1}.US017_*", "RbacDongVaRollbackTest.taoVaiTroMoi*"], ("US-017", 2): [f"{S1}.US017_*", "GoiApiNgauNhienTest.nguoiChiXem*"],
    ("US-017", 3): [S23, "GoiApiNgauNhienTest.tungVaiTro*"], ("US-017", 4): [f"{S1}.US017_*"],
    ("US-018", 1): [f"{CN}.AC1_*", "HoiQuySuaLoiTest.doiMatKhau*"], ("US-018", 2): [f"{CN}.AC2_*"], ("US-018", 3): [f"{CN}.AC3_*"],
}


def loi_ac():
    """[(US-001, câu chuyện, {1: 'Given …'})] đọc từ danh sách US trong báo cáo, không chạy tệp đó."""
    cay = ast.parse((GOC / "docs/bao-cao/dien_bao_cao.py").read_text(encoding="utf-8"))
    us = next(ast.literal_eval(n.value) for n in cay.body if isinstance(n, ast.Assign) and getattr(n.targets[0], "id", "") == "US")
    return [(u[0], u[2], {int(m[1]): m[2] for m in re.finditer(r"AC(\d+): (.*)", u[3])}) for u in us]


def ket_qua():
    """[(lớp, nhóm con, tên test, trạng thái)], một test tham số hóa nhiều lần thì gộp lại, hỏng một lần là hỏng."""
    kq = {}
    tep = glob.glob(str(GOC / "target/surefire-reports/TEST-*.xml")) + [str(GOC / "target/vitest.xml")]
    for f in tep:
        for t in ET.parse(f).getroot().iter("testcase"):
            if f.endswith("vitest.xml"):
                lop, nhom, ten = t.get("classname").split("/")[-1], "", t.get("name").split(" > ")[-1]
            else:
                lop, _, nhom = t.get("classname").split(".")[-1].partition("$")
                ten = re.sub(r"[(\[{].*", "", t.get("name"))
            tt = "Hỏng" if t.find("failure") is not None or t.find("error") is not None else "Bỏ qua" if t.find("skipped") is not None else "Đạt"
            cu = kq.get((lop, nhom, ten))
            kq[lop, nhom, ten] = tt if cu in (None, "Đạt") else cu
    return kq


def tim(mau, kq):
    lop, _, ten = mau.partition(".test.jsx.") if ".test.jsx." in mau else mau.partition(".")
    if ".test.jsx." in mau:
        lop += ".test.jsx"
    nhom = ""
    if re.match(r"US\d{3}\.", ten):
        nhom, ten = ten.split(".", 1)
    khop = lambda x: x.startswith(ten[:-1]) if ten.endswith("*") else x == ten
    return [(k, tt) for k, tt in sorted(kq.items()) if k[0] == lop and k[1].startswith(nhom) and khop(k[2])]


def main():
    kq, us = ket_qua(), loi_ac()
    dong, loi = [], []
    for ma, chuyen, acs in us:
        for so, loi_van in acs.items():
            ds = []
            for mau in TEST.get((ma, so), []):
                co = tim(mau, kq)
                if not co:
                    loi.append(f"{ma} AC{so}: không có test {mau}")
                ds += co
            if not ds:
                loi.append(f"{ma} AC{so}: chưa có test nào")
            loi += [f"{ma} AC{so}: {'.'.join(filter(None, k))} {tt}" for k, tt in ds if tt != "Đạt"]
            dong.append((ma, f"AC{so}", loi_van, [".".join(filter(None, k)) for k, _ in ds]))
    thua = set(TEST) - {(d[0], int(d[1][2:])) for d in dong}
    loi += [f"{t}: không có AC này trong báo cáo" for t in sorted(thua)]
    if loi:
        sys.exit("CHƯA GHI TỆP:\n" + "\n".join(loi))
    mocs = max(Path(f).stat().st_mtime for f in glob.glob(str(GOC / "target/surefire-reports/TEST-*.xml")))
    luc = datetime.fromtimestamp(mocs).strftime("%d/%m/%Y %H:%M")
    n_test = len({t for d in dong for t in d[3]})
    dau = f"{len(dong)}/{len(dong)} tiêu chí chấp nhận của {len(us)} user story có test tự động đạt ({n_test} test khác nhau), theo lần chạy {luc}."
    md = ["# Ma trận tiêu chí chấp nhận → test tự động", "", dau, "",
          "Sinh bởi [tao_ma_tran_ac.py](tao_ma_tran_ac.py) từ kết quả surefire và vitest, không sửa tay. "
          "Các sheet *Kiểm thử AC* trong `docs/sprint-*/` là hồ sơ tại cuối từng sprint, một phần test ở đó đã được thay khi chuyển sang REST API + React.", "",
          "| User story | AC | Nội dung | Test | Kết quả |", "|---|---|---|---|---|"]
    md += [f"| {a} | {b} | {c} | " + "<br>".join(f"`{t}`" for t in d) + " | Đạt |" for a, b, c, d in dong]
    (RA / "Ma_tran_AC_Test.md").write_text("\n".join(md) + "\n", encoding="utf-8")

    from openpyxl import Workbook
    from openpyxl.styles import Alignment, Font, PatternFill
    wb = Workbook()
    ws = wb.active
    ws.title = "AC – Test"
    ws.append([dau])
    ws.append(["User story", "AC", "Nội dung", "Test tự động", "Kết quả"])
    for a, b, c, d in dong:
        ws.append([a, b, c, "\n".join(d), "Đạt"])
    for o in ws[2]:
        o.font, o.fill = Font(bold=True, color="FFFFFF"), PatternFill("solid", fgColor="1F3A5F")
    ws["A1"].font = Font(bold=True)
    for cot, rong in zip("ABCDE", (12, 7, 80, 90, 10)):
        ws.column_dimensions[cot].width = rong
    for r in ws.iter_rows(min_row=3):
        for o in r:
            o.alignment = Alignment(wrap_text=True, vertical="top")
    ws.freeze_panes = "A3"
    ws.auto_filter.ref = f"A2:E{ws.max_row}"
    wb.save(RA / "Ma_tran_AC_Test.xlsx")
    print(dau)


if __name__ == "__main__":
    main()
