import React, { useCallback, useEffect, useRef, useState } from 'react';
import { apiFetch } from './api.js';

const SIZE = 100;

export function useDanhSach(path, liveTick, onError) {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState(null);
  const [end, setEnd] = useState(null);
  const ready = result?.path === path && result?.page === page;
  const list = ready ? result.rows : [];
  const [version, setVersion] = useState(0);
  const reload = useCallback(() => setVersion(v => v + 1), []);

  useEffect(() => {
    if (!path) return;
    const ctrl = new AbortController();
    const sep = path.includes('?') ? '&' : '?';
    apiFetch(`${path}${sep}page=${page}&size=${SIZE}`, { signal: ctrl.signal })
      .then(rows => {
        if (ctrl.signal.aborted) return;
        if (!rows.length && page > 0) {
          setEnd({ path, page: page - 1, liveTick, version });
          setPage(page - 1);
          return;
        }
        setResult({ path, page, rows });
      })
      .catch(e => {
        if (!ctrl.signal.aborted) {
          onError(e.message);
          if (result && result.path === path && result.page !== page) setPage(result.page);
        }
      });
    return () => ctrl.abort();
  }, [path, page, liveTick, version, onError]);

  function changePage(next) {
    setPage(next);
    if (next === page) reload();
  }
  const last = end?.path === path && end.page === page && end.liveTick === liveTick && end.version === version;
  return { list, page, changePage, reload, ready, hasNext: list.length === SIZE && !last };
}

export function PhanTrang({ data, onChange, disabled }) {
  const { page, changePage, hasNext } = data;
  if (!page && !hasNext) return null;
  const go = next => { onChange?.(''); changePage(next); };
  return (
    <div className="actions">
      <button type="button" className="secondary sm" disabled={disabled || !page}
              onClick={() => go(page - 1)}>Trước</button>
      <span>Trang {page + 1}</span>
      <button type="button" className="secondary sm" disabled={disabled || !hasNext}
              onClick={() => go(page + 1)}>Sau</button>
    </div>
  );
}

// Khi Live đến giữa hai lần tải, làm mới đúng trang đang yêu cầu.
// Chỉ thay số trang và dữ liệu cùng nhau sau khi nhận phản hồi hợp lệ.
export function useTrangBaoCao(initialPath, liveTick, field, onError) {
  const [result, setResult] = useState(null);
  const [revision, setRevision] = useState(0);
  const target = useRef({ path: initialPath, page: 0 });
  const load = useCallback((path, page = 0) => {
    if (!path) setResult(null);
    target.current = { path, page };
    setRevision(v => v + 1);
  }, []);

  useEffect(() => {
    const request = target.current;
    const { path, page } = request;
    if (!path) return;
    const ctrl = new AbortController();
    const current = () => !ctrl.signal.aborted && target.current === request;
    const sep = path.includes('?') ? '&' : '?';
    onError('');
    async function read() {
      // Nếu trang cuối biến mất sau khi thu tiền, thử trang ngay trước,
      // rồi về trang đầu nếu danh sách đã giảm nhiều trang cùng lúc.
      const pages = page > 1 ? [page, page - 1, 0] : page === 1 ? [1, 0] : [0];
      for (const index of pages) {
        const data = await apiFetch(`${path}${sep}page=${index}&size=${SIZE}`, { signal: ctrl.signal });
        if (!current()) return;
        const rows = field ? data[field] : data;
        if (index > 0 && !rows.length) continue;
        // Công nợ và kỳ thu có cờ của Slice. Tra cứu vẫn trả mảng.
        const hasNext = field ? data.coTrangSau : rows.length === SIZE && index !== page - 1;
        target.current = { path, page: index };
        setResult({ path, page: index, data, hasNext });
        return;
      }
    }
    read().catch(e => { if (current()) onError(e.message); });
    return () => ctrl.abort();
  }, [revision, liveTick, field, onError]);

  const changePage = next => load(result.path, next);
  return { data: result?.data, page: result?.page ?? 0, hasNext: !!result?.hasNext, load, changePage };
}
