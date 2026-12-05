package business;

import java.sql.SQLException;
import java.time.LocalDate;

import dao.BaoCaoKyThuatVienDAO;
import entity.ThongKeKyThuatVien;

public class BaoCaoKyThuatVienBUS {
	private static final LocalDate NGAY_TOI_THIEU_SQL = LocalDate.of(1753, 1, 1);
	private static final LocalDate NGAY_TOI_DA_SQL = LocalDate.of(9999, 12, 31);

	private final BaoCaoKyThuatVienDAO baoCaoDAO = new BaoCaoKyThuatVienDAO();

	public ThongKeKyThuatVien layThongKe(String maKyThuatVien, LocalDate tuNgay, LocalDate denNgay)
			throws SQLException {
		if (maKyThuatVien == null || maKyThuatVien.trim().isEmpty()) {
			throw new IllegalArgumentException("Không xác định được kỹ thuật viên đang đăng nhập.");
		}
		if (tuNgay == null || denNgay == null) {
			throw new IllegalArgumentException("Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc.");
		}
		if (tuNgay.isAfter(denNgay)) {
			throw new IllegalArgumentException("Ngày bắt đầu không được sau ngày kết thúc.");
		}
		if (tuNgay.isBefore(NGAY_TOI_THIEU_SQL) || denNgay.isBefore(NGAY_TOI_THIEU_SQL)
				|| tuNgay.isAfter(NGAY_TOI_DA_SQL) || denNgay.isAfter(NGAY_TOI_DA_SQL)) {
			throw new IllegalArgumentException("Khoảng ngày báo cáo nằm ngoài phạm vi ngày của cơ sở dữ liệu.");
		}
		return baoCaoDAO.layThongKe(maKyThuatVien.trim(), tuNgay, denNgay);
	}
}
