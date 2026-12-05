package entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ThongKeKyThuatVien {
	private final long tongCongViec;
	private final long congViecHoanThanh;
	private final long congViecDangThucHien;
	private final long congViecChoBatDau;
	private final List<CongViecHoanThanhTheoNgay> congViecTheoNgay;

	public ThongKeKyThuatVien(long tongCongViec, long congViecHoanThanh, long congViecDangThucHien,
			long congViecChoBatDau, List<CongViecHoanThanhTheoNgay> congViecTheoNgay) {
		this.tongCongViec = tongCongViec;
		this.congViecHoanThanh = congViecHoanThanh;
		this.congViecDangThucHien = congViecDangThucHien;
		this.congViecChoBatDau = congViecChoBatDau;
		this.congViecTheoNgay = Collections.unmodifiableList(new ArrayList<>(congViecTheoNgay));
	}

	public long getTongCongViec() {
		return tongCongViec;
	}

	public long getCongViecHoanThanh() {
		return congViecHoanThanh;
	}

	public long getCongViecDangThucHien() {
		return congViecDangThucHien;
	}

	public long getCongViecChoBatDau() {
		return congViecChoBatDau;
	}

	public List<CongViecHoanThanhTheoNgay> getCongViecTheoNgay() {
		return congViecTheoNgay;
	}

	public static class CongViecHoanThanhTheoNgay {
		private final LocalDate ngay;
		private final long soCongViec;

		public CongViecHoanThanhTheoNgay(LocalDate ngay, long soCongViec) {
			this.ngay = ngay;
			this.soCongViec = soCongViec;
		}

		public LocalDate getNgay() {
			return ngay;
		}

		public long getSoCongViec() {
			return soCongViec;
		}
	}
}
