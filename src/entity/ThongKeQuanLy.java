package entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ThongKeQuanLy {
	private final double tongDoanhThu;
	private final long tongPhieuTiepNhan;
	private final long tongPhieuSuaChua;
	private final long tongHoaDonDaThanhToan;
	private final List<DoanhThuTheoNgay> doanhThuTheoNgay;
	private final List<DichVuSuDung> topDichVu;

	public ThongKeQuanLy(double tongDoanhThu, long tongPhieuTiepNhan, long tongPhieuSuaChua,
			long tongHoaDonDaThanhToan, List<DoanhThuTheoNgay> doanhThuTheoNgay, List<DichVuSuDung> topDichVu) {
		this.tongDoanhThu = tongDoanhThu;
		this.tongPhieuTiepNhan = tongPhieuTiepNhan;
		this.tongPhieuSuaChua = tongPhieuSuaChua;
		this.tongHoaDonDaThanhToan = tongHoaDonDaThanhToan;
		this.doanhThuTheoNgay = Collections.unmodifiableList(new ArrayList<>(doanhThuTheoNgay));
		this.topDichVu = Collections.unmodifiableList(new ArrayList<>(topDichVu));
	}

	public double getTongDoanhThu() {
		return tongDoanhThu;
	}

	public long getTongPhieuTiepNhan() {
		return tongPhieuTiepNhan;
	}

	public long getTongPhieuSuaChua() {
		return tongPhieuSuaChua;
	}

	public long getTongHoaDonDaThanhToan() {
		return tongHoaDonDaThanhToan;
	}

	public List<DoanhThuTheoNgay> getDoanhThuTheoNgay() {
		return doanhThuTheoNgay;
	}

	public List<DichVuSuDung> getTopDichVu() {
		return topDichVu;
	}

	public static class DoanhThuTheoNgay {
		private final LocalDate ngay;
		private final double doanhThu;

		public DoanhThuTheoNgay(LocalDate ngay, double doanhThu) {
			this.ngay = ngay;
			this.doanhThu = doanhThu;
		}

		public LocalDate getNgay() {
			return ngay;
		}

		public double getDoanhThu() {
			return doanhThu;
		}
	}

	public static class DichVuSuDung {
		private final String tenDichVu;
		private final long soLuotSuDung;

		public DichVuSuDung(String tenDichVu, long soLuotSuDung) {
			this.tenDichVu = tenDichVu;
			this.soLuotSuDung = soLuotSuDung;
		}

		public String getTenDichVu() {
			return tenDichVu;
		}

		public long getSoLuotSuDung() {
			return soLuotSuDung;
		}
	}
}
