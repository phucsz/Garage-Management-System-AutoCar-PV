package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import entity.LoPhuTung;

public class LoPhuTungDAO {
	public boolean insert(Connection con, LoPhuTung lo) throws SQLException {
		String sql = "INSERT INTO LoPhuTung "
				+ "(maLo, ngaySanXuat, hanSuDung, donGiaNhap, soLuongNhap, soLuongTon, maPhuTung, maPNK) "
				+ "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
		try (PreparedStatement stmt = con.prepareStatement(sql)) {
			stmt.setString(1, lo.getMaLo());
			stmt.setDate(2, Date.valueOf(lo.getNgaySanXuat()));
			stmt.setDate(3, Date.valueOf(lo.getHanSuDung()));
			stmt.setDouble(4, lo.getDonGiaNhap());
			stmt.setInt(5, lo.getSoLuongNhap());
			stmt.setInt(6, lo.getSoLuongTon());
			stmt.setString(7, lo.getPhuTung().getMaPhuTung());
			stmt.setString(8, lo.getPhieuNhapKho().getMaPNK());
			return stmt.executeUpdate() == 1;
		}
	}
}
