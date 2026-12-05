package entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ThongKeThuNgan {
	private final double tongDoanhThu;
	private final long tongHoaDonDaThanhToan;
	private final List<DoanhThuTheoNgay> doanhThuTheoNgay;

	public ThongKeThuNgan(double tongDoanhThu, long tongHoaDonDaThanhToan,
			List<DoanhThuTheoNgay> doanhThuTheoNgay) {
		this.tongDoanhThu = tongDoanhThu;
		this.tongHoaDonDaThanhToan = tongHoaDonDaThanhToan;
		this.doanhThuTheoNgay = Collections.unmodifiableList(new ArrayList<>(doanhThuTheoNgay));
	}

	public double getTongDoanhThu() {
		return tongDoanhThu;
	}

	public long getTongHoaDonDaThanhToan() {
		return tongHoaDonDaThanhToan;
	}

	public List<DoanhThuTheoNgay> getDoanhThuTheoNgay() {
		return doanhThuTheoNgay;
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
}
