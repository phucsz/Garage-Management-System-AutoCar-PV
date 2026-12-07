package report;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class HoaDonIn {
	private final String maHoaDon;
	private final LocalDateTime ngayLap;
	private final LocalDateTime ngayThanhToan;
	private final String trangThai;
	private final String maPSC;
	private final String tenKhachHang;
	private final String sdtKhachHang;
	private final String bienSoXe;
	private final String thongTinXe;
	private final String tenNhanVienPhuTrach;
	private final String tenNhanVienThuNgan;
	private final List<ChiTietHoaDonIn> dichVu;
	private final List<ChiTietHoaDonIn> phuTung;
	private final double tongTienDichVu;
	private final double tongTienPhuTung;
	private final double tongTienTruocThue;
	private final double tongTienThue;
	private final double tienGiamGia;
	private final double tongThanhToan;

	public HoaDonIn(String maHoaDon, LocalDateTime ngayLap, LocalDateTime ngayThanhToan, String trangThai,
			String maPSC, String tenKhachHang, String sdtKhachHang, String bienSoXe, String thongTinXe,
			String tenNhanVienPhuTrach, String tenNhanVienThuNgan, List<ChiTietHoaDonIn> dichVu,
			List<ChiTietHoaDonIn> phuTung, double tongTienDichVu, double tongTienPhuTung,
			double tongTienTruocThue, double tongTienThue, double tienGiamGia, double tongThanhToan) {
		this.maHoaDon = giaTri(maHoaDon);
		this.ngayLap = ngayLap;
		this.ngayThanhToan = ngayThanhToan;
		this.trangThai = giaTri(trangThai);
		this.maPSC = giaTri(maPSC);
		this.tenKhachHang = giaTri(tenKhachHang);
		this.sdtKhachHang = giaTri(sdtKhachHang);
		this.bienSoXe = giaTri(bienSoXe);
		this.thongTinXe = giaTri(thongTinXe);
		this.tenNhanVienPhuTrach = giaTri(tenNhanVienPhuTrach);
		this.tenNhanVienThuNgan = giaTri(tenNhanVienThuNgan);
		this.dichVu = Collections.unmodifiableList(new ArrayList<>(dichVu));
		this.phuTung = Collections.unmodifiableList(new ArrayList<>(phuTung));
		this.tongTienDichVu = tongTienDichVu;
		this.tongTienPhuTung = tongTienPhuTung;
		this.tongTienTruocThue = tongTienTruocThue;
		this.tongTienThue = tongTienThue;
		this.tienGiamGia = tienGiamGia;
		this.tongThanhToan = tongThanhToan;
	}

	private static String giaTri(String value) {
		return value == null || value.trim().isEmpty() ? "—" : value.trim();
	}

	public String getMaHoaDon() { return maHoaDon; }
	public LocalDateTime getNgayLap() { return ngayLap; }
	public LocalDateTime getNgayThanhToan() { return ngayThanhToan; }
	public String getTrangThai() { return trangThai; }
	public String getMaPSC() { return maPSC; }
	public String getTenKhachHang() { return tenKhachHang; }
	public String getSdtKhachHang() { return sdtKhachHang; }
	public String getBienSoXe() { return bienSoXe; }
	public String getThongTinXe() { return thongTinXe; }
	public String getTenNhanVienPhuTrach() { return tenNhanVienPhuTrach; }
	public String getTenNhanVienThuNgan() { return tenNhanVienThuNgan; }
	public List<ChiTietHoaDonIn> getDichVu() { return dichVu; }
	public List<ChiTietHoaDonIn> getPhuTung() { return phuTung; }
	public double getTongTienDichVu() { return tongTienDichVu; }
	public double getTongTienPhuTung() { return tongTienPhuTung; }
	public double getTongTienTruocThue() { return tongTienTruocThue; }
	public double getTongTienThue() { return tongTienThue; }
	public double getTienGiamGia() { return tienGiamGia; }
	public double getTongThanhToan() { return tongThanhToan; }
}
