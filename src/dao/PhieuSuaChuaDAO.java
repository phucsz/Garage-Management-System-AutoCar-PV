package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

import connectDB.ConnectDB;
import entity.ChiTietDichVu;
import entity.ChiTietPhuTung;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.Xe;

public class PhieuSuaChuaDAO {
	private static final DateTimeFormatter FMT_MA = DateTimeFormatter.ofPattern("ddMMyyyy");

	private Connection getConnection() throws SQLException {
		Connection con = ConnectDB.getConnection();
		if (con == null || con.isClosed()) {
			ConnectDB.getInstance().connect();
			con = ConnectDB.getConnection();
		}
		return con;
	}

	public PhieuTiepNhan getThongTinPhieuTiepNhanChoLap(String maPTN, String maNV) throws SQLException {
		String sql = "SELECT p.maPTN, p.ngayTiepNhan, p.yeuCauKhachHang, p.soKmDaDi, p.trangThai, "
				+ "p.maNVLapPhieu, p.maNVKyThuatPhuTrach, p.ngayPhanCong, p.bienSoXe, p.maKH, "
				+ "kh.hoTenKH, kh.sdt, nv.hoTenNV AS tenNVKyThuat, "
				+ "x.hangXe, x.loaiXe "
				+ "FROM PhieuTiepNhan p "
				+ "INNER JOIN KhachHang kh ON kh.maKH = p.maKH "
				+ "INNER JOIN Xe x ON x.bienSoXe = p.bienSoXe "
				+ "INNER JOIN NhanVien nv ON nv.maNV = p.maNVKyThuatPhuTrach "
				+ "WHERE p.maPTN = ? AND p.maNVKyThuatPhuTrach = ? AND p.trangThai = ? "
				+ "AND NOT EXISTS (SELECT 1 FROM PhieuSuaChua psc WHERE psc.maPTN = p.maPTN)";
		try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
			stmt.setString(1, maPTN);
			stmt.setString(2, maNV);
			stmt.setNString(3, "Đã phân công");
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					return null;
				}
				KhachHang khachHang = new KhachHang(rs.getString("maKH"));
				khachHang.setHoTenKH(rs.getString("hoTenKH"));
				khachHang.setSdt(rs.getString("sdt"));
				Xe xe = new Xe(rs.getString("bienSoXe"));
				xe.setHangXe(rs.getString("hangXe"));
				xe.setLoaiXe(rs.getString("loaiXe"));
				NhanVien kyThuatVien = new NhanVien(rs.getString("maNVKyThuatPhuTrach"));
				kyThuatVien.setHoTenNV(rs.getString("tenNVKyThuat"));
				java.sql.Timestamp ngayPhanCong = rs.getTimestamp("ngayPhanCong");
				return new PhieuTiepNhan(rs.getString("maPTN"),
						rs.getTimestamp("ngayTiepNhan").toLocalDateTime(),
						rs.getString("yeuCauKhachHang"), rs.getDouble("soKmDaDi"), rs.getString("trangThai"),
						new NhanVien(rs.getString("maNVLapPhieu")), kyThuatVien,
						ngayPhanCong == null ? null : ngayPhanCong.toLocalDateTime(), xe, khachHang,
						new ArrayList<>());
			}
		}
	}

	public int getSoThuTuLonNhatTrongNgay(LocalDate ngay) throws SQLException {
		String prefix = "PSC" + ngay.format(FMT_MA);
		int max = 0;
		try (PreparedStatement stmt = getConnection().prepareStatement(
				"SELECT maPSC FROM PhieuSuaChua WHERE maPSC LIKE ?")) {
			stmt.setString(1, prefix + "%");
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					String maPSC = rs.getString("maPSC");
					if (maPSC != null && maPSC.startsWith(prefix)) {
						String suffix = maPSC.substring(prefix.length());
						if (suffix.matches("\\d+")) {
							try {
								max = Math.max(max, Integer.parseInt(suffix));
							} catch (NumberFormatException e) {
								throw new SQLException("Mã phiếu sửa chữa vượt quá giới hạn số thứ tự hỗ trợ: "
										+ maPSC, e);
							}
						}
					}
				}
			}
		}
		return max;
	}

	public boolean lapPhieuSuaChua(PhieuSuaChua phieu) throws SQLException {
		Connection con = getConnection();
		boolean autoCommit = con.getAutoCommit();
		try {
			con.setAutoCommit(false);
			String maPTN = phieu.getPhieuTiepNhan().getMaPTN();
			String maNV = phieu.getNhanVienPhuTrach().getMaNV();
			try (PreparedStatement stmt = con.prepareStatement(
					"SELECT 1 FROM PhieuTiepNhan WITH (UPDLOCK, HOLDLOCK) "
							+ "WHERE maPTN = ? AND maNVKyThuatPhuTrach = ? AND trangThai = ? "
							+ "AND NOT EXISTS (SELECT 1 FROM PhieuSuaChua WHERE maPTN = ?)")) {
				stmt.setString(1, maPTN);
				stmt.setString(2, maNV);
				stmt.setNString(3, "Đã phân công");
				stmt.setString(4, maPTN);
				try (ResultSet rs = stmt.executeQuery()) {
					if (!rs.next()) {
						throw new SQLException("Phiếu tiếp nhận không còn chờ lập hoặc không được giao cho kỹ thuật viên này.");
					}
				}
			}

			String prefix = "PSC" + LocalDate.now().format(FMT_MA);
			int max = 0;
			try (PreparedStatement stmt = con.prepareStatement(
					"SELECT maPSC FROM PhieuSuaChua WITH (UPDLOCK, HOLDLOCK) WHERE maPSC LIKE ?")) {
				stmt.setString(1, prefix + "%");
				try (ResultSet rs = stmt.executeQuery()) {
					while (rs.next()) {
						String existing = rs.getString("maPSC");
						if (existing == null || !existing.startsWith(prefix)) {
							continue;
						}
						String suffix = existing.substring(prefix.length());
						if (suffix.matches("\\d+")) {
							try {
								max = Math.max(max, Integer.parseInt(suffix));
							} catch (NumberFormatException e) {
								throw new SQLException("Mã phiếu sửa chữa vượt quá giới hạn số thứ tự hỗ trợ: "
										+ existing, e);
							}
						}
					}
				}
			}
			String maPSCExpected = prefix + String.format(Locale.ROOT, "%03d", max + 1);
			if (!maPSCExpected.equals(phieu.getMaPSC())) {
				throw new SQLException("Mã phiếu sửa chữa vừa thay đổi. Hãy tải lại màn hình và thử lại.");
			}

			try (PreparedStatement stmt = con.prepareStatement(
					"INSERT INTO PhieuSuaChua (maPSC, trangThai, maPTN, maNVPhuTrach) VALUES (?, ?, ?, ?)")) {
				stmt.setString(1, phieu.getMaPSC());
				stmt.setNString(2, "Đang sửa chữa");
				stmt.setString(3, maPTN);
				stmt.setString(4, maNV);
				if (stmt.executeUpdate() != 1) {
					throw new SQLException("Không thể tạo phiếu sửa chữa.");
				}
			}

			String sqlDichVu = "INSERT INTO ChiTietDichVu "
					+ "(maPSC, maDichVu, soLuong, donGia, thueSuatVAT, trangThai) "
					+ "VALUES (?, ?, ?, ?, ?, ?)";
			try (PreparedStatement stmt = con.prepareStatement(sqlDichVu)) {
				for (ChiTietDichVu ct : phieu.getChiTietDichVu()) {
					stmt.setString(1, phieu.getMaPSC());
					stmt.setString(2, ct.getDichVu().getMaDichVu());
					stmt.setInt(3, ct.getSoLuong());
					stmt.setDouble(4, ct.getDonGia());
					stmt.setDouble(5, ct.getThueSuatVAT());
					stmt.setNString(6, "Chưa thực hiện");
					stmt.addBatch();
				}
				stmt.executeBatch();
			}

			String sqlPhuTung = "INSERT INTO ChiTietPhuTung "
					+ "(maPSC, maPhuTung, soLuongDuKien, donGia, thueSuatVAT, soLuongDaDung, soLuongCapPhat) "
					+ "VALUES (?, ?, ?, ?, ?, 0, 0)";
			try (PreparedStatement stmt = con.prepareStatement(sqlPhuTung)) {
				for (ChiTietPhuTung ct : phieu.getChiTietPhuTung()) {
					stmt.setString(1, phieu.getMaPSC());
					stmt.setString(2, ct.getPhuTung().getMaPhuTung());
					stmt.setInt(3, ct.getSoLuongDuKien());
					stmt.setDouble(4, ct.getDonGia());
					stmt.setDouble(5, ct.getThueSuatVAT());
					stmt.addBatch();
				}
				stmt.executeBatch();
			}

			try (PreparedStatement stmt = con.prepareStatement(
					"UPDATE PhieuTiepNhan SET trangThai = ? "
							+ "WHERE maPTN = ? AND maNVKyThuatPhuTrach = ? AND trangThai = ?")) {
				stmt.setNString(1, "Đã lập phiếu sửa chữa");
				stmt.setString(2, maPTN);
				stmt.setString(3, maNV);
				stmt.setNString(4, "Đã phân công");
				if (stmt.executeUpdate() != 1) {
					throw new SQLException("Không thể cập nhật trạng thái phiếu tiếp nhận.");
				}
			}

			con.commit();
			return true;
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

	public String getMaPSCDangPhuTrach(String maNV) throws SQLException {
		if (maNV == null || maNV.trim().isEmpty()) {
			return null;
		}
		String sql = "SELECT TOP 1 maPSC FROM PhieuSuaChua "
				+ "WHERE maNVPhuTrach = ? AND trangThai = ? ORDER BY ngayLapPhieu DESC, maPSC DESC";
		try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
			stmt.setString(1, maNV.trim());
			stmt.setNString(2, "Đang sửa chữa");
			try (ResultSet rs = stmt.executeQuery()) {
				return rs.next() ? rs.getString("maPSC") : null;
			}
		}
	}

	public PhieuSuaChua getThongTinCongViec(String maPSC, String maNV) throws SQLException {
		String sql = "SELECT psc.maPSC, psc.ngayLapPhieu, psc.trangThai AS trangThaiPSC, "
				+ "ptn.maPTN, ptn.ngayTiepNhan, ptn.yeuCauKhachHang, ptn.soKmDaDi, "
				+ "ptn.trangThai AS trangThaiPTN, ptn.maNVLapPhieu, ptn.maNVKyThuatPhuTrach, "
				+ "ptn.ngayPhanCong, ptn.bienSoXe, ptn.maKH, kh.hoTenKH, kh.sdt, xe.hangXe, xe.loaiXe "
				+ "FROM PhieuSuaChua psc "
				+ "INNER JOIN PhieuTiepNhan ptn ON ptn.maPTN = psc.maPTN "
				+ "INNER JOIN KhachHang kh ON kh.maKH = ptn.maKH "
				+ "INNER JOIN Xe xe ON xe.bienSoXe = ptn.bienSoXe "
				+ "WHERE psc.maPSC = ? AND psc.maNVPhuTrach = ? AND psc.trangThai = ?";
		try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
			stmt.setString(1, maPSC);
			stmt.setString(2, maNV);
			stmt.setNString(3, "Đang sửa chữa");
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					return null;
				}
				KhachHang kh = new KhachHang(rs.getString("maKH"));
				kh.setHoTenKH(rs.getString("hoTenKH"));
				kh.setSdt(rs.getString("sdt"));
				Xe xe = new Xe(rs.getString("bienSoXe"));
				xe.setHangXe(rs.getString("hangXe"));
				xe.setLoaiXe(rs.getString("loaiXe"));
				java.sql.Timestamp ngayPhanCong = rs.getTimestamp("ngayPhanCong");
				PhieuTiepNhan ptn = new PhieuTiepNhan(rs.getString("maPTN"),
						rs.getTimestamp("ngayTiepNhan").toLocalDateTime(),
						rs.getString("yeuCauKhachHang"), rs.getDouble("soKmDaDi"),
						rs.getString("trangThaiPTN"),
						new NhanVien(rs.getString("maNVLapPhieu")),
						new NhanVien(rs.getString("maNVKyThuatPhuTrach")),
						ngayPhanCong == null ? null : ngayPhanCong.toLocalDateTime(), xe, kh, new ArrayList<>());
				return new PhieuSuaChua(rs.getString("maPSC"),
						rs.getTimestamp("ngayLapPhieu").toLocalDateTime(), rs.getString("trangThaiPSC"),
						ptn, new NhanVien(maNV), null, null);
			}
		}
	}

	public void kiemTraDangSua(Connection con, String maPSC, String maNV) throws SQLException {
		if (maPSC == null || maPSC.trim().isEmpty() || maNV == null || maNV.trim().isEmpty()) {
			throw new SQLException("Thiếu mã phiếu sửa chữa hoặc kỹ thuật viên phụ trách.");
		}
		String sql = "SELECT 1 FROM PhieuSuaChua WITH (UPDLOCK, HOLDLOCK) "
				+ "WHERE maPSC = ? AND maNVPhuTrach = ? AND trangThai = ?";
		try (PreparedStatement stmt = con.prepareStatement(sql)) {
			stmt.setString(1, maPSC);
			stmt.setString(2, maNV);
			stmt.setNString(3, "Đang sửa chữa");
			try (ResultSet rs = stmt.executeQuery()) {
				if (!rs.next()) {
					throw new SQLException("Không tìm thấy phiếu đang sửa chữa được giao cho kỹ thuật viên này.");
				}
			}
		}
	}

	public void hoanThanh(Connection con, String maPSC, String maNV) throws SQLException {
		try (PreparedStatement stmt = con.prepareStatement(
				"UPDATE PhieuSuaChua SET trangThai = ? WHERE maPSC = ? AND maNVPhuTrach = ? AND trangThai = ?")) {
			stmt.setNString(1, "Hoàn thành");
			stmt.setString(2, maPSC);
			stmt.setString(3, maNV);
			stmt.setNString(4, "Đang sửa chữa");
			if (stmt.executeUpdate() != 1) {
				throw new SQLException("Phiếu sửa chữa không còn ở trạng thái đang sửa chữa.");
			}
		}
	}

	public ArrayList<PhieuSuaChua> getPhieuSuaChuaTrongTuan(String maNV, String tuKhoa, LocalDate tuNgay,
			LocalDate denNgay) throws SQLException {
		ArrayList<PhieuSuaChua> ds = new ArrayList<>();
		if (maNV == null || maNV.trim().isEmpty()) {
			return ds;
		}

		StringBuilder sql = new StringBuilder("SELECT psc.maPSC, psc.ngayLapPhieu, psc.trangThai AS trangThaiPSC, "
				+ "ptn.maPTN, ptn.ngayTiepNhan, ptn.yeuCauKhachHang, ptn.soKmDaDi, "
				+ "ptn.trangThai AS trangThaiPTN, ptn.maNVKyThuatPhuTrach, ptn.ngayPhanCong, "
				+ "x.bienSoXe, x.hangXe, x.loaiXe "
				+ "FROM PhieuSuaChua psc "
				+ "INNER JOIN PhieuTiepNhan ptn ON ptn.maPTN = psc.maPTN "
				+ "INNER JOIN Xe x ON x.bienSoXe = ptn.bienSoXe "
				+ "WHERE psc.maNVPhuTrach = ? "
				+ "AND psc.trangThai IN (?, ?) "
				+ "AND psc.ngayLapPhieu >= ? AND psc.ngayLapPhieu < ?");
		String tuKhoaChuanHoa = tuKhoa == null ? "" : tuKhoa.trim();
		if (!tuKhoaChuanHoa.isEmpty()) {
			sql.append(" AND (psc.maPSC LIKE ? OR x.bienSoXe LIKE ?)");
		}
		sql.append(" ORDER BY psc.ngayLapPhieu, psc.maPSC");

		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			int viTri = 1;
			stmt.setString(viTri++, maNV.trim());
			stmt.setNString(viTri++, "Đang sửa chữa");
			stmt.setNString(viTri++, "Hoàn thành");
			stmt.setTimestamp(viTri++, java.sql.Timestamp.valueOf(tuNgay.atStartOfDay()));
			stmt.setTimestamp(viTri++, java.sql.Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()));
			if (!tuKhoaChuanHoa.isEmpty()) {
				String tuKhoaLike = "%" + tuKhoaChuanHoa + "%";
				stmt.setString(viTri++, tuKhoaLike);
				stmt.setString(viTri, tuKhoaLike);
			}

			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					Xe xe = new Xe(rs.getString("bienSoXe"));
					xe.setHangXe(rs.getString("hangXe"));
					xe.setLoaiXe(rs.getString("loaiXe"));

					PhieuTiepNhan ptn = new PhieuTiepNhan(rs.getString("maPTN"));
					ptn.setNgayTiepNhan(rs.getTimestamp("ngayTiepNhan").toLocalDateTime());
					ptn.setYeuCauKhachHang(rs.getString("yeuCauKhachHang"));
					ptn.setSoKmDaDi(rs.getDouble("soKmDaDi"));
					ptn.setTrangThai(rs.getString("trangThaiPTN"));
					ptn.setKyThuatVienPhuTrach(new NhanVien(rs.getString("maNVKyThuatPhuTrach")));
					java.sql.Timestamp ngayPhanCong = rs.getTimestamp("ngayPhanCong");
					if (ngayPhanCong != null) {
						ptn.setNgayPhanCong(ngayPhanCong.toLocalDateTime());
					}
					ptn.setXe(xe);

					ds.add(new PhieuSuaChua(rs.getString("maPSC"),
							rs.getTimestamp("ngayLapPhieu").toLocalDateTime(), rs.getString("trangThaiPSC"),
							ptn, new NhanVien(maNV.trim()), null, null));
				}
			}
		}
		return ds;
	}

	public ArrayList<PhieuTiepNhan> getPhieuTiepNhanChoLapPhieuTrongTuan(String maNV, String tuKhoa,
			LocalDate tuNgay, LocalDate denNgay) throws SQLException {
		ArrayList<PhieuTiepNhan> ds = new ArrayList<>();
		if (maNV == null || maNV.trim().isEmpty()) {
			return ds;
		}

		StringBuilder sql = new StringBuilder("SELECT p.maPTN, p.ngayTiepNhan, p.yeuCauKhachHang, p.soKmDaDi, "
				+ "p.trangThai, p.maNVKyThuatPhuTrach, p.ngayPhanCong, "
				+ "x.bienSoXe, x.hangXe, x.loaiXe "
				+ "FROM PhieuTiepNhan p "
				+ "INNER JOIN Xe x ON x.bienSoXe = p.bienSoXe "
				+ "WHERE p.maNVKyThuatPhuTrach = ? "
				+ "AND p.trangThai = ? "
				+ "AND p.ngayPhanCong >= ? AND p.ngayPhanCong < ? "
				+ "AND NOT EXISTS (SELECT 1 FROM PhieuSuaChua psc WHERE psc.maPTN = p.maPTN)");
		String tuKhoaChuanHoa = tuKhoa == null ? "" : tuKhoa.trim();
		if (!tuKhoaChuanHoa.isEmpty()) {
			sql.append(" AND (p.maPTN LIKE ? OR x.bienSoXe LIKE ?)");
		}
		sql.append(" ORDER BY p.ngayPhanCong, p.maPTN");

		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			int viTri = 1;
			stmt.setString(viTri++, maNV.trim());
			stmt.setNString(viTri++, "Đã phân công");
			stmt.setTimestamp(viTri++, java.sql.Timestamp.valueOf(tuNgay.atStartOfDay()));
			stmt.setTimestamp(viTri++, java.sql.Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()));
			if (!tuKhoaChuanHoa.isEmpty()) {
				String tuKhoaLike = "%" + tuKhoaChuanHoa + "%";
				stmt.setString(viTri++, tuKhoaLike);
				stmt.setString(viTri, tuKhoaLike);
			}

			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					Xe xe = new Xe(rs.getString("bienSoXe"));
					xe.setHangXe(rs.getString("hangXe"));
					xe.setLoaiXe(rs.getString("loaiXe"));

					PhieuTiepNhan ptn = new PhieuTiepNhan(rs.getString("maPTN"));
					ptn.setNgayTiepNhan(rs.getTimestamp("ngayTiepNhan").toLocalDateTime());
					ptn.setYeuCauKhachHang(rs.getString("yeuCauKhachHang"));
					ptn.setSoKmDaDi(rs.getDouble("soKmDaDi"));
					ptn.setTrangThai(rs.getString("trangThai"));
					ptn.setKyThuatVienPhuTrach(new NhanVien(rs.getString("maNVKyThuatPhuTrach")));
					java.sql.Timestamp ngayPhanCong = rs.getTimestamp("ngayPhanCong");
					if (ngayPhanCong != null) {
						ptn.setNgayPhanCong(ngayPhanCong.toLocalDateTime());
					}
					ptn.setXe(xe);
					ds.add(ptn);
				}
			}
		}
		return ds;
	}
}
