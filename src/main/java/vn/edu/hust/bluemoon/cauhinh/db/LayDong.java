package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.hibernate.Hibernate;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.CoPhienBan;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Phần ruột của {@link DbGateway#lay}: gom yêu cầu theo bảng, thêm dòng cha, rồi khóa lần lượt theo {@link ThuTuKhoa}.
 * Không xét quyền: DbGateway đã xét trước khi gọi. Từng câu khóa nằm ở {@link KhoaDong}.
 */
@Component
class LayDong {

    /** Mọi máy phải qua CHUAN_BI trước khi chuyển giữa CASCADE và CHA, kể cả lúc hạ phiên bản. */
    enum KhoaKy { CASCADE, CHUAN_BI, CHA }

    private final KhoaKy khoaKy;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher events;
    private final ThuTuKhoa thuTuKhoa;
    private final DanhBaTruyVan danhBa;
    private final ChayCauHoi chayCauHoi;
    private final KhoaDong khoaDong;

    LayDong(EntityManager entityManager, ApplicationEventPublisher events, ThuTuKhoa thuTuKhoa, DanhBaTruyVan danhBa,
            ChayCauHoi chayCauHoi, KhoaDong khoaDong, @Value("${bluemoon.db.khoa-ky:CASCADE}") KhoaKy khoaKy) {
        this.entityManager = entityManager;
        this.events = events;
        this.thuTuKhoa = thuTuKhoa;
        this.danhBa = danhBa;
        this.chayCauHoi = chayCauHoi;
        this.khoaDong = khoaDong;
        this.khoaKy = khoaKy;
    }

    /** Khóa ghi dòng cha là đủ chặn mọi người ghi dòng con, khỏi khóa cả nhóm con. */
    boolean khoaChaLaDu() {
        return khoaKy == KhoaKy.CHA;
    }

    DaLay lay(CanDong<?>... cacYeuCau) {
        KiemTraCuoi cuoi = KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
        int moc = cuoi == null ? 0 : cuoi.batDauLay();
        var nhom = new TreeMap<Class<? extends ThucThe>, Nhom>(thuTuKhoa);
        for (CanDong<?> c : cacYeuCau) {
            Nhom n = nhom.computeIfAbsent(c.loai(), k -> new Nhom());
            if (c.tinhSau() == null) c.ids().forEach(id -> n.them(id, c.ghi()));
            else n.tinhSau.add(c);
        }
        boolean giuCha = khoaKy != KhoaKy.CASCADE || khoaDong.dungSnapshotGiaoDich() || ThuTuKhoa.khoaBoSung();
        // Đi từ bảng cuối ngược lên: cha vừa thêm luôn đứng trước nên sẽ được xét ở vòng sau.
        for (var loai = nhom.lastKey(); loai != null; loai = nhom.lowerKey(loai)) {
            themDongCha(nhom, loai, giuCha);
            khoaSom(nhom, loai);
        }

        DaLay kq = new DaLay();
        nhom.forEach((loai, n) -> khoaMotBang(kq, loai, n, giuCha));
        for (CanDong<?> c : cacYeuCau) if (c.phienBanDangXem() != null) kiemTraPhienBan(kq, c, nhom.get(c.loai()));
        if (cuoi != null) cuoi.layXong(moc);
        ChayLuatAspect.daGiuDong(kq);
        return kq;
    }

    private static void kiemTraPhienBan(DaLay kq, CanDong<?> c, Nhom nhom) {
        for (Long id : c.tinhSau() == null ? c.ids() : nhom.idTheoYeuCau.get(c)) {
            if (kq.mot(c.loai(), id) instanceof CoPhienBan d && !c.phienBanDangXem().equals(d.getPhienBan())) {
                throw new NghiepVuException("chung", "Dữ liệu " + BangEntity.tenGoi(c.loai())
                        + " đã được người khác cập nhật, hãy tải lại trang trước khi lưu");
            }
        }
    }

    /** Quan hệ {@link KhoaCung} không đổi được nên ID cha đọc trước khi khóa vẫn đúng. */
    private void themDongCha(TreeMap<Class<? extends ThucThe>, Nhom> nhom, Class<? extends ThucThe> loai, boolean giuCha) {
        // Khi bên chốt vẫn khóa cả nhóm, READ_COMMITTED có thể chỉ khóa con rồi đọc lại cha, nên khỏi đọc trước dòng con để tìm cha.
        var cacCha = thuTuKhoa.khoaCung(loai).stream().filter(cha -> cha.ghi() || giuCha).toList();
        if (cacCha.isEmpty()) return;
        Nhom n = nhom.get(loai);
        for (CanDong<?> c : n.tinhSau) {
            if (c.kieu() != CanDong.Kieu.KHOA_HET) {
                throw new IllegalStateException(loai.getSimpleName() + " có @KhoaCung nên phải biết ID ngay từ đầu để khóa dòng cha trước");
            }
        }
        for (Long id : List.copyOf(n.mucKhoaTheoId.keySet())) {
            if (!n.mucKhoaTheoId.get(id)) continue;
            Object dongCon = entityManager.find(loai, id);
            if (dongCon == null) { // coi như không có, để không khóa con khi chưa khóa cha
                n.mucKhoaTheoId.remove(id);
                continue;
            }
            for (var cha : cacCha) {
                nhom.computeIfAbsent(cha.loai(), k -> new Nhom()).them(khoaDong.idCua(cha.cua(Hibernate.unproxy(dongCon))), cha.ghi());
            }
        }
    }

    /** Dòng cha mà hàm này hay hỏng vì chỉ đọc chứ không giữ, xem {@link KinhNghiem}. */
    private void khoaSom(TreeMap<Class<? extends ThucThe>, Nhom> nhom, Class<? extends ThucThe> loai) {
        KinhNghiem k = ThuTuKhoa.kinhNghiem();
        if (k == null || !k.canKhoaSom() || !ThuTuKhoa.chuaKhoaGi()) return;
        var idCacDong = nhom.get(loai).mucKhoaTheoId.keySet();
        if (idCacDong.size() > KiemTraCuoi.SO_DONG_TOI_DA) return;
        for (Long id : List.copyOf(idCacDong)) khoaSomTu(nhom, k, loai, entityManager.find(loai, id));
    }

    /** Đi hết các đời cha, vì dòng cần giữ có thể là cha của cha (khoản phải thu, kỳ thu, khoản thu). */
    private void khoaSomTu(TreeMap<Class<? extends ThucThe>, Nhom> nhom, KinhNghiem k, Class<? extends ThucThe> loai, Object dongCon) {
        if (dongCon == null) return;
        for (var cha : thuTuKhoa.chaDungTruoc(loai)) {
            Object dongCha = cha.cua(Hibernate.unproxy(dongCon));
            if (dongCha == null) continue;
            if (k.canKhoaSom(cha.loai())) nhom.computeIfAbsent(cha.loai(), x -> new Nhom()).chiGiu(khoaDong.idCua(dongCha));
            khoaSomTu(nhom, k, cha.loai(), dongCha);
        }
    }

    private <T extends ThucThe> void khoaMotBang(DaLay kq, Class<T> loai, Nhom n, boolean giuCha) {
        String bang = BangEntity.tenBang(loai);
        if (n.chiGiu.size() < n.mucKhoaTheoId.size() || !n.tinhSau.isEmpty() || n.mucKhoaTheoId.isEmpty()) kq.themBang(loai);
        boolean khoaHet = false;
        for (CanDong<?> c : n.tinhSau) {
            // Các bảng đứng trước đã khóa xong, nên danh sách đọc lúc này là danh sách cuối cùng.
            var cachTraLoi = danhBa.cua(c.tinhSau());
            if (!cachTraLoi.bang().equals(loai)) throw new IllegalStateException(c.tinhSau() + " không hỏi về bảng " + bang);
            if (c.kieu() == CanDong.Kieu.KHOA_HET && c.phienBanDangXem() != null) {
                throw new IllegalArgumentException("khoaHet không nạp dòng để so phiên bản");
            }
            @SuppressWarnings("unchecked")
            List<Long> ids = (List<Long>) PhamViDb.trong(bang + ":" + HanhDongDb.R.ma(), () -> chayCauHoi.chay(cachTraLoi, c.tinhSau()));
            n.idTheoYeuCau.put(c, ids);
            ids.forEach(id -> n.them(id, c.ghi()));
            khoaHet |= c.kieu() == CanDong.Kieu.KHOA_HET;
        }
        thuTuKhoa.xinKhoa(bang, n.mucKhoaTheoId);
        if (khoaHet) {
            khoaDong.khoaCaNhom(bang, List.copyOf(n.mucKhoaTheoId.keySet()));
            return;
        }
        n.mucKhoaTheoId.forEach((id, ghi) -> khoaDong.timVaKhoa(loai, id, ghi ? LockModeType.PESSIMISTIC_WRITE : LockModeType.PESSIMISTIC_READ)
                .ifPresent(dongDuLieu -> {
                    if (ghi && !giuCha) {
                        // Bên đổi dòng cha cũng phải khóa dòng này, nên từ đây tới lúc commit cha không đổi nữa.
                        for (var cha : thuTuKhoa.khoaCung(loai)) if (!cha.ghi()) khoaDong.docLai(cha.loai(), cha.cua(Hibernate.unproxy(dongDuLieu)));
                    }
                    if (n.chiGiu.contains(id)) return;
                    kq.them(loai, id, dongDuLieu, ghi);
                    if (!ghi) return;
                    napKem(loai, dongDuLieu);
                    events.publishEvent(new DbGateway.DaGhi(loai, dongDuLieu, true));
                }));
    }

    /** Dòng lấy để sửa có sẵn các quan hệ mà findById khai nạp kèm, vì nơi hiển thị đọc chúng sau khi giao dịch đã đóng. */
    private void napKem(Class<? extends ThucThe> loai, Object dongDuLieu) {
        for (String duongDan : danhBa.napKemCua(loai)) {
            Object hienTai = dongDuLieu;
            for (String truong : duongDan.split("\\.")) {
                hienTai = PropertyAccessorFactory.forDirectFieldAccess(Hibernate.unproxy(hienTai)).getPropertyValue(truong);
                if (hienTai == null) break;
                Hibernate.initialize(hienTai);
            }
        }
    }

    private static final class Nhom {
        /** ID tăng dần; true là khóa ghi. */
        final TreeMap<Long, Boolean> mucKhoaTheoId = new TreeMap<>();
        final List<CanDong<?>> tinhSau = new ArrayList<>();

        /** Hai yêu cầu cùng bảng có thể cần đối chiếu hai tập ID khác nhau. */
        final Map<CanDong<?>, List<Long>> idTheoYeuCau = new IdentityHashMap<>();

        /** Chỉ khóa cho đúng thứ tự, thao tác không xin nên không trả về. */
        final Set<Long> chiGiu = new HashSet<>();

        void them(Long id, boolean ghi) {
            chiGiu.remove(id);
            mucKhoaTheoId.merge(id, ghi, Boolean::logicalOr);
        }

        void chiGiu(Long id) {
            if (mucKhoaTheoId.putIfAbsent(id, false) == null) chiGiu.add(id);
        }
    }
}
