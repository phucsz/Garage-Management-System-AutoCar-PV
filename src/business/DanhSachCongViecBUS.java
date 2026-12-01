package business;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

import dao.PhieuSuaChuaDAO;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;

public class DanhSachCongViecBUS {
	private final PhieuSuaChuaDAO psc_dao = new PhieuSuaChuaDAO();
	
	public ArrayList<PhieuSuaChua> getPSCTrongTuan(String maNV, String tuKhoa, LocalDate tuNgay,
			LocalDate denNgay) throws SQLException{
		return psc_dao.getPhieuSuaChuaTrongTuan(maNV, tuKhoa, tuNgay, denNgay);
	}

	public ArrayList<PhieuTiepNhan> getPTNChoLapPhieuTrongTuan(String maNV, String tuKhoa, LocalDate tuNgay,
			LocalDate denNgay) throws SQLException {
		return psc_dao.getPhieuTiepNhanChoLapPhieuTrongTuan(maNV, tuKhoa, tuNgay, denNgay);
	}
}
