"""Vẽ sơ đồ cấu trúc mã nguồn BlueMoon theo từng hàm (method): ai gọi ai, đọc/ghi bảng nào qua DbGateway,
dùng cache nào, giữ gì trong RAM. Dùng để rà soát, không đưa vào báo cáo.

Chạy từ gốc repo:  python3 docs/thiet-ke/ve_cau_truc_code.py   (cần Graphviz `dot`)
Mọi mũi tên đều dò từ mã nguồn hiện tại (regex + đếm ngoặc), nên sơ đồ luôn khớp với code đang có.
Kết quả: docs/thiet-ke/so-do/code/*.png|svg|dot và docs/thiet-ke/CauTruc_Code.md
"""
import re
import subprocess
from collections import defaultdict
from pathlib import Path

GOC = Path(__file__).resolve().parents[2]
JAVA = GOC / "src/main/java/vn/edu/hust/bluemoon"
FE = GOC / "frontend/src"
OUT = Path(__file__).parent / "so-do" / "code"
OUT.mkdir(parents=True, exist_ok=True)
MD = Path(__file__).parent / "CauTruc_Code.md"

F = "Arial"
NAVY, GREY, RED, GREEN, PURPLE, ORANGE = "#1F3A5F", "#6B7280", "#B91C1C", "#15803D", "#6D28D9", "#C2410C"
MAU = {"ctrl": "#DCEBF5", "svc": "#E3F1E6", "repo": "#EDE7F6", "db": "#F4F8FB", "infra": "#FEF3C7", "aop": "#FDE2E2",
       "util": "#F3F4F6", "cache": "#FFEDD5", "ram": "#E0F2FE", "ui": "#FFF4E0", "chet": "#E5E7EB", "ngoai": "#F9FAFB"}
BO_QUA = {"KiemTra", "NgayThang", "DinhDang", "LoiForm", "SoTien", "NghiepVuException", "KhongTimThayException"}
KE_THUA_REPO = {"save", "saveAndFlush", "saveAll", "findById", "findAll", "existsById", "count", "delete",
                "deleteById", "deleteAll", "flush", "getReferenceById"}
GATEWAY_OP = {"doc": "r", "ghi": "w", "ghiCaNhan": "w", "thucThi": None}
TU_KHOA = {"if", "for", "while", "switch", "return", "new", "catch", "synchronized", "super", "this"}


def esc(s):
    return str(s).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace('"', "&quot;")


def nid(*xs):
    return "n_" + "_".join(re.sub(r"\W", "_", str(x)) for x in xs)


def mo_ngoac(src, i, mo="(", dong=")"):
    """i trỏ ngay sau dấu mở; trả về vị trí dấu đóng tương ứng (bỏ qua chuỗi)."""
    d, k, n = 1, i, len(src)
    while k < n:
        c = src[k]
        if c == '"':
            if src.startswith('"""', k):
                k = src.find('"""', k + 3) + 3
                continue
            k += 1
            while k < n and src[k] != '"':
                k += 2 if src[k] == "\\" else 1
        elif c == mo:
            d += 1
        elif c == dong:
            d -= 1
            if d == 0:
                return k
        k += 1
    return n


# ------------------------------------------------------------------ đọc mã nguồn
class Lop:
    def __init__(self, path):
        self.path = path
        self.ten = path.stem
        self.goi = path.parent.name
        self.src = path.read_text(encoding="utf-8")
        self.lines = self.src.splitlines()
        self.fields = dict((n, t) for t, n in re.findall(
            r"^\s+(?:private|protected|public)?\s*(?:static\s+)?(?:final\s+)?([A-Z]\w*)(?:<[^;=]*?>)?\s+(\w+)\s*[;=]",
            self.src, re.M))
        m = re.search(r"interface\s+\w+\s+extends\s+JpaRepository<(\w+),", self.src)
        self.entity_of_repo = m.group(1) if m else None
        self.la_interface = bool(re.search(r"\binterface\s+" + self.ten + r"\b", self.src))
        m = re.search(r'@Table\(name\s*=\s*"(\w+)"', self.src)
        self.bang = m.group(1) if m else None
        self.impl = re.findall(r"implements\s+([\w, ]+?)\s*\{", self.src)
        self.impl = [x.strip() for s in self.impl for x in s.split(",")]
        m = re.search(r'@RequestMapping\("([^"]*)"\)', self.src)
        self.prefix = m.group(1) if m else ""
        self.chu_thich_lop = self.src[:self.src.find(" class ") if " class " in self.src else 0]
        self.methods = {}
        self._parse_methods()
        self.ram = self._ram()

    def _parse_methods(self):
        pat = re.compile(r"^    (?:    )?(?=[\w@<])(?!return\b|throw\b|new\b|else\b)(?:public |protected |private |static |final "
                         r"|synchronized |default |abstract )*(?:<[^>]+>\s+)?[\w<>\[\],.? ]*?[\w>\]]\s+(\w+)\s*\(", re.M)
        for m in pat.finditer(self.src):
            ten = m.group(1)
            if ten in TU_KHOA or ten[0].isupper():
                continue
            line = self.src.count("\n", 0, m.start()) + 1
            dong_ts = mo_ngoac(self.src, m.end())
            j = dong_ts + 1
            while j < len(self.src) and self.src[j] not in "{;=":
                j += 1
            if j >= len(self.src) or self.src[j] == "=":
                continue
            body, end = "", j
            if self.src[j] == "{":
                end = mo_ngoac(self.src, j + 1, "{", "}")
                body = self.src[j:end + 1]
            # chú thích ngay phía trên chữ ký
            tren = []
            for k in range(line - 2, max(line - 16, -1), -1):
                s = self.lines[k].rstrip()
                if s.endswith(("}", ";", "{")) and not s.strip().startswith(("@", "*", "/")):
                    break
                tren.insert(0, s)
            ann = "\n".join(tren) + "\n" + self.lines[line - 1]
            rec = self.methods.setdefault(ten, {"line": line, "body": "", "ann": "", "sig": "", "abstract": True})
            rec["body"] += body
            rec["ann"] += ann
            rec["sig"] += self.src[m.start():dong_ts + 1]
            rec["abstract"] = rec["abstract"] and not body

    def _ram(self):
        kq = {}
        for m in re.finditer(r"^\s+(?:private\s+|public\s+)?(static\s+)?final\s+((?:ThreadLocal|ConcurrentHashMap|CopyOnWriteArrayList"
                             r"|Map|Set|List)<[^;=]*>)\s+(\w+)\s*=\s*new", self.src, re.M):
            if self.ten in BO_QUA:
                continue
            kq[m.group(3)] = (m.group(2).split("<")[0], bool(m.group(1)), self.src.count("\n", 0, m.start()) + 1)
        return kq

    def la_entity(self):
        return bool(self.bang)


LOP = {p.stem: Lop(p) for p in sorted(JAVA.rglob("*.java"))}


def loai(ten):
    L = LOP[ten]
    s = L.src
    if re.search(r"@(Rest)?Controller\b", s) and "Advice" not in ten:
        return "ctrl"
    if ten.endswith("Repository"):
        return "repo"
    if L.bang:
        return "db"
    if "@Aspect" in s:
        return "aop"
    if ten.endswith("Service") or re.search(r"^@Service", s, re.M):
        return "svc"
    if re.search(r"^@(Component|Configuration|RestControllerAdvice)", s, re.M) or "ApplicationRunner" in L.impl:
        return "infra"
    return "util"


def la_lop_logic(ten):
    """Lớp có hành vi đáng vẽ (bỏ entity, form, dto, enum, record, exception)."""
    k = loai(ten)
    if k in ("ctrl", "svc", "aop", "infra"):
        return True
    if k == "util" and ten not in BO_QUA and not ten.endswith(("Form", "Dto")):
        L = LOP[ten]
        return bool(re.search(r"\bpublic\s+(final\s+)?class\b", L.src)) and any(
            "static" in r["sig"] for r in L.methods.values()) and not re.search(r"\b(record|enum)\s+" + ten, L.src)
    return False


def route(lop, pt):
    L = LOP[lop]
    a = L.methods[pt]["ann"]
    m = re.search(r"@(Get|Post|Put|Patch|Delete)Mapping(?:\((.*?)\))?\s*$", a, re.M)
    if not m:
        return None
    duong = ""
    if m.group(2):
        p = re.search(r'(?:value\s*=\s*|path\s*=\s*)?"([^"]*)"', m.group(2))
        duong = p.group(1) if p and not re.match(r"\s*produces", m.group(2)) else ""
    return f"{m.group(1).upper()} {L.prefix}{duong}"


def quyen_cua(lop, pt):
    L = LOP[lop]
    for a in (L.methods[pt]["ann"], L.chu_thich_lop):
        m = re.search(r"^\s*@PreAuthorize\(\"(.*?)\"\)", a, re.M)
        if m:
            q = re.findall(r"'([\w*]+:[rwe*]+)'", m.group(1))
            return ", ".join(q) if q else m.group(1).replace("()", "")
    return None


def cache_cua(lop, pt):
    m = re.search(r"@Cacheable\(cacheNames\s*=\s*CacheConfig\.(\w+)", LOP[lop].methods[pt]["ann"])
    return m.group(1) if m else None


def repo_meta(lop, pt):
    """(r|w, ghi chú) cho một phương thức repository."""
    L = LOP[lop]
    r = L.methods.get(pt)
    if not r:
        return ("w" if pt.startswith(("save", "delete")) else "r"), "kế thừa JpaRepository"
    a = r["ann"]
    if "@Modifying" in a:
        return "w", "@Modifying"
    if re.search(r"@Lock\(LockModeType\.PESSIMISTIC_(WRITE|FORCE)", a):
        return "w", "SELECT … FOR UPDATE (khóa dòng)"
    if "@Query" in a:
        return "r", "@Query JPQL"
    return ("w" if pt.startswith(("save", "delete")) else "r"), "truy vấn theo tên hàm"


# ------------------------------------------------------------------ dò lời gọi trong thân hàm
def bien_cua(lop, pt):
    L = LOP[lop]
    r = L.methods[pt]
    bien = dict(L.fields)
    for t, n in re.findall(r"\b([A-Z]\w*)(?:<[^>()]*>)?\s+(\w+)\s*[=:;,)]", r["sig"] + r["body"]):
        bien.setdefault(n, t)
    return bien


def phan_tich(lop, pt):
    """Trả về dict: goi=[(lop,pt)], db=[(op, bang, repo, rpt, qua_cong)], entity=[(Entity, mutator)], cache, ram, live."""
    L = LOP[lop]
    body = L.methods[pt]["body"]
    bien = bien_cua(lop, pt)
    kq = {"goi": [], "db": [], "entity": [], "ram": [], "cache_xoa": [], "bypass": []}

    def la_repo(v):
        t = bien.get(v)
        return t if t and t in LOP and loai(t) == "repo" else None

    # 1. lệnh qua DbGateway: db.doc(BangDb.X, () -> repo.m(...)) / db.ghi(...) / db.ghiCaNhan(...)
    vung_cong = []
    for m in re.finditer(r"\b(\w+)\.(doc|ghi|ghiCaNhan|thucThi)\s*\(", body):
        if bien.get(m.group(1)) != "DbGateway":
            continue
        dong = mo_ngoac(body, m.end())
        args = body[m.end():dong]
        vung_cong.append((m.start(), dong))
        kq["goi"].append(("DbGateway", m.group(2)))
        bang = re.search(r"BangDb\.(\w+)", args)
        bang = bang.group(1).lower() if bang else ("tai_khoan" if m.group(2) == "ghiCaNhan" else "?")
        op = GATEWAY_OP[m.group(2)]
        if op is None:
            h = re.search(r"HanhDongDb\.(\w)", args)
            op = h.group(1).lower() if h else "?"
        ds = [(v, p) for v, p in re.findall(r"\b(\w+)\.(\w+)\s*\(", args) if la_repo(v)]
        ds += [(v, p) for v, p in re.findall(r"\b(\w+)::(\w+)", args) if la_repo(v)]
        if not ds:
            kq["db"].append((op, bang, None, None, m.group(2)))
        for v, p in ds:
            kq["db"].append((op, bang, la_repo(v), p, m.group(2)))
    # 2. gọi repository trực tiếp, không qua cổng
    ngoai = body
    for a, b in reversed(vung_cong):
        ngoai = ngoai[:a] + " " * (b - a) + ngoai[b:]
    for v, p in re.findall(r"\b(\w+)\.(\w+)\s*\(", ngoai) + re.findall(r"\b(\w+)::(\w+)", ngoai):
        r = la_repo(v)
        if r:
            op, _ = repo_meta(r, p)
            kq["db"].append((op, LOP[LOP[r].entity_of_repo].bang if LOP[r].entity_of_repo in LOP else "?", r, p, "thang"))
    # 3. lời gọi sang lớp logic khác / cùng lớp
    for obj, p in re.findall(r"\b(\w+)\.(\w+)\s*\(", body) + re.findall(r"\b(\w+)::(\w+)", body):
        dich = bien.get(obj) or (obj if obj in LOP else None)
        loai_long = obj if obj[:1].isupper() else bien.get(obj)
        if (dich is None or dich not in LOP) and loai_long and p in L.methods \
                and re.search(r"\b(record|class)\s+" + loai_long + r"\b", L.src):
            dich = lop
        if obj in ("this",):
            dich = lop
        if not dich or dich not in LOP or dich in BO_QUA or (dich == "DbGateway" and p in GATEWAY_OP):
            continue
        k = loai(dich)
        if k == "repo":
            continue
        if k == "db":
            if p in LOP[dich].methods and not re.match(r"(get|is|has|la|so)[A-Z]", p) and obj != dich:
                kq["entity"].append((dich, p))
            continue
        if p in LOP[dich].methods and (la_lop_logic(dich) or LOP[dich].la_interface):
            kq["goi"].append((dich, p))
    for p in re.findall(r"(?<![\w.:])(\w+)\s*\(", body):
        if p != pt and p in L.methods and p not in TU_KHOA:
            kq["goi"].append((lop, p))
    if re.search(r"^\s*@PreAuthorize\(\"@quyen\.", L.methods[pt]["ann"] + "\n" + L.chu_thich_lop, re.M) \
            and not L.methods[pt]["abstract"]:
        kq["goi"].append(("BoKiemTraQuyen", "choPhep"))
    # 4. RAM: trường tĩnh / bộ sưu tập dùng chung
    for ten in L.ram:
        if re.search(r"\b" + ten + r"\b", body):
            kq["ram"].append((lop, ten))
    # 5. xóa cache thủ công / qua CacheManager
    if re.search(r"dangKyXoa|\.evict\(|\.clear\(|@CacheEvict", body + L.methods[pt]["ann"]):
        for c in re.findall(r"CacheConfig\.(\w+)", body + L.methods[pt]["ann"]):
            kq["cache_xoa"].append(c)
    for k in kq:
        kq[k] = list(dict.fromkeys(kq[k]))
    return kq


PT = {}  # (lop, pt) -> phan_tich
for ten, L in LOP.items():
    if la_lop_logic(ten) or loai(ten) == "repo":
        for p in L.methods:
            PT[(ten, p)] = phan_tich(ten, p)

# giao diện (interface) -> lớp cài đặt (kể cả lớp lồng như LiveService.LocalLiveEventBus)
CAI_DAT = defaultdict(list)
for ten, L in LOP.items():
    for i in re.findall(r"class\s+\w+\s+implements\s+(\w+)", L.src):
        if i in LOP:
            CAI_DAT[i].append(ten)


def goi_thuc(dich):
    lop, p = dich
    if LOP[lop].la_interface:
        return [(c, p) for c in CAI_DAT[lop] if p in LOP[c].methods] or [dich]
    return [dich]


# ------------------------------------------------------------------ điểm vào và độ phủ đường gọi
def la_diem_vao(lop, p):
    a = LOP[lop].methods[p]["ann"]
    if route(lop, p):
        return "HTTP"
    if re.search(r"@(Before|After|AfterReturning|Around)\(", a):
        return "AOP"
    if re.search(r"@(Transactional)?EventListener|@ExceptionHandler|@Bean\b|@Scheduled", a):
        return "Spring"
    if p == "run" and "ApplicationRunner" in LOP[lop].impl:
        return "Khởi động"
    if p in ("doFilterInternal",):
        return "Filter"
    if p == "loadUserByUsername":
        return None  # chỉ là điểm vào nếu có AuthenticationManager dùng nó
    return None


GOI_BOI = defaultdict(set)
for (lop, p), kq in PT.items():
    for d in kq["goi"]:
        for t in goi_thuc(d):
            GOI_BOI[t].add((lop, p))
DIEM_VAO = {k: la_diem_vao(*k) for k in PT if la_lop_logic(k[0]) and la_diem_vao(*k)}
for ten, L in LOP.items():
    if not la_lop_logic(ten):
        continue
    for m in re.finditer(r"^\s+(?:public |protected |private )?" + ten + r"\s*\(", L.src, re.M):
        a = mo_ngoac(L.src, m.end())
        b = L.src.find("{", a)
        than = L.src[b:mo_ngoac(L.src, b + 1, "{", "}")]
        for p in re.findall(r"(?<![\w.:])(\w+)\s*\(", than):
            if p in L.methods and (ten, p) in PT:
                DIEM_VAO[(ten, p)] = "Khởi tạo bean"
TOI_DUOC = set()
hang = list(DIEM_VAO)
while hang:
    k = hang.pop()
    if k in TOI_DUOC or k not in PT:
        continue
    TOI_DUOC.add(k)
    for d in PT[k]["goi"]:
        hang.extend(goi_thuc(d))
# advice của TuDongXoaCacheAspect chạy khi DbGateway.ghi chạy -> coi như tới được
KHONG_TOI = sorted(k for k in PT if la_lop_logic(k[0]) and k not in TOI_DUOC and not LOP[k[0]].methods[k[1]]["abstract"]
                   and loai(k[0]) != "util")


# ------------------------------------------------------------------ vẽ
def hdr(tieu_de, phu=""):
    return [f'digraph G {{ fontname="{F}"; bgcolor="white"; pad=0.3; rankdir=LR; newrank=true; compound=true;',
            f'labelloc=t; fontsize=16; fontcolor="{NAVY}"; label=<<b>{esc(tieu_de)}</b>'
            + (f'<br/><font point-size="10" color="{GREY}">{esc(phu)}</font>' if phu else "") + '<br/> >;',
            'nodesep=0.14; ranksep=0.9;',
            f'node [fontname="{F}", fontsize=9.5, shape=box, style="rounded,filled", color="{NAVY}", penwidth=1];',
            f'edge [fontname="{F}", fontsize=8, color="{NAVY}", arrowsize=0.6, fontcolor="#444444"];']


def xuat(ten, out):
    src = OUT / f"{ten}.dot"
    src.write_text("\n".join(out + ["}"]), encoding="utf-8")
    for fmt, extra in (("png", ["-Gdpi=110"]), ("svg", [])):
        subprocess.run(["dot", f"-T{fmt}", *extra, str(src), "-o", str(OUT / f"{ten}.{fmt}")], check=True)


def nhan_pt(lop, p, ngan=False):
    L = LOP[lop]
    r = L.methods[p]
    dong = [f"<b>{esc(p)}()</b>"]
    rt = route(lop, p)
    if rt:
        dong.append(f'<font point-size="8.5" color="{NAVY}">{esc(rt)}</font>')
    q = quyen_cua(lop, p)
    if q and not ngan:
        dong.append(f'<font point-size="8" color="{RED}">quyền: {esc(q)}</font>')
    c = cache_cua(lop, p)
    if c:
        dong.append(f'<font point-size="8" color="{ORANGE}">@Cacheable {esc(c)}</font>')
    dv = DIEM_VAO.get((lop, p))
    if dv and dv != "HTTP":
        dong.append(f'<font point-size="8" color="{PURPLE}">điểm vào: {esc(dv)}</font>')
    if (lop, p) in KHONG_TOI and not ngan:
        dong.append(f'<font point-size="8" color="{RED}"><b>không có đường gọi tới</b></font>')
    dong.append(f'<font point-size="7.5" color="{GREY}">{L.goi}/{lop}.java:{r["line"]}</font>')
    return "<br/>".join(dong)


def ve_goi(goi):
    """Sơ đồ chi tiết theo hàm cho một package."""
    lop_trong = [t for t, L in LOP.items() if L.goi == goi and la_lop_logic(t)]
    if not lop_trong:
        return None
    out = hdr(f"Cấu trúc mã · package {goi}",
              "Hàm → hàm (liền) · đọc CSDL (xanh lá) · ghi CSDL (đỏ) · gọi thẳng không qua DbGateway (tím, đứt) · "
              "sửa entity, UPDATE lúc commit (cam, đứt) · cache · RAM")
    node_ngoai, canh, repo_dung, bang_dung, ram_dung, cache_dung = {}, set(), defaultdict(set), set(), set(), set()
    goi_vao = defaultdict(set)
    for t in lop_trong:
        for p in LOP[t].methods:
            for nguon in GOI_BOI.get((t, p), ()):
                if LOP[nguon[0]].goi != goi:
                    goi_vao[nguon].add((t, p))
    # cụm theo lớp
    for t in sorted(lop_trong, key=lambda x: ("ctrl", "svc", "aop", "infra", "util").index(loai(x))):
        L = LOP[t]
        k = loai(t)
        out.append(f'subgraph cluster_{t} {{ label=<<b>{t}</b> <font point-size="8" color="{GREY}">({k})</font>>; '
                   f'style="rounded,dashed"; color="{GREY}"; fontcolor="{NAVY}"; fontsize=11; margin=10;')
        for p in sorted(L.methods, key=lambda x: L.methods[x]["line"]):
            if L.methods[p]["abstract"]:
                continue
            mau = MAU["chet"] if (t, p) in KHONG_TOI else MAU[k]
            kieu = ', style="rounded,filled,dashed"' if (t, p) in KHONG_TOI else ""
            out.append(f'{nid(t, p)} [label=<{nhan_pt(t, p)}>, fillcolor="{mau}"{kieu}];')
        for ten_r, (kieu_r, tinh, ln) in L.ram.items():
            ram_dung.add((t, ten_r))
        out.append("}")
    # cạnh
    for t in lop_trong:
        for p in LOP[t].methods:
            kq = PT.get((t, p))
            if not kq or LOP[t].methods[p]["abstract"]:
                continue
            src = nid(t, p)
            for d in kq["goi"]:
                if d[0] == "DbGateway" and d[1] in GATEWAY_OP and t != "DbGateway":
                    continue  # đã vẽ thành mũi tên đọc/ghi CSDL
                if d == ("BoKiemTraQuyen", "choPhep") and t != "BoKiemTraQuyen":
                    continue  # đã ghi "quyền: …" trong nhãn hàm
                for dl, dp in goi_thuc(d):
                    if LOP[dl].methods[dp]["abstract"] and not CAI_DAT.get(dl):
                        continue
                    if dl not in lop_trong:
                        node_ngoai[(dl, dp)] = True
                    canh.add((src, nid(dl, dp), "", f'color="{NAVY}"'))
            for op, bang, repo, rp, kieu in kq["db"]:
                bang_dung.add(bang)
                mau = GREEN if op == "r" else RED
                if repo:
                    repo_dung[repo].add(rp)
                    lbl = {"doc": "db.doc", "ghi": "db.ghi", "ghiCaNhan": "db.ghiCaNhan", "thucThi": f"db.thucThi {op}",
                           "thang": "gọi thẳng"}[kieu]
                    st = f'color="{PURPLE}", style=dashed, fontcolor="{PURPLE}"' if kieu == "thang" else \
                         f'color="{mau}", fontcolor="{mau}"'
                    canh.add((src, nid(repo, rp), lbl, st))
                else:
                    canh.add((src, nid("db", bang), f"db.{kieu} {op}", f'color="{mau}"'))
            for e, mp in kq["entity"]:
                b = LOP[e].bang
                bang_dung.add(b)
                canh.add((src, nid("db", b), f"{mp}()", f'color="{ORANGE}", style=dashed, fontcolor="{ORANGE}"'))
            for (lr, ten_r) in kq["ram"]:
                canh.add((src, nid("ram", lr, ten_r), "", f'color="#0369A1", style=dotted, arrowhead=none'))
            c = cache_cua(t, p)
            if c:
                cache_dung.add(c)
                canh.add((src, nid("cache", c), "đọc / nạp khi trượt", f'color="{ORANGE}", dir=both'))
            for c in kq["cache_xoa"]:
                if c in ("TAI_KHOAN_AUTH", "TONG_QUAN"):
                    cache_dung.add(c)
                    canh.add((src, nid("cache", c), "evict / clear sau commit", f'color="{ORANGE}", style=dashed'))
    # caller ngoài package (bên trái); hàm được gọi từ quá nhiều nơi thì gom thành một ô tóm tắt
    dem_vao = defaultdict(set)
    for nguon, dichs in goi_vao.items():
        for d in dichs:
            dem_vao[d].add(nguon)
    gom = {d for d, ns in dem_vao.items() if len(ns) > 6}
    for d in sorted(gom):
        ns = dem_vao[d]
        goi_ds = sorted({LOP[n[0]].goi for n in ns})
        lop_ds = sorted({n[0] for n in ns})
        dong = [f"<b>{len(ns)} hàm</b> trong {len(lop_ds)} lớp", f'<font point-size="8">package: {esc(", ".join(goi_ds))}</font>']
        for i in range(0, len(lop_ds), 3):
            dong.append(f'<font point-size="7.5" color="{GREY}">{esc(", ".join(lop_ds[i:i + 3]))}</font>')
        out.append(f'{nid("gom", *d)} [label=<{"<br/>".join(dong)}>, fillcolor="{MAU["ngoai"]}", color="{GREY}"];')
        canh.add((nid("gom", *d), nid(*d), f"{len(ns)} lời gọi", f'color="{GREY}", penwidth=1.5'))
        for n in ns:
            goi_vao[n].discard(d)
    goi_vao = {k: v for k, v in goi_vao.items() if v}
    if goi_vao:
        out.append(f'subgraph cluster_vao {{ label="Được gọi từ package khác"; style="rounded"; color="{GREY}"; fontcolor="{GREY}";')
        for (lop, p), dichs in sorted(goi_vao.items()):
            out.append(f'{nid("vao", lop, p)} [label=<{nhan_pt(lop, p, ngan=True)}>, fillcolor="{MAU[loai(lop)] if loai(lop) in MAU else MAU["ngoai"]}"];')
            for d in dichs:
                canh.add((nid("vao", lop, p), nid(*d), "", f'color="{GREY}"'))
        out.append("}")
    for (dl, dp) in node_ngoai:
        if (dl, dp) in [(a, b) for a, b in []]:
            continue
        out.append(f'{nid(dl, dp)} [label=<<font point-size="8" color="{GREY}">{LOP[dl].goi}/{dl}</font><br/><b>{esc(dp)}()</b>>, '
                   f'fillcolor="{MAU["ngoai"]}", color="{GREY}"];')
    # repository + bảng
    out.append(f'subgraph cluster_repo {{ label="Repository (Spring Data JPA)"; style="rounded"; color="{PURPLE}"; fontcolor="{PURPLE}";')
    for repo, pts in sorted(repo_dung.items()):
        for rp in sorted(pts):
            op, ghi_chu = repo_meta(repo, rp)
            ln = LOP[repo].methods.get(rp, {}).get("line")
            vt = f"{LOP[repo].goi}/{repo}.java:{ln}" if ln else repo
            out.append(f'{nid(repo, rp)} [label=<<b>{esc(rp)}()</b><br/><font point-size="8">{esc(ghi_chu)}</font>'
                       f'<br/><font point-size="7.5" color="{GREY}">{esc(vt)}</font>>, fillcolor="{MAU["repo"]}"];')
            b = LOP[LOP[repo].entity_of_repo].bang
            bang_dung.add(b)
            canh.add((nid(repo, rp), nid("db", b), "", f'color="{GREEN if op == "r" else RED}"'))
    out.append("}")
    out.append(f'subgraph cluster_db {{ label="CSDL (H2 / MySQL, Flyway)"; style="rounded"; color="{NAVY}"; fontcolor="{NAVY}";')
    for b in sorted(x for x in bang_dung if x):
        out.append(f'{nid("db", b)} [shape=cylinder, style=filled, fillcolor="{MAU["db"]}", label=<<b>{b}</b>>];')
    out.append("}")
    for c in sorted(cache_dung):
        out.append(f'{nid("cache", c)} [shape=folder, style=filled, fillcolor="{MAU["cache"]}", '
                   f'label=<<b>cache {c}</b><br/><font point-size="8">{esc(MO_TA_CACHE.get(c, ""))}</font>>];')
    for (lr, ten_r) in sorted(ram_dung):
        kieu_r, tinh, ln = LOP[lr].ram[ten_r]
        out.append(f'{nid("ram", lr, ten_r)} [shape=component, style=filled, fillcolor="{MAU["ram"]}", '
                   f'label=<<b>RAM · {ten_r}</b><br/><font point-size="8">{kieu_r}{" (static)" if tinh else ""} · {lr}.java:{ln}</font>>];')
    for s, d, lbl, st in sorted(canh):
        out.append(f'{s} -> {d} [{st}{", label=" + chr(34) + esc(lbl) + chr(34) if lbl else ""}];')
    xuat(f"{goi}", out)
    return len(lop_trong)


def doc_cache_config():
    src = LOP["CacheConfig"].src
    kq = {}
    for ten, toi_da, ttl, dv in re.findall(r"taoCache\((\w+),\s*(\d+),\s*(\d+),\s*TimeUnit\.(\w+)\)", src):
        kq[ten] = f"Caffeine trong RAM · tối đa {toi_da} mục · TTL {ttl} {dv.lower()}"
    return kq


MO_TA_CACHE = doc_cache_config()


def ve_tong_quan():
    out = hdr("BlueMoon · kiến trúc mã (mức lớp)",
              "Xếp theo tầng, từ trái sang phải. Trong mỗi ô: bảng mà lớp đó đọc (r) / ghi (w). "
              "Ô xám đứt = mọi hàm của lớp đều không còn đường gọi tới.")
    out[2] = 'nodesep=0.16; ranksep=1.1;'
    lop_logic = [t for t in LOP if la_lop_logic(t) and loai(t) != "util" and LOP[t].goi != "bluemoon"]
    bang_cua = defaultdict(lambda: defaultdict(set))
    thang = set()
    canh = defaultdict(int)
    for (t, p), kq in PT.items():
        if t not in lop_logic:
            continue
        for op, bang, repo, rp, kieu in kq["db"]:
            bang_cua[t]["w" if op in ("w", "e") else "r"].add(bang)
            if kieu == "thang":
                thang.add(t)
        for e, mp in kq["entity"]:
            bang_cua[t]["w"].add(LOP[e].bang)
        for d in kq["goi"]:
            for dl, _ in goi_thuc(d):
                if dl != t and dl in lop_logic:
                    canh[(t, dl)] += 1

    def tang(t):
        k = loai(t)
        if t in ("JwtAuthFilter", "JwtService", "SecurityConfig", "ApiExceptionHandler"):
            return "bao_mat"
        if k == "ctrl":
            return "ctrl"
        if t in ("DbGateway", "BoKiemTraQuyen") or k == "aop":
            return "cong"
        if k == "svc":
            return "svc"
        if t in ("DuLieuMau", "KhoiTaoQuanTri"):
            return "khoi_dong"
        if t == "RedisLiveEventBus":
            return "svc"
        return "cau_hinh"

    TANG = [("bao_mat", "1. Bảo mật (filter JWT)", MAU["infra"]), ("ctrl", "2. REST controller (/api/**)", MAU["ctrl"]),
            ("svc", "3. Service (nghiệp vụ, @Transactional, @PreAuthorize)", MAU["svc"]),
            ("khoi_dong", "Chạy lúc khởi động", MAU["infra"]),
            ("cong", "4. Cổng CSDL + kiểm tra quyền + AOP", MAU["aop"]), ("cau_hinh", "Cấu hình (bean)", MAU["infra"])]

    def o(t):
        k = loai(t)
        pts = [p for p in LOP[t].methods if not LOP[t].methods[p]["abstract"]]
        chet = [p for p in pts if (t, p) in KHONG_TOI]
        toan_chet = bool(pts) and len(chet) == len(pts)
        dong = [f"<b>{t}</b>", f'<font point-size="7.5" color="{GREY}">{LOP[t].goi} · {len(pts)} hàm</font>']
        if chet and not toan_chet:
            dong.append(f'<font point-size="7.5" color="{RED}">{len(chet)} hàm không có đường gọi</font>')
        for op, mau in (("r", GREEN), ("w", RED)):
            if bang_cua[t][op]:
                ds = sorted(bang_cua[t][op])
                dong.append(f'<font point-size="7.5" color="{mau}">{op}: {esc(", ".join(ds))}</font>')
        if t in thang:
            dong.append(f'<font point-size="7.5" color="{PURPLE}">có gọi repository thẳng</font>')
        for r in LOP[t].ram:
            dong.append(f'<font point-size="7.5" color="#0369A1">RAM: {r}</font>')
        if tang(t) == "khoi_dong":
            goi = sorted({dl for p in pts for d in PT[(t, p)]["goi"] for dl, _ in goi_thuc(d) if dl in co and tang(dl) == "svc"})
            for i in range(0, len(goi), 2):
                dong.append(f'<font point-size="7.5" color="{NAVY}">gọi {esc(", ".join(goi[i:i + 2]))}</font>')
        c = {cache_cua(t, p) for p in pts} - {None}
        for cc in c:
            dong.append(f'<font point-size="7.5" color="{ORANGE}">@Cacheable {cc}</font>')
        mau = MAU["chet"] if toan_chet else MAU.get(k, MAU["util"])
        kieu = "rounded,filled,dashed" if toan_chet else "rounded,filled"
        return f'{nid(t)} [label=<{"<br/>".join(dong)}>, fillcolor="{mau}", style="{kieu}"];'

    co = set(lop_logic)
    trang = sorted(p.stem for p in (FE / "pages").glob("*.jsx")) if (FE / "pages").exists() else []
    out.append(f'subgraph cluster_fe {{ label="0. Trình duyệt (React + Vite)"; style="rounded"; color="{ORANGE}"; fontcolor="{ORANGE}";')
    out.append(f'fe [shape=note, style=filled, fillcolor="{MAU["ui"]}", label=<<b>frontend/src/pages</b><br/>'
               f'<font point-size="8">{"<br/>".join(esc(t) for t in trang)}</font><br/>'
               f'<font point-size="7.5" color="{GREY}">api.js: fetch + Bearer JWT<br/>(token ở localStorage)<br/>EventSource /api/live</font>>];')
    out.append("}")
    for key, ten, mau in TANG:
        ds = sorted(t for t in lop_logic if tang(t) == key)
        if not ds:
            continue
        out.append(f'subgraph cluster_{key} {{ label=<<b>{esc(ten)}</b>>; style="rounded,filled"; fillcolor="#FBFBFB"; '
                   f'color="{GREY}"; fontcolor="{NAVY}"; margin=12;')
        out += [o(t) for t in ds]
        out.append("}")
    out.append(f'subgraph cluster_db {{ label=<<b>5. CSDL</b> (H2 file / MySQL · Flyway V1–V3)>; style="rounded"; color="{NAVY}"; fontcolor="{NAVY}";')
    out.append(f'db [shape=cylinder, style=filled, fillcolor="{MAU["db"]}", label=<<b>13 bảng</b><br/><font point-size="8">'
               + "<br/>".join(sorted({LOP[t].bang for t in LOP if LOP[t].bang})) + '</font>>];')
    out.append(f'repo [label=<<b>13 Repository</b><br/><font point-size="8">Spring Data JPA<br/>Hibernate: persistence context (RAM),<br/>'
               f'batch 50, @Version, @Lock FOR UPDATE</font>>, fillcolor="{MAU["repo"]}"];')
    out.append("repo -> db;")
    out.append("}")
    out.append(f'subgraph cluster_cache {{ label=<<b>Cache</b> (Caffeine trong RAM; Redis khi BLUEMOON_REDIS_ENABLED=true)>; '
               f'style="rounded"; color="{ORANGE}"; fontcolor="{ORANGE}";')
    for c, mt in MO_TA_CACHE.items():
        out.append(f'{nid("cache", c)} [shape=folder, style=filled, fillcolor="{MAU["cache"]}", label=<<b>{c}</b><br/><font point-size="8">{esc(mt)}</font>>];')
    out.append("}")
    co = set(lop_logic)

    def e(a, b, **kw):
        if (a in co or a in ("fe", "repo", "db")) and (b in co or b in ("fe", "repo", "db") or b.startswith("n_cache")):
            na = a if a in ("fe", "repo", "db") else nid(a)
            nb = b if b in ("fe", "repo", "db") or b.startswith("n_") else nid(b)
            thuoc = ", ".join(f'{k}="{v}"' for k, v in kw.items())
            out.append(f"{na} -> {nb} [{thuoc}];")

    ctrl = sorted(t for t in lop_logic if tang(t) == "ctrl")
    if ctrl:
        out.append(f'fe -> {nid(ctrl[len(ctrl) // 2])} [lhead=cluster_ctrl, color="{ORANGE}", penwidth=1.6, label="HTTP JSON"];')
    e("fe", "JwtAuthFilter", color=ORANGE, style="dashed", label="mọi /api/**")
    e("LiveService", "fe", color=ORANGE, style="dashed", label="SSE cap-nhat", constraint="false")
    for (a, b), n in sorted(canh.items()):
        if tang(a) == "khoi_dong" and tang(b) == "svc":
            continue  # ghi trong nhãn ô khởi động
        if b in ("DbGateway", "BoKiemTraQuyen") and tang(a) in ("svc", "ctrl", "khoi_dong"):
            continue  # gom lại thành một mũi tên tới cụm cổng CSDL
        e(a, b, color=NAVY, **({"label": str(n)} if n > 2 else {}))
    qua_cong = sorted(t for t in lop_logic if any(d[0] == "DbGateway" for p in LOP[t].methods if (t, p) in PT for d in PT[(t, p)]["goi"])
                      and tang(t) in ("svc", "ctrl"))
    if qua_cong:
        out.append(f'{nid(qua_cong[len(qua_cong) // 2])} -> {nid("DbGateway")} [ltail=cluster_svc, color="{RED}", penwidth=1.6, '
                   f'label="db.doc / db.ghi (BangDb, lambda)"];')
    e("DbGateway", "repo", color=RED, penwidth="1.6", label="repo.find… / save… / khoaDeGhi")
    for t in sorted(thang):
        if tang(t) not in ("cong",):
            e(t, "repo", color=PURPLE, style="dashed")
    e("BaoVeTruyCapDbAspect", "repo", color=PURPLE, style="dotted", label="@Before mọi repository: chặn nếu ngoài cổng", dir="back")
    e("DbGateway", "TuDongXoaCacheAspect", color=ORANGE, style="dotted", label="@AfterReturning ghi")
    for c in MO_TA_CACHE:
        e("TuDongXoaCacheAspect", nid("cache", c), color=ORANGE, style="dashed", label="xóa sau commit")
    for t in lop_logic:
        for c in {cache_cua(t, p) for p in LOP[t].methods} - {None}:
            e(t, nid("cache", c), color=ORANGE, dir="both", label="đọc / nạp")
    # thứ tự cột: trình duyệt → (bảo mật, khởi động, cấu hình) → controller → service → cổng CSDL → repository → bảng
    cot = [["fe"], [nid(t) for t in lop_logic if tang(t) in ("bao_mat", "khoi_dong", "cau_hinh")],
           [nid(t) for t in lop_logic if tang(t) == "ctrl"], [nid(t) for t in lop_logic if tang(t) == "svc"],
           [nid(t) for t in lop_logic if tang(t) == "cong"] + [nid("cache", c) for c in MO_TA_CACHE] + ["pa"], ["repo"], ["db"]]
    for c in cot:
        if c:
            out.append("{rank=same; " + "; ".join(sorted(c)) + "}")
    for c1, c2 in zip(cot, cot[1:]):
        if c1 and c2:
            out.append(f"{sorted(c1)[0]} -> {sorted(c2)[0]} [style=invis, weight=5];")
    out.append(f'pa [shape=note, style=filled, fillcolor="{MAU["aop"]}", fontsize=8.5, label=<<b>@PreAuthorize("@quyen.choPhep(…)")</b><br/>'
               f'trên mọi hàm ghi của service → BoKiemTraQuyen.choPhep<br/>(bitmask quyền ghi nhớ trong ThreadLocal BO_NHO_LUONG)>];')
    out.append(f'pa -> {nid("BoKiemTraQuyen")} [color="{RED}", style=dotted];')
    xuat("00_tong_quan", out)


def ve_luong():
    """Luồng một request ghi điển hình: từ trình duyệt tới bảng, có bảo mật, cổng CSDL, cache, RAM."""
    out = hdr("Luồng một request /api/** (ví dụ PUT /api/can-ho/{id})",
              "Theo thứ tự thực thi. RAM = bộ nhớ của tiến trình Java; ThreadLocal sống trong một request.")
    out[2] = 'nodesep=0.25; ranksep=0.45; rankdir=TB;'
    buoc = [
        ("b1", "Trình duyệt", "api.js gửi fetch + header Authorization: Bearer &lt;JWT&gt;", "ui"),
        ("b2", "JwtAuthFilter.doFilterInternal", "JwtService.xacThuc: HMAC-SHA256, hạn exp", "infra"),
        ("b3", "TaiKhoanCacheService.lay", "@Cacheable TAI_KHOAN_AUTH (RAM, 5 phút). Trượt → đọc tai_khoan + vai_tro", "cache"),
        ("b4", "So khớp hoatDong + phienBan", "Sai phiên bản → 401 (token đã bị thu hồi)", "infra"),
        ("b5", "Controller (CanHoApiController.capNhat)", "@RequestBody → Form", "ctrl"),
        ("b6", "@PreAuthorize → BoKiemTraQuyen.choPhep", "Bitmask quyền lưu ở ThreadLocal BO_NHO_LUONG", "aop"),
        ("b7", "@Transactional mở giao dịch", "Lấy kết nối từ HikariCP; persistence context (RAM)", "svc"),
        ("b8", "DbGateway.ghi(BangDb.CAN_HO, …)", "Kiểm tra can_ho:w; đặt ThreadLocal PHAM_VI_DA_DUYET", "infra"),
        ("b9", "BaoVeTruyCapDbAspect (@Before repository)", "Cho qua vì đang trong cổng đúng bảng", "aop"),
        ("b10", "CanHoRepository.khoaDeGhi", "SELECT … FOR UPDATE: khóa dòng đến khi commit", "repo"),
        ("b12", "TuDongXoaCacheAspect (@AfterReturning db.ghi)", "Ghi nhớ cache cần xóa → TransactionSynchronization", "aop"),
        ("b11", "Service sửa entity trong RAM", "Hibernate dirty checking; @Version tăng phien_ban", "svc"),
        ("b13", "COMMIT", "UPDATE can_ho … WHERE id=? AND phien_ban=?", "db"),
        ("b14", "afterCommit", "Xóa cache TONG_QUAN / TAI_KHOAN_AUTH; LiveService đẩy SSE", "cache"),
        ("b15", "finally", "BoKiemTraQuyen.donDepLuong(): xóa ThreadLocal", "ram"),
    ]
    for i, (k, ten, mt, mau) in enumerate(buoc):
        out.append(f'{k} [label=<<b>{i + 1}. {esc(ten)}</b><br/><font point-size="8.5">{mt}</font>>, fillcolor="{MAU[mau]}", width=4.6];')
    for a, b in zip(buoc, buoc[1:]):
        out.append(f"{a[0]} -> {b[0]};")
    out.append(f'loi [label=<<b>Lỗi / thiếu quyền</b><br/><font point-size="8.5">AccessDeniedException hoặc NghiepVuException → ROLLBACK, '
               f'không xóa cache</font>>, fillcolor="{MAU["aop"]}", color="{RED}"];')
    for k in ("b6", "b8", "b9", "b11"):
        out.append(f'{k} -> loi [color="{RED}", style=dashed];')
    xuat("01_luong_request", out)


# ------------------------------------------------------------------ chạy
ve_tong_quan()
ve_luong()
cac_goi = sorted({L.goi for t, L in LOP.items() if la_lop_logic(t) and L.goi != "bluemoon"})
for g in cac_goi:
    ve_goi(g)

# ---- bảng tổng hợp cho file md
md = ["# Cấu trúc mã nguồn BlueMoon (bản rà soát)\n",
      "> Sinh bởi `docs/thiet-ke/ve_cau_truc_code.py` từ mã hiện tại. Không dùng trong báo cáo.\n",
      "**Chú giải:** xanh dương = controller · xanh lá = service · vàng = hạ tầng (cổng CSDL, filter, cấu hình) · "
      "hồng = AOP · tím = repository · trụ = bảng · thư mục cam = cache · khối xanh nhạt = dữ liệu giữ trong RAM · "
      "xám đứt = hàm/lớp không còn đường gọi từ HTTP hay lúc khởi động.\n",
      "Mũi tên: liền xanh dương = gọi hàm · xanh lá = đọc CSDL · đỏ = ghi CSDL · tím đứt = gọi repository thẳng (không qua `DbGateway`) · "
      "cam đứt = sửa entity, Hibernate tự `UPDATE` lúc commit · cam hai chiều = đọc cache, trượt thì nạp từ CSDL.\n",
      "## Sơ đồ\n",
      "| Sơ đồ | Nội dung |", "|---|---|",
      "| [00_tong_quan](so-do/code/00_tong_quan.svg) | Mức lớp: trình duyệt → controller → service → bảng, cache, RAM |",
      "| [01_luong_request](so-do/code/01_luong_request.svg) | Thứ tự thực thi một request ghi, kèm bảo mật, giao dịch, cache |"]
for g in cac_goi:
    n = len([t for t, L in LOP.items() if L.goi == g and la_lop_logic(t)])
    md.append(f"| [{g}](so-do/code/{g}.svg) | Từng hàm của {n} lớp trong package `{g}` |")

md += ["\n## Truy cập CSDL theo hàm\n", "| Hàm | Bảng | Đọc/Ghi | Cách | Repository |", "|---|---|:-:|---|---|"]
for (t, p), kq in sorted(PT.items()):
    if not la_lop_logic(t):
        continue
    for op, bang, repo, rp, kieu in kq["db"]:
        cach = {"thang": "**gọi thẳng**"}.get(kieu, f"`db.{kieu}`")
        md.append(f"| `{t}.{p}` | {bang} | {op} | {cach} | {f'`{repo}.{rp}` ({repo_meta(repo, rp)[1]})' if repo else '–'} |")
    for e, mp in kq["entity"]:
        md.append(f"| `{t}.{p}` | {LOP[e].bang} | w | sửa entity `{e}.{mp}()` (UPDATE lúc commit) | – |")

md += ["\n## Cache\n", "| Cache | Lưu ở | Nạp bởi | Xóa bởi |", "|---|---|---|---|"]
for c, mt in MO_TA_CACHE.items():
    nap = ", ".join(f"`{t}.{p}`" for (t, p) in PT if cache_cua(t, p) == c) or "–"
    xoa = ", ".join(sorted({f"`{t}.{p}`" for (t, p), kq in PT.items() if c in kq["cache_xoa"]})) or "–"
    md.append(f"| {c} | {mt} | {nap} | {xoa} |")

md += ["\n## Dữ liệu giữ trong RAM (ngoài cache)\n", "| Trường | Lớp | Kiểu | Dùng bởi |", "|---|---|---|---|"]
for t, L in sorted(LOP.items()):
    for ten_r, (kieu_r, tinh, ln) in L.ram.items():
        dung = ", ".join(sorted({f"`{p}`" for (tt, p), kq in PT.items() if tt == t and (t, ten_r) in kq["ram"]}))
        md.append(f"| `{ten_r}` | [{t}.java:{ln}](../../src/main/java/vn/edu/hust/bluemoon/{L.goi}/{t}.java#L{ln}) | "
                  f"{kieu_r}{' static' if tinh else ''} | {dung or '–'} |")

md += ["\n## Hàm không còn đường gọi\n",
       "Không có controller, filter, AOP hay bộ khởi động nào gọi tới (dò tĩnh, có thể sót lời gọi qua reflection).\n",
       "| Lớp | Hàm |", "|---|---|"]
theo_lop = defaultdict(list)
for t, p in KHONG_TOI:
    theo_lop[t].append(p)
for t, ps in sorted(theo_lop.items()):
    tong = len([p for p in LOP[t].methods if not LOP[t].methods[p]["abstract"]])
    md.append(f"| `{LOP[t].goi}/{t}` ({len(ps)}/{tong}) | {', '.join(f'`{p}`' for p in sorted(ps))} |")

md.append("\n## Chi tiết từng package\n")
for g in cac_goi:
    md.append(f"### {g}\n\n![{g}](so-do/code/{g}.png)\n")
md[md.index("## Sơ đồ\n"):md.index("## Sơ đồ\n")] = ["![Tổng quan](so-do/code/00_tong_quan.png)\n",
                                                        "![Luồng request](so-do/code/01_luong_request.png)\n"]
MD.write_text("\n".join(md) + "\n", encoding="utf-8")
print("Package:", cac_goi)
print("Hàm không có đường gọi:", len(KHONG_TOI))
print("Đã ghi", MD.relative_to(GOC))
