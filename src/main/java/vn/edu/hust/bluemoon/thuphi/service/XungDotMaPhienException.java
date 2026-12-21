package vn.edu.hust.bluemoon.thuphi.service;


public class XungDotMaPhienException extends RuntimeException {
    public XungDotMaPhienException() {
        super("Mã phiên đã dùng cho giao dịch khác. Hãy kiểm tra lịch sử trước khi lập phiếu mới.");
    }
}
