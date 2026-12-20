"""Vẽ sơ đồ cấu trúc mã của từng user story (giao diện -> controller -> service -> repository -> bảng), dùng để rà soát.

Chạy từ gốc repo:  python3 docs/thiet-ke/ve_cau_truc_us.py   (cần Graphviz `dot`)
Điểm xuất phát của mỗi story lấy từ danh sách US trong tao_truy_vet.py; các mũi tên gọi hàm được dò từ mã nguồn,
nên sơ đồ phản ánh mã hiện tại chứ không phải thiết kế trên giấy.
Kết quả: docs/thiet-ke/so-do/us/US-xxx.png|svg|dot và docs/thiet-ke/CauTruc_UserStory.md
"""
import re
import subprocess
import sys
from collections import defaultdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import tao_truy_vet as T  # noqa: E402

OUT = Path(__file__).parent / "so-do" / "us"
OUT.mkdir(parents=True, exist_ok=True)
MD = Path(__file__).parent / "CauTruc_UserStory.md"
F = "Arial"
NAVY, GREY = "#1F3A5F", "#6B7280"
MAU = {"ui": "#FFF4E0", "ctrl": "#DCEBF5", "svc": "#E3F1E6", "repo": "#EDE7F6", "db": "#F4F8FB", "util": "#F3F4F6",
       "test": "#FDF2F8"}
BO_QUA_TIEN_ICH = {"KiemTra", "NgayThang", "DinhDang", "LoiForm"}  # kiểm tra dữ liệu dùng ở mọi nơi, vẽ vào chỉ thêm rối
KE_THUA_REPO = {"save", "saveAndFlush", "findById", "findAll", "existsById", "count", "delete", "deleteById", "flush"}


# ------------------------------------------------------------------ đọc mã nguồn
class Lop:
    def __init__(self, path):
        self.path = path
        self.ten = path.stem
        self.goi = path.parent.name
        self.src = path.read_text(encoding="utf-8")
        self.lines = self.src.splitlines()
        self.fields = dict((n, t) for t, n in re.findall(r"^\s+private\s+(?:final\s+)?([A-Z]\w*)\s+(\w+)\s*;", self.src, re.M))
        m = re.search(r"interface\s+\w+\s+extends\s+JpaRepository<(\w+),", self.src)
        self.entity_of_repo = m.group(1) if m else None
        m = re.search(r'@Table\(name\s*=\s*"(\w+)"', self.src)
        self.bang = m.group(1) if m else None
        self.methods = defaultdict(lambda: {"line": None, "body": "", "start": 0, "end": 0})
        self._parse_methods()

    def _parse_methods(self):
        pat = re.compile(r"^    (?=[\w@<])(?!return\b|throw\b|new\b|else\b)(?:@\w+(?:\([^)]*\))?\s+)*(?:public |protected |private |static |final |synchronized )*"
                         r"(?:<[^>]+>\s+)?[\w<>\[\],.? ]*?[\w>\]]\s+(\w+)\s*\(", re.M)
        for m in pat.finditer(self.src):
            ten = m.group(1)
            if ten in ("if", "for", "while", "switch", "return", "new", "catch") or ten[0].isupper():
                continue
            line = self.src.count("\n", 0, m.start()) + 1
            # tìm '{' mở thân hoặc ';' (phương thức trừu tượng)
            i = m.end()
            depth = 1
            while i < len(self.src) and depth:  # bỏ qua danh sách tham số
                c = self.src[i]
                depth += c == "("
                depth -= c == ")"
                i += 1
            j = i
            while j < len(self.src) and self.src[j] not in "{;":
                j += 1
            body, end = "", j
            if j < len(self.src) and self.src[j] == "{":
                d, k = 0, j
                while k < len(self.src):
                    d += self.src[k] == "{"
                    d -= self.src[k] == "}"
                    if d == 0:
                        break
                    k += 1
                body, end = self.src[j:k + 1], k
            rec = self.methods[ten]
            if rec["line"] is None:
                rec["line"] = line
                rec["start"] = m.start()
            rec["body"] += body
            rec["end"] = max(rec["end"], end)
            rec.setdefault("sig", self.src[m.start():i])

    def method_at(self, line):
        off = sum(len(l) + 1 for l in self.lines[:line - 1])
        for ten, r in self.methods.items():
            if r["start"] <= off <= r["end"]:
                return ten
        return None


LOP = {}
for p in T.JAVA.rglob("*.java"):
    LOP[p.stem] = Lop(p)


def loai(ten):
    if ten.endswith("Controller"):
        return "ctrl"
    if ten.endswith("Service"):
        return "svc"
    if ten.endswith("Repository"):
        return "repo"
    if LOP[ten].bang:
        return "db"
    return "util"


def goi_tu(lop, ten_pt):
    """Danh sách lời gọi trong thân phương thức: (lop_dich, phuong_thuc) hoặc ('#new', Entity) / ('#entity', Entity, pt)."""
    L = LOP[lop]
    r = L.methods.get(ten_pt)
    if not r:
        return []
    body = r["body"]
    bien = dict(L.fields)
    for t, n in re.findall(r"\b([A-Z]\w*)(?:<[^>]*>)?\s+(\w+)\s*[=:;,)]", r["sig"] + body):
        bien.setdefault(n, t)
    kq = []
    for obj, pt in re.findall(r"\b(\w+)\.(\w+)\s*\(", body):
        dich = bien.get(obj) or (obj if obj in LOP else None)
        if not dich or dich not in LOP or dich in BO_QUA_TIEN_ICH:
            continue
        k = loai(dich)
        if k in ("svc", "repo", "ctrl"):
            if pt in LOP[dich].methods or (k == "repo" and pt in KE_THUA_REPO):
                kq.append((dich, pt))
        elif k == "db":
            if pt in LOP[dich].methods and not re.match(r"(get|is|has)[A-Z]", pt) and obj != dich:
                kq.append(("#entity", dich, pt))
        elif obj == dich and pt in LOP[dich].methods:  # gọi tĩnh lớp tiện ích
            kq.append((dich, pt))
    for e in re.findall(r"\bnew\s+([A-Z]\w*)\s*\(", body):
        if e in LOP and LOP[e].bang:
            kq.append(("#new", e))
    for pt in re.findall(r"(?<![\w.])(\w+)\s*\(", body):
        if pt != ten_pt and pt in L.methods and pt not in ("if", "for", "while", "switch", "return"):
            kq.append((lop, pt))
    return list(dict.fromkeys(kq))


# ------------------------------------------------------------------ dựng đồ thị cho một story
def id_(*xs):
    return "n_" + "_".join(re.sub(r"\W", "_", x) for x in xs)


def esc(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace('"', "&quot;")


def ve_story(us):
    ma, ten, ep, sp_, pt, ut, vai, code, tests, views = us
    hat = []
    entity_spec = set()
    for c in code:
        f = c.split("=")[0].split(".")[0]
        lop = f.split("/")[1]
        if "=" in c:
            line = T.tim(T.JAVA / (f + ".java"), "=" + c.split("=", 1)[1])
            m = LOP[lop].method_at(line)
            if m and loai(lop) in ("ctrl", "svc"):
                hat.append((lop, m))
        elif "." in c:
            m = c.split(".", 1)[1]
            if loai(lop) in ("ctrl", "svc", "repo", "util"):
                hat.append((lop, m))
            elif loai(lop) == "db":
                entity_spec.add(lop)
        elif loai(lop) == "db":
            entity_spec.add(lop)

    nodes = {}          # (lop, pt) -> kind
    edges = set()       # (src_id, dst_id, label, style)
    entity_edges = defaultdict(set)
    tpl = defaultdict(set)
    canh_bao = []
    seen = set()
    stack = list(hat)
    while stack:
        lop, m = stack.pop()
        if (lop, m) in seen:
            continue
        seen.add((lop, m))
        k = loai(lop)
        nodes[(lop, m)] = k
        if k == "repo":
            e = LOP[lop].entity_of_repo
            if e:
                edges.add((id_(lop, m), id_("db", e), "", "solid"))
                nodes[("#db", e)] = "db"
            continue
        if k == "ctrl":
            body = LOP[lop].methods[m]["body"]
            for v in re.findall(r'return\s+"(?!redirect:)([\w/-]+)"', body):
                tpl[v].add(id_(lop, m))
            for v in re.findall(r'"redirect:([^"]+)"', body):
                pass
        for g in goi_tu(lop, m):
            if g[0] == "#new":
                nodes[("#db", g[1])] = "db"
                entity_edges[(id_(lop, m), g[1])].add("new")
                continue
            if g[0] == "#entity":
                nodes[("#db", g[1])] = "db"
                entity_edges[(id_(lop, m), g[1])].add(g[2] + "()")
                continue
            dl, dm = g
            kd = loai(dl)
            if k == "ctrl" and kd == "repo":
                canh_bao.append(f"`{lop}.{m}()` gọi thẳng repository `{dl}.{dm}()` (bỏ qua tầng service)")
            if kd == "ctrl" and dl != lop:
                continue
            edges.add((id_(lop, m), id_(dl, dm), "", "solid"))
            stack.append((dl, dm))
    for e in entity_spec:
        nodes.setdefault(("#db", e), "db")
    for (src, e), lbl in entity_edges.items():
        edges.add((src, id_("db", e), ", ".join(sorted(lbl)), "dashed"))

    # ---- xuất DOT
    out = [f'digraph G {{ fontname="{F}"; fontsize=11; bgcolor="white"; pad=0.3; rankdir=LR; newrank=true;',
           f'labelloc=t; fontsize=15; fontcolor="{NAVY}"; label=<<b>{ma} · {esc(ten)}</b><br/>'
           f'<font point-size="10">{esc(vai)} · Sprint {sp_} · {pt} SP · {ut}</font><br/> >;',
           'nodesep=0.12; ranksep=0.7;',
           f'node [fontname="{F}", fontsize=9.5, shape=box, style="rounded,filled", color="{NAVY}", penwidth=1];',
           f'edge [fontname="{F}", fontsize=8, color="{NAVY}", arrowsize=0.6, fontcolor="#444444"];']
    theo_lop = defaultdict(list)
    for (lop, m), k in nodes.items():
        theo_lop[(k, lop)].append(m)
    tang = {"ctrl": [], "svc": [], "repo": [], "util": [], "db": []}
    for (k, lop), ms in sorted(theo_lop.items()):
        if k == "db":
            continue
        L = LOP[lop]
        out.append(f'subgraph cluster_{lop} {{ label="{lop}"; style="rounded,dashed"; color="{GREY}"; '
                   f'fontcolor="{NAVY}"; fontsize=10; margin=8;')
        for m in sorted(ms, key=lambda x: L.methods[x]["line"] or 0):
            ln = L.methods[m]["line"]
            route = T.route(L.path, ln) if k == "ctrl" else ""
            phu = f'<br/><font point-size="8" color="#555555">{esc(route)}</font>' if route else ""
            loc = (f'<br/><font point-size="7.5" color="{GREY}">{L.goi}/{lop}.java:{ln}</font>' if ln
                   else f'<br/><font point-size="7.5" color="{GREY}">kế thừa JpaRepository</font>')
            out.append(f'{id_(lop, m)} [label=<<b>{m}()</b>{phu}{loc}>, fillcolor="{MAU[k]}"];')
            tang[k].append(id_(lop, m))
        out.append("}")
    dbs = []
    for (lop, m), k in nodes.items():
        if k == "db":
            L = LOP[m]
            dbs.append(id_("db", m))
            out.append(f'{id_("db", m)} [shape=cylinder, style=filled, fillcolor="{MAU["db"]}", '
                       f'label=<<b>{L.bang}</b><br/><font point-size="8">{m}</font>>];')
    tpls = []
    for v, srcs in sorted(tpl.items()):
        tid = id_("tpl", v)
        tpls.append(tid)
        out.append(f'{tid} [shape=note, style=filled, fillcolor="{MAU["ui"]}", label=<<b>{v}.html</b>>];')
        for s in srcs:
            out.append(f'{tid} -> {s} [dir=back, style=dotted, label="render"];')
    for v in views:
        if v not in tpl:
            tid = id_("tpl", v)
            tpls.append(tid)
            out.append(f'{tid} [shape=note, style="filled,dashed", fillcolor="{MAU["ui"]}", '
                       f'label=<<b>{v}.html</b><br/><font point-size="7.5">(fragment / dùng chung)</font>>];')
    rows = "".join(f'<tr><td align="left">{esc(t)}  <font color="{GREY}">({T.test_info(t)[2]} test)</font></td></tr>'
                   for t in tests)
    out.append(f'tests [shape=plain, label=<<table border="1" color="#BE185D" cellborder="0" cellpadding="3" '
               f'bgcolor="{MAU["test"]}"><tr><td><b>Test</b></td></tr>{rows}</table>>];')
    if tpls:
        out.append("{rank=same; tests; %s}" % "; ".join(tpls))
    if tang["util"]:
        out.append("{rank=same; %s}" % "; ".join(tang["util"]))
    if dbs:
        out.append("{rank=same; %s}" % "; ".join(dbs))
    for s, d, lbl, st in sorted(edges):
        extra = f', label="{lbl}"' if lbl else ""
        out.append(f"{s} -> {d} [style={st}{extra}];")
    out.append("}")
    src = OUT / f"{ma}.dot"
    src.write_text("\n".join(out), encoding="utf-8")
    for fmt, extra in (("png", ["-Gdpi=130"]), ("svg", [])):
        subprocess.run(["dot", f"-T{fmt}", *extra, str(src), "-o", str(OUT / f"{ma}.{fmt}")], check=True)
    dem = defaultdict(int)
    for k in nodes.values():
        dem[k] += 1
    return dem, len(tpl) + sum(v not in tpl for v in views), canh_bao


# ------------------------------------------------------------------ chạy
md = ["# Cấu trúc mã theo từng user story (bản rà soát)\n",
      "> Sinh bởi `docs/thiet-ke/ve_cau_truc_us.py`. Mũi tên liền = lời gọi hàm dò từ mã nguồn; nét đứt = service tạo "
      "(`new`) hoặc sửa thực thể; chấm = controller trả về trang. Không dùng trong báo cáo.\n",
      "Màu: <span>cam = giao diện</span> · xanh dương = controller · xanh lá = service · tím = repository · "
      "trụ = bảng CSDL · xám = tiện ích · hồng = test. Kiểm tra dữ liệu (`KiemTra`, `NgayThang`) không vẽ.\n",
      "| User story | Controller | Service | Repository | Bảng | Màn hình | Cảnh báo |", "|---|:-:|:-:|:-:|:-:|:-:|---|"]
chi_tiet = []
for us in T.US:
    dem, n_tpl, cb = ve_story(us)
    md.append(f"| [{us[0]}](#{us[0].lower()}) {us[1]} | {dem['ctrl']} | {dem['svc']} | {dem['repo']} | {dem['db']} | "
              f"{n_tpl} | {'; '.join(cb) if cb else '–'} |")
    chi_tiet.append(f'\n<a id="{us[0].lower()}"></a>\n## {us[0]} · {us[1]}\n\n![{us[0]}](so-do/us/{us[0]}.png)\n')
    print("ok", us[0], dict(dem), cb or "")
md.append("\nSố trong bảng là số phương thức (controller, service, repository) hoặc số bảng/màn hình xuất hiện trong sơ đồ.")
MD.write_text("\n".join(md + chi_tiet) + "\n", encoding="utf-8")
print("Đã ghi", MD.name)
