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
import entity.ThongKeTiepNhanVien;

public class BaoCaoTiepNhanVienDAO {
	private static final LocalDate NGAY_TOI_DA_SQL = LocalDate.of(9999, 12, 31);

	public ThongKeTiepNhanVien layThongKe(String maNhanVien, LocalDate tuNgay, LocalDate denNgay)
			throws SQLException {
		long tongPhieuTiepNhan = 0;
		long tongXeTiepNhan = 0;
		long tongKhachTiepNhan = 0;
		List<Timestamp> thamSoNgay = taoThamSoNgay(tuNgay, denNgay);
		String sqlThongKe = "SELECT COUNT_BIG(*) AS soPhieu, COUNT_BIG(DISTINCT bienSoXe) AS soXe, "
				+ "COUNT_BIG(DISTINCT maKH) AS soKhach FROM PhieuTiepNhan "
				+ "WHERE maNVLapPhieu = ? AND ngayTiepNhan >= ?"
				+ (denNgay.equals(NGAY_TOI_DA_SQL) ? "" : " AND ngayTiepNhan < ?");

		try (PreparedStatement stmt = getConnection().prepareStatement(sqlThongKe)) {
			stmt.setString(1, maNhanVien);
			ganThamSoNgay(stmt, 2, thamSoNgay);
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					throw new SQLException("Không thể tải số liệu báo cáo tiếp nhận.");
				}
				tongPhieuTiepNhan = rs.getLong("soPhieu");
				tongXeTiepNhan = rs.getLong("soXe");
				tongKhachTiepNhan = rs.getLong("soKhach");
			}
		}

		String sqlTheoNgay = "SELECT CAST(ngayTiepNhan AS DATE) AS ngay, COUNT_BIG(*) AS soPhieu "
				+ "FROM PhieuTiepNhan WHERE maNVLapPhieu = ? AND ngayTiepNhan >= ?"
				+ (denNgay.equals(NGAY_TOI_DA_SQL) ? "" : " AND ngayTiepNhan < ?")
				+ " GROUP BY CAST(ngayTiepNhan AS DATE) ORDER BY CAST(ngayTiepNhan AS DATE)";
		List<ThongKeTiepNhanVien.PhieuTiepNhanTheoNgay> phieuTheoNgay = new ArrayList<>();
		try (PreparedStatement stmt = getConnection().prepareStatement(sqlTheoNgay)) {
			stmt.setString(1, maNhanVien);
			ganThamSoNgay(stmt, 2, thamSoNgay);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					java.sql.Date ngay = rs.getDate("ngay");
					if (ngay != null) {
						phieuTheoNgay.add(new ThongKeTiepNhanVien.PhieuTiepNhanTheoNgay(
								ngay.toLocalDate(), rs.getLong("soPhieu")));
					}
				}
			}
		}

		return new ThongKeTiepNhanVien(tongPhieuTiepNhan, tongXeTiepNhan, tongKhachTiepNhan, phieuTheoNgay);
	}

	private static List<Timestamp> taoThamSoNgay(LocalDate tuNgay, LocalDate denNgay) {
		List<Timestamp> thamSoNgay = new ArrayList<>(2);
		thamSoNgay.add(Timestamp.valueOf(tuNgay.atStartOfDay()));
		if (!denNgay.equals(NGAY_TOI_DA_SQL)) {
			thamSoNgay.add(Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()));
		}
		return thamSoNgay;
	}

	private static void ganThamSoNgay(PreparedStatement stmt, int viTriBatDau, List<Timestamp> thamSoNgay)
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
