package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import connectDB.ConnectDB;
import entity.LoPhuTung;
import entity.PhieuNhapKho;

public class PhieuNhapKhoDAO {
	private static final DateTimeFormatter FMT_MA = DateTimeFormatter.ofPattern("ddMMyyyy");
	private final LoPhuTungDAO loPhuTungDAO = new LoPhuTungDAO();

	public int getSoThuTuLonNhatTrongNgay(LocalDate ngay) throws SQLException {
		String prefix = "PNK" + ngay.format(FMT_MA);
		int soThuTuLonNhat = 0;
		String sql = "SELECT maPNK FROM PhieuNhapKho WHERE maPNK LIKE ?";
		try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
			stmt.setString(1, prefix + "%");
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					String maPNK = rs.getString("maPNK");
					if (maPNK == null || !maPNK.startsWith(prefix)) {
						continue;
					}
					String hauTo = maPNK.substring(prefix.length());
					if (hauTo.matches("\\d+")) {
						try {
							soThuTuLonNhat = Math.max(soThuTuLonNhat, Integer.parseInt(hauTo));
						} catch (NumberFormatException e) {
							throw new SQLException("Mã phiếu nhập vượt quá giới hạn số thứ tự hỗ trợ: " + maPNK, e);
						}
					}
				}
			}
		}
		return soThuTuLonNhat;
	}

	public boolean lapPhieuNhapKho(PhieuNhapKho phieu) throws SQLException {
		Connection con = getConnection();
		boolean autoCommit = con.getAutoCommit();
		try {
			con.setAutoCommit(false);
			if (!insert(con, phieu)) {
				throw new SQLException("Không thể lưu phiếu nhập kho.");
			}
			for (LoPhuTung lo : phieu.getChiTietNhapKho()) {
				if (!loPhuTungDAO.insert(con, lo)) {
					throw new SQLException("Không thể lưu lô phụ tùng " + lo.getMaLo() + ".");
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

	private boolean insert(Connection con, PhieuNhapKho phieu) throws SQLException {
		String sql = "INSERT INTO PhieuNhapKho (maPNK, ngayNhap, maNVLap, maNCC, ghiChu) VALUES (?, ?, ?, ?, ?)";
		try (PreparedStatement stmt = con.prepareStatement(sql)) {
			stmt.setString(1, phieu.getMaPNK());
			stmt.setTimestamp(2, Timestamp.valueOf(phieu.getNgayNhap().atStartOfDay()));
			stmt.setString(3, phieu.getNhanVienLapPhieu().getMaNV());
			stmt.setString(4, phieu.getNhaCungCap().getMaNCC());
			if (phieu.getGhiChu() == null || phieu.getGhiChu().isEmpty()) {
				stmt.setNull(5, java.sql.Types.NVARCHAR);
			} else {
				stmt.setNString(5, phieu.getGhiChu());
			}
			return stmt.executeUpdate() == 1;
		}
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
