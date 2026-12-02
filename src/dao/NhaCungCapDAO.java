package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import connectDB.ConnectDB;
import entity.NhaCungCap;

public class NhaCungCapDAO {
	public List<NhaCungCap> getAll() throws SQLException {
		List<NhaCungCap> ds = new ArrayList<>();
		String sql = "SELECT maNCC, tenNCC, diaChi, email, sdt "
				+ "FROM NhaCungCap ORDER BY tenNCC, maNCC";
		try (PreparedStatement stmt = getConnection().prepareStatement(sql);
				ResultSet rs = stmt.executeQuery()) {
			while (rs.next()) {
				ds.add(new NhaCungCap(rs.getString("maNCC"), rs.getString("tenNCC"),
						rs.getString("diaChi"), rs.getString("email"), rs.getString("sdt")));
			}
		}
		return ds;
	}

	public String getMaNCCMoi() throws SQLException {
		int soThuTuLonNhat = 0;
		try (PreparedStatement stmt = getConnection().prepareStatement(
				"SELECT maNCC FROM NhaCungCap WHERE maNCC LIKE 'NCC%'");
				ResultSet rs = stmt.executeQuery()) {
			while (rs.next()) {
				String maNCC = rs.getString("maNCC");
				String hauTo = maNCC == null ? "" : maNCC.substring(Math.min(3, maNCC.length()));
				if (maNCC != null && maNCC.startsWith("NCC") && hauTo.matches("\\d+")) {
					try {
						soThuTuLonNhat = Math.max(soThuTuLonNhat, Integer.parseInt(hauTo));
					} catch (NumberFormatException e) {
						throw new SQLException("Mã nhà cung cấp vượt quá giới hạn số thứ tự hỗ trợ: " + maNCC, e);
					}
				}
			}
		}
		return String.format(Locale.ROOT, "NCC%03d", soThuTuLonNhat + 1);
	}

	public boolean insert(NhaCungCap nhaCungCap) throws SQLException {
		String sql = "INSERT INTO NhaCungCap (maNCC, tenNCC, diaChi, email, sdt) "
				+ "VALUES (?, ?, ?, ?, ?)";
		try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
			stmt.setString(1, nhaCungCap.getMaNCC());
			stmt.setNString(2, nhaCungCap.getTenNCC());
			if (nhaCungCap.getDiaChi() == null || nhaCungCap.getDiaChi().isEmpty()) {
				stmt.setNull(3, java.sql.Types.NVARCHAR);
			} else {
				stmt.setNString(3, nhaCungCap.getDiaChi());
			}
			stmt.setString(4, emptyAsNull(nhaCungCap.getEmail()));
			stmt.setString(5, nhaCungCap.getSdt());
			return stmt.executeUpdate() == 1;
		}
	}

	private String emptyAsNull(String value) {
		return value == null || value.isEmpty() ? null : value;
	}

	private Connection getConnection() throws SQLException {
		Connection con = ConnectDB.getConnection();
		if (con == null || con.isClosed()) {
			ConnectDB.getInstance().connect();
			con = ConnectDB.getConnection();
		}
		return con;
	}
}
