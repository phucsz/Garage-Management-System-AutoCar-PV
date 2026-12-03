package business;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import dao.DichVuDAO;
import dao.PhieuSuaChuaDAO;
import dao.PhuTungDAO;
import entity.ChiTietDichVu;
import entity.ChiTietPhuTung;
import entity.DichVu;
import entity.NhanVien;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.PhuTung;

public class LapPhieuSuaChuaBUS {
	private static final DateTimeFormatter FMT_MA = DateTimeFormatter.ofPattern("ddMMyyyy");
	private final PhieuSuaChuaDAO phieuSuaChuaDAO = new PhieuSuaChuaDAO();
	private final DichVuDAO dichVuDAO = new DichVuDAO();
	private final PhuTungDAO phuTungDAO = new PhuTungDAO();

	public PhieuTiepNhan layThongTinPhieuTiepNhan(String maPTN, String maNV) throws SQLException {
		if (maPTN == null || maPTN.trim().isEmpty() || maNV == null || maNV.trim().isEmpty()) {
			return null;
		}
		return phieuSuaChuaDAO.getThongTinPhieuTiepNhanChoLap(maPTN.trim(), maNV.trim());
	}

	public String taoMaPhieuSuaChuaMoi(LocalDate ngay) throws SQLException {
		if (ngay == null) {
			throw new IllegalArgumentException("Ngày lập phiếu không hợp lệ.");
		}
		return "PSC" + ngay.format(FMT_MA)
				+ String.format(Locale.ROOT, "%03d", phieuSuaChuaDAO.getSoThuTuLonNhatTrongNgay(ngay) + 1);
	}

	public List<DichVu> layDanhSachDichVu() throws SQLException {
		return dichVuDAO.getAll();
	}

	public List<PhuTung> layDanhSachPhuTung() throws SQLException {
		return phuTungDAO.getAll();
	}

	public boolean lapPhieuSuaChua(String maPSC, String maPTN, String maNVPhuTrach,
			List<ChiTietDichVu> dichVu, List<ChiTietPhuTung> phuTung) throws SQLException {
		String ma = maPSC == null ? "" : maPSC.trim();
		String maTiepNhan = maPTN == null ? "" : maPTN.trim();
		String maNhanVien = maNVPhuTrach == null ? "" : maNVPhuTrach.trim();
		if (ma.isEmpty() || maTiepNhan.isEmpty() || maNhanVien.isEmpty()) {
			throw new IllegalArgumentException("Thiếu thông tin phiếu tiếp nhận hoặc kỹ thuật viên.");
		}
		if (!ma.matches("PSC" + LocalDate.now().format(FMT_MA) + "\\d{3,}")) {
			throw new IllegalArgumentException("Mã phiếu sửa chữa không hợp lệ hoặc không phải ngày hiện tại.");
		}
		if (dichVu == null || phuTung == null) {
			throw new IllegalArgumentException("Danh sách dịch vụ và phụ tùng không hợp lệ.");
		}

		Set<String> maDichVuDaCo = new HashSet<>();
		for (ChiTietDichVu ct : dichVu) {
			if (ct == null || ct.getDichVu() == null || ct.getDichVu().getMaDichVu() == null
					|| ct.getDichVu().getMaDichVu().trim().isEmpty()
					|| !maDichVuDaCo.add(ct.getDichVu().getMaDichVu())
					|| ct.getSoLuong() <= 0 || !Double.isFinite(ct.getDonGia()) || ct.getDonGia() < 0
					|| !Double.isFinite(ct.getThueSuatVAT()) || ct.getThueSuatVAT() < 0
					|| ct.getThueSuatVAT() > 100) {
				throw new IllegalArgumentException("Dữ liệu dịch vụ không hợp lệ.");
			}
		}

		Set<String> maPhuTungDaCo = new HashSet<>();
		for (ChiTietPhuTung ct : phuTung) {
			if (ct == null || ct.getPhuTung() == null || ct.getPhuTung().getMaPhuTung() == null
					|| ct.getPhuTung().getMaPhuTung().trim().isEmpty()
					|| !maPhuTungDaCo.add(ct.getPhuTung().getMaPhuTung())
					|| ct.getSoLuongDuKien() <= 0 || !Double.isFinite(ct.getDonGia()) || ct.getDonGia() < 0
					|| !Double.isFinite(ct.getThueSuatVAT()) || ct.getThueSuatVAT() < 0
					|| ct.getThueSuatVAT() > 100) {
				throw new IllegalArgumentException("Dữ liệu phụ tùng không hợp lệ.");
			}
		}

		PhieuSuaChua phieu = new PhieuSuaChua(ma, null, "Đang sửa chữa",
				new PhieuTiepNhan(maTiepNhan), new NhanVien(maNhanVien),
				new ArrayList<>(phuTung), new ArrayList<>(dichVu));
		return phieuSuaChuaDAO.lapPhieuSuaChua(phieu);
	}
}
