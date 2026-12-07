package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Locale;

import connectDB.ConnectDB;
import entity.HangMucKiemTra;

public class HangMucKiemTraDAO {

	public ArrayList<HangMucKiemTra> timTheoLoai(String loaiHangMuc, String tuKhoa) throws SQLException {
		ArrayList<HangMucKiemTra> ds = new ArrayList<>();
		String sql = "SELECT maHangMuc, tenHangMuc, loaiHangMuc FROM HangMucKiemTra "
				+ "WHERE loaiHangMuc = ? AND LOWER(tenHangMuc) LIKE LOWER(?) ORDER BY tenHangMuc";
		try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
			stmt.setString(1, loaiHangMuc);
			stmt.setString(2, "%" + (tuKhoa == null ? "" : tuKhoa.trim()) + "%");
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					ds.add(new HangMucKiemTra(rs.getString("maHangMuc"), rs.getString("tenHangMuc"),
							rs.getString("loaiHangMuc")));
				}
			}
		}
		return ds;
	}

	public HangMucKiemTra themHangMucKiemTra(String tenHangMuc, String loaiHangMuc) throws SQLException {
		String prefix;
		if ("Nội thất".equals(loaiHangMuc)) {
			prefix = "NT";
		} else if ("Ngoại thất".equals(loaiHangMuc)) {
			prefix = "NG";
		} else {
			throw new SQLException("Loại hạng mục kiểm tra không hợp lệ.");
		}
		Connection con = getConnection();
		boolean autoCommit = con.getAutoCommit();
		try {
			con.setAutoCommit(false);
			try (PreparedStatement stmt = con.prepareStatement(
					"SELECT TOP 1 maHangMuc FROM HangMucKiemTra WITH (UPDLOCK, HOLDLOCK) "
							+ "WHERE loaiHangMuc = ? AND LOWER(LTRIM(RTRIM(tenHangMuc))) = LOWER(?)")) {
				stmt.setNString(1, loaiHangMuc);
				stmt.setNString(2, tenHangMuc);
				try (ResultSet rs = stmt.executeQuery()) {
					if (rs.next()) {
						throw new SQLException("Hạng mục \"" + tenHangMuc
								+ "\" đã tồn tại trong nhóm " + loaiHangMuc + ".");
					}
				}
			}

			int soThuTu = 0;
			try (PreparedStatement stmt = con.prepareStatement(
					"SELECT maHangMuc FROM HangMucKiemTra WITH (UPDLOCK, HOLDLOCK) WHERE maHangMuc LIKE ?")) {
				stmt.setString(1, prefix + "%");
				try (ResultSet rs = stmt.executeQuery()) {
					while (rs.next()) {
						String ma = rs.getString("maHangMuc");
						if (ma != null && ma.matches(prefix + "\\d+")) {
							try {
								soThuTu = Math.max(soThuTu, Integer.parseInt(ma.substring(prefix.length())));
							} catch (NumberFormatException e) {
								throw new SQLException("Mã hạng mục vượt quá giới hạn số thứ tự hỗ trợ: " + ma, e);
							}
						}
					}
				}
			}
			if (soThuTu == Integer.MAX_VALUE) {
				throw new SQLException("Đã hết số thứ tự mã hạng mục.");
			}
			String maHangMuc = prefix + String.format(Locale.ROOT, "%03d", soThuTu + 1);
			try (PreparedStatement stmt = con.prepareStatement(
					"INSERT INTO HangMucKiemTra (maHangMuc, tenHangMuc, loaiHangMuc) VALUES (?, ?, ?)")) {
				stmt.setString(1, maHangMuc);
				stmt.setNString(2, tenHangMuc);
				stmt.setNString(3, loaiHangMuc);
				if (stmt.executeUpdate() != 1) {
					throw new SQLException("Không thể thêm hạng mục kiểm tra.");
				}
			}
			con.commit();
			return new HangMucKiemTra(maHangMuc, tenHangMuc, loaiHangMuc);
		} catch (SQLException | RuntimeException e) {
			try {
				con.rollback();
			} catch (SQLException rollbackError) {
				e.addSuppressed(rollbackError);
			}
			throw e;
		} finally {
			con.setAutoCommit(autoCommit);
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
