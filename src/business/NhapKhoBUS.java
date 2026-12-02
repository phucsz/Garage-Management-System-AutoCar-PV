package business;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import dao.NhaCungCapDAO;
import dao.PhieuNhapKhoDAO;
import dao.PhuTungDAO;
import entity.LoPhuTung;
import entity.NhanVien;
import entity.NhaCungCap;
import entity.PhieuNhapKho;
import entity.PhuTung;

public class NhapKhoBUS {
	private static final DateTimeFormatter FMT_MA = DateTimeFormatter.ofPattern("ddMMyyyy");
	private final NhaCungCapDAO nhaCungCapDAO = new NhaCungCapDAO();
	private final PhuTungDAO phuTungDAO = new PhuTungDAO();
	private final PhieuNhapKhoDAO phieuNhapKhoDAO = new PhieuNhapKhoDAO();

	public List<NhaCungCap> layDanhSachNhaCungCap() throws SQLException {
		return nhaCungCapDAO.getAll();
	}

	public String taoMaNhaCungCap() throws SQLException {
		return nhaCungCapDAO.getMaNCCMoi();
	}

	public List<PhuTung> layDanhSachPhuTung() throws SQLException {
		return phuTungDAO.getAll();
	}

	public int laySoThuTuPhieuNhapMoi(LocalDate ngayNhap) throws SQLException {
		return phieuNhapKhoDAO.getSoThuTuLonNhatTrongNgay(ngayNhap) + 1;
	}

	public boolean luuPhieuNhapKho(String maPNK, LocalDate ngayNhap, String maNVLap, String maNCC, String ghiChu,
			List<LoPhuTung> cacLo) throws SQLException {
		String ma = maPNK == null ? "" : maPNK.trim();
		String maNhanVien = maNVLap == null ? "" : maNVLap.trim();
		String maNhaCungCap = maNCC == null ? "" : maNCC.trim();
		String noiDung = ghiChu == null ? "" : ghiChu.trim();
		if (ma.isEmpty() || ngayNhap == null || maNhanVien.isEmpty() || maNhaCungCap.isEmpty()) {
			throw new IllegalArgumentException("Thông tin phiếu nhập kho chưa đầy đủ.");
		}
		if (ma.length() > 50 || noiDung.length() > 500) {
			throw new IllegalArgumentException("Mã phiếu hoặc ghi chú vượt quá độ dài cho phép.");
		}
		if (!ma.matches("PNK" + ngayNhap.format(FMT_MA) + "\\d{3,}")) {
			throw new IllegalArgumentException("Mã phiếu nhập không khớp với ngày nhập.");
		}
		if (ngayNhap.isAfter(LocalDate.now())) {
			throw new IllegalArgumentException("Ngày nhập không được sau ngày hiện tại.");
		}
		if (cacLo == null || cacLo.isEmpty()) {
			throw new IllegalArgumentException("Phiếu nhập kho phải có ít nhất một lô phụ tùng.");
		}

		PhieuNhapKho phieu = new PhieuNhapKho(ma, ngayNhap, new NhanVien(maNhanVien),
				new NhaCungCap(maNhaCungCap), noiDung.isEmpty() ? null : noiDung, new ArrayList<>());
		Set<String> maLoDaCo = new HashSet<>();
		LocalDate homNay = LocalDate.now();
		for (int i = 0; i < cacLo.size(); i++) {
			LoPhuTung lo = cacLo.get(i);
			String maLoMongDoi = "LO" + ma + String.format(Locale.ROOT, "%03d", i + 1);
			if (lo == null || lo.getMaLo() == null || lo.getMaLo().trim().isEmpty()
					|| lo.getMaLo().length() > 50 || !maLoDaCo.add(lo.getMaLo())
					|| !maLoMongDoi.equals(lo.getMaLo())
					|| lo.getPhuTung() == null || lo.getPhuTung().getMaPhuTung() == null
					|| lo.getPhuTung().getMaPhuTung().trim().isEmpty()
					|| lo.getPhuTung().getDonViTinh() == null || lo.getPhuTung().getDonViTinh().trim().isEmpty()
					|| lo.getNgaySanXuat() == null || lo.getHanSuDung() == null
					|| lo.getNgaySanXuat().isAfter(homNay)
					|| lo.getHanSuDung().isBefore(homNay)
					|| lo.getHanSuDung().isBefore(lo.getNgaySanXuat())
					|| lo.getSoLuongNhap() <= 0 || !Double.isFinite(lo.getDonGiaNhap())
					|| lo.getDonGiaNhap() <= 0) {
				throw new IllegalArgumentException("Thông tin một lô phụ tùng không hợp lệ.");
			}
			lo.setSoLuongTon(lo.getSoLuongNhap());
			lo.setPhieuNhapKho(phieu);
			phieu.getChiTietNhapKho().add(lo);
		}

		return phieuNhapKhoDAO.lapPhieuNhapKho(phieu);
	}

	public boolean themNhaCungCap(String maNCC, String tenNCC, String sdt, String email, String diaChi)
			throws SQLException {
		String ma = maNCC == null ? "" : maNCC.trim();
		String ten = tenNCC == null ? "" : tenNCC.trim();
		String dienThoai = sdt == null ? "" : sdt.trim();
		String emailChuanHoa = email == null ? "" : email.trim();
		String diaChiChuanHoa = diaChi == null ? "" : diaChi.trim();
		if (ma.isEmpty() || ten.isEmpty() || dienThoai.isEmpty()) {
			throw new IllegalArgumentException("Mã, tên nhà cung cấp và số điện thoại là bắt buộc.");
		}
		if (ma.length() > 50 || ten.length() > 150 || dienThoai.length() > 15
				|| emailChuanHoa.length() > 100 || diaChiChuanHoa.length() > 255) {
			throw new IllegalArgumentException("Thông tin nhà cung cấp vượt quá độ dài cho phép.");
		}

		NhaCungCap nhaCungCap = new NhaCungCap(ma, ten,
				diaChiChuanHoa.isEmpty() ? null : diaChiChuanHoa,
				emailChuanHoa.isEmpty() ? null : emailChuanHoa, dienThoai);
		return nhaCungCapDAO.insert(nhaCungCap);
	}

}
