package report;

public final class ChiTietHoaDonIn {
	private final String ten;
	private final int soLuong;
	private final String donViTinh;
	private final double donGia;
	private final double thueSuatVAT;
	private final double thanhTien;

	public ChiTietHoaDonIn(String ten, int soLuong, String donViTinh, double donGia, double thueSuatVAT) {
		this.ten = ten == null ? "" : ten;
		this.soLuong = soLuong;
		this.donViTinh = donViTinh == null ? "" : donViTinh;
		this.donGia = donGia;
		this.thueSuatVAT = thueSuatVAT;
		this.thanhTien = donGia * soLuong;
	}

	public String getTen() { return ten; }
	public int getSoLuong() { return soLuong; }
	public String getDonViTinh() { return donViTinh; }
	public double getDonGia() { return donGia; }
	public double getThueSuatVAT() { return thueSuatVAT; }
	public double getThanhTien() { return thanhTien; }
}
