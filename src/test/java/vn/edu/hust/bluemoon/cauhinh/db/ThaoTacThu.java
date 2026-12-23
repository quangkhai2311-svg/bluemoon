package vn.edu.hust.bluemoon.cauhinh.db;

/** Cho test gọi thẳng DbGateway như đang ở trong một hàm service có @YeuCauQuyen. */
public final class ThaoTacThu {

    private ThaoTacThu() {
    }

    public static void chay(Runnable viec) {
        try (var t = ThuTuKhoa.batDau()) {
            viec.run();
        }
    }
}
