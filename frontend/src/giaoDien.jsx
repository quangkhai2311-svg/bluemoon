import React, { useEffect, useId, useRef, useState } from 'react';
import { Link } from 'react-router-dom';

/** Tên trang (trùng tên trong menu) và hàng việc hay làm nhất. Mọi trang dùng chung để bố cục giống nhau. */
export function DauTrang({ ten, quayLai, children }) {
  useEffect(() => { document.title = `${ten} | BlueMoon`; }, [ten]);
  return (
    <header className="dau-trang">
      {quayLai && <Link className="quay-lai khong-in" to={quayLai.den}>← {quayLai.ten}</Link>}
      <h1>{ten}</h1>
      <div className="thanh-viec khong-in">{children}</div>
    </header>
  );
}

/** Tab. Phần đang ẩn vẫn được giữ, nên chữ gõ dở không mất khi xem tab khác. Mục rỗng (không có quyền) thì bỏ. */
export function Tabs({ ds, nhan }) {
  const goc = useId();
  const hang = useRef(null);
  const [ma, setMa] = useState(null);
  const co = ds.filter(t => t && t.noiDung);
  const dang = co.some(t => t.ma === ma) ? ma : co[0]?.ma;
  const phim = (e) => {
    const huong = { ArrowRight: 1, ArrowLeft: -1 }[e.key];
    if (!huong) return;
    const i = (co.findIndex(t => t.ma === dang) + huong + co.length) % co.length;
    setMa(co[i].ma);
    hang.current.children[i].focus();
  };
  return (
    <>
      {co.length > 1 && (
        <div className="tabs khong-in" role="tablist" aria-label={nhan} ref={hang} onKeyDown={phim}>
          {co.map(t => (
            <button key={t.ma} type="button" role="tab" id={`${goc}-${t.ma}`} aria-controls={`${goc}-${t.ma}-nd`}
                    aria-selected={t.ma === dang} tabIndex={t.ma === dang ? 0 : -1} onClick={() => setMa(t.ma)}>{t.ten}</button>
          ))}
        </div>
      )}
      {co.map(t => (
        <div key={t.ma} id={`${goc}-${t.ma}-nd`} hidden={t.ma !== dang}
             {...(co.length > 1 && { role: 'tabpanel', 'aria-labelledby': `${goc}-${t.ma}` })}>{t.noiDung}</div>
      ))}
    </>
  );
}

/**
 * Khung mở ra do bấm nút ở chỗ khác, có khi ở tận cuối bảng: cuộn tới để người dùng thấy nó đã mở. Khung là form thì con
 * trỏ vào sẵn ô đầu tiên để gõ được ngay.
 */
export function HienRa({ children }) {
  const o = useRef(null);
  useEffect(() => {
    o.current?.scrollIntoView?.({ block: 'nearest' });
    const khung = o.current?.firstElementChild;
    if (khung?.matches('.khung-nhap')) khung.querySelector('input:not([type="checkbox"], [type="radio"]):enabled, select:enabled')?.focus({ preventScroll: true });
  }, []);
  return <div ref={o}>{children}</div>;
}
