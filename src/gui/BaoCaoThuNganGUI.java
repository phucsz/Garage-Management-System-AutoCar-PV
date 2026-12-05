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

import business.BaoCaoThuNganBUS;
import entity.NhanVien;
import entity.ThongKeThuNgan;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.XChartPanel;
import org.knowm.xchart.style.AxesChartStyler;

public class BaoCaoThuNganGUI extends JPanel {
	private static final long serialVersionUID = 1L;
	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);
	private static final DateTimeFormatter FMT_NGAY_BIEU_DO = DateTimeFormatter.ofPattern("dd/MM");
	private static final NumberFormat FMT_TIEN = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final NumberFormat FMT_SO_LUONG = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final Font FONT_BIEU_DO = new Font(FONT_NAME, Font.PLAIN, 11);
	private static final Color MAU_LUOI_BIEU_DO = new Color(230, 237, 245);

	private final String maThuNgan;
	private final BaoCaoThuNganBUS baoCaoBUS = new BaoCaoThuNganBUS();
	private NgayChonField dtTuNgay;
	private NgayChonField dtDenNgay;
	private JPanel pnlKetQua;
	private JPanel pnlBieuDo;
	private JLabel lblTongDoanhThu;
	private JLabel lblTongHoaDon;
	private JLabel lblTongKet;

	public BaoCaoThuNganGUI(NhanVien thuNgan) {
		maThuNgan = thuNgan == null ? null : thuNgan.getMaNV();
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
		cacThe.add(Box.createVerticalStrut(16));
		pnlKetQua = taoKhuVucKetQua();
		pnlKetQua.setVisible(false);
		pnlKetQua.setAlignmentX(Component.LEFT_ALIGNMENT);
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
		JLabel lblSub = new JLabel("Tổng hợp doanh thu và hóa đơn đã thanh toán của thu ngân đang đăng nhập.");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);
		header.add(tieuDe, BorderLayout.WEST);

		ActionButton btnTrangChu = new ActionButton("Trang chủ thu ngân",
				ActionButton.KIEU_VIEN_XANH, IMG_QUAY_LAI);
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
		ActionButton btnLamMoi = new ActionButton("Làm mới", ActionButton.KIEU_VIEN_XANH, IMG_DAT_LAI);
		btnXemBaoCao.setPreferredSize(new Dimension(146, 36));
		btnLamMoi.setPreferredSize(new Dimension(108, 36));
		btnXemBaoCao.addActionListener(e -> xemBaoCao());
		btnLamMoi.addActionListener(e -> datLai());

		JPanel form = new JPanel(new GridBagLayout());
		form.setOpaque(false);
		themO(form, labeled("Từ ngày", dtTuNgay), 0, 10, 16);
		themO(form, labeled("Đến ngày", dtDenNgay), 1, 10, 16);
		themO(form, labeledFixed(" ", btnXemBaoCao), 2, 1, 2);
		themO(form, labeledFixed(" ", btnLamMoi), 3, 1, 0);
		card.getBody().add(form, BorderLayout.CENTER);
		return card;
	}

	private JPanel taoKhuVucKetQua() {
		JPanel ketQua = new JPanel(new GridBagLayout());
		ketQua.setOpaque(false);
		ketQua.setAlignmentX(Component.LEFT_ALIGNMENT);

		JPanel danhSachKPI = new JPanel();
		danhSachKPI.setOpaque(false);
		danhSachKPI.setLayout(new BoxLayout(danhSachKPI, BoxLayout.Y_AXIS));
		danhSachKPI.setPreferredSize(new Dimension(250, 232));
		danhSachKPI.setMinimumSize(new Dimension(250, 232));
		lblTongDoanhThu = new JLabel("0 đ");
		lblTongHoaDon = new JLabel("0");
		danhSachKPI.add(taoTheKPI("Tổng doanh thu", lblTongDoanhThu, IMG_DOANH_THU));
		danhSachKPI.add(Box.createVerticalStrut(12));
		danhSachKPI.add(taoTheKPI("Hóa đơn đã thanh toán", lblTongHoaDon, IMG_HD_TT));

		CardPanel bieuDo = new CardPanel("Doanh thu theo ngày", "Đơn vị: triệu đồng");
		bieuDo.getBody().setBorder(new EmptyBorder(0, 16, 10, 16));
		JPanel noiDungBieuDo = new JPanel(new BorderLayout(0, 6));
		noiDungBieuDo.setOpaque(false);
		pnlBieuDo = new JPanel(new BorderLayout());
		pnlBieuDo.setOpaque(false);
		lblTongKet = new JLabel("Tổng: 0 triệu đồng  •  Hôm nay: 0 triệu đồng", SwingConstants.CENTER);
		lblTongKet.setFont(FONT_SMALL_BOLD);
		lblTongKet.setForeground(TEXT_MUTED);
		noiDungBieuDo.add(pnlBieuDo, BorderLayout.CENTER);
		noiDungBieuDo.add(lblTongKet, BorderLayout.SOUTH);
		bieuDo.getBody().add(noiDungBieuDo, BorderLayout.CENTER);

		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridy = 0;
		gbc.fill = GridBagConstraints.BOTH;
		gbc.weighty = 1;
		gbc.gridx = 0;
		gbc.weightx = 0;
		gbc.insets = new Insets(0, 0, 0, 14);
		ketQua.add(danhSachKPI, gbc);
		gbc.gridx = 1;
		gbc.weightx = 1;
		gbc.insets = new Insets(0, 0, 0, 0);
		ketQua.add(bieuDo, gbc);
		return ketQua;
	}

	private JPanel taoTheKPI(String tieuDe, JLabel lblGiaTri, String iconPath) {
		RoundedPanel card = new RoundedPanel(12, Color.WHITE);
		card.setLayout(new BorderLayout(0, 10));
		card.setBorder(new javax.swing.border.CompoundBorder(new LineBorder(CARD_BORDER, 1, true),
				new EmptyBorder(12, 14, 12, 14)));
		card.setPreferredSize(new Dimension(0, 110));
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
		card.setAlignmentX(Component.LEFT_ALIGNMENT);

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

	private void xemBaoCao() {
		LocalDate tuNgay = dtTuNgay.getNgay();
		LocalDate denNgay = dtDenNgay.getNgay();
		pnlKetQua.setVisible(false);
		if (tuNgay == null || denNgay == null) {
			hienThongBao("Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc.");
			return;
		}
		if (tuNgay.isAfter(denNgay)) {
			hienThongBao("Ngày bắt đầu không được sau ngày kết thúc.");
			return;
		}

		ThongKeThuNgan thongKe;
		try {
			thongKe = baoCaoBUS.layThongKe(maThuNgan, tuNgay, denNgay);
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
		lblTongHoaDon.setText(FMT_SO_LUONG.format(thongKe.getTongHoaDonDaThanhToan()));
		veBieuDo(thongKe, tuNgay, denNgay);
		pnlKetQua.setVisible(true);
		revalidate();
		repaint();
	}

	private void hienThongBao(String message) {
		JOptionPane.showMessageDialog(this, message, "Thông báo", JOptionPane.WARNING_MESSAGE);
		revalidate();
		repaint();
	}

	private void veBieuDo(ThongKeThuNgan thongKe, LocalDate tuNgay, LocalDate denNgay) {
		Map<LocalDate, Double> doanhThuTheoNgay = new HashMap<>();
		for (ThongKeThuNgan.DoanhThuTheoNgay doanhThu : thongKe.getDoanhThuTheoNgay()) {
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

		CategoryChart chart = new CategoryChartBuilder().width(700).height(330).build();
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

		pnlBieuDo.removeAll();
		XChartPanel<CategoryChart> chartPanel = new XChartPanel<>(chart);
		chartPanel.setToolTipsEnabled(true);
		chartPanel.setBorder(null);
		chartPanel.setBackground(Color.WHITE);
		chartPanel.setOpaque(false);
		pnlBieuDo.add(chartPanel, BorderLayout.CENTER);
		pnlBieuDo.revalidate();
		pnlBieuDo.repaint();

		double doanhThuCuoiKy = doanhThuTheoNgay.getOrDefault(denNgay, 0.0);
		String nhanNgay = denNgay.equals(LocalDate.now()) ? "Hôm nay" : "Ngày cuối kỳ";
		lblTongKet.setText("Tổng: " + dinhDangTrieu(thongKe.getTongDoanhThu()) + " triệu đồng"
				+ "  •  " + nhanNgay + ": " + dinhDangTrieu(doanhThuCuoiKy) + " triệu đồng");
	}

	private static String dinhDangTrieu(double doanhThu) {
		NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
		format.setMaximumFractionDigits(1);
		return format.format(doanhThu / 1_000_000.0);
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

	void datLai() {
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
