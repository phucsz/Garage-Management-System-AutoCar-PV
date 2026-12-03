package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import entity.NhanVien;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.PhieuYeuCauXuatKho;
import entity.Xe;

public class PhieuYeuCauXuatKhoDAO {
	private static final DateTimeFormatter NGAY_TAO_MA = DateTimeFormatter.ofPattern("ddMMyyyy");

	public String getMaYCXKMoi(Connection con) throws SQLException {
		if (con == null) {
			throw new SQLException("Chưa có kết nối cơ sở dữ liệu.");
		}
		String prefix = "YCXK" + LocalDate.now().format(NGAY_TAO_MA);
		int soThuTuLonNhat = 0;
		try (PreparedStatement stmt = con.prepareStatement(
				"SELECT maYCXK FROM PhieuYeuCauXuatKho WITH (UPDLOCK, HOLDLOCK) WHERE maYCXK LIKE ?")) {
			stmt.setString(1, prefix + "%");
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					String maYCXK = rs.getString("maYCXK");
					if (maYCXK == null || maYCXK.length() != prefix.length() + 3
							|| !maYCXK.startsWith(prefix)) {
						continue;
					}
					String soThuTu = maYCXK.substring(prefix.length());
					if (soThuTu.matches("\\d{3}")) {
						soThuTuLonNhat = Math.max(soThuTuLonNhat, Integer.parseInt(soThuTu));
					}
				}
			}
		}
		if (soThuTuLonNhat >= 999) {
			throw new SQLException("Đã hết số thứ tự yêu cầu xuất kho trong ngày.");
		}
		return prefix + String.format(Locale.ROOT, "%03d", soThuTuLonNhat + 1);
	}

	public void them(Connection con, String maYCXK, String maPSC, String maNV, String ghiChu)
			throws SQLException {
		String sql = "INSERT INTO PhieuYeuCauXuatKho "
				+ "(maYCXK, trangThai, ghiChu, maNVYeuCau, maNVDuyet, maPSC, ngayDuyet) "
				+ "VALUES (?, N'Chờ duyệt', ?, ?, NULL, ?, NULL)";
		try (PreparedStatement stmt = con.prepareStatement(sql)) {
			stmt.setString(1, maYCXK);
			stmt.setNString(2, ghiChu);
			stmt.setString(3, maNV);
			stmt.setString(4, maPSC);
			if (stmt.executeUpdate() != 1) {
				throw new SQLException("Không thể tạo phiếu yêu cầu xuất kho.");
			}
		}
	}

	public List<PhieuYeuCauXuatKho> timYeuCau(Connection con, String tuKhoa, String kyThuat,
			LocalDate ngay, String trangThai) throws SQLException {
		StringBuilder sql = new StringBuilder("SELECT yc.maYCXK, yc.maPSC, ptn.bienSoXe, "
				+ "yc.maNVYeuCau, nvYeuCau.hoTenNV AS tenNVYeuCau, yc.ngayYeuCau, yc.trangThai, yc.ghiChu, "
				+ "yc.maNVDuyet, nvDuyet.hoTenNV AS tenNVDuyet, yc.ngayDuyet "
				+ "FROM PhieuYeuCauXuatKho yc "
				+ "INNER JOIN PhieuSuaChua psc ON psc.maPSC = yc.maPSC "
				+ "INNER JOIN PhieuTiepNhan ptn ON ptn.maPTN = psc.maPTN "
				+ "INNER JOIN NhanVien nvYeuCau ON nvYeuCau.maNV = yc.maNVYeuCau "
				+ "LEFT JOIN NhanVien nvDuyet ON nvDuyet.maNV = yc.maNVDuyet "
				+ "WHERE yc.trangThai = ?");
		if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
			sql.append(" AND (yc.maYCXK LIKE ? OR yc.maPSC LIKE ?)");
		}
		if (kyThuat != null && !kyThuat.trim().isEmpty()) {
			sql.append(" AND (nvYeuCau.hoTenNV LIKE ? OR nvYeuCau.maNV LIKE ?)");
		}
		if (ngay != null) {
			sql.append(" AND CAST(yc.ngayYeuCau AS DATE) = ?");
		}
		sql.append(" ORDER BY yc.ngayYeuCau DESC, yc.maYCXK");

		List<PhieuYeuCauXuatKho> ds = new ArrayList<>();
		try (PreparedStatement stmt = con.prepareStatement(sql.toString())) {
			int index = 1;
			stmt.setNString(index++, trangThai);
			if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
				String like = "%" + tuKhoa.trim() + "%";
				stmt.setString(index++, like);
				stmt.setString(index++, like);
			}
			if (kyThuat != null && !kyThuat.trim().isEmpty()) {
				String like = "%" + kyThuat.trim() + "%";
				stmt.setString(index++, like);
				stmt.setString(index++, like);
			}
			if (ngay != null) {
				stmt.setDate(index, Date.valueOf(ngay));
			}
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					String maPSC = rs.getString("maPSC");
					PhieuSuaChua psc = new PhieuSuaChua(maPSC);
					PhieuTiepNhan ptn = new PhieuTiepNhan();
					ptn.setXe(new Xe(rs.getString("bienSoXe")));
					psc.setPhieuTiepNhan(ptn);

					NhanVien nvYeuCau = new NhanVien();
					nvYeuCau.setMaNV(rs.getString("maNVYeuCau"));
					nvYeuCau.setHoTenNV(rs.getString("tenNVYeuCau"));

					NhanVien nvDuyet = null;
					String maNVDuyet = rs.getString("maNVDuyet");
					if (maNVDuyet != null) {
						nvDuyet = new NhanVien();
						nvDuyet.setMaNV(maNVDuyet);
						nvDuyet.setHoTenNV(rs.getString("tenNVDuyet"));
					}

					PhieuYeuCauXuatKho yc = new PhieuYeuCauXuatKho(rs.getString("maYCXK"));
					yc.setPhieuSuaChua(psc);
					yc.setNhanVienYeuCau(nvYeuCau);
					yc.setNhanVienDuyet(nvDuyet);
					yc.setNgayYeuCau(docNgayGio(rs.getTimestamp("ngayYeuCau")));
					yc.setNgayDuyet(docNgayGio(rs.getTimestamp("ngayDuyet")));
					yc.setTrangThai(rs.getString("trangThai"));
					yc.setGhiChu(rs.getString("ghiChu"));
					ds.add(yc);
				}
			}
		}
		return ds;
	}

	public String getMaPSCChoDuyet(Connection con, String maYCXK) throws SQLException {
		String sql = "SELECT maPSC, trangThai FROM PhieuYeuCauXuatKho WITH (UPDLOCK, HOLDLOCK) "
				+ "WHERE maYCXK = ?";
		try (PreparedStatement stmt = con.prepareStatement(sql)) {
			stmt.setString(1, maYCXK);
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					throw new SQLException("Không tìm thấy phiếu yêu cầu xuất kho " + maYCXK + ".");
				}
				if (!"Chờ duyệt".equals(rs.getString("trangThai"))) {
					throw new SQLException("Phiếu yêu cầu này không còn ở trạng thái Chờ duyệt.");
				}
				return rs.getString("maPSC");
			}
		}
	}

	public void duyet(Connection con, String maYCXK, String maNVDuyet) throws SQLException {
		String sql = "UPDATE PhieuYeuCauXuatKho "
				+ "SET trangThai = N'Đã duyệt', ngayDuyet = GETDATE(), maNVDuyet = ? "
				+ "WHERE maYCXK = ? AND trangThai = N'Chờ duyệt'";
		try (PreparedStatement stmt = con.prepareStatement(sql)) {
			stmt.setString(1, maNVDuyet);
			stmt.setString(2, maYCXK);
			if (stmt.executeUpdate() != 1) {
				throw new SQLException("Phiếu yêu cầu đã được duyệt hoặc không còn tồn tại.");
			}
		}
	}

	private static LocalDateTime docNgayGio(Timestamp timestamp) {
		return timestamp == null ? null : timestamp.toLocalDateTime();
	}
}
