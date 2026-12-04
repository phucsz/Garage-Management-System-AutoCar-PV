package business;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import dao.HoaDonDAO;
import entity.HoaDon;

public class DanhSachHoaDonBUS {
	private final HoaDonDAO hoaDonDAO = new HoaDonDAO();

	public List<HoaDon> timHoaDon(String maHoaDon, String khachHang, String bienSo, LocalDate ngayLap,
			LocalDate ngayThanhToan, String trangThai) throws SQLException {
		if (trangThai != null && !("Chưa thanh toán".equals(trangThai) || "Đã thanh toán".equals(trangThai))) {
			throw new IllegalArgumentException("Trạng thái hóa đơn không hợp lệ.");
		}
		return hoaDonDAO.timKiem(maHoaDon, khachHang, bienSo, ngayLap, ngayThanhToan, trangThai);
	}
}
