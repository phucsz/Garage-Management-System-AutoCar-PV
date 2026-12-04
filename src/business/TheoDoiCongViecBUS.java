package business;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import connectDB.ConnectDB;
import dao.ChiTietDichVuDAO;
import dao.ChiTietPhuTungDAO;
import dao.ChiTietYeuCauXuatKhoDAO;
import dao.HoaDonDAO;
import dao.PhieuSuaChuaDAO;
import dao.PhieuYeuCauXuatKhoDAO;
import dao.PhuTungDAO;
import entity.ChiTietDichVu;
import entity.ChiTietPhuTung;
import entity.ChiTietYeuCauXuatKho;
import entity.DichVu;
import entity.PhieuSuaChua;
import entity.PhieuYeuCauXuatKho;
import entity.PhuTung;

public class TheoDoiCongViecBUS {
	private interface TransactionWork<T> {
		T execute(Connection con) throws SQLException;
	}

	private final PhieuSuaChuaDAO phieuSuaChuaDAO = new PhieuSuaChuaDAO();
	private final ChiTietDichVuDAO chiTietDichVuDAO = new ChiTietDichVuDAO();
	private final ChiTietPhuTungDAO chiTietPhuTungDAO = new ChiTietPhuTungDAO();
	private final HoaDonDAO hoaDonDAO = new HoaDonDAO();
	private final ChiTietYeuCauXuatKhoDAO chiTietYeuCauXuatKhoDAO = new ChiTietYeuCauXuatKhoDAO();
	private final PhuTungDAO phuTungDAO = new PhuTungDAO();
	private final PhieuYeuCauXuatKhoDAO yeuCauXuatKhoDAO = new PhieuYeuCauXuatKhoDAO();

	public String getMaPSCDangPhuTrach(String maNV) throws SQLException {
		return phieuSuaChuaDAO.getMaPSCDangPhuTrach(maNV);
	}

	public PhieuSuaChua getThongTinCongViec(String maPSC, String maNV) throws SQLException {
		return phieuSuaChuaDAO.getThongTinCongViec(maPSC, maNV);
	}

	public List<ChiTietDichVu> getChecklist(String maPSC) throws SQLException {
		return chiTietDichVuDAO.getChiTietByMaPSC(maPSC);
	}

	public List<ChiTietPhuTung> getPhuTungSuDung(String maPSC) throws SQLException {
		return chiTietPhuTungDAO.getChiTietByMaPSC(maPSC);
	}

	public List<PhuTung> getDanhSachPhuTung() throws SQLException {
		return phuTungDAO.getAll();
	}

	public int themPhuTungPhatSinh(String maPSC, String maNV, String maPhuTung, int soLuong)
			throws SQLException {
		if (maPSC == null || maPSC.trim().isEmpty() || maNV == null || maNV.trim().isEmpty()
				|| maPhuTung == null || maPhuTung.trim().isEmpty() || soLuong <= 0) {
			throw new SQLException("Thông tin phụ tùng phát sinh không hợp lệ.");
		}
		return trongTransaction(con -> {
			phieuSuaChuaDAO.kiemTraDangSua(con, maPSC, maNV);
			return chiTietPhuTungDAO.themPhuTungPhatSinh(con, maPSC, maPhuTung, soLuong);
		});
	}

	public boolean luuTienDo(String maPSC, String maNV, List<ChiTietDichVu> dichVu,
			List<ChiTietPhuTung> phuTung) throws SQLException {
		return trongTransaction(con -> {
			phieuSuaChuaDAO.kiemTraDangSua(con, maPSC, maNV);
			luuChiTiet(con, maPSC, dichVu, phuTung);
			return true;
		});
	}

	public boolean hoanThanhCongViec(String maPSC, String maNV, List<ChiTietDichVu> dichVu,
			List<ChiTietPhuTung> phuTung) throws SQLException {
		return trongTransaction(con -> {
			phieuSuaChuaDAO.kiemTraDangSua(con, maPSC, maNV);
			luuChiTiet(con, maPSC, dichVu, phuTung);
			kiemTraChecklistHoanThanh(dichVu);
			chiTietPhuTungDAO.hoanTraSoLuongChuaDung(con, maPSC);
			phieuSuaChuaDAO.hoanThanh(con, maPSC, maNV);
			hoaDonDAO.taoHoaDonChoPhieuSuaChua(con, maPSC);
			return true;
		});
	}

	public String getMaYeuCauXuatKhoMoi() throws SQLException {
		return yeuCauXuatKhoDAO.getMaYCXKMoi(connection());
	}

	public String lapYeuCauXuatKho(String maPSC, String maNV, String ghiChu,
			List<ChiTietPhuTung> phuTung) throws SQLException {
		if (maPSC == null || maPSC.trim().isEmpty() || maNV == null || maNV.trim().isEmpty()
				|| phuTung == null) {
			throw new SQLException("Thông tin yêu cầu xuất kho không hợp lệ.");
		}
		if (ghiChu != null && ghiChu.trim().length() > 500) {
			throw new SQLException("Ghi chú không được vượt quá 500 ký tự.");
		}
		List<ChiTietPhuTung> canYeuCau = new ArrayList<>();
		for (ChiTietPhuTung ct : phuTung) {
			if (ct == null || ct.getPhuTung() == null || ct.getPhuTung().getMaPhuTung() == null
					|| ct.getSoLuongDuKien() <= 0 || ct.getSoLuongCapPhat() < 0
					|| ct.getSoLuongCapPhat() > ct.getSoLuongDuKien()) {
				throw new SQLException("Thông tin số lượng phụ tùng yêu cầu không hợp lệ.");
			}
			if (ct.getSoLuongDuKien() > ct.getSoLuongCapPhat()) {
				canYeuCau.add(ct);
			}
		}
		if (canYeuCau.isEmpty()) {
			throw new SQLException("Không có phụ tùng nào cần yêu cầu xuất kho.");
		}
		String ghiChuLuu = ghiChu == null || ghiChu.trim().isEmpty() ? null : ghiChu.trim();
		return trongTransaction(con -> {
			phieuSuaChuaDAO.kiemTraDangSua(con, maPSC, maNV);
			String maYCXK = yeuCauXuatKhoDAO.getMaYCXKMoi(con);
			PhieuYeuCauXuatKho yeuCau = new PhieuYeuCauXuatKho(maYCXK);
			yeuCauXuatKhoDAO.them(con, maYCXK, maPSC, maNV, ghiChuLuu);
			List<ChiTietYeuCauXuatKho> chiTiet = new ArrayList<>();
			for (ChiTietPhuTung ct : canYeuCau) {
				int soLuongYeuCau = ct.getSoLuongDuKien() - ct.getSoLuongCapPhat();
				chiTiet.add(new ChiTietYeuCauXuatKho(yeuCau, new PhuTung(ct.getPhuTung().getMaPhuTung()),
						soLuongYeuCau));
			}
			chiTietYeuCauXuatKhoDAO.them(con, maYCXK, chiTiet);
			return maYCXK;
		});
	}

	private void luuChiTiet(Connection con, String maPSC, List<ChiTietDichVu> dichVu,
			List<ChiTietPhuTung> phuTung) throws SQLException {
		chiTietDichVuDAO.capNhatTienDo(con, maPSC, dichVu);
		chiTietPhuTungDAO.capNhatTienDo(con, maPSC, phuTung);
	}

	private void kiemTraChecklistHoanThanh(List<ChiTietDichVu> dichVu) throws SQLException {
		if (dichVu == null || dichVu.isEmpty()) {
			throw new SQLException("Công việc chưa có dịch vụ nào trong checklist.");
		}
		for (ChiTietDichVu ct : dichVu) {
			DichVu dv = ct.getDichVu();
			if (!"Hoàn thành".equals(ct.getTrangThai())) {
				throw new SQLException("Còn dịch vụ chưa hoàn thành: "
						+ (dv == null ? "" : dv.getTenDichVu()));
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

	private <T> T trongTransaction(TransactionWork<T> work) throws SQLException {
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
