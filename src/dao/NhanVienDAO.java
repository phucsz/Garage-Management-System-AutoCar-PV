package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;

import connectDB.ConnectDB;
import entity.NhanVien;


public class NhanVienDAO {
	public NhanVienDAO() {
	}

	public ArrayList<NhanVien> layKyThuatVienDangLam(String tuKhoa) throws SQLException {
		ArrayList<NhanVien> ds = new ArrayList<>();
		StringBuilder sql = new StringBuilder(
				"SELECT nv.maNV, nv.hoTenNV, nv.trangThai "
						+ "FROM NhanVien nv "
						+ "INNER JOIN TaiKhoan tk ON tk.tenDangNhap = nv.maNV "
						+ "WHERE tk.maVaiTro = ? AND nv.trangThai = ?");
		boolean coTuKhoa = tuKhoa != null && !tuKhoa.trim().isEmpty();
		if (coTuKhoa) {
			sql.append(" AND (nv.hoTenNV LIKE ? OR nv.maNV LIKE ?)");
		}
		sql.append(" ORDER BY nv.hoTenNV, nv.maNV");

		try (PreparedStatement stmt = getConnection().prepareStatement(sql.toString())) {
			stmt.setString(1, "KYTHUATVIEN");
			stmt.setNString(2, "Đang làm việc");
			if (coTuKhoa) {
				String tuKhoaLike = "%" + tuKhoa.trim() + "%";
				stmt.setString(3, tuKhoaLike);
				stmt.setString(4, tuKhoaLike);
			}
			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					ds.add(new NhanVien(rs.getString("maNV"), rs.getString("hoTenNV"),
							null, null, null, null, null, null, null, rs.getString("trangThai")));
				}
			}
		}
		return ds;
	}

	private Connection getConnection() throws SQLException {
		Connection con = ConnectDB.getConnection();
		if (con == null || con.isClosed()) {
			ConnectDB.getInstance().connect();
			con = ConnectDB.getConnection();
		}
		return con;
	}
	
	public ArrayList<NhanVien> getdsNV() throws SQLException{
		ArrayList<NhanVien> dsNV = new ArrayList<NhanVien>();
		ConnectDB.getInstance();
		Connection con = ConnectDB.getConnection();
		String sql = "Select * from NhanVien";
		Statement statement = con.createStatement();
		ResultSet rs = statement.executeQuery(sql);
		
		while (rs.next()) {
			String maNV = rs.getString(1);
			String hoTenNV = rs.getString(2);
			String noiSinh = rs.getString(3);
			java.sql.Date ngaySinhSql = rs.getDate(4);
			LocalDate ngaySinh = ngaySinhSql == null ? null : ngaySinhSql.toLocalDate();
			String gioiTinh = rs.getString(5);
			String cccd = rs.getString(6);
			String sdt = rs.getString(7);
			String diaChi = rs.getString(8);
			String email = rs.getString(9);
			String trangThai =  rs.getString(10);
			
			NhanVien nv = new NhanVien(maNV, hoTenNV, noiSinh, ngaySinh, gioiTinh, cccd, sdt, diaChi, email, trangThai);
			dsNV.add(nv);
		}
		return dsNV;
	}
	
	public NhanVien getNVTheoMa(String maNV) throws SQLException {
		ConnectDB.getInstance();
		Connection con = ConnectDB.getConnection();
		String sql = "Select * from NhanVien where maNV = ?";
		PreparedStatement stmt = con.prepareStatement(sql);
		stmt.setString(1, maNV);
		
		ResultSet rs = stmt.executeQuery();
		
		NhanVien nv = null;
		if (rs.next()) {
			String hoTenNV = rs.getString(2); 
			String noiSinh = rs.getString(3); 
			java.sql.Date ngaySinhSql = rs.getDate(4);
			LocalDate ngaySinh = ngaySinhSql == null ? null : ngaySinhSql.toLocalDate();
			String gioiTinh = rs.getString(5);
			String cccd = rs.getString(6);
			String sdt = rs.getString(7);
			String diaChi = rs.getString(8);
			String email = rs.getString(9);
			String trangThai = rs.getString(10);
			
			nv = new NhanVien(maNV, hoTenNV, noiSinh, ngaySinh, gioiTinh, cccd, sdt, diaChi, email, trangThai);
		}

		return nv;
	}

	public NhanVien timTheoHoTen(String hoTen) throws SQLException {
		ConnectDB.getInstance();
		Connection con = ConnectDB.getConnection();
		String sql = "SELECT maNV, hoTenNV FROM NhanVien WHERE hoTenNV = ?";
		PreparedStatement stmt = con.prepareStatement(sql);
		stmt.setString(1, hoTen);
		ResultSet rs = stmt.executeQuery();
		if (rs.next()) {
			return new NhanVien(rs.getString("maNV"));
		}
		return null;
	}
	
	public boolean themNV(NhanVien nv) throws SQLException {
		ConnectDB.getInstance();
		Connection con = ConnectDB.getConnection();
		String sql = "insert into NhanVien values (?,?,?,?,?,?,?,?,?,?)";
		PreparedStatement stmt = con.prepareStatement(sql);
		
		stmt.setString(1, nv.getMaNV());
		stmt.setString(2, nv.getHoTenNV());
		stmt.setString(3, nv.getNoiSinh());
		if (nv.getNgaySinh() == null) stmt.setNull(4, java.sql.Types.DATE);
		else stmt.setDate(4, Date.valueOf(nv.getNgaySinh()));
		stmt.setString(5, nv.getGioiTinh());
		stmt.setString(6, nv.getCccd());
		stmt.setString(7, nv.getSdt());
		stmt.setString(8, nv.getDiaChi());
		stmt.setString(9, nv.getEmail());
		stmt.setString(10, nv.getTrangThai());
		
		int rs = stmt.executeUpdate();
		if (rs>0) {
			return true;
		}
		return false;
	}

	public String taoMaNVMoi() throws SQLException {
		ConnectDB.getInstance();
		Connection con = ConnectDB.getConnection();
		String nam = String.valueOf(Year.now().getValue());
		String sql = "select maNV from NhanVien where maNV like ?";
		PreparedStatement stmt = con.prepareStatement(sql);
		stmt.setString(1, "NV" + nam + "%");
		ResultSet rs = stmt.executeQuery();
		int soThuTu = 0;
		while (rs.next()) {
			String maNV = rs.getString(1);
			if (maNV != null && maNV.matches("NV" + nam + "\\d{3}")) {
				soThuTu = Math.max(soThuTu, Integer.parseInt(maNV.substring(6)));
			}
		}
		return String.format("NV%s%03d", nam, soThuTu + 1);
	}

	public boolean capNhatNV(NhanVien nv) throws SQLException {
		ConnectDB.getInstance();
		Connection con = ConnectDB.getConnection();
		String sql = "update NhanVien set hoTenNV=?, noiSinh=?, ngaySinh=?, gioiTinh=?, CCCD=?, "
				+ "sdt=?, diaChi=?, email=?, trangThai=? where maNV=?";
		PreparedStatement stmt = con.prepareStatement(sql);
		stmt.setString(1, nv.getHoTenNV());
		stmt.setString(2, nv.getNoiSinh());
		if (nv.getNgaySinh() == null) stmt.setNull(3, java.sql.Types.DATE);
		else stmt.setDate(3, Date.valueOf(nv.getNgaySinh()));
		stmt.setString(4, nv.getGioiTinh());
		stmt.setString(5, nv.getCccd());
		stmt.setString(6, nv.getSdt());
		stmt.setString(7, nv.getDiaChi());
		stmt.setString(8, nv.getEmail());
		stmt.setString(9, nv.getTrangThai());
		stmt.setString(10, nv.getMaNV());
		return stmt.executeUpdate() > 0;
	}

}
