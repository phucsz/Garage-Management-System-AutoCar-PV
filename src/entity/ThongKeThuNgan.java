package entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ThongKeThuNgan {
	private final double tongDoanhThu;
	private final long tongHoaDonDaThanhToan;
	private final List<DoanhThuTheoNgay> doanhThuTheoNgay;
	private final long tongHoaDonChoThanhToan;

	public ThongKeThuNgan(double tongDoanhThu, long tongHoaDonDaThanhToan,
			List<DoanhThuTheoNgay> doanhThuTheoNgay) {
		this(tongDoanhThu, tongHoaDonDaThanhToan, doanhThuTheoNgay, 0);
	}

	public ThongKeThuNgan(double tongDoanhThu, long tongHoaDonDaThanhToan,
			List<DoanhThuTheoNgay> doanhThuTheoNgay, long tongHoaDonChoThanhToan) {
		this.tongDoanhThu = tongDoanhThu;
		this.tongHoaDonDaThanhToan = tongHoaDonDaThanhToan;
		this.doanhThuTheoNgay = Collections.unmodifiableList(new ArrayList<>(doanhThuTheoNgay));
		this.tongHoaDonChoThanhToan = tongHoaDonChoThanhToan;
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

	public long getTongHoaDonChoThanhToan() {
		return tongHoaDonChoThanhToan;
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
