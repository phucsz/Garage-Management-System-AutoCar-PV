package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import connectDB.ConnectDB;
import entity.ThongKeQuanLy;

public class BaoCaoQuanLyDAO {
	private static final LocalDate NGAY_TOI_DA_SQL = LocalDate.of(9999, 12, 31);

	public ThongKeQuanLy layThongKe(LocalDate tuNgay, LocalDate denNgay) throws SQLException {
		double tongDoanhThu = tinhTongDoanhThu(tuNgay, denNgay);
		long tongPhieuTiepNhan = demTheoNgay("PhieuTiepNhan", "ngayTiepNhan", tuNgay, denNgay);
		long tongPhieuSuaChua = demTheoNgay("PhieuSuaChua", "ngayLapPhieu", tuNgay, denNgay);
		long tongHoaDonDaThanhToan = demHoaDonDaThanhToan(tuNgay, denNgay);
		List<ThongKeQuanLy.DoanhThuTheoNgay> doanhThuTheoNgay = layDoanhThuTheoNgay(tuNgay, denNgay);
		List<ThongKeQuanLy.DichVuSuDung> topDichVu = layTopDichVu(tuNgay, denNgay);
		return new ThongKeQuanLy(tongDoanhThu, tongPhieuTiepNhan, tongPhieuSuaChua,
				tongHoaDonDaThanhToan, doanhThuTheoNgay, topDichVu);
	}

	public ThongKeQuanLy layThongKeTrangChu(LocalDate homNay) throws SQLException {
		if (homNay == null) {
			throw new IllegalArgumentException("Ngày thống kê không được để trống.");
		}

		double doanhThuHomNay = tinhTongDoanhThu(homNay, homNay);
		long congViecChoPhanCong = demSoLuong(
				"SELECT COUNT_BIG(*) AS soLuong FROM PhieuTiepNhan WHERE trangThai = N'Chờ phân công'",
				"Không thể đếm công việc chờ phân công.");
		long yeuCauXuatKhoChoDuyet = demSoLuong(
				"SELECT COUNT_BIG(*) AS soLuong FROM PhieuYeuCauXuatKho WHERE trangThai = N'Chờ duyệt'",
				"Không thể đếm yêu cầu xuất kho chờ duyệt.");
		long phuTungHetHang = demSoLuong(
				"SELECT COUNT_BIG(*) AS soLuong FROM ("
						+ "SELECT pt.maPhuTung FROM PhuTung pt "
						+ "LEFT JOIN LoPhuTung lo ON lo.maPhuTung = pt.maPhuTung "
						+ "GROUP BY pt.maPhuTung "
						+ "HAVING COALESCE(SUM(lo.soLuongTon), 0) <= 0"
						+ ") AS phuTungHetHang",
				"Không thể đếm phụ tùng hết hàng.");

		return new ThongKeQuanLy(doanhThuHomNay, 0, 0, 0, List.of(), List.of(),
				congViecChoPhanCong, yeuCauXuatKhoChoDuyet, phuTungHetHang);
	}

	private double tinhTongDoanhThu(LocalDate tuNgay, LocalDate denNgay) throws SQLException {
		StringBuilder sql = taoTruyVanDoanhThu("SELECT COALESCE(SUM(CASE "
				+ "WHEN tong.truocThue + tong.tienThue - giam.soTienGiam > 0 "
				+ "THEN tong.truocThue + tong.tienThue - giam.soTienGiam ELSE 0 END), 0) AS tongDoanhThu ");
		List<Timestamp> thamSoNgay = themDieuKienNgay(sql, "hd.ngayThanhToan", tuNgay, denNgay);
		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			ganThamSoNgay(stmt, thamSoNgay);
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					throw new SQLException("Không thể tính tổng doanh thu.");
				}
				return rs.getDouble("tongDoanhThu");
			}
		}
	}

	private List<ThongKeQuanLy.DoanhThuTheoNgay> layDoanhThuTheoNgay(LocalDate tuNgay, LocalDate denNgay)
			throws SQLException {
		StringBuilder sql = taoTruyVanDoanhThu("SELECT CAST(hd.ngayThanhToan AS DATE) AS ngay, "
				+ "SUM(CASE WHEN tong.truocThue + tong.tienThue - giam.soTienGiam > 0 "
				+ "THEN tong.truocThue + tong.tienThue - giam.soTienGiam ELSE 0 END) AS doanhThu ");
		List<ThongKeQuanLy.DoanhThuTheoNgay> ds = new ArrayList<>();
		List<Timestamp> thamSoNgay = new ArrayList<>(2);
		themDieuKienNgay(sql, "hd.ngayThanhToan", tuNgay, denNgay, thamSoNgay);
		sql.append(" GROUP BY CAST(hd.ngayThanhToan AS DATE) ORDER BY CAST(hd.ngayThanhToan AS DATE)");
		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			ganThamSoNgay(stmt, thamSoNgay);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					java.sql.Date ngay = rs.getDate("ngay");
					if (ngay != null) {
						ds.add(new ThongKeQuanLy.DoanhThuTheoNgay(ngay.toLocalDate(), rs.getDouble("doanhThu")));
					}
				}
			}
		}
		return ds;
	}

	private List<ThongKeQuanLy.DichVuSuDung> layTopDichVu(LocalDate tuNgay, LocalDate denNgay)
			throws SQLException {
		StringBuilder sql = new StringBuilder("SELECT TOP (5) dv.tenDichVu, SUM(ctdv.soLuong) AS soLuotSuDung "
				+ "FROM HoaDon hd "
				+ "INNER JOIN ChiTietDichVu ctdv ON ctdv.maPSC = hd.maPSC "
				+ "INNER JOIN DichVu dv ON dv.maDichVu = ctdv.maDichVu "
				+ "WHERE hd.trangThai = N'Đã thanh toán' AND hd.ngayThanhToan IS NOT NULL");
		List<Timestamp> thamSoNgay = themDieuKienNgay(sql, "hd.ngayThanhToan", tuNgay, denNgay);
		sql.append(" GROUP BY dv.tenDichVu ORDER BY SUM(ctdv.soLuong) DESC, dv.tenDichVu");

		List<ThongKeQuanLy.DichVuSuDung> ds = new ArrayList<>();
		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			ganThamSoNgay(stmt, thamSoNgay);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					ds.add(new ThongKeQuanLy.DichVuSuDung(rs.getString("tenDichVu"),
							rs.getLong("soLuotSuDung")));
				}
			}
		}
		return ds;
	}

	private StringBuilder taoTruyVanDoanhThu(String select) {
		return new StringBuilder(select
				+ "FROM HoaDon hd "
				+ "LEFT JOIN ChuongTrinhKhuyenMai km ON km.maChuongTrinh = hd.maChuongTrinh "
				+ "OUTER APPLY (SELECT COALESCE(SUM(ctdv.soLuong * ctdv.donGia), 0) AS tienDichVu, "
				+ "COALESCE(SUM(ctdv.soLuong * ctdv.donGia * ctdv.thueSuatVAT / 100.0), 0) AS thueDichVu "
				+ "FROM ChiTietDichVu ctdv WHERE ctdv.maPSC = hd.maPSC) dv "
				+ "OUTER APPLY (SELECT COALESCE(SUM(ctpt.soLuongDaDung * ctpt.donGia), 0) AS tienPhuTung, "
				+ "COALESCE(SUM(ctpt.soLuongDaDung * ctpt.donGia * ctpt.thueSuatVAT / 100.0), 0) AS thuePhuTung "
				+ "FROM ChiTietPhuTung ctpt WHERE ctpt.maPSC = hd.maPSC) pt "
				+ "CROSS APPLY (SELECT dv.tienDichVu + pt.tienPhuTung AS truocThue, "
				+ "dv.thueDichVu + pt.thuePhuTung AS tienThue) tong "
				+ "CROSS APPLY (SELECT CASE "
				+ "WHEN km.maChuongTrinh IS NULL THEN 0 "
				+ "WHEN km.loaiKhuyenMai = N'Phần trăm' "
				+ "THEN tong.truocThue * km.giaTriKhuyenMai / 100.0 "
				+ "WHEN km.giaTriKhuyenMai > tong.truocThue THEN tong.truocThue "
				+ "ELSE km.giaTriKhuyenMai END AS soTienGiam) giam "
				+ "WHERE hd.trangThai = N'Đã thanh toán' AND hd.ngayThanhToan IS NOT NULL");
	}

	private long demTheoNgay(String bang, String cotNgay, LocalDate tuNgay, LocalDate denNgay) throws SQLException {
		StringBuilder sql = new StringBuilder("SELECT COUNT_BIG(*) AS soLuong FROM " + bang + " WHERE 1 = 1");
		List<Timestamp> thamSoNgay = themDieuKienNgay(sql, cotNgay, tuNgay, denNgay);
		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			ganThamSoNgay(stmt, thamSoNgay);
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					throw new SQLException("Không thể đếm dữ liệu " + bang + ".");
				}
				return rs.getLong("soLuong");
			}
		}
	}

	private long demHoaDonDaThanhToan(LocalDate tuNgay, LocalDate denNgay) throws SQLException {
		StringBuilder sql = new StringBuilder("SELECT COUNT_BIG(*) AS soLuong FROM HoaDon "
				+ "WHERE trangThai = N'Đã thanh toán' AND ngayThanhToan IS NOT NULL");
		List<Timestamp> thamSoNgay = themDieuKienNgay(sql, "ngayThanhToan", tuNgay, denNgay);
		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			ganThamSoNgay(stmt, thamSoNgay);
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					throw new SQLException("Không thể đếm hóa đơn đã thanh toán.");
				}
				return rs.getLong("soLuong");
			}
		}
	}

	private long demSoLuong(String sql, String thongBaoLoi) throws SQLException {
		try (PreparedStatement stmt = getConnection().prepareStatement(sql);
				ResultSet rs = stmt.executeQuery()) {
			if (!rs.next()) {
				throw new SQLException(thongBaoLoi);
			}
			return rs.getLong("soLuong");
		}
	}

	private static List<Timestamp> themDieuKienNgay(StringBuilder sql, String cotNgay, LocalDate tuNgay,
			LocalDate denNgay) {
		List<Timestamp> thamSoNgay = new ArrayList<>(2);
		themDieuKienNgay(sql, cotNgay, tuNgay, denNgay, thamSoNgay);
		return thamSoNgay;
	}

	private static void themDieuKienNgay(StringBuilder sql, String cotNgay, LocalDate tuNgay, LocalDate denNgay,
			List<Timestamp> thamSoNgay) {
		if (tuNgay != null) {
			sql.append(" AND ").append(cotNgay).append(" >= ?");
			thamSoNgay.add(Timestamp.valueOf(tuNgay.atStartOfDay()));
		}
		if (denNgay != null && !NGAY_TOI_DA_SQL.equals(denNgay)) {
			sql.append(" AND ").append(cotNgay).append(" < ?");
			thamSoNgay.add(Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()));
		}
	}

	private static void ganThamSoNgay(PreparedStatement stmt, List<Timestamp> thamSoNgay) throws SQLException {
		for (int i = 0; i < thamSoNgay.size(); i++) {
			stmt.setTimestamp(i + 1, thamSoNgay.get(i));
		}
	}

	private Connection getConnection() throws SQLException {
		Connection con = ConnectDB.getConnection();
		if (con == null || con.isClosed()) {
			ConnectDB.getInstance().connect();
			con = ConnectDB.getConnection();
		}
		if (con == null) {
			throw new SQLException("Không thể kết nối cơ sở dữ liệu.");
		}
		return con;
	}
}
