package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import entity.ChiTietYeuCauXuatKho;
import entity.LoPhuTung;
import entity.PhieuYeuCauXuatKho;
import entity.PhuTung;

public class ChiTietYeuCauXuatKhoDAO {
	public void them(Connection con, String maYCXK, List<ChiTietYeuCauXuatKho> chiTiet)
			throws SQLException {
		if (con == null || maYCXK == null || maYCXK.trim().isEmpty()
				|| chiTiet == null || chiTiet.isEmpty()) {
			throw new SQLException("Danh sách phụ tùng yêu cầu xuất kho không hợp lệ.");
		}

		String sql = "INSERT INTO ChiTietYeuCauXuatKho (maYCXK, maPhuTung, soLuongYeuCau) VALUES (?, ?, ?)";
		try (PreparedStatement stmt = con.prepareStatement(sql)) {
			for (ChiTietYeuCauXuatKho dong : chiTiet) {
				PhuTung phuTung = dong == null ? null : dong.getLoPhuTung();
				if (phuTung == null || phuTung.getMaPhuTung() == null
						|| phuTung.getMaPhuTung().trim().isEmpty() || dong.getSoLuongYeuCau() <= 0) {
					throw new SQLException("Thông tin chi tiết yêu cầu xuất kho không hợp lệ.");
				}
				stmt.setString(1, maYCXK);
				stmt.setString(2, phuTung.getMaPhuTung());
				stmt.setInt(3, dong.getSoLuongYeuCau());
				if (stmt.executeUpdate() != 1) {
					throw new SQLException("Không thể lưu chi tiết phụ tùng " + phuTung.getMaPhuTung() + ".");
				}
			}
		}
	}

	public List<ChiTietYeuCauXuatKho> layChiTiet(Connection con, String maYCXK)
			throws SQLException {
		String sql = "SELECT yc.maPhuTung, yc.soLuongYeuCau, pt.tenPhuTung, pt.donViTinh, "
				+ "lo.maLo, lo.ngaySanXuat, lo.hanSuDung, lo.donGiaNhap, lo.soLuongNhap, lo.soLuongTon "
				+ "FROM ChiTietYeuCauXuatKho yc "
				+ "INNER JOIN PhuTung pt ON pt.maPhuTung = yc.maPhuTung "
				+ "LEFT JOIN LoPhuTung lo ON lo.maPhuTung = pt.maPhuTung AND lo.soLuongTon > 0 "
				+ "AND (lo.hanSuDung IS NULL OR lo.hanSuDung >= CAST(GETDATE() AS DATE)) "
				+ "WHERE yc.maYCXK = ? "
				+ "ORDER BY yc.maPhuTung, CASE WHEN lo.hanSuDung IS NULL THEN 1 ELSE 0 END, "
				+ "lo.hanSuDung, lo.soLuongTon, lo.maLo";
		Map<String, ChiTietYeuCauXuatKho> theoPhuTung = new LinkedHashMap<>();
		PhieuYeuCauXuatKho yeuCau = new PhieuYeuCauXuatKho(maYCXK);
		try (PreparedStatement stmt = con.prepareStatement(sql)) {
			stmt.setString(1, maYCXK);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					String maPhuTung = rs.getString("maPhuTung");
					ChiTietYeuCauXuatKho dong = theoPhuTung.get(maPhuTung);
					if (dong == null) {
						PhuTung phuTung = new PhuTung();
						phuTung.setMaPhuTung(maPhuTung);
						phuTung.setTenPhuTung(rs.getString("tenPhuTung"));
						phuTung.setDonViTinh(rs.getString("donViTinh"));
						phuTung.setLoPhuTung(new ArrayList<>());
						dong = new ChiTietYeuCauXuatKho(yeuCau, phuTung, rs.getInt("soLuongYeuCau"));
						theoPhuTung.put(maPhuTung, dong);
					}

					String maLo = rs.getString("maLo");
					if (maLo != null) {
						PhuTung phuTung = dong.getLoPhuTung();
						LoPhuTung lo = new LoPhuTung(maLo, docNgay(rs.getDate("ngaySanXuat")),
								docNgay(rs.getDate("hanSuDung")), rs.getDouble("donGiaNhap"),
								rs.getInt("soLuongNhap"), rs.getInt("soLuongTon"), phuTung, null);
						phuTung.getLoPhuTung().add(lo);
					}
				}
			}
		}
		return new ArrayList<>(theoPhuTung.values());
	}

	public void capPhatTheoLo(Connection con, String maYCXK, String maPSC) throws SQLException {
		List<DongYeuCau> ds = layDongYeuCau(con, maYCXK);
		if (ds.isEmpty()) {
			throw new SQLException("Phiếu yêu cầu này chưa có phụ tùng chi tiết.");
		}
		for (DongYeuCau dong : ds) {
			capPhatPhuTung(con, maPSC, dong.maPhuTung, dong.soLuongYeuCau);
		}
	}

	private List<DongYeuCau> layDongYeuCau(Connection con, String maYCXK) throws SQLException {
		List<DongYeuCau> ds = new ArrayList<>();
		String sql = "SELECT maPhuTung, soLuongYeuCau "
				+ "FROM ChiTietYeuCauXuatKho WITH (UPDLOCK, HOLDLOCK) WHERE maYCXK = ?";
		try (PreparedStatement stmt = con.prepareStatement(sql)) {
			stmt.setString(1, maYCXK);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					int soLuong = rs.getInt("soLuongYeuCau");
					if (soLuong <= 0) {
						throw new SQLException("Số lượng yêu cầu không hợp lệ.");
					}
					ds.add(new DongYeuCau(rs.getString("maPhuTung"), soLuong));
				}
			}
		}
		return ds;
	}

	private void capPhatPhuTung(Connection con, String maPSC, String maPhuTung, int soLuongYeuCau)
			throws SQLException {
		List<LoTon> loTon = new ArrayList<>();
		long tongTon = 0;
		String sqlLo = "SELECT maLo, soLuongTon FROM LoPhuTung WITH (UPDLOCK, HOLDLOCK) "
				+ "WHERE maPhuTung = ? AND soLuongTon > 0 "
				+ "AND (hanSuDung IS NULL OR hanSuDung >= CAST(GETDATE() AS DATE)) "
				+ "ORDER BY CASE WHEN hanSuDung IS NULL THEN 1 ELSE 0 END, "
				+ "hanSuDung, soLuongTon, maLo";
		try (PreparedStatement stmt = con.prepareStatement(sqlLo)) {
			stmt.setString(1, maPhuTung);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					LoTon lo = new LoTon(rs.getString("maLo"), rs.getInt("soLuongTon"));
					loTon.add(lo);
					tongTon += lo.soLuongTon;
				}
			}
		}

		if (tongTon < soLuongYeuCau) {
			throw new SQLException("Tồn kho phụ tùng " + maPhuTung + " không đủ theo đánh giá hiện tại "
					+ "(cần " + soLuongYeuCau + ", hiện có " + tongTon + ").");
		}

		int conCanCap = soLuongYeuCau;
		for (LoTon lo : loTon) {
			int soLuongTru = Math.min(conCanCap, lo.soLuongTon);
			if (soLuongTru == 0) {
				continue;
			}
			String sqlTru = "UPDATE LoPhuTung SET soLuongTon = soLuongTon - ? "
					+ "WHERE maLo = ? AND soLuongTon >= ? "
					+ "AND (hanSuDung IS NULL OR hanSuDung >= CAST(GETDATE() AS DATE))";
			try (PreparedStatement stmt = con.prepareStatement(sqlTru)) {
				stmt.setInt(1, soLuongTru);
				stmt.setString(2, lo.maLo);
				stmt.setInt(3, soLuongTru);
				if (stmt.executeUpdate() != 1) {
					throw new SQLException("Tồn kho lô " + lo.maLo + " đã thay đổi. Hãy tải lại yêu cầu.");
				}
			}
			conCanCap -= soLuongTru;
			if (conCanCap == 0) {
				break;
			}
		}
		if (conCanCap > 0) {
			throw new SQLException("Không đủ tồn kho phụ tùng " + maPhuTung + " để cấp phát.");
		}

		String sqlCapPhat = "UPDATE ChiTietPhuTung "
				+ "SET soLuongCapPhat = soLuongCapPhat + ? "
				+ "WHERE maPSC = ? AND maPhuTung = ? AND soLuongDuKien - soLuongCapPhat >= ?";
		try (PreparedStatement stmt = con.prepareStatement(sqlCapPhat)) {
			stmt.setInt(1, soLuongYeuCau);
			stmt.setString(2, maPSC);
			stmt.setString(3, maPhuTung);
			stmt.setInt(4, soLuongYeuCau);
			if (stmt.executeUpdate() != 1) {
				throw new SQLException("Số lượng phụ tùng " + maPhuTung
						+ " trong phiếu sửa chữa đã thay đổi. Hãy tải lại yêu cầu.");
			}
		}
	}

	private static LocalDate docNgay(Date date) {
		return date == null ? null : date.toLocalDate();
	}

	private static final class DongYeuCau {
		final String maPhuTung;
		final int soLuongYeuCau;

		DongYeuCau(String maPhuTung, int soLuongYeuCau) {
			this.maPhuTung = maPhuTung;
			this.soLuongYeuCau = soLuongYeuCau;
		}
	}

	private static final class LoTon {
		final String maLo;
		final int soLuongTon;

		LoTon(String maLo, int soLuongTon) {
			this.maLo = maLo;
			this.soLuongTon = soLuongTon;
		}
	}
}
