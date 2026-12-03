package business;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import connectDB.ConnectDB;
import dao.ChiTietYeuCauXuatKhoDAO;
import dao.PhieuYeuCauXuatKhoDAO;
import entity.ChiTietYeuCauXuatKho;
import entity.PhieuYeuCauXuatKho;

public class DuyetYeuCauXuatKhoBUS {
	@FunctionalInterface
	private interface TransactionWork<T> {
		T execute(Connection con) throws SQLException;
	}

	private final PhieuYeuCauXuatKhoDAO phieuDAO = new PhieuYeuCauXuatKhoDAO();
	private final ChiTietYeuCauXuatKhoDAO chiTietDAO = new ChiTietYeuCauXuatKhoDAO();

	public List<PhieuYeuCauXuatKho> timYeuCau(String tuKhoa, String kyThuat, LocalDate ngay, String trangThai)
			throws SQLException {
		if (!"Chờ duyệt".equals(trangThai) && !"Đã duyệt".equals(trangThai)) {
			throw new SQLException("Trạng thái tra cứu yêu cầu xuất kho không hợp lệ.");
		}
		return phieuDAO.timYeuCau(connection(), tuKhoa, kyThuat, ngay, trangThai);
	}

	public List<ChiTietYeuCauXuatKho> layChiTietYeuCau(String maYCXK) throws SQLException {
		if (maYCXK == null || maYCXK.trim().isEmpty()) {
			throw new SQLException("Mã yêu cầu xuất kho không hợp lệ.");
		}
		return chiTietDAO.layChiTiet(connection(), maYCXK);
	}

	public boolean duyetYeuCau(String maYCXK, String maNVDuyet) throws SQLException {
		if (maYCXK == null || maYCXK.trim().isEmpty()
				|| maNVDuyet == null || maNVDuyet.trim().isEmpty()) {
			throw new SQLException("Thiếu mã phiếu yêu cầu hoặc mã nhân viên duyệt.");
		}
		return trongTransaction(con -> {
			String maPSC = phieuDAO.getMaPSCChoDuyet(con, maYCXK);
			((ChiTietYeuCauXuatKhoDAO) chiTietDAO).capPhatTheoLo(con, maYCXK, maPSC);
			phieuDAO.duyet(con, maYCXK, maNVDuyet);
			return true;
		});
	}

	private Connection connection() throws SQLException {
		Connection con = ConnectDB.getConnection();
		if (con == null || con.isClosed()) {
			ConnectDB.getInstance().connect();
			con = ConnectDB.getConnection();
		}
		if (con == null || con.isClosed()) {
			throw new SQLException("Không thể kết nối cơ sở dữ liệu.");
		}
		return con;
	}

	private <T> T trongTransaction(TransactionWork<T> work) throws SQLException {
		Connection con = connection();
		boolean autoCommit = con.getAutoCommit();
		con.setAutoCommit(false);
		try {
			T ketQua = work.execute(con);
			con.commit();
			return ketQua;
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
