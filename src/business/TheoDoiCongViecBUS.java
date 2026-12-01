package business;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import connectDB.ConnectDB;
import dao.ChiTietDichVuDAO;
import dao.ChiTietPhuTungDAO;
import dao.PhieuSuaChuaDAO;
import dao.PhieuYeuCauXuatKhoDAO;
import dao.PhuTungDAO;
import entity.ChiTietDichVu;
import entity.ChiTietPhuTung;
import entity.DichVu;
import entity.PhieuSuaChua;
import entity.PhuTung;

public class TheoDoiCongViecBUS {
	private interface TransactionWork<T> {
		T execute(Connection con) throws SQLException;
	}

	private final PhieuSuaChuaDAO phieuSuaChuaDAO = new PhieuSuaChuaDAO();
	private final ChiTietDichVuDAO chiTietDichVuDAO = new ChiTietDichVuDAO();
	private final ChiTietPhuTungDAO chiTietPhuTungDAO = new ChiTietPhuTungDAO();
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
			phieuSuaChuaDAO.hoanThanh(con, maPSC, maNV);
			return true;
		});
	}

	public boolean lapYeuCauXuatKho(String maPSC, String maNV, List<ChiTietDichVu> dichVu,
			List<ChiTietPhuTung> phuTung) throws SQLException {
		return trongTransaction(con -> {
			phieuSuaChuaDAO.kiemTraDangSua(con, maPSC, maNV);
			luuChiTiet(con, maPSC, dichVu, phuTung);
			yeuCauXuatKhoDAO.lap(con, maPSC, maNV, phuTung);
			return true;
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
