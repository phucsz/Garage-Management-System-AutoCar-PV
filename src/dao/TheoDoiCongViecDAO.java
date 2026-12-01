package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import connectDB.ConnectDB;

public class TheoDoiCongViecDAO {
	public static final class ThongTinCongViec {
		public final String maPSC;
		public final String tenKhach;
		public final String sdtKhach;
		public final String bienSo;

		ThongTinCongViec(String maPSC, String tenKhach, String sdtKhach, String bienSo) {
			this.maPSC = maPSC;
			this.tenKhach = tenKhach;
			this.sdtKhach = sdtKhach;
			this.bienSo = bienSo;
		}
	}

	public static final class DichVuCongViec {
		public final String ma;
		public final String ten;
		public final String ghiChu;
		public final String trangThai;
		public final LocalDateTime capNhat;

		DichVuCongViec(String ma, String ten, String ghiChu, String trangThai, LocalDateTime capNhat) {
			this.ma = ma;
			this.ten = ten;
			this.ghiChu = ghiChu;
			this.trangThai = trangThai;
			this.capNhat = capNhat;
		}
	}

	public static final class PhuTungCongViec {
		public final String ma;
		public final String ten;
		public final String donViTinh;
		public final int duKien;
		public final int daDung;
		public final int capPhat;

		PhuTungCongViec(String ma, String ten, String donViTinh, int duKien, int daDung, int capPhat) {
			this.ma = ma;
			this.ten = ten;
			this.donViTinh = donViTinh;
			this.duKien = duKien;
			this.daDung = daDung;
			this.capPhat = capPhat;
		}
	}

	public static final class PhuTungChon {
		public final String ma;
		public final String ten;
		public final String donViTinh;

		PhuTungChon(String ma, String ten, String donViTinh) {
			this.ma = ma;
			this.ten = ten;
			this.donViTinh = donViTinh;
		}
	}

	public static final class DichVuCapNhat {
		public final String ma;
		public final String ghiChu;
		public final String trangThai;
		public final LocalDateTime capNhat;

		public DichVuCapNhat(String ma, String ghiChu, String trangThai, LocalDateTime capNhat) {
			this.ma = ma;
			this.ghiChu = ghiChu;
			this.trangThai = trangThai;
			this.capNhat = capNhat;
		}
	}

	public static final class PhuTungCapNhat {
		public final String ma;
		public final int duKien;
		public final int daDung;
		public final int capPhat;

		public PhuTungCapNhat(String ma, int duKien, int daDung, int capPhat) {
			this.ma = ma;
			this.duKien = duKien;
			this.daDung = daDung;
			this.capPhat = capPhat;
		}
	}

	private interface TransactionWork<T> {
		T execute(Connection con) throws SQLException;
	}

	private static final class LoDuocChon {
		final String maLo;
		final int soLuong;

		LoDuocChon(String maLo, int soLuong) {
			this.maLo = maLo;
			this.soLuong = soLuong;
		}
	}

	private static final class PhuTungCanCap {
		final String maPhuTung;
		final int soLuong;

		PhuTungCanCap(String maPhuTung, int soLuong) {
			this.maPhuTung = maPhuTung;
			this.soLuong = soLuong;
		}
	}

	public String getMaPSCDangPhuTrach(String maNV) throws SQLException {
		if (maNV == null || maNV.trim().isEmpty()) {
			return null;
		}
		String sql = "SELECT TOP 1 maPSC FROM PhieuSuaChua "
				+ "WHERE maNVPhuTrach = ? AND trangThai = ? ORDER BY ngayLapPhieu DESC, maPSC DESC";
		try (PreparedStatement stmt = connection().prepareStatement(sql)) {
			stmt.setString(1, maNV.trim());
			stmt.setNString(2, "Đang sửa chữa");
			try (ResultSet rs = stmt.executeQuery()) {
				return rs.next() ? rs.getString("maPSC") : null;
			}
		}
	}

	public ThongTinCongViec getThongTinCongViec(String maPSC, String maNV) throws SQLException {
		String sql = "SELECT psc.maPSC, kh.hoTenKH, kh.sdt, xe.bienSoXe "
				+ "FROM PhieuSuaChua psc "
				+ "INNER JOIN PhieuTiepNhan ptn ON ptn.maPTN = psc.maPTN "
				+ "INNER JOIN KhachHang kh ON kh.maKH = ptn.maKH "
				+ "INNER JOIN Xe xe ON xe.bienSoXe = ptn.bienSoXe "
				+ "WHERE psc.maPSC = ? AND psc.maNVPhuTrach = ? AND psc.trangThai = ?";
		try (PreparedStatement stmt = connection().prepareStatement(sql)) {
			stmt.setString(1, maPSC);
			stmt.setString(2, maNV);
			stmt.setNString(3, "Đang sửa chữa");
			try (ResultSet rs = stmt.executeQuery()) {
				return rs.next()
						? new ThongTinCongViec(rs.getString("maPSC"), rs.getString("hoTenKH"),
								rs.getString("sdt"), rs.getString("bienSoXe"))
						: null;
			}
		}
	}

	public List<DichVuCongViec> getChecklist(String maPSC) throws SQLException {
		List<DichVuCongViec> ds = new ArrayList<>();
		String sql = "SELECT ct.maDichVu, dv.tenDichVu, ct.ghiChu, ct.trangThai, ct.thoiGianCapNhat "
				+ "FROM ChiTietDichVu ct "
				+ "INNER JOIN DichVu dv ON dv.maDichVu = ct.maDichVu "
				+ "WHERE ct.maPSC = ? ORDER BY ct.maDichVu";
		try (PreparedStatement stmt = connection().prepareStatement(sql)) {
			stmt.setString(1, maPSC);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					Timestamp capNhat = rs.getTimestamp("thoiGianCapNhat");
					ds.add(new DichVuCongViec(rs.getString("maDichVu"), rs.getString("tenDichVu"),
							rs.getString("ghiChu"), rs.getString("trangThai"),
							capNhat == null ? null : capNhat.toLocalDateTime()));
				}
			}
		}
		return ds;
	}

	public List<PhuTungCongViec> getPhuTungSuDung(String maPSC) throws SQLException {
		List<PhuTungCongViec> ds = new ArrayList<>();
		String sql = "SELECT ct.maPhuTung, pt.tenPhuTung, pt.donViTinh, ct.soLuongDuKien, "
				+ "ct.soLuongDaDung, ct.soLuongCapPhat "
				+ "FROM ChiTietPhuTung ct "
				+ "INNER JOIN PhuTung pt ON pt.maPhuTung = ct.maPhuTung "
				+ "WHERE ct.maPSC = ? ORDER BY ct.maPhuTung";
		try (PreparedStatement stmt = connection().prepareStatement(sql)) {
			stmt.setString(1, maPSC);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					ds.add(new PhuTungCongViec(rs.getString("maPhuTung"), rs.getString("tenPhuTung"),
							rs.getString("donViTinh"), rs.getInt("soLuongDuKien"),
							rs.getInt("soLuongDaDung"), rs.getInt("soLuongCapPhat")));
				}
			}
		}
		return ds;
	}

	public List<PhuTungChon> getDanhSachPhuTung() throws SQLException {
		List<PhuTungChon> ds = new ArrayList<>();
		String sql = "SELECT maPhuTung, tenPhuTung, donViTinh FROM PhuTung ORDER BY tenPhuTung, maPhuTung";
		try (PreparedStatement stmt = connection().prepareStatement(sql);
				ResultSet rs = stmt.executeQuery()) {
			while (rs.next()) {
				ds.add(new PhuTungChon(rs.getString("maPhuTung"), rs.getString("tenPhuTung"),
						rs.getString("donViTinh")));
			}
		}
		return ds;
	}

	public boolean luuTienDo(String maPSC, String maNV, List<DichVuCapNhat> dichVu,
			List<PhuTungCapNhat> phuTung) throws SQLException {
		return inTransaction(con -> {
			kiemTraPhieuDangSua(con, maPSC, maNV);
			luuTienDo(con, maPSC, dichVu, phuTung);
			return true;
		});
	}

	public boolean hoanThanhCongViec(String maPSC, String maNV, List<DichVuCapNhat> dichVu,
			List<PhuTungCapNhat> phuTung) throws SQLException {
		return inTransaction(con -> {
			kiemTraPhieuDangSua(con, maPSC, maNV);
			luuTienDo(con, maPSC, dichVu, phuTung);

			String sqlDem = "SELECT COUNT(*) AS tong, "
					+ "SUM(CASE WHEN trangThai = ? THEN 1 ELSE 0 END) AS daXong "
					+ "FROM ChiTietDichVu WHERE maPSC = ?";
			int tong;
			int daXong;
			try (PreparedStatement stmt = con.prepareStatement(sqlDem)) {
				stmt.setNString(1, "Hoàn thành");
				stmt.setString(2, maPSC);
				try (ResultSet rs = stmt.executeQuery()) {
					rs.next();
					tong = rs.getInt("tong");
					daXong = rs.getInt("daXong");
				}
			}
			if (tong == 0 || tong != daXong) {
				throw new SQLException("Phiếu sửa chữa còn dịch vụ chưa hoàn thành.");
			}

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
			return true;
		});
	}

	public boolean lapYeuCauXuatKho(String maPSC, String maNV, List<DichVuCapNhat> dichVu,
			List<PhuTungCapNhat> phuTung) throws SQLException {
		return inTransaction(con -> {
			kiemTraPhieuDangSua(con, maPSC, maNV);
			luuTienDo(con, maPSC, dichVu, phuTung);

			List<PhuTungCanCap> canCap = new ArrayList<>();
			for (PhuTungCapNhat pt : phuTung) {
				int dangChoDuyet = soLuongPhuTungDangChoDuyet(con, maPSC, pt.ma);
				int soLuongCanCap = pt.duKien - pt.capPhat - dangChoDuyet;
				if (soLuongCanCap > 0) {
					canCap.add(new PhuTungCanCap(pt.ma, soLuongCanCap));
				}
			}
			if (canCap.isEmpty()) {
				throw new SQLException("Số lượng phụ tùng thiếu đã nằm trong yêu cầu xuất kho chờ duyệt.");
			}

			List<LoDuocChon> dsLo = new ArrayList<>();
			for (PhuTungCanCap pt : canCap) {
				int canThem = pt.soLuong;
				String sqlLo = "SELECT lo.maLo, lo.soLuongTon - ISNULL(( "
						+ "SELECT SUM(ct.soLuongYeuCau) FROM ChiTietYeuCauXuatKho ct "
						+ "INNER JOIN PhieuYeuCauXuatKho yc ON yc.maYCXK = ct.maYCXK "
						+ "WHERE ct.maLo = lo.maLo AND yc.trangThai = ?), 0) AS soLuongKhaDung "
						+ "FROM LoPhuTung lo WITH (UPDLOCK, HOLDLOCK) "
						+ "WHERE lo.maPhuTung = ? AND lo.soLuongTon > 0 "
						+ "AND (lo.hanSuDung IS NULL OR lo.hanSuDung >= CAST(GETDATE() AS DATE)) "
						+ "ORDER BY CASE WHEN lo.hanSuDung IS NULL THEN 1 ELSE 0 END, lo.hanSuDung, lo.maLo";
				try (PreparedStatement stmt = con.prepareStatement(sqlLo)) {
					stmt.setNString(1, "Chờ duyệt");
					stmt.setString(2, pt.maPhuTung);
					try (ResultSet rs = stmt.executeQuery()) {
						while (rs.next() && canThem > 0) {
							int khaDung = Math.max(0, rs.getInt("soLuongKhaDung"));
							int lay = Math.min(canThem, khaDung);
							if (lay > 0) {
								dsLo.add(new LoDuocChon(rs.getString("maLo"), lay));
								canThem -= lay;
							}
						}
					}
				}
				if (canThem > 0) {
					throw new SQLException("Tồn kho không đủ phụ tùng " + pt.maPhuTung
							+ " để lập yêu cầu xuất kho.");
				}
			}

			String maYCXK = "YCXK" + UUID.randomUUID().toString().replace("-", "");
			String sqlYeuCau = "INSERT INTO PhieuYeuCauXuatKho "
					+ "(maYCXK, trangThai, ghiChu, maNVYeuCau, maPSC) VALUES (?, ?, ?, ?, ?)";
			try (PreparedStatement stmt = con.prepareStatement(sqlYeuCau)) {
				stmt.setString(1, maYCXK);
				stmt.setNString(2, "Chờ duyệt");
				stmt.setNString(3, "Yêu cầu cấp phụ tùng cho phiếu sửa chữa " + maPSC + ".");
				stmt.setString(4, maNV);
				stmt.setString(5, maPSC);
				stmt.executeUpdate();
			}

			String sqlChiTiet = "INSERT INTO ChiTietYeuCauXuatKho (maYCXK, maLo, soLuongYeuCau) VALUES (?, ?, ?)";
			try (PreparedStatement stmt = con.prepareStatement(sqlChiTiet)) {
				for (LoDuocChon lo : dsLo) {
					stmt.setString(1, maYCXK);
					stmt.setString(2, lo.maLo);
					stmt.setInt(3, lo.soLuong);
					stmt.addBatch();
				}
				stmt.executeBatch();
			}
			return true;
		});
	}

	private void luuTienDo(Connection con, String maPSC, List<DichVuCapNhat> dichVu,
			List<PhuTungCapNhat> phuTung) throws SQLException {
		String sqlDichVu = "UPDATE ChiTietDichVu SET trangThai = ?, ghiChu = ?, thoiGianCapNhat = ? "
				+ "WHERE maPSC = ? AND maDichVu = ?";
		try (PreparedStatement stmt = con.prepareStatement(sqlDichVu)) {
			for (DichVuCapNhat dv : dichVu) {
				if (dv.ma == null || dv.ma.trim().isEmpty()) {
					throw new SQLException("Mã dịch vụ không hợp lệ.");
				}
				String trangThai = dv.trangThai;
				if (!"Chưa thực hiện".equals(trangThai) && !"Đang thực hiện".equals(trangThai)
						&& !"Hoàn thành".equals(trangThai)) {
					throw new SQLException("Trạng thái dịch vụ không hợp lệ: " + trangThai);
				}
				stmt.setNString(1, trangThai);
				stmt.setNString(2, dv.ghiChu);
				if (dv.capNhat == null) {
					stmt.setNull(3, java.sql.Types.TIMESTAMP);
				} else {
					stmt.setTimestamp(3, Timestamp.valueOf(dv.capNhat));
				}
				stmt.setString(4, maPSC);
				stmt.setString(5, dv.ma);
				if (stmt.executeUpdate() != 1) {
					throw new SQLException("Không tìm thấy dịch vụ " + dv.ma + " trong phiếu sửa chữa.");
				}
			}
		}

		for (PhuTungCapNhat pt : phuTung) {
			if (pt.ma == null || pt.ma.trim().isEmpty() || pt.duKien <= 0 || pt.daDung < 0
					|| pt.capPhat < 0 || pt.daDung > pt.capPhat) {
				throw new SQLException("Số lượng phụ tùng " + pt.ma + " không hợp lệ.");
			}

			Integer capPhatTrongCSDL = null;
			Integer duKienTrongCSDL = null;
			try (PreparedStatement stmt = con.prepareStatement(
					"SELECT soLuongDuKien, soLuongCapPhat FROM ChiTietPhuTung "
							+ "WHERE maPSC = ? AND maPhuTung = ?")) {
				stmt.setString(1, maPSC);
				stmt.setString(2, pt.ma);
				try (ResultSet rs = stmt.executeQuery()) {
					if (rs.next()) {
						duKienTrongCSDL = rs.getInt("soLuongDuKien");
						capPhatTrongCSDL = rs.getInt("soLuongCapPhat");
					}
				}
			}

			if (capPhatTrongCSDL != null) {
				if (pt.duKien != duKienTrongCSDL || pt.capPhat != capPhatTrongCSDL) {
					throw new SQLException("Dữ liệu phụ tùng " + pt.ma
							+ " đã thay đổi. Hãy tải lại phiếu trước khi lưu.");
				}
				if (pt.daDung > capPhatTrongCSDL) {
					throw new SQLException("Số lượng đã dùng của phụ tùng " + pt.ma
							+ " vượt quá số lượng đã cấp phát.");
				}
				try (PreparedStatement stmt = con.prepareStatement(
						"UPDATE ChiTietPhuTung SET soLuongDaDung = ? WHERE maPSC = ? AND maPhuTung = ?")) {
					stmt.setInt(1, pt.daDung);
					stmt.setString(2, maPSC);
					stmt.setString(3, pt.ma);
					if (stmt.executeUpdate() != 1) {
						throw new SQLException("Không thể cập nhật phụ tùng " + pt.ma + ".");
					}
				}
			} else {
				if (pt.capPhat != 0 || pt.daDung != 0) {
					throw new SQLException("Phụ tùng mới chưa được cấp phát.");
				}
				String sqlThem = "INSERT INTO ChiTietPhuTung "
						+ "(maPSC, maPhuTung, soLuongDuKien, donGia, thueSuatVAT, soLuongDaDung, soLuongCapPhat) "
						+ "SELECT ?, maPhuTung, ?, donGiaHienTai, thueSuatVAT, 0, 0 "
						+ "FROM PhuTung WHERE maPhuTung = ?";
				try (PreparedStatement stmt = con.prepareStatement(sqlThem)) {
					stmt.setString(1, maPSC);
					stmt.setInt(2, pt.duKien);
					stmt.setString(3, pt.ma);
					if (stmt.executeUpdate() != 1) {
						throw new SQLException("Không tìm thấy phụ tùng " + pt.ma + ".");
					}
				}
			}
		}
	}

	private void kiemTraPhieuDangSua(Connection con, String maPSC, String maNV) throws SQLException {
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

	private int soLuongPhuTungDangChoDuyet(Connection con, String maPSC, String maPhuTung) throws SQLException {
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

	private Connection connection() throws SQLException {
		Connection con = ConnectDB.getConnection();
		if (con == null || con.isClosed()) {
			ConnectDB.getInstance().connect();
			con = ConnectDB.getConnection();
		}
		return con;
	}

	private <T> T inTransaction(TransactionWork<T> work) throws SQLException {
		Connection con = connection();
		boolean autoCommit = con.getAutoCommit();
		con.setAutoCommit(false);
		try {
			T result = work.execute(con);
			con.commit();
			return result;
		} catch (SQLException e) {
			try {
				con.rollback();
			} catch (SQLException rollbackError) {
				e.addSuppressed(rollbackError);
			}
			throw e;
		} catch (RuntimeException e) {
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
}
