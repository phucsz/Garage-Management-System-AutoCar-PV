package business;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import connectDB.ConnectDB;
import dao.ChuongTrinhKhuyenMaiDAO;
import dao.HoaDonDAO;
import entity.ChuongTrinhKhuyenMai;
import entity.HoaDon;

public class ThanhToanHoaDonBUS {
	private static final String TIEN_MAT = "Tiền mặt";
	private static final String CHUYEN_KHOAN = "Chuyển khoản";

	private final HoaDonDAO hoaDonDAO = new HoaDonDAO();
	private final ChuongTrinhKhuyenMaiDAO khuyenMaiDAO = new ChuongTrinhKhuyenMaiDAO();

	public HoaDon layHoaDon(String maHoaDon) throws SQLException {
		if (maHoaDon == null || maHoaDon.trim().isEmpty()) {
			throw new IllegalArgumentException("Mã hóa đơn không được để trống.");
		}
		return hoaDonDAO.timTheoMa(maHoaDon.trim());
	}

	public List<ChuongTrinhKhuyenMai> layKhuyenMaiDangApDung() throws SQLException {
		LocalDate homNay = LocalDate.now();
		List<ChuongTrinhKhuyenMai> ketQua = new ArrayList<>();
		for (ChuongTrinhKhuyenMai khuyenMai : khuyenMaiDAO.getAll()) {
			if (khuyenMai.getNgayBatDau() != null && khuyenMai.getNgayKetThuc() != null
					&& !homNay.isBefore(khuyenMai.getNgayBatDau())
					&& !homNay.isAfter(khuyenMai.getNgayKetThuc())) {
				ketQua.add(khuyenMai);
			}
		}
		return ketQua;
	}

	public ChuongTrinhKhuyenMai layKhuyenMaiTheoMa(String maChuongTrinh) throws SQLException {
		if (maChuongTrinh == null || maChuongTrinh.trim().isEmpty()) {
			return null;
		}
		return khuyenMaiDAO.timTheoMa(maChuongTrinh.trim());
	}

	public boolean thanhToan(String maHoaDon, String hinhThuc, String maChuongTrinh, String maNVThuNgan)
			throws SQLException {
		if (maHoaDon == null || maHoaDon.trim().isEmpty() || maNVThuNgan == null || maNVThuNgan.trim().isEmpty()) {
			throw new IllegalArgumentException("Thiếu mã hóa đơn hoặc mã thu ngân.");
		}
		if (!TIEN_MAT.equals(hinhThuc) && !CHUYEN_KHOAN.equals(hinhThuc)) {
			throw new IllegalArgumentException("Phương thức thanh toán không hợp lệ.");
		}

		Connection con = connection();
		boolean autoCommit = con.getAutoCommit();
		try {
			con.setAutoCommit(false);
			if (maChuongTrinh != null && !maChuongTrinh.trim().isEmpty()) {
				ChuongTrinhKhuyenMai khuyenMai = khuyenMaiDAO.timTheoMa(con, maChuongTrinh.trim());
				LocalDate homNay = LocalDate.now();
				if (khuyenMai == null || khuyenMai.getNgayBatDau() == null || khuyenMai.getNgayKetThuc() == null
						|| homNay.isBefore(khuyenMai.getNgayBatDau())
						|| homNay.isAfter(khuyenMai.getNgayKetThuc())) {
					throw new SQLException("Chương trình khuyến mãi đã hết hạn hoặc không tồn tại.");
				}
			}

			boolean capNhat = hoaDonDAO.capNhatThanhToan(con, maHoaDon.trim(), hinhThuc,
					maChuongTrinh == null || maChuongTrinh.trim().isEmpty() ? null : maChuongTrinh.trim(),
					maNVThuNgan.trim());
			if (!capNhat) {
				con.rollback();
				return false;
			}
			con.commit();
			return true;
		} catch (SQLException | RuntimeException e) {
			con.rollback();
			throw e;
		} finally {
			con.setAutoCommit(autoCommit);
		}
	}

	private Connection connection() throws SQLException {
		Connection con = ConnectDB.getConnection();
		if (con == null || con.isClosed()) {
			ConnectDB.getInstance().connect();
			con = ConnectDB.getConnection();
		}
		if (con == null) {
			throw new SQLException("Không thể kết nối cơ sở dữ liệu.");
		}
		return con;
	}
}
