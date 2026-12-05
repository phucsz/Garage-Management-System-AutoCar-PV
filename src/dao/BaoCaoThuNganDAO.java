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
import entity.ThongKeThuNgan;

public class BaoCaoThuNganDAO {
	private static final LocalDate NGAY_TOI_DA_SQL = LocalDate.of(9999, 12, 31);

	public ThongKeThuNgan layThongKe(String maThuNgan, LocalDate tuNgay, LocalDate denNgay)
			throws SQLException {
		double tongDoanhThu = tinhTongDoanhThu(maThuNgan, tuNgay, denNgay);
		long tongHoaDonDaThanhToan = demHoaDonDaThanhToan(maThuNgan, tuNgay, denNgay);
		List<ThongKeThuNgan.DoanhThuTheoNgay> doanhThuTheoNgay =
				layDoanhThuTheoNgay(maThuNgan, tuNgay, denNgay);
		return new ThongKeThuNgan(tongDoanhThu, tongHoaDonDaThanhToan, doanhThuTheoNgay);
	}

	public ThongKeThuNgan layThongKeTrangChu(String maThuNgan, LocalDate homNay)
			throws SQLException {
		double tongDoanhThu = tinhTongDoanhThu(maThuNgan, homNay, homNay);
		long tongHoaDonDaThanhToan = demHoaDonDaThanhToan(maThuNgan, homNay, homNay);
		// Hóa đơn chưa thanh toán chưa được gán cho một thu ngân cụ thể.
		long tongHoaDonChoThanhToan = demHoaDonChoThanhToan(homNay);
		return new ThongKeThuNgan(tongDoanhThu, tongHoaDonDaThanhToan,
				List.of(), tongHoaDonChoThanhToan);
	}

	private double tinhTongDoanhThu(String maThuNgan, LocalDate tuNgay, LocalDate denNgay)
			throws SQLException {
		StringBuilder sql = taoTruyVanDoanhThu("SELECT COALESCE(SUM(CASE "
				+ "WHEN tong.truocThue + tong.tienThue - giam.soTienGiam > 0 "
				+ "THEN tong.truocThue + tong.tienThue - giam.soTienGiam ELSE 0 END), 0) AS tongDoanhThu ");
		List<Timestamp> thamSoNgay = themDieuKienNgay(sql, "hd.ngayThanhToan", tuNgay, denNgay);
		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			stmt.setString(1, maThuNgan);
			ganThamSoNgay(stmt, thamSoNgay, 2);
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					throw new SQLException("Không thể tính tổng doanh thu của thu ngân.");
				}
				return rs.getDouble("tongDoanhThu");
			}
		}
	}

	private long demHoaDonDaThanhToan(String maThuNgan, LocalDate tuNgay, LocalDate denNgay)
			throws SQLException {
		StringBuilder sql = new StringBuilder("SELECT COUNT_BIG(*) AS soLuong FROM HoaDon "
				+ "WHERE trangThai = N'Đã thanh toán' AND ngayThanhToan IS NOT NULL AND maNVThuNgan = ?");
		List<Timestamp> thamSoNgay = themDieuKienNgay(sql, "ngayThanhToan", tuNgay, denNgay);
		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			stmt.setString(1, maThuNgan);
			ganThamSoNgay(stmt, thamSoNgay, 2);
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					throw new SQLException("Không thể đếm hóa đơn đã thanh toán của thu ngân.");
				}
				return rs.getLong("soLuong");
			}
		}
	}

	private long demHoaDonChoThanhToan(LocalDate homNay) throws SQLException {
		StringBuilder sql = new StringBuilder("SELECT COUNT_BIG(*) AS soLuong FROM HoaDon "
				+ "WHERE trangThai = N'Chưa thanh toán'");
		List<Timestamp> thamSoNgay = themDieuKienNgay(sql, "ngayLap", homNay, homNay);
		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			ganThamSoNgay(stmt, thamSoNgay, 1);
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					throw new SQLException("Không thể đếm hóa đơn đang chờ thanh toán hôm nay.");
				}
				return rs.getLong("soLuong");
			}
		}
	}

	private List<ThongKeThuNgan.DoanhThuTheoNgay> layDoanhThuTheoNgay(
			String maThuNgan, LocalDate tuNgay, LocalDate denNgay) throws SQLException {
		StringBuilder sql = taoTruyVanDoanhThu("SELECT CAST(hd.ngayThanhToan AS DATE) AS ngay, "
				+ "SUM(CASE WHEN tong.truocThue + tong.tienThue - giam.soTienGiam > 0 "
				+ "THEN tong.truocThue + tong.tienThue - giam.soTienGiam ELSE 0 END) AS doanhThu ");
		List<Timestamp> thamSoNgay = themDieuKienNgay(sql, "hd.ngayThanhToan", tuNgay, denNgay);
		sql.append(" GROUP BY CAST(hd.ngayThanhToan AS DATE) ORDER BY CAST(hd.ngayThanhToan AS DATE)");

		List<ThongKeThuNgan.DoanhThuTheoNgay> ds = new ArrayList<>();
		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			stmt.setString(1, maThuNgan);
			ganThamSoNgay(stmt, thamSoNgay, 2);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					java.sql.Date ngay = rs.getDate("ngay");
					if (ngay != null) {
						ds.add(new ThongKeThuNgan.DoanhThuTheoNgay(
								ngay.toLocalDate(), rs.getDouble("doanhThu")));
					}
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
				+ "WHERE hd.trangThai = N'Đã thanh toán' AND hd.ngayThanhToan IS NOT NULL "
				+ "AND hd.maNVThuNgan = ?");
	}

	private static List<Timestamp> themDieuKienNgay(StringBuilder sql, String cotNgay, LocalDate tuNgay,
			LocalDate denNgay) {
		List<Timestamp> thamSoNgay = new ArrayList<>(2);
		sql.append(" AND ").append(cotNgay).append(" >= ?");
		thamSoNgay.add(Timestamp.valueOf(tuNgay.atStartOfDay()));
		if (!NGAY_TOI_DA_SQL.equals(denNgay)) {
			sql.append(" AND ").append(cotNgay).append(" < ?");
			thamSoNgay.add(Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()));
		}
		return thamSoNgay;
	}

	private static void ganThamSoNgay(PreparedStatement stmt, List<Timestamp> thamSoNgay, int viTriBatDau)
			throws SQLException {
		for (int i = 0; i < thamSoNgay.size(); i++) {
			stmt.setTimestamp(viTriBatDau + i, thamSoNgay.get(i));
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
