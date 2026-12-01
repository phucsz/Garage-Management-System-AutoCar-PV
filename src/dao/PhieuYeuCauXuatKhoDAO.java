package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import entity.ChiTietPhuTung;
import entity.ChiTietYeuCau;
import entity.LoPhuTung;
import entity.NhanVien;
import entity.PhieuSuaChua;
import entity.PhieuYeuCauXuatKho;

public class PhieuYeuCauXuatKhoDAO {
	private static final class PhanBoLo {
		final String maLo;
		final int soLuong;

		PhanBoLo(String maLo, int soLuong) {
			this.maLo = maLo;
			this.soLuong = soLuong;
		}
	}

	public void lap(Connection con, String maPSC, String maNV, List<ChiTietPhuTung> phuTung)
			throws SQLException {
		List<PhanBoLo> phanBo = new ArrayList<>();
		for (ChiTietPhuTung ct : phuTung) {
			String maPhuTung = ct.getPhuTung().getMaPhuTung();
			int dangChoDuyet = soLuongDangChoDuyet(con, maPSC, maPhuTung);
			int canCap = ct.getSoLuong() - ct.getSoLuongCapPhat() - dangChoDuyet;
			if (canCap <= 0) {
				continue;
			}

			String sqlLo = "SELECT lo.maLo, lo.soLuongTon - ISNULL(( "
					+ "SELECT SUM(ctyc.soLuongYeuCau) FROM ChiTietYeuCauXuatKho ctyc "
					+ "INNER JOIN PhieuYeuCauXuatKho yc ON yc.maYCXK = ctyc.maYCXK "
					+ "WHERE ctyc.maLo = lo.maLo AND yc.trangThai = ?), 0) AS soLuongKhaDung "
					+ "FROM LoPhuTung lo WITH (UPDLOCK, HOLDLOCK) "
					+ "WHERE lo.maPhuTung = ? AND lo.soLuongTon > 0 "
					+ "AND (lo.hanSuDung IS NULL OR lo.hanSuDung >= CAST(GETDATE() AS DATE)) "
					+ "ORDER BY CASE WHEN lo.hanSuDung IS NULL THEN 1 ELSE 0 END, lo.hanSuDung, lo.maLo";
			try (PreparedStatement stmt = con.prepareStatement(sqlLo)) {
				stmt.setNString(1, "Chờ duyệt");
				stmt.setString(2, maPhuTung);
				try (ResultSet rs = stmt.executeQuery()) {
					while (rs.next() && canCap > 0) {
						int khaDung = Math.max(0, rs.getInt("soLuongKhaDung"));
						int lay = Math.min(canCap, khaDung);
						if (lay > 0) {
							phanBo.add(new PhanBoLo(rs.getString("maLo"), lay));
							canCap -= lay;
						}
					}
				}
			}
			if (canCap > 0) {
				throw new SQLException("Tồn kho không đủ phụ tùng " + maPhuTung
						+ " để lập yêu cầu xuất kho.");
			}
		}

		if (phanBo.isEmpty()) {
			throw new SQLException("Số lượng phụ tùng thiếu đã nằm trong yêu cầu xuất kho chờ duyệt.");
		}

		String maYCXK = "YCXK" + UUID.randomUUID().toString().replace("-", "");
		PhieuYeuCauXuatKho yeuCau = new PhieuYeuCauXuatKho(maYCXK);
		yeuCau.setTrangThai("Chờ duyệt");
		yeuCau.setGhiChu("Yêu cầu cấp phụ tùng cho phiếu sửa chữa " + maPSC + ".");
		yeuCau.setNhanVienYeuCau(new NhanVien(maNV));
		yeuCau.setPhieuSuaChua(new PhieuSuaChua(maPSC));

		String sqlYeuCau = "INSERT INTO PhieuYeuCauXuatKho "
				+ "(maYCXK, trangThai, ghiChu, maNVYeuCau, maPSC) VALUES (?, ?, ?, ?, ?)";
		try (PreparedStatement stmt = con.prepareStatement(sqlYeuCau)) {
			stmt.setString(1, yeuCau.getMaYCXK());
			stmt.setNString(2, yeuCau.getTrangThai());
			stmt.setNString(3, yeuCau.getGhiChu());
			stmt.setString(4, yeuCau.getNhanVienYeuCau().getMaNV());
			stmt.setString(5, yeuCau.getPhieuSuaChua().getMaPSC());
			stmt.executeUpdate();
		}

		String sqlChiTiet = "INSERT INTO ChiTietYeuCauXuatKho (maYCXK, maLo, soLuongYeuCau) VALUES (?, ?, ?)";
		try (PreparedStatement stmt = con.prepareStatement(sqlChiTiet)) {
			for (PhanBoLo lo : phanBo) {
				ChiTietYeuCauXuatKho chiTiet = new ChiTietYeuCauXuatKho(yeuCau, new LoPhuTung(lo.maLo), lo.soLuong);
				stmt.setString(1, chiTiet.getPhieuYeuCauXuatKho().getMaYCXK());
				stmt.setString(2, chiTiet.getLoPhuTung().getMaLo());
				stmt.setInt(3, chiTiet.getSoLuongYeuCau());
				stmt.addBatch();
			}
			stmt.executeBatch();
		}
	}

	private int soLuongDangChoDuyet(Connection con, String maPSC, String maPhuTung)
			throws SQLException {
		String sql = "SELECT COALESCE(SUM(ct.soLuongYeuCau), 0) AS soLuongDangCho "
				+ "FROM PhieuYeuCauXuatKho yc "
				+ "INNER JOIN ChiTietYeuCauXuatKho ct ON ct.maYCXK = yc.maYCXK "
				+ "INNER JOIN LoPhuTung lo ON lo.maLo = ct.maLo "
				+ "WHERE yc.maPSC = ? AND yc.trangThai = ? AND lo.maPhuTung = ?";
		try (PreparedStatement stmt = con.prepareStatement(sql)) {
			stmt.setString(1, maPSC);
			stmt.setNString(2, "Chờ duyệt");
			stmt.setString(3, maPhuTung);
			try (ResultSet rs = stmt.executeQuery()) {
				rs.next();
				return rs.getInt("soLuongDangCho");
			}
		}
	}
}
