package vn.edu.hust.bluemoon.cauhinh.db;

/** Loại thao tác CSDL chuẩn hóa (Read / Write / Execute) đi qua DbGateway. */
public enum HanhDongDb {
    R("r"),
    W("w"),
    E("e");

    private final String ma;

    HanhDongDb(String ma) {
        this.ma = ma;
    }

    public String ma() {
        return ma;
    }
}
