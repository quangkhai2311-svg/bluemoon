import { useRef, useState } from 'react';
import { useMotLan } from './motLan.js';

/**
 * Các thao tác ghi của một trang có nhiều khối cùng nói về một thứ đang chọn: chung câu báo, chung lỗi theo ô, chạy từng việc một.
 * Người dùng đã chọn thứ khác thì trả lời về muộn bị bỏ qua.
 */
export function useThaoTac() {
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [fieldErr, setFieldErr] = useState({});
  const [dangGui, motLan] = useMotLan();
  /** Thứ đang chọn. Chọn thứ khác thì gán một object mới. */
  const dangChon = useRef(null);

  /** Gọi trước khi hỏi máy chủ; hàm nhận được trả về true khi người dùng vẫn đang ở thứ đó. */
  const danhDau = () => {
    const luc = dangChon.current;
    return () => dangChon.current === luc;
  };

  /**
   * @param viec    nhận hàm "còn đang ở đó không" và câu trả lời của `hoi`
   * @param hoi     hỏi lại người dùng trước khi làm; không trả lời thì thôi, câu báo cũ giữ nguyên
   * @param theoO   false khi thao tác không có form, để không đụng tới lỗi đang hiện ở form khác
   * @param lan     dùng bộ chống bấm đúp riêng thay cho bộ chung của trang
   */
  const chay = (viec, { hoi, theoO = true, lan = motLan } = {}) => lan(async () => {
    const traLoi = hoi?.();
    if (hoi && !traLoi) return;
    setMsg('');
    setErr('');
    if (theoO) setFieldErr({});
    const conO = danhDau();
    try {
      await viec(conO, traLoi);
    } catch (e) {
      if (!conO()) return;
      setErr(e.message);
      if (theoO) setFieldErr(e.loi || {});
    }
  });

  return { msg, setMsg, err, setErr, fieldErr, setFieldErr, dangGui, motLan, dangChon, danhDau, chay };
}
