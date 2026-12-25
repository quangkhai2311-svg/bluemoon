package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.Collection;
import java.util.List;
import org.springframework.dao.PessimisticLockingFailureException;

/** Dữ liệu mà thao tác dựa vào đã bị người khác đổi trước khi kịp ghi. Rollback rồi chạy lại là đúng. */
class XungDotException extends PessimisticLockingFailureException {

    private final List<String> bang;

    XungDotException(String moTa, Collection<String> bang) {
        super(moTa);
        this.bang = List.copyOf(bang);
    }

    List<String> bang() {
        return bang;
    }
}
