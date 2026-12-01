package entity;

public class ChiTietYeuCauXuatKho {
	private PhieuYeuCauXuatKho phieuYeuCauXuatKho;
	private PhuTung phuTung;
	private int soLuongYeuCau;
	
	public ChiTietYeuCauXuatKho() {
	
	}
	
	public ChiTietYeuCauXuatKho(PhieuYeuCauXuatKho phieuYeuCauXuatKho, PhuTung PhuTung) {
		this.phieuYeuCauXuatKho = phieuYeuCauXuatKho;
		this.phuTung = PhuTung;
	}

	public ChiTietYeuCauXuatKho(PhieuYeuCauXuatKho phieuYeuCauXuatKho, PhuTung PhuTung, int soLuongYeuCau) {
		this.phieuYeuCauXuatKho = phieuYeuCauXuatKho;
		this.phuTung = PhuTung;
		this.soLuongYeuCau = soLuongYeuCau;
	}

	public PhieuYeuCauXuatKho getPhieuYeuCauXuatKho() {
		return phieuYeuCauXuatKho;
	}

	public void setPhieuYeuCauXuatKho(PhieuYeuCauXuatKho phieuYeuCauXuatKho) {
		this.phieuYeuCauXuatKho = phieuYeuCauXuatKho;
	}

	public PhuTung getLoPhuTung() {
		return phuTung;
	}

	public void setLoPhuTung(PhuTung phuTung) {
		this.phuTung = phuTung;
	}

	public int getSoLuongYeuCau() {
		return soLuongYeuCau;
	}

	public void setSoLuongYeuCau(int soLuongYeuCau) {
		this.soLuongYeuCau = soLuongYeuCau;
	}
	
	
}
