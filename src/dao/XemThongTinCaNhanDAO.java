package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

import connectDB.ConnectDB;
import entity.ThongTinCaNhan;

public class XemThongTinCaNhanDAO {
	public ThongTinCaNhan layThongTinNhanVien(String maNV) throws SQLException {
		String sql = "SELECT nv.maNV, nv.hoTenNV, nv.ngaySinh, nv.gioiTinh, nv.noiSinh, nv.CCCD, "
				+ "nv.sdt, nv.email, nv.diaChi, nv.trangThai, vt.tenVaiTro "
				+ "FROM NhanVien nv "
				+ "INNER JOIN TaiKhoan tk ON tk.tenDangNhap = nv.maNV "
				+ "LEFT JOIN VaiTro vt ON vt.maVaiTro = tk.maVaiTro "
				+ "WHERE nv.maNV = ?";
		try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
			stmt.setString(1, maNV);
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					return null;
				}
				java.sql.Date ngaySinh = rs.getDate("ngaySinh");
				return new ThongTinCaNhan(
						rs.getString("maNV"),
						rs.getString("hoTenNV"),
						ngaySinh == null ? null : ngaySinh.toLocalDate(),
						rs.getString("gioiTinh"),
						rs.getString("noiSinh"),
						rs.getString("CCCD"),
						rs.getString("sdt"),
						rs.getString("email"),
						rs.getString("diaChi"),
						rs.getString("trangThai"),
						rs.getString("tenVaiTro"));
			}
		}
	}

	public boolean capNhatThongTinLienHe(String maNV, String sdt, String email, String diaChi)
			throws SQLException {
		String sql = "UPDATE NhanVien SET sdt = ?, email = ?, diaChi = ? WHERE maNV = ?";
		try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
			stmt.setString(1, sdt);
			if (email == null || email.isEmpty()) {
				stmt.setNull(2, Types.VARCHAR);
			} else {
				stmt.setString(2, email);
			}
			if (diaChi == null || diaChi.isEmpty()) {
				stmt.setNull(3, Types.NVARCHAR);
			} else {
				stmt.setNString(3, diaChi);
			}
			stmt.setString(4, maNV);
			return stmt.executeUpdate() == 1;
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
