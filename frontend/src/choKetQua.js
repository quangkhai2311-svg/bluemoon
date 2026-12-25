import { useCallback, useRef, useState } from 'react';
import { apiFetch } from './api.js';

// Chỉ bỏ mã khi nhận đúng chứng từ của yêu cầu, kể cả sau khi tải lại trang.
function dungPhieu(path, body, kq) {
  if (typeof kq?.ghiTrung !== 'boolean') return false;
  const nop = path === '/api/nop-tien';
  const p = nop ? kq.lanNop : kq.dongGop;
  if (!Number.isSafeInteger(p?.id) || p.id <= 0) return false;
  const tien = Number(String(body.soTien).replace(/[.,\sđĐ]/g, ''));
  if (!Number.isSafeInteger(tien) || tien <= 0 || p.soTien !== tien) return false;
  return nop ? p.khoanPhaiThuId === body.khoanPhaiThuId
    : path === '/api/dong-gop' && p.dotId === body.dotId && p.hoId === body.hoId;
}

/**
 * Gửi giao dịch tiền mà không sợ mất kết quả giữa đường. Mỗi lần gửi được ghi lại trước (kèm mã phiên) và chỉ xóa khi máy
 * chủ đã trả lời rõ là lưu hay không. Còn sót lại nghĩa là chưa biết: gửi lại đúng nguyên lần đó thì máy chủ không ghi trùng,
 * dù trang đã tải lại, đã đổi hộ hay đã đóng trình duyệt.
 */
export function useGuiChacChan(nguoiDung) {
  const khoa = `bluemoon_cho_ket_qua:${nguoiDung || ''}`;
  const [cho, setCho] = useState(() => doc(khoa));

  const trongRam = useRef(null); // chỉ có khi trình duyệt không cho lưu: bản này mới là bản đủ

  const doi = useCallback((maPhien, muc) => {
    const moi = (trongRam.current || doc(khoa)).filter(m => m.body.maPhien !== maPhien);
    if (muc) moi.push(muc);
    try {
      if (moi.length) localStorage.setItem(khoa, JSON.stringify(moi));
      else localStorage.removeItem(khoa);
      trongRam.current = null;
    } catch {
      trongRam.current = moi;
      // trình duyệt không cho lưu: vẫn nhớ được tới khi tải lại trang
    }
    setCho(moi);
  }, [khoa]);

  const gui = useCallback(async (path, body, moTa) => {
    doi(body.maPhien, { path, body, moTa });
    try {
      const kq = await apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
      if (!dungPhieu(path, body, kq)) throw new Error('Chưa nhận được phiếu khớp với lần gửi.');
      doi(body.maPhien, null);
      return kq;
    } catch (e) {
      const tuChoi = e.status >= 400 && e.status < 500 && e.status !== 401 && e.status !== 408 && e.status !== 429;
      if (tuChoi) doi(body.maPhien, null); // máy chủ đã từ chối rõ ràng
      throw e;
    }
  }, [doi]);

  return { cho, gui, boQua: maPhien => doi(maPhien, null) };
}

function doc(khoa) {
  try {
    const ds = JSON.parse(localStorage.getItem(khoa));
    return Array.isArray(ds) ? ds.filter(m => m?.path && m.body?.maPhien) : [];
  } catch {
    return [];
  }
}
