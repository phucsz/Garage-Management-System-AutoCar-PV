package gui;

import static gui.UITheme.*;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import business.BaoCaoQuanLyBUS;
import entity.ThongKeQuanLy;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.HorizontalBarChart;
import org.knowm.xchart.HorizontalBarChartBuilder;
import org.knowm.xchart.XChartPanel;
import org.knowm.xchart.style.AxesChartStyler;

public class BaoCaoQuanLyGUI extends JPanel {
	private static final long serialVersionUID = 1L;
	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);
	private static final DateTimeFormatter FMT_NGAY_BIEU_DO = DateTimeFormatter.ofPattern("dd/MM");
	private static final NumberFormat FMT_TIEN = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final NumberFormat FMT_SO_LUONG = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final Font FONT_BIEU_DO = new Font(FONT_NAME, Font.PLAIN, 11);
	private static final Color MAU_LUOI_BIEU_DO = new Color(230, 237, 245);

	private final BaoCaoQuanLyBUS baoCaoBUS = new BaoCaoQuanLyBUS();
	private NgayChonField dtTuNgay;
	private NgayChonField dtDenNgay;
	private JPanel pnlKetQua;
	private JPanel pnlKPI;
	private JPanel pnlBieuDo;
	private JPanel pnlBieuDoDoanhThu;
	private JPanel pnlBieuDoTopDichVu;
	private JLabel lblTongDoanhThu;
	private JLabel lblTongPhieuTiepNhan;
	private JLabel lblTongPhieuSuaChua;
	private JLabel lblTongHoaDonDaThanhToan;

	public BaoCaoQuanLyGUI() {
		setLayout(new BorderLayout());
		setBackground(BG);

		ScrollablePanel noiDung = new ScrollablePanel(new BorderLayout(0, 16));
		noiDung.setBackground(BG);
		noiDung.setBorder(new EmptyBorder(22, 28, 28, 28));
		noiDung.add(taoTieuDeTrang(), BorderLayout.NORTH);

		JPanel cacThe = new JPanel();
		cacThe.setOpaque(false);
		cacThe.setLayout(new BoxLayout(cacThe, BoxLayout.Y_AXIS));
		cacThe.add(taoThePhamViBaoCao());

		pnlKPI = taoKhuVucKPI();
		pnlBieuDo = taoKhuVucBieuDo();
		pnlKetQua = new JPanel();
		pnlKetQua.setOpaque(false);
		pnlKetQua.setLayout(new BoxLayout(pnlKetQua, BoxLayout.Y_AXIS));
		pnlKetQua.add(pnlKPI);
		pnlKetQua.add(Box.createVerticalStrut(16));
		pnlKetQua.add(pnlBieuDo);
		pnlKetQua.setVisible(false);
		pnlKetQua.setAlignmentX(Component.LEFT_ALIGNMENT);
		cacThe.add(Box.createVerticalStrut(16));
		cacThe.add(pnlKetQua);
		noiDung.add(cacThe, BorderLayout.CENTER);

		JScrollPane scroll = new JScrollPane(noiDung, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(null);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		add(scroll, BorderLayout.CENTER);

		datLai();
		addComponentListener(new ComponentAdapter() {
			@Override
			public void componentShown(ComponentEvent e) {
				datLai();
			}
		});
	}

	private JPanel taoTieuDeTrang() {
		JPanel header = new JPanel(new BorderLayout());
		header.setOpaque(false);

		JPanel tieuDe = new JPanel();
		tieuDe.setOpaque(false);
		tieuDe.setLayout(new BoxLayout(tieuDe, BoxLayout.Y_AXIS));
		JLabel lblTitle = new JLabel("Báo cáo thống kê");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		JLabel lblSub = new JLabel("Tổng hợp doanh thu thực thu và hiệu quả vận hành theo khoảng thời gian lựa chọn.");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);
		header.add(tieuDe, BorderLayout.WEST);

		ActionButton btnTrangChu = new ActionButton("Trang chủ quản lý", ActionButton.KIEU_VIEN_XANH, IMG_QUAY_LAI);
		btnTrangChu.addActionListener(e -> {
			Window window = SwingUtilities.getWindowAncestor(this);
			if (window instanceof TrangChuBaseGUI trangChu) {
				trangChu.hienThi(TrangChuBaseGUI.KEY_TRANG_CHU);
			}
		});
		JPanel nutTrangChu = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		nutTrangChu.setOpaque(false);
		nutTrangChu.add(btnTrangChu);
		header.add(nutTrangChu, BorderLayout.EAST);
		return header;
	}

	private CardPanel taoThePhamViBaoCao() {
		CardPanel card = new CardPanel("Phạm vi báo cáo", "");
		card.getBody().setBorder(new EmptyBorder(14, 20, 16, 20));

		dtTuNgay = new NgayChonField();
		dtDenNgay = new NgayChonField();
		ActionButton btnXemBaoCao = new ActionButton("Xem báo cáo", ActionButton.KIEU_CHINH, IMG_BAO_CAO);
		ActionButton btnDatLai = new ActionButton("Đặt lại", ActionButton.KIEU_VIEN_XANH, IMG_DAT_LAI);
		btnXemBaoCao.setPreferredSize(new Dimension(146, 36));
		btnDatLai.setPreferredSize(new Dimension(108, 36));
		btnXemBaoCao.addActionListener(e -> xemBaoCao());
		btnDatLai.addActionListener(e -> datLai());

		JPanel form = new JPanel(new GridBagLayout());
		form.setOpaque(false);
		themO(form, labeled("Từ ngày", dtTuNgay), 0, 10, 16);
		themO(form, labeled("Đến ngày", dtDenNgay), 1, 10, 16);
		themO(form, labeledFixed(" ", btnXemBaoCao), 2, 1, 2);
		themO(form, labeledFixed(" ", btnDatLai), 3, 1, 0);
		card.getBody().add(form, BorderLayout.CENTER);
		return card;
	}

	private JPanel taoKhuVucKPI() {
		JPanel row = new JPanel(new GridLayout(1, 4, 12, 0));
		row.setOpaque(false);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setPreferredSize(new Dimension(0, 116));
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 116));

		lblTongDoanhThu = new JLabel("0 đ");
		lblTongPhieuTiepNhan = new JLabel("0");
		lblTongPhieuSuaChua = new JLabel("0");
		lblTongHoaDonDaThanhToan = new JLabel("0");
		row.add(taoTheKPI("Tổng doanh thu", lblTongDoanhThu, IMG_DOANH_THU));
		row.add(taoTheKPI("Tổng phiếu tiếp nhận đã lập", lblTongPhieuTiepNhan, IMG_TONG_PTN));
		row.add(taoTheKPI("Tổng phiếu sửa chữa đã lập", lblTongPhieuSuaChua, IMG_TONG_PSC));
		row.add(taoTheKPI("Tổng hóa đơn đã thanh toán", lblTongHoaDonDaThanhToan, IMG_HD_TT));
		return row;
	}

	private JPanel taoTheKPI(String tieuDe, JLabel lblGiaTri, String iconPath) {
		RoundedPanel card = new RoundedPanel(12, Color.WHITE);
		card.setLayout(new BorderLayout(0, 10));
		card.setBorder(new javax.swing.border.CompoundBorder(new LineBorder(CARD_BORDER, 1, true),
				new EmptyBorder(12, 14, 12, 14)));

		JPanel hangTieuDe = new JPanel(new BorderLayout(10, 0));
		hangTieuDe.setOpaque(false);
		RoundedPanel nenIcon = new RoundedPanel(18, PRIMARY_LIGHT);
		nenIcon.setLayout(new GridBagLayout());
		nenIcon.setPreferredSize(new Dimension(38, 38));
		nenIcon.add(new ImageSlot(iconPath, 18, 18, false));
		JLabel lblTieuDe = new JLabel(tieuDe);
		lblTieuDe.setFont(FONT_BOLD);
		lblTieuDe.setForeground(TEXT_DARK);
		hangTieuDe.add(nenIcon, BorderLayout.WEST);
		hangTieuDe.add(lblTieuDe, BorderLayout.CENTER);

		lblGiaTri.setFont(FONT_TITLE);
		lblGiaTri.setForeground(TITLE);
		card.add(hangTieuDe, BorderLayout.NORTH);
		card.add(lblGiaTri, BorderLayout.CENTER);
		return card;
	}

	private JPanel taoKhuVucBieuDo() {
		JPanel row = new JPanel(new GridLayout(1, 2, 14, 0));
		row.setOpaque(false);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setPreferredSize(new Dimension(0, 354));
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 354));

		CardPanel doanhThu = new CardPanel("Doanh thu theo ngày", "Đơn vị: triệu đồng");
		CardPanel topDichVu = new CardPanel("Top 5 dịch vụ được sử dụng nhiều nhất", "");
		doanhThu.getBody().setBorder(new EmptyBorder(0, 16, 16, 16));
		topDichVu.getBody().setBorder(new EmptyBorder(0, 16, 16, 16));

		pnlBieuDoDoanhThu = taoVungVeBieuDo();
		pnlBieuDoTopDichVu = taoVungVeBieuDo();
		doanhThu.getBody().add(pnlBieuDoDoanhThu, BorderLayout.CENTER);
		topDichVu.getBody().add(pnlBieuDoTopDichVu, BorderLayout.CENTER);
		row.add(doanhThu);
		row.add(topDichVu);
		return row;
	}

	private JPanel taoVungVeBieuDo() {
		JPanel panel = new JPanel(new BorderLayout());
		panel.setOpaque(false);
		return panel;
	}

	private void xemBaoCao() {
		LocalDate tuNgay = dtTuNgay.getNgay();
		LocalDate denNgay = dtDenNgay.getNgay();
		pnlKetQua.setVisible(false);
		if (tuNgay == null || denNgay == null) {
			JOptionPane.showMessageDialog(this, "Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc.", "Thông báo",
					JOptionPane.WARNING_MESSAGE);
			revalidate();
			repaint();
			return;
		}
		if (tuNgay.isAfter(denNgay)) {
			JOptionPane.showMessageDialog(this, "Ngày bắt đầu không được sau ngày kết thúc.", "Thông báo",
					JOptionPane.WARNING_MESSAGE);
			revalidate();
			repaint();
			return;
		}

		ThongKeQuanLy thongKe;
		try {
			thongKe = baoCaoBUS.layThongKe(tuNgay, denNgay);
		} catch (IllegalArgumentException e) {
			JOptionPane.showMessageDialog(this, e.getMessage(), "Thông báo", JOptionPane.WARNING_MESSAGE);
			revalidate();
			repaint();
			return;
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(this, "Không thể tải báo cáo từ cơ sở dữ liệu:\n" + e.getMessage(),
					"Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
			revalidate();
			repaint();
			return;
		}

		lblTongDoanhThu.setText(FMT_TIEN.format(thongKe.getTongDoanhThu()) + " đ");
		lblTongPhieuTiepNhan.setText(FMT_SO_LUONG.format(thongKe.getTongPhieuTiepNhan()));
		lblTongPhieuSuaChua.setText(FMT_SO_LUONG.format(thongKe.getTongPhieuSuaChua()));
		lblTongHoaDonDaThanhToan.setText(FMT_SO_LUONG.format(thongKe.getTongHoaDonDaThanhToan()));
		veBieuDoDoanhThu(thongKe, tuNgay, denNgay);
		veBieuDoTopDichVu(thongKe);
		pnlKetQua.setVisible(true);
		revalidate();
		repaint();
	}

	private void veBieuDoDoanhThu(ThongKeQuanLy thongKe, LocalDate tuNgay, LocalDate denNgay) {
		Map<LocalDate, Double> doanhThuTheoNgay = new HashMap<>();
		for (ThongKeQuanLy.DoanhThuTheoNgay doanhThu : thongKe.getDoanhThuTheoNgay()) {
			doanhThuTheoNgay.put(doanhThu.getNgay(), doanhThu.getDoanhThu());
		}

		List<String> ngayHienThi = new ArrayList<>();
		List<Double> doanhThuTrieu = new ArrayList<>();
		LocalDate ngay = tuNgay;
		while (true) {
			ngayHienThi.add(ngay.format(FMT_NGAY_BIEU_DO));
			doanhThuTrieu.add(doanhThuTheoNgay.getOrDefault(ngay, 0.0) / 1_000_000.0);
			if (ngay.equals(denNgay)) {
				break;
			}
			ngay = ngay.plusDays(1);
		}

		CategoryChart chart = new CategoryChartBuilder()
				.width(520)
				.height(280)
				.build();
		chart.getStyler().setChartTitleVisible(false);
		chart.getStyler().setSeriesColors(new Color[] { PRIMARY_ACTIVE });
		chart.getStyler().setPlotGridHorizontalLinesVisible(true);
		chart.getStyler().setPlotGridVerticalLinesVisible(false);
		chart.getStyler().setYAxisDecimalPattern("0.#");
		chart.getStyler().setXAxisMaxLabelCount(Math.min(8, ngayHienThi.size()));
		chart.getStyler().setLabelsVisible(true);
		chart.getStyler().setLabelsFont(FONT_BIEU_DO);
		chart.getStyler().setLabelsFontColor(PRIMARY);
		styleTrucBieuDo(chart.getStyler());
		chart.addSeries("Doanh thu", ngayHienThi, doanhThuTrieu);

		pnlBieuDoDoanhThu.removeAll();
		pnlBieuDoDoanhThu.add(taoXChartPanel(chart), BorderLayout.CENTER);
		pnlBieuDoDoanhThu.revalidate();
		pnlBieuDoDoanhThu.repaint();
	}

	private void veBieuDoTopDichVu(ThongKeQuanLy thongKe) {
		pnlBieuDoTopDichVu.removeAll();
		if (thongKe.getTopDichVu().isEmpty()) {
			JLabel thongBao = new JLabel("Chưa có dữ liệu dịch vụ trong khoảng thời gian này.",
					SwingConstants.CENTER);
			thongBao.setFont(FONT_BODY);
			thongBao.setForeground(TEXT_MUTED);
			pnlBieuDoTopDichVu.add(thongBao, BorderLayout.CENTER);
			pnlBieuDoTopDichVu.revalidate();
			pnlBieuDoTopDichVu.repaint();
			return;
		}

		List<Long> soLuotSuDung = new ArrayList<>();
		List<String> tenDichVu = new ArrayList<>();
		for (ThongKeQuanLy.DichVuSuDung dichVu : thongKe.getTopDichVu()) {
			soLuotSuDung.add(dichVu.getSoLuotSuDung());
			tenDichVu.add(dichVu.getTenDichVu());
		}

		HorizontalBarChart chart = new HorizontalBarChartBuilder()
				.width(520)
				.height(280)
				.build();
		chart.getStyler().setChartTitleVisible(false);
		chart.getStyler().setSeriesColors(new Color[] { PRIMARY_ACTIVE });
		chart.getStyler().setPlotGridHorizontalLinesVisible(false);
		chart.getStyler().setPlotGridVerticalLinesVisible(true);
		chart.getStyler().setXAxisDecimalPattern("#,##0");
		chart.getStyler().setLabelsVisible(true);
		chart.getStyler().setLabelsFont(FONT_BIEU_DO);
		chart.getStyler().setLabelsFontColor(PRIMARY);
		styleTrucBieuDo(chart.getStyler());
		chart.addSeries("Lượt sử dụng", soLuotSuDung, tenDichVu);

		pnlBieuDoTopDichVu.add(taoXChartPanel(chart), BorderLayout.CENTER);
		pnlBieuDoTopDichVu.revalidate();
		pnlBieuDoTopDichVu.repaint();
	}

	private XChartPanel<CategoryChart> taoXChartPanel(CategoryChart chart) {
		XChartPanel<CategoryChart> chartPanel = new XChartPanel<>(chart);
		chartPanel.setToolTipsEnabled(true);
		chartPanel.setBorder(null);
		chartPanel.setBackground(Color.WHITE);
		chartPanel.setOpaque(false);
		return chartPanel;
	}

	private XChartPanel<HorizontalBarChart> taoXChartPanel(HorizontalBarChart chart) {
		XChartPanel<HorizontalBarChart> chartPanel = new XChartPanel<>(chart);
		chartPanel.setToolTipsEnabled(true);
		chartPanel.setBorder(null);
		chartPanel.setBackground(Color.WHITE);
		chartPanel.setOpaque(false);
		return chartPanel;
	}

	private void styleTrucBieuDo(AxesChartStyler styler) {
		styler.setChartBackgroundColor(Color.WHITE);
		styler.setPlotBackgroundColor(Color.WHITE);
		styler.setChartFontColor(TEXT_MUTED);
		styler.setBaseFont(FONT_BIEU_DO);
		styler.setAxisTickLabelsFont(FONT_BIEU_DO);
		styler.setAxisTickLabelsColor(TEXT_MUTED);
		styler.setAxisTicksMarksVisible(false);
		styler.setAxisTicksLineVisible(false);
		styler.setPlotGridLinesColor(MAU_LUOI_BIEU_DO);
		styler.setPlotBorderVisible(false);
		styler.setLegendVisible(false);
		styler.setChartTitleVisible(false);
	}

	private void datLai() {
		LocalDate homNay = LocalDate.now();
		dtTuNgay.setNgay(homNay.minusDays(5));
		dtDenNgay.setNgay(homNay);
		pnlKetQua.setVisible(false);
		revalidate();
		repaint();
	}

	private static void themO(JPanel panel, Component component, int col, double weight, int insetRight) {
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = col;
		gbc.gridy = 0;
		gbc.weightx = weight;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.anchor = GridBagConstraints.NORTHWEST;
		gbc.insets = new Insets(0, 0, 0, insetRight);
		panel.add(component, gbc);
	}

	private static class NgayChonField extends Input {
		private static final long serialVersionUID = 1L;
		private LocalDate ngay;

		NgayChonField() {
			super("dd/MM/yyyy", false);
			setEditable(false);
			setFocusable(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			setBorder(new EmptyBorder(0, 12, 0, 36));
			addMouseListener(new MouseAdapter() {
				@Override
				public void mousePressed(MouseEvent e) {
					hienLich();
				}
			});
		}

		LocalDate getNgay() {
			return ngay;
		}

		void setNgay(LocalDate d) {
			ngay = d;
			setText(d == null ? "" : d.format(FMT_NGAY));
		}

		private void hienLich() {
			JPopupMenu popup = new JPopupMenu();
			popup.setBorder(new LineBorder(BORDER));
			popup.add(new LichPanel(ngay == null ? LocalDate.now() : ngay, ngay, d -> {
				setNgay(d);
				popup.setVisible(false);
			}));
			popup.show(this, 0, getHeight() + 2);
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(TEXT_DARK);
			g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			int cx = getWidth() - 22;
			int cy = getHeight() / 2;
			g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
			g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
			g2.dispose();
		}
	}

	private static class LichPanel extends JPanel {
		private static final long serialVersionUID = 1L;
		private YearMonth thang;
		private final LocalDate dangChon;
		private final Consumer<LocalDate> khiChon;
		private final JLabel lblThang = new JLabel("", SwingConstants.CENTER);
		private final JPanel luoi = new JPanel(new GridLayout(0, 7, 2, 2));

		LichPanel(LocalDate thangHienThi, LocalDate dangChon, Consumer<LocalDate> khiChon) {
			super(new BorderLayout(0, 8));
			this.dangChon = dangChon;
			this.khiChon = khiChon;
			thang = YearMonth.from(thangHienThi);
			setBackground(Color.WHITE);
			setBorder(new EmptyBorder(10, 10, 10, 10));
			setPreferredSize(new Dimension(290, 300));

			JPanel top = new JPanel(new BorderLayout());
			top.setOpaque(false);
			lblThang.setFont(FONT_BOLD);
			lblThang.setForeground(TITLE);
			top.add(nutThang("‹", -1), BorderLayout.WEST);
			top.add(lblThang, BorderLayout.CENTER);
			top.add(nutThang("›", 1), BorderLayout.EAST);

			JPanel duoi = new JPanel(new BorderLayout());
			duoi.setOpaque(false);
			duoi.add(lienKet("Xóa ngày", null), BorderLayout.WEST);
			duoi.add(lienKet("Hôm nay", LocalDate.now()), BorderLayout.EAST);

			luoi.setOpaque(false);
			add(top, BorderLayout.NORTH);
			add(luoi, BorderLayout.CENTER);
			add(duoi, BorderLayout.SOUTH);
			capNhat();
		}

		private JLabel lienKet(String text, LocalDate ngay) {
			JLabel label = new JLabel(text);
			label.setFont(FONT_SMALL_BOLD);
			label.setForeground(PRIMARY);
			label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			label.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					khiChon.accept(ngay);
				}
			});
			return label;
		}

		private JLabel nutThang(String text, int delta) {
			JLabel label = new JLabel(text, SwingConstants.CENTER);
			label.setFont(FONT_SECTION);
			label.setForeground(PRIMARY);
			label.setPreferredSize(new Dimension(34, 28));
			label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			label.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					thang = thang.plusMonths(delta);
					capNhat();
				}
			});
			return label;
		}

		private void capNhat() {
			lblThang.setText("Tháng " + thang.getMonthValue() + " / " + thang.getYear());
			luoi.removeAll();
			for (String thu : new String[] { "T2", "T3", "T4", "T5", "T6", "T7", "CN" }) {
				JLabel label = new JLabel(thu, SwingConstants.CENTER);
				label.setFont(FONT_SMALL_BOLD);
				label.setForeground(TEXT_MUTED);
				luoi.add(label);
			}
			int lech = thang.atDay(1).getDayOfWeek().getValue() - 1;
			for (int i = 0; i < lech; i++) {
				luoi.add(new JLabel(""));
			}
			for (int day = 1; day <= thang.lengthOfMonth(); day++) {
				LocalDate ngay = thang.atDay(day);
				NgayCell cell = new NgayCell(day, ngay.equals(dangChon));
				cell.addMouseListener(new MouseAdapter() {
					@Override
					public void mouseClicked(MouseEvent e) {
						khiChon.accept(ngay);
					}
				});
				luoi.add(cell);
			}
			luoi.revalidate();
			luoi.repaint();
		}
	}

	private static class NgayCell extends JLabel {
		private static final long serialVersionUID = 1L;
		private final boolean chon;
		private boolean hover;

		NgayCell(int ngay, boolean chon) {
			super(String.valueOf(ngay), SwingConstants.CENTER);
			this.chon = chon;
			setFont(FONT_BODY);
			setForeground(chon ? Color.WHITE : TEXT_DARK);
			setOpaque(false);
			setPreferredSize(new Dimension(34, 30));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseEntered(MouseEvent e) {
					hover = true;
					repaint();
				}

				@Override
				public void mouseExited(MouseEvent e) {
					hover = false;
					repaint();
				}
			});
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			if (chon || hover) {
				g2.setColor(chon ? PRIMARY : PRIMARY_LIGHT);
				g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 10, 10);
			}
			g2.dispose();
			super.paintComponent(g);
		}
	}
}
