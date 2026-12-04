package business;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import dao.PhieuNhapKhoDAO;
import entity.LoPhuTung;
import entity.PhieuNhapKho;

public class TraCuuPhieuNhapKhoBUS {
	private final PhieuNhapKhoDAO phieuNhapKhoDAO = new PhieuNhapKhoDAO();

	public List<PhieuNhapKho> timKiemPhieuNhapKho(String maPNK, LocalDate tuNgay, LocalDate denNgay, String maNVLap,
			String maNCC) throws SQLException {
		if (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) {
			throw new IllegalArgumentException("Ngày bắt đầu không được sau ngày kết thúc.");
		}
		return phieuNhapKhoDAO.timKiem(maPNK, tuNgay, denNgay, maNVLap, maNCC);
	}

	public List<LoPhuTung> layChiTietPhieuNhap(String maPNK) throws SQLException {
		if (maPNK == null || maPNK.trim().isEmpty()) {
			throw new IllegalArgumentException("Mã phiếu nhập kho không hợp lệ.");
		}
		return phieuNhapKhoDAO.layChiTiet(maPNK.trim());
	}
}
