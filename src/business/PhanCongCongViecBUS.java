package business;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

import dao.NhanVienDAO;
import dao.PhieuTiepNhanDAO;
import entity.NhanVien;
import entity.PhieuTiepNhan;

public class PhanCongCongViecBUS {
	private final PhieuTiepNhanDAO phieuTiepNhanDAO = new PhieuTiepNhanDAO();
	private final NhanVienDAO nhanVienDAO = new NhanVienDAO();

	public ArrayList<PhieuTiepNhan> timPhieuTiepNhan(String tuKhoa, LocalDate ngay, String trangThai)
			throws SQLException {
		return phieuTiepNhanDAO.timPhieuPhanCong(tuKhoa, ngay, trangThai);
	}

	public ArrayList<NhanVien> layDanhSachKyThuatVien(String tuKhoa) throws SQLException {
		return nhanVienDAO.layKyThuatVienDangLam(tuKhoa);
	}

	public boolean phanCongKyThuatVien(String maPTN, String maNVKyThuat) throws SQLException {
		if (maPTN == null || maPTN.trim().isEmpty()
				|| maNVKyThuat == null || maNVKyThuat.trim().isEmpty()) {
			return false;
		}
		return phieuTiepNhanDAO.phanCong(maPTN, maNVKyThuat);
	}

}
