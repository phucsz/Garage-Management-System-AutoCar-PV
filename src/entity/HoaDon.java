package entity;

import java.time.LocalDateTime;
import java.util.ArrayList;

public class HoaDon {
	private String maHoaDon;
	private LocalDateTime ngayLap;
	private String hinhThucThanhToan;
	private String trangThai;
	private PhieuSuaChua phieuSuaChua;
	private NhanVien nhanVienThuNgan;
	private KhachHang khachHang;
	private ChuongTrinhKhuyenMai chuongTrinhKhuyenMai;
	private LocalDateTime ngayThanhToan;

	public HoaDon() {
	}

	public HoaDon(String maHoaDon) {
		this.maHoaDon = maHoaDon;
	}

	public HoaDon(String maHoaDon, LocalDateTime ngayLap, String hinhThucThanhToan, String trangThai,
			PhieuSuaChua phieuSuaChua, NhanVien nhanVienThuNgan, KhachHang khachHang,
			ChuongTrinhKhuyenMai chuongTrinhKhuyenMai, LocalDateTime ngayThanhToan) {
		this.maHoaDon = maHoaDon;
		this.ngayLap = ngayLap;
		this.hinhThucThanhToan = hinhThucThanhToan;
		this.trangThai = trangThai;
		this.phieuSuaChua = phieuSuaChua;
		this.nhanVienThuNgan = nhanVienThuNgan;
		this.khachHang = khachHang;
		this.chuongTrinhKhuyenMai = chuongTrinhKhuyenMai;
		this.ngayThanhToan = ngayThanhToan;
	}

	public String getMaHoaDon() {return maHoaDon;}
	public void setMaHoaDon(String maHoaDon) {this.maHoaDon = maHoaDon;	}
	public LocalDateTime getNgayLap() { return ngayLap;	}
	public void setNgayLap(LocalDateTime ngayLap) { this.ngayLap = ngayLap;	}
	public String getHinhThucThanhToan() { 	return hinhThucThanhToan;	}
	public void setHinhThucThanhToan(String hinhThucThanhToan) { this.hinhThucThanhToan = hinhThucThanhToan;}
	public String getTrangThai() { return trangThai;}
	public void setTrangThai(String trangThai) { this.trangThai = trangThai;}
	public PhieuSuaChua getPhieuSuaChua() { return phieuSuaChua;}
	public void setPhieuSuaChua(PhieuSuaChua phieuSuaChua) { this.phieuSuaChua = phieuSuaChua;}
	public NhanVien getNhanVienThuNgan() { return nhanVienThuNgan;}
	public void setNhanVienThuNgan(NhanVien nhanVienThuNgan) { this.nhanVienThuNgan = nhanVienThuNgan;}
	public KhachHang getKhachHang() { return khachHang;	}
	public void setKhachHang(KhachHang khachHang) { this.khachHang = khachHang;	}
	public ChuongTrinhKhuyenMai getChuongTrinhKhuyenMai() { return chuongTrinhKhuyenMai;}
	public void setChuongTrinhKhuyenMai(ChuongTrinhKhuyenMai chuongTrinhKhuyenMai) {this.chuongTrinhKhuyenMai = chuongTrinhKhuyenMai;}
	public LocalDateTime getNgayThanhToan() {return ngayThanhToan;}
	public void setNgayThanhToan(LocalDateTime ngayThanhToan) {this.ngayThanhToan = ngayThanhToan;}


	public double getTongTienTruocThue() {
		if (phieuSuaChua == null) {
			return 0;
		}
		double tongTien=0;
		ArrayList<ChiTietDichVu> ctdv = phieuSuaChua.getChiTietDichVu();
		if (ctdv != null) {
			for (ChiTietDichVu dv : ctdv) {
				if (dv != null) {
					tongTien += dv.tinhThanhTien();
				}
			}
		}
		ArrayList<ChiTietPhuTung> ctpt = phieuSuaChua.getChiTietPhuTung();
		if (ctpt != null) {
			for (ChiTietPhuTung pt : ctpt) {
				if (pt != null) {
					tongTien += pt.tinhThanhTien();
				}
			}
		}
		return tongTien;
	}

	public double tinhTongThueGTGT() {
		if (phieuSuaChua == null) return 0;
		double tongThue = 0;
		if (phieuSuaChua.getChiTietDichVu() != null) {
			for (ChiTietDichVu ctdv : phieuSuaChua.getChiTietDichVu()) {
				if (ctdv != null) {
					tongThue += ctdv.tinhTienThueVAT();
				}
			}
		}
		if (phieuSuaChua.getChiTietPhuTung() != null) {
			for (ChiTietPhuTung ctpt : phieuSuaChua.getChiTietPhuTung()) {
				if (ctpt != null) {
					tongThue += ctpt.tinhTienThueVAT();
				}
			}
		}
		return tongThue;
	}
	public double getTienGiamGia() {
		return chuongTrinhKhuyenMai == null ? 0 : chuongTrinhKhuyenMai.getGiaTriKhuyenMai();
	}

	public double getSoTienGiamGia() {
		if (chuongTrinhKhuyenMai == null) {
			return 0;
		}
		double tongTienTruocGiam = getTongTienTruocThue();
		if ("Phần trăm".equalsIgnoreCase(chuongTrinhKhuyenMai.getLoaiKhuyenMai())) {
			return tongTienTruocGiam * Math.max(0, getTienGiamGia()) / 100;
		}
		return Math.min(tongTienTruocGiam, Math.max(0, getTienGiamGia()));
	}

	public double getTongTienThanhToan() {
		return Math.max(0, getTongTienTruocThue() + tinhTongThueGTGT() - getSoTienGiamGia());
	}
}
