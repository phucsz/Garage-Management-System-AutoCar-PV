package entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ThongKeTiepNhanVien {
	private final long tongPhieuTiepNhan;
	private final long tongXeTiepNhan;
	private final long tongKhachTiepNhan;
	private final List<PhieuTiepNhanTheoNgay> phieuTheoNgay;

	public ThongKeTiepNhanVien(long tongPhieuTiepNhan, long tongXeTiepNhan, long tongKhachTiepNhan,
			List<PhieuTiepNhanTheoNgay> phieuTheoNgay) {
		this.tongPhieuTiepNhan = tongPhieuTiepNhan;
		this.tongXeTiepNhan = tongXeTiepNhan;
		this.tongKhachTiepNhan = tongKhachTiepNhan;
		this.phieuTheoNgay = Collections.unmodifiableList(new ArrayList<>(phieuTheoNgay));
	}

	public long getTongPhieuTiepNhan() {
		return tongPhieuTiepNhan;
	}

	public long getTongXeTiepNhan() {
		return tongXeTiepNhan;
	}

	public long getTongKhachTiepNhan() {
		return tongKhachTiepNhan;
	}

	public List<PhieuTiepNhanTheoNgay> getPhieuTheoNgay() {
		return phieuTheoNgay;
	}

	public static class PhieuTiepNhanTheoNgay {
		private final LocalDate ngay;
		private final long soPhieu;

		public PhieuTiepNhanTheoNgay(LocalDate ngay, long soPhieu) {
			this.ngay = ngay;
			this.soPhieu = soPhieu;
		}

		public LocalDate getNgay() {
			return ngay;
		}

		public long getSoPhieu() {
			return soPhieu;
		}
	}
}
