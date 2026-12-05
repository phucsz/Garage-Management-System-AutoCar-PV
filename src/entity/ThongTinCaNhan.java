package entity;

import java.time.LocalDate;

public class ThongTinCaNhan {
	private final String maNV;
	private final String hoTenNV;
	private final LocalDate ngaySinh;
	private final String gioiTinh;
	private final String noiSinh;
	private final String cccd;
	private final String sdt;
	private final String email;
	private final String diaChi;
	private final String trangThai;
	private final String tenVaiTro;

	public ThongTinCaNhan(String maNV, String hoTenNV, LocalDate ngaySinh, String gioiTinh, String noiSinh,
			String cccd, String sdt, String email, String diaChi, String trangThai, String tenVaiTro) {
		this.maNV = maNV;
		this.hoTenNV = hoTenNV;
		this.ngaySinh = ngaySinh;
		this.gioiTinh = gioiTinh;
		this.noiSinh = noiSinh;
		this.cccd = cccd;
		this.sdt = sdt;
		this.email = email;
		this.diaChi = diaChi;
		this.trangThai = trangThai;
		this.tenVaiTro = tenVaiTro;
	}

	public String getMaNV() {
		return maNV;
	}

	public String getHoTenNV() {
		return hoTenNV;
	}

	public LocalDate getNgaySinh() {
		return ngaySinh;
	}

	public String getGioiTinh() {
		return gioiTinh;
	}

	public String getNoiSinh() {
		return noiSinh;
	}

	public String getCccd() {
		return cccd;
	}

	public String getSdt() {
		return sdt;
	}

	public String getEmail() {
		return email;
	}

	public String getDiaChi() {
		return diaChi;
	}

	public String getTrangThai() {
		return trangThai;
	}

	public String getTenVaiTro() {
		return tenVaiTro;
	}
}
