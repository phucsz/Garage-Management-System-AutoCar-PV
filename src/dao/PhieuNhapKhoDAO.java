package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import connectDB.ConnectDB;
import entity.LoPhuTung;
import entity.NhaCungCap;
import entity.NhanVien;
import entity.PhieuNhapKho;
import entity.PhuTung;

public class PhieuNhapKhoDAO {
	private static final DateTimeFormatter FMT_MA = DateTimeFormatter.ofPattern("ddMMyyyy");
	private final LoPhuTungDAO loPhuTungDAO = new LoPhuTungDAO();

	public List<PhieuNhapKho> timKiem(String maPNK, LocalDate tuNgay, LocalDate denNgay, String maNVLap, String maNCC)
			throws SQLException {
		StringBuilder sql = new StringBuilder("SELECT p.maPNK, p.ngayNhap, p.maNVLap, nv.hoTenNV, "
				+ "p.maNCC, ncc.tenNCC, p.ghiChu, lo.maLo, lo.soLuongNhap, lo.donGiaNhap "
				+ "FROM PhieuNhapKho p "
				+ "INNER JOIN NhanVien nv ON nv.maNV = p.maNVLap "
				+ "INNER JOIN NhaCungCap ncc ON ncc.maNCC = p.maNCC "
				+ "LEFT JOIN LoPhuTung lo ON lo.maPNK = p.maPNK WHERE 1 = 1");
		String ma = maPNK == null ? "" : maPNK.trim();
		String maNhanVien = maNVLap == null ? "" : maNVLap.trim();
		String maNhaCungCap = maNCC == null ? "" : maNCC.trim();
		if (!ma.isEmpty()) {
			sql.append(" AND p.maPNK LIKE ?");
		}
		if (tuNgay != null) {
			sql.append(" AND p.ngayNhap >= ?");
		}
		if (denNgay != null) {
			sql.append(" AND p.ngayNhap < ?");
		}
		if (!maNhanVien.isEmpty()) {
			sql.append(" AND p.maNVLap LIKE ?");
		}
		if (!maNhaCungCap.isEmpty()) {
			sql.append(" AND p.maNCC LIKE ?");
		}
		sql.append(" ORDER BY p.ngayNhap DESC, p.maPNK, lo.maLo");

		Map<String, PhieuNhapKho> ketQua = new LinkedHashMap<>();
		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			int index = 1;
			if (!ma.isEmpty()) {
				stmt.setString(index++, "%" + ma + "%");
			}
			if (tuNgay != null) {
				stmt.setDate(index++, Date.valueOf(tuNgay));
			}
			if (denNgay != null) {
				stmt.setDate(index++, Date.valueOf(denNgay.plusDays(1)));
			}
			if (!maNhanVien.isEmpty()) {
				stmt.setString(index++, "%" + maNhanVien + "%");
			}
			if (!maNhaCungCap.isEmpty()) {
				stmt.setString(index, "%" + maNhaCungCap + "%");
			}

			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					String maPhieu = rs.getString("maPNK");
					PhieuNhapKho phieu = ketQua.get(maPhieu);
					if (phieu == null) {
						Timestamp ngayNhapSql = rs.getTimestamp("ngayNhap");
						NhanVien nhanVien = new NhanVien(rs.getString("maNVLap"));
						nhanVien.setHoTenNV(rs.getString("hoTenNV"));
						NhaCungCap nhaCungCap = new NhaCungCap(rs.getString("maNCC"));
						nhaCungCap.setTenNCC(rs.getString("tenNCC"));
						phieu = new PhieuNhapKho(maPhieu,
								ngayNhapSql == null ? null : ngayNhapSql.toLocalDateTime().toLocalDate(), nhanVien,
								nhaCungCap, rs.getString("ghiChu"), new ArrayList<>());
						ketQua.put(maPhieu, phieu);
					}
					if (rs.getString("maLo") != null) {
						LoPhuTung lo = new LoPhuTung(rs.getString("maLo"));
						lo.setSoLuongNhap(rs.getInt("soLuongNhap"));
						lo.setDonGiaNhap(rs.getDouble("donGiaNhap"));
						phieu.getChiTietNhapKho().add(lo);
					}
				}
			}
		}
		return new ArrayList<>(ketQua.values());
	}

	public List<LoPhuTung> layChiTiet(String maPNK) throws SQLException {
		String sql = "SELECT pt.maPhuTung, pt.tenPhuTung, pt.donViTinh, lo.soLuongNhap, lo.donGiaNhap "
				+ "FROM LoPhuTung lo INNER JOIN PhuTung pt ON pt.maPhuTung = lo.maPhuTung "
				+ "WHERE lo.maPNK = ? ORDER BY lo.maLo";
		List<LoPhuTung> ds = new ArrayList<>();
		try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
			stmt.setString(1, maPNK);
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					PhuTung phuTung = new PhuTung(rs.getString("maPhuTung"));
					phuTung.setTenPhuTung(rs.getString("tenPhuTung"));
					phuTung.setDonViTinh(rs.getString("donViTinh"));
					LoPhuTung lo = new LoPhuTung();
					lo.setPhuTung(phuTung);
					lo.setSoLuongNhap(rs.getInt("soLuongNhap"));
					lo.setDonGiaNhap(rs.getDouble("donGiaNhap"));
					ds.add(lo);
				}
			}
		}
		return ds;
	}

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
