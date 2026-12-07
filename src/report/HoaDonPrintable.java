package report;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.io.IOException;
import java.io.InputStream;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

public final class HoaDonPrintable implements Printable {
	private static final Color NAVY = new Color(25, 55, 85);
	private static final Color BLUE = new Color(34, 105, 163);
	private static final Color LIGHT_BLUE = new Color(232, 241, 248);
	private static final Color BORDER = new Color(205, 214, 222);
	private static final Color MUTED = new Color(92, 102, 112);
	private static final Font BODY = new Font("Dialog", Font.PLAIN, 9);
	private static final Font BODY_BOLD = new Font("Dialog", Font.BOLD, 9);
	private static final Font SMALL = new Font("Dialog", Font.PLAIN, 8);
	private static final Font SECTION = new Font("Dialog", Font.BOLD, 10);
	private static final Font TITLE = new Font("Dialog", Font.BOLD, 19);
	private static final Font BRAND = new Font("Dialog", Font.BOLD, 15);
	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private final HoaDonIn hoaDon;
	private final BufferedImage logo;
	private final LocalDateTime ngayIn = LocalDateTime.now();
	private final NumberFormat fmtTien = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private final NumberFormat fmtVat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

	public HoaDonPrintable(HoaDonIn hoaDon) {
		if (hoaDon == null) {
			throw new IllegalArgumentException("Thông tin hóa đơn không được để trống.");
		}
		this.hoaDon = hoaDon;
		this.logo = docLogo();
		fmtTien.setGroupingUsed(true);
		fmtVat.setMaximumFractionDigits(2);
	}

	@Override
	public int print(java.awt.Graphics graphics, PageFormat pageFormat, int pageIndex) {
		Graphics2D g = (Graphics2D) graphics.create();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g.setFont(BODY);
			List<Page> pages = taoTrang(g, pageFormat);
			if (pageIndex < 0 || pageIndex >= pages.size()) {
				return NO_SUCH_PAGE;
			}
			veTrang(g, pageFormat, pages.get(pageIndex), pageIndex + 1, pages.size());
			return PAGE_EXISTS;
		} finally {
			g.dispose();
		}
	}

	public int getSoTrang(PageFormat pageFormat) {
		BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		try {
			g.setFont(BODY);
			return taoTrang(g, pageFormat).size();
		} finally {
			g.dispose();
		}
	}

	private List<Page> taoTrang(Graphics2D g, PageFormat format) {
		List<Page> pages = new ArrayList<>();
		Page trang = new Page(HEADER_HEIGHT);
		pages.add(trang);
		double width = format.getImageableWidth();
		double bottom = format.getImageableHeight() - 34;
		FontMetrics fm = g.getFontMetrics(BODY);
		int tenWidth = (int) (width * 0.37) - 12;

		themNhom(pages, trang, "DỊCH VỤ SỬA CHỮA", hoaDon.getDichVu(), "Không có dịch vụ", tenWidth, fm, bottom);
		trang = pages.get(pages.size() - 1);
		themNhom(pages, trang, "PHỤ TÙNG ĐÃ SỬ DỤNG", hoaDon.getPhuTung(), "Không có phụ tùng đã sử dụng",
				tenWidth, fm, bottom);
		trang = pages.get(pages.size() - 1);

		if (trang.y + CHIEU_CAO_TONG_KET > bottom) {
			trang = new Page(HEADER_HEIGHT);
			pages.add(trang);
		}
		trang.coTongKet = true;
		return pages;
	}

	private void themNhom(List<Page> pages, Page trang, String tenNhom, List<ChiTietHoaDonIn> dong,
			String rong, int tenWidth, FontMetrics fm, double bottom) {
		int hSection = 23;
		int hHeader = 23;
		int hDongDau = dong.isEmpty() ? 22 : chieuCaoDong(dong.get(0), tenWidth, fm);
		if (trang.y + hSection + hHeader + hDongDau > bottom) {
			trang = new Page(HEADER_HEIGHT);
			pages.add(trang);
		}
		trang.them(DongIn.section(tenNhom, hSection));
		trang.them(DongIn.header(hHeader));

		if (dong.isEmpty()) {
			trang.them(DongIn.empty(rong, 22));
			return;
		}

		for (int i = 0; i < dong.size(); i++) {
			ChiTietHoaDonIn chiTiet = dong.get(i);
			String ten = chiTiet.getTen();
			if (!chiTiet.getDonViTinh().isEmpty()) {
				ten += " (" + chiTiet.getDonViTinh() + ")";
			}
			List<String> dongTen = wrap(ten, fm, tenWidth);
			int h = Math.max(23, dongTen.size() * 12 + 8);
			if (trang.y + h > bottom) {
				trang = trangMoi(pages);
				themTieuDeNhom(trang, tenNhom);
			}
			trang.them(DongIn.item(chiTiet, dongTen, h, i + 1));
		}
	}

	private static int chieuCaoDong(ChiTietHoaDonIn chiTiet, int tenWidth, FontMetrics fm) {
		String ten = chiTiet.getTen();
		if (!chiTiet.getDonViTinh().isEmpty()) {
			ten += " (" + chiTiet.getDonViTinh() + ")";
		}
		return Math.max(23, wrap(ten, fm, tenWidth).size() * 12 + 8);
	}

	private static Page trangMoi(List<Page> pages) {
		Page trang = new Page(HEADER_HEIGHT);
		pages.add(trang);
		return trang;
	}

	private static void themTieuDeNhom(Page trang, String tenNhom) {
		trang.them(DongIn.section(tenNhom, 23));
		trang.them(DongIn.header(23));
	}

	private void veTrang(Graphics2D g, PageFormat format, Page trang, int soTrang, int tongSoTrang) {
		g.setColor(Color.BLACK);
		veDauTrang(g, format.getImageableWidth());
		double width = format.getImageableWidth();
		for (DongIn dong : trang.dong) {
			if (dong.loai == LoaiDong.SECTION) {
				g.setColor(LIGHT_BLUE);
				g.fill(new Rectangle2D.Double(0, dong.y, width, dong.chieuCao));
				g.setColor(NAVY);
				g.setFont(SECTION);
				g.drawString(dong.ten, 7, (float) (dong.y + 15));
			} else if (dong.loai == LoaiDong.HEADER) {
				veTieuDeBang(g, dong.y, width);
			} else if (dong.loai == LoaiDong.EMPTY) {
				g.setColor(Color.WHITE);
				g.fill(new Rectangle2D.Double(0, dong.y, width, dong.chieuCao));
				g.setColor(MUTED);
				g.setFont(SMALL);
				g.drawString(dong.ten, 8, (float) (dong.y + 14));
			} else {
				veDongChiTiet(g, width, dong);
			}
			g.setColor(BORDER);
			g.draw(new Rectangle2D.Double(0, dong.y, width, dong.chieuCao));
		}
		if (trang.coTongKet) {
			veTongKet(g, trang.y, width);
		}
		g.setFont(SMALL);
		g.setColor(MUTED);
		g.drawString("Ngày in: " + FMT_NGAY.format(ngayIn), 0, (float) (format.getImageableHeight() - 9));
		veChuPhai(g, "Trang " + soTrang + "/" + tongSoTrang, width - 3,
				(float) (format.getImageableHeight() - 9));
	}

	private void veDauTrang(Graphics2D g, double width) {
		g.setColor(NAVY);
		if (logo != null) {
			g.drawImage(logo, 0, 0, 58, 42, null);
		}
		g.setFont(BRAND);
		g.drawString("AutoCar PV", logo == null ? 0 : 68, 15);
		g.setFont(SMALL);
		g.setColor(MUTED);
		int brandX = logo == null ? 0 : 68;
		g.drawString("Địa chỉ: 12 Nguyễn Văn Bảo, phường Hạnh Thông", brandX, 29);
		g.drawString("Điện thoại: 0949101885", brandX, 41);

		g.setFont(TITLE);
		g.setColor(NAVY);
		String title = "HÓA ĐƠN THANH TOÁN";
		FontMetrics fm = g.getFontMetrics();
		g.drawString(title, (float) ((width - fm.stringWidth(title)) / 2), 69);
		g.setColor(BLUE);
		g.fill(new Rectangle2D.Double(0, 80, width, 2));

		g.setFont(BODY_BOLD);
		g.setColor(NAVY);
		g.drawString("THÔNG TIN HÓA ĐƠN", 0, 96);
		g.drawString("KHÁCH HÀNG & XE", (float) (width / 2 + 8), 96);
		g.setFont(BODY);
		g.setColor(Color.BLACK);
		String ngayLap = ngay(hoaDon.getNgayLap());
		String ngayTT = hoaDon.getNgayThanhToan() == null ? "—" : ngay(hoaDon.getNgayThanhToan());
		veChuFit(g, "Mã hóa đơn: " + hoaDon.getMaHoaDon(), 0, 111, width / 2 - 12);
		veChuFit(g, "Ngày lập: " + ngayLap, 0, 125, width / 2 - 12);
		veChuFit(g, "Trạng thái: " + hoaDon.getTrangThai(), 0, 139, width / 2 - 12);
		veChuFit(g, "Ngày thanh toán: " + ngayTT, 0, 153, width / 2 - 12);
		veChuFit(g, "Thu ngân: " + hoaDon.getTenNhanVienThuNgan(), 0, 167, width / 2 - 12);

		float khX = (float) (width / 2 + 8);
		veChuFit(g, "Khách hàng: " + hoaDon.getTenKhachHang(), khX, 111, width / 2 - 12);
		veChuFit(g, "Điện thoại: " + hoaDon.getSdtKhachHang(), khX, 125, width / 2 - 12);
		veChuFit(g, "Biển số: " + hoaDon.getBienSoXe(), khX, 139, width / 2 - 12);
		veChuFit(g, "Xe: " + hoaDon.getThongTinXe() + "  •  Phiếu: " + hoaDon.getMaPSC(),
				khX, 153, width / 2 - 12);
		veChuFit(g, "Kỹ thuật viên: " + hoaDon.getTenNhanVienPhuTrach(), khX, 167, width / 2 - 12);
	}

	private static void veTieuDeBang(Graphics2D g, double y, double width) {
		double[] x = cot(width);
		g.setColor(NAVY);
		g.fill(new Rectangle2D.Double(0, y, width, 23));
		g.setFont(BODY_BOLD);
		g.setColor(Color.WHITE);
		String[] headers = { "STT", "Nội dung", "SL", "Đơn giá", "VAT", "Thành tiền" };
		for (int i = 0; i < headers.length; i++) {
			if (i == 0 || i == 2 || i == 4) {
				veChuGiua(g, headers[i], (x[i] + x[i + 1]) / 2, (float) (y + 15));
			} else {
				g.drawString(headers[i], (float) (x[i] + 5), (float) (y + 15));
			}
		}
		g.setColor(BORDER);
		for (double viTri : x) {
			g.draw(new Rectangle2D.Double(viTri, y, 0, 23));
		}
	}

	private void veDongChiTiet(Graphics2D g, double width, DongIn dong) {
		double[] x = cot(width);
		g.setColor(Color.WHITE);
		g.fill(new Rectangle2D.Double(0, dong.y, width, dong.chieuCao));
		g.setColor(Color.BLACK);
		g.setFont(BODY);
		g.drawString(Integer.toString(dong.stt), 7, (float) (dong.y + 15));
		FontMetrics fm = g.getFontMetrics();
		int y = (int) dong.y + 14;
		for (String line : dong.cacDongTen) {
			g.drawString(line, (float) (x[1] + 5), y);
			y += 12;
		}
		veChuGiua(g, Integer.toString(dong.chiTiet.getSoLuong()), (x[2] + x[3]) / 2,
				(float) (dong.y + dong.chieuCao / 2 + fm.getAscent() / 2.0 - 1));
		veChuPhai(g, tien(dong.chiTiet.getDonGia()), x[4] - 4, (float) (dong.y + 15));
		veChuGiua(g, fmtVat.format(dong.chiTiet.getThueSuatVAT()) + "%",
				(x[4] + x[5]) / 2, (float) (dong.y + 15));
		veChuPhai(g, tien(dong.chiTiet.getThanhTien()), x[6] - 4, (float) (dong.y + 15));
		g.setColor(BORDER);
		for (int i = 1; i < x.length - 1; i++) {
			g.draw(new Rectangle2D.Double(x[i], dong.y, 0, dong.chieuCao));
		}
	}

	private void veTongKet(Graphics2D g, double y, double width) {
		g.setColor(NAVY);
		g.setFont(SECTION);
		g.drawString("TỔNG KẾT THANH TOÁN", 0, (float) (y + 15));
		double rowY = y + 25;
		String[][] dong = {
				{ "Tổng tiền dịch vụ", tien(hoaDon.getTongTienDichVu()) },
				{ "Tổng tiền phụ tùng", tien(hoaDon.getTongTienPhuTung()) },
				{ "Tổng tiền trước giảm giá", tien(hoaDon.getTongTienTruocThue()) },
				{ "Thuế VAT", tien(hoaDon.getTongTienThue()) },
				{ "Tiền giảm giá", "-" + tien(hoaDon.getTienGiamGia()) },
				{ "Còn phải thanh toán", "Đã thanh toán".equals(hoaDon.getTrangThai())
						? tien(0) : tien(hoaDon.getTongThanhToan()) }
		};
		g.setFont(BODY);
		g.setColor(Color.BLACK);
		for (String[] muc : dong) {
			g.drawString(muc[0], 0, (float) (rowY + 12));
			veChuPhai(g, muc[1], width - 3, (float) (rowY + 12));
			rowY += 17;
		}
		g.setColor(LIGHT_BLUE);
		g.fill(new Rectangle2D.Double(0, rowY, width, 26));
		g.setFont(SECTION);
		g.setColor(NAVY);
		g.drawString("TỔNG THANH TOÁN", 7, (float) (rowY + 17));
		veChuPhai(g, tien(hoaDon.getTongThanhToan()), width - 7, (float) (rowY + 17));
		rowY += 39;

		g.setFont(BODY_BOLD);
		g.setColor(NAVY);
		String camOn = "Cảm ơn Quý khách đã tin tưởng và sử dụng dịch vụ của AutoCar PV!";
		veChuGiua(g, camOn, width / 2, (float) (rowY + 8));
		rowY += 30;
		g.setFont(BODY);
		g.setColor(Color.BLACK);
		veChuGiua(g, "NGƯỜI LẬP / THANH TOÁN", width * 0.27, (float) (rowY + 8));
		veChuGiua(g, "KHÁCH HÀNG", width * 0.75, (float) (rowY + 8));
		g.setFont(SMALL);
		g.setColor(MUTED);
		veChuGiua(g, hoaDon.getTenNhanVienThuNgan(), width * 0.27, (float) (rowY + 53));
		veChuGiua(g, hoaDon.getTenKhachHang(), width * 0.75, (float) (rowY + 53));
	}

	private static double[] cot(double width) {
		return new double[] { 0, width * 0.07, width * 0.44, width * 0.53, width * 0.73,
				width * 0.83, width };
	}

	private static void veChuPhai(Graphics2D g, String text, double right, float baseline) {
		g.drawString(text, (float) (right - g.getFontMetrics().stringWidth(text)), baseline);
	}

	private static void veChuFit(Graphics2D g, String text, float x, float baseline, double maxWidth) {
		int textWidth = g.getFontMetrics().stringWidth(text);
		if (textWidth <= maxWidth || textWidth == 0) {
			g.drawString(text, x, baseline);
			return;
		}
		Graphics2D fitted = (Graphics2D) g.create();
		try {
			double scale = maxWidth / textWidth;
			fitted.translate(x, 0);
			fitted.scale(scale, 1);
			fitted.drawString(text, 0, baseline);
		} finally {
			fitted.dispose();
		}
	}

	private static void veChuGiua(Graphics2D g, String text, double center, float baseline) {
		g.drawString(text, (float) (center - g.getFontMetrics().stringWidth(text) / 2.0), baseline);
	}

	private String tien(double amount) {
		return fmtTien.format(Math.round(amount)) + " đ";
	}

	private static String ngay(LocalDateTime date) {
		return date == null ? "—" : FMT_NGAY.format(date);
	}

	private static List<String> wrap(String text, FontMetrics fm, int width) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.trim().split("\\s+")) {
			if (line.length() > 0 && fm.stringWidth(line + " " + word) > width) {
				lines.add(line.toString());
				line.setLength(0);
			}
			if (fm.stringWidth(word) <= width) {
				if (line.length() > 0) {
					line.append(' ');
				}
				line.append(word);
			} else {
				for (int i = 0; i < word.length(); i++) {
					String candidate = line.toString() + word.charAt(i);
					if (line.length() > 0 && fm.stringWidth(candidate) > width) {
						lines.add(line.toString());
						line.setLength(0);
					}
					line.append(word.charAt(i));
				}
			}
		}
		if (line.length() > 0 || lines.isEmpty()) {
			lines.add(line.toString());
		}
		return lines;
	}

	private static BufferedImage docLogo() {
		try (InputStream input = HoaDonPrintable.class.getResourceAsStream("/images/logo-3-primary.png")) {
			return input == null ? null : ImageIO.read(input);
		} catch (IOException e) {
			throw new IllegalStateException("Không thể đọc logo gara.", e);
		}
	}

	private static final int HEADER_HEIGHT = 184;
	private static final int CHIEU_CAO_TONG_KET = 265;

	private enum LoaiDong { SECTION, HEADER, EMPTY, ITEM }

	private static final class Page {
		final List<DongIn> dong = new ArrayList<>();
		double y;
		boolean coTongKet;

		Page(double y) {
			this.y = y;
		}

		void them(DongIn line) {
			dong.add(line.taiY(y));
			y += line.chieuCao;
		}
	}

	private static final class DongIn {
		final LoaiDong loai;
		final double y;
		final int chieuCao;
		final String ten;
		final ChiTietHoaDonIn chiTiet;
		final List<String> cacDongTen;
		final int stt;

		private DongIn(LoaiDong loai, double y, int chieuCao, String ten, ChiTietHoaDonIn chiTiet,
				List<String> cacDongTen, int stt) {
			this.loai = loai;
			this.y = y;
			this.chieuCao = chieuCao;
			this.ten = ten;
			this.chiTiet = chiTiet;
			this.cacDongTen = cacDongTen;
			this.stt = stt;
		}

		static DongIn section(String ten, int height) {
			return new DongIn(LoaiDong.SECTION, 0, height, ten, null, null, 0);
		}

		static DongIn header(int height) {
			return new DongIn(LoaiDong.HEADER, 0, height, "", null, null, 0);
		}

		static DongIn empty(String message, int height) {
			return new DongIn(LoaiDong.EMPTY, 0, height, message, null, null, 0);
		}

		static DongIn item(ChiTietHoaDonIn item, List<String> nameLines, int height, int index) {
			return new DongIn(LoaiDong.ITEM, 0, height, "", item, nameLines, index);
		}

		DongIn taiY(double position) {
			return new DongIn(loai, position, chieuCao, ten, chiTiet, cacDongTen, stt);
		}
	}
}
