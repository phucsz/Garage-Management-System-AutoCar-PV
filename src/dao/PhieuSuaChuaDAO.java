package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

import connectDB.ConnectDB;
import entity.NhanVien;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.Xe;

public class PhieuSuaChuaDAO {
	private Connection getConnection() throws SQLException {
		Connection con = ConnectDB.getConnection();
		if (con == null || con.isClosed()) {
			ConnectDB.getInstance().connect();
			con = ConnectDB.getConnection();
		}
		return con;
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
