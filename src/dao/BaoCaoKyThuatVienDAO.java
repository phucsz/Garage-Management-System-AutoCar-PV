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
import entity.ThongKeKyThuatVien;

public class BaoCaoKyThuatVienDAO {
	private static final LocalDate NGAY_TOI_DA_SQL = LocalDate.of(9999, 12, 31);

	public ThongKeKyThuatVien layThongKe(String maKyThuatVien, LocalDate tuNgay, LocalDate denNgay)
			throws SQLException {
		List<Timestamp> thamSoNgay = taoThamSoNgay(tuNgay, denNgay);
		String dieuKienPSC = taoDieuKienNgay("psc.ngayLapPhieu", denNgay);
		String dieuKienPTN = taoDieuKienNgay("ptn.ngayPhanCong", denNgay);
		String sqlThongKe = "SELECT COUNT_BIG(*) AS tongCongViec, "
				+ "COUNT_BIG(CASE WHEN trangThai = N'Hoàn thành' THEN 1 END) AS congViecHoanThanh, "
				+ "COUNT_BIG(CASE WHEN trangThai = N'Đang sửa chữa' THEN 1 END) AS congViecDangThucHien, "
				+ "COUNT_BIG(CASE WHEN trangThai = N'Chờ bắt đầu' THEN 1 END) AS congViecChoBatDau "
				+ "FROM ("
				+ "SELECT psc.trangThai AS trangThai FROM PhieuSuaChua psc "
				+ "WHERE psc.maNVPhuTrach = ? AND psc.trangThai IN (N'Đang sửa chữa', N'Hoàn thành') "
				+ "AND psc.ngayLapPhieu >= ?" + dieuKienPSC + " "
				+ "UNION ALL "
				+ "SELECT N'Chờ bắt đầu' AS trangThai FROM PhieuTiepNhan ptn "
				+ "WHERE ptn.maNVKyThuatPhuTrach = ? AND ptn.trangThai = N'Đã phân công' "
				+ "AND ptn.ngayPhanCong >= ?" + dieuKienPTN + " "
				+ "AND NOT EXISTS (SELECT 1 FROM PhieuSuaChua psc WHERE psc.maPTN = ptn.maPTN)"
				+ ") congViec";

		long tongCongViec;
		long congViecHoanThanh;
		long congViecDangThucHien;
		long congViecChoBatDau;
		try (PreparedStatement stmt = getConnection().prepareStatement(sqlThongKe)) {
			int viTri = 1;
			stmt.setString(viTri++, maKyThuatVien);
			viTri = ganThamSoNgay(stmt, viTri, thamSoNgay);
			stmt.setString(viTri++, maKyThuatVien);
			ganThamSoNgay(stmt, viTri, thamSoNgay);
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					throw new SQLException("Không thể tải số liệu báo cáo kỹ thuật viên.");
				}
				tongCongViec = rs.getLong("tongCongViec");
				congViecHoanThanh = rs.getLong("congViecHoanThanh");
				congViecDangThucHien = rs.getLong("congViecDangThucHien");
				congViecChoBatDau = rs.getLong("congViecChoBatDau");
			}
		}

		List<ThongKeKyThuatVien.CongViecHoanThanhTheoNgay> congViecTheoNgay =
				layCongViecHoanThanhTheoNgay(maKyThuatVien, thamSoNgay);
		return new ThongKeKyThuatVien(tongCongViec, congViecHoanThanh, congViecDangThucHien,
				congViecChoBatDau, congViecTheoNgay);
	}

	private List<ThongKeKyThuatVien.CongViecHoanThanhTheoNgay> layCongViecHoanThanhTheoNgay(
			String maKyThuatVien, List<Timestamp> thamSoNgay) throws SQLException {
		String sql = "SELECT CAST(hd.ngayLap AS DATE) AS ngay, COUNT_BIG(*) AS soCongViec "
				+ "FROM HoaDon hd "
				+ "INNER JOIN PhieuSuaChua psc ON psc.maPSC = hd.maPSC "
				+ "WHERE psc.maNVPhuTrach = ? AND psc.trangThai = N'Hoàn thành' "
				+ "AND hd.ngayLap >= ?" + taoDieuKienNgay("hd.ngayLap", thamSoNgay) + " "
				+ "GROUP BY CAST(hd.ngayLap AS DATE) ORDER BY CAST(hd.ngayLap AS DATE)";
		List<ThongKeKyThuatVien.CongViecHoanThanhTheoNgay> ds = new ArrayList<>();
		try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
			stmt.setString(1, maKyThuatVien);
			ganThamSoNgay(stmt, 2, thamSoNgay);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					java.sql.Date ngay = rs.getDate("ngay");
					if (ngay != null) {
						ds.add(new ThongKeKyThuatVien.CongViecHoanThanhTheoNgay(
								ngay.toLocalDate(), rs.getLong("soCongViec")));
					}
				}
			}
		}
		return ds;
	}

	private static String taoDieuKienNgay(String cotNgay, LocalDate denNgay) {
		return denNgay.equals(NGAY_TOI_DA_SQL) ? "" : " AND " + cotNgay + " < ?";
	}

	private static String taoDieuKienNgay(String cotNgay, List<Timestamp> thamSoNgay) {
		return thamSoNgay.size() == 1 ? "" : " AND " + cotNgay + " < ?";
	}

	private static List<Timestamp> taoThamSoNgay(LocalDate tuNgay, LocalDate denNgay) {
		List<Timestamp> thamSoNgay = new ArrayList<>(2);
		thamSoNgay.add(Timestamp.valueOf(tuNgay.atStartOfDay()));
		if (!denNgay.equals(NGAY_TOI_DA_SQL)) {
			thamSoNgay.add(Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()));
		}
		return thamSoNgay;
	}

	private static int ganThamSoNgay(PreparedStatement stmt, int viTri, List<Timestamp> thamSoNgay)
			throws SQLException {
		for (Timestamp ngay : thamSoNgay) {
			stmt.setTimestamp(viTri++, ngay);
		}
		return viTri;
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
