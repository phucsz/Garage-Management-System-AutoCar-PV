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

import business.BaoCaoKyThuatVienBUS;
import entity.NhanVien;
import entity.ThongKeKyThuatVien;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.PieChart;
import org.knowm.xchart.PieChartBuilder;
import org.knowm.xchart.PieSeries;
import org.knowm.xchart.XChartPanel;
import org.knowm.xchart.style.AxesChartStyler;
import org.knowm.xchart.style.Styler;

public class BaoCaoKyThuatVienGUI extends JPanel {
	private static final long serialVersionUID = 1L;
	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);
	private static final DateTimeFormatter FMT_NGAY_BIEU_DO = DateTimeFormatter.ofPattern("dd/MM");
	private static final NumberFormat FMT_SO_LUONG = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final Font FONT_BIEU_DO = new Font(FONT_NAME, Font.PLAIN, 11);
	private static final Color MAU_LUOI_BIEU_DO = new Color(230, 237, 245);
	private static final Color MAU_HOAN_THANH = new Color(76, 175, 80);
	private static final Color MAU_CHO_BAT_DAU = new Color(255, 179, 0);

	private final String maKyThuatVien;
	private final BaoCaoKyThuatVienBUS baoCaoBUS = new BaoCaoKyThuatVienBUS();
	private NgayChonField dtTuNgay;
	private NgayChonField dtDenNgay;
	private JPanel pnlKetQua;
	private JPanel pnlBieuDoHoanThanh;
	private JPanel pnlBieuDoPhanBo;
	private CardPanel cardPhanBo;
	private JLabel lblDuocPhanCong;
	private JLabel lblHoanThanh;
	private JLabel lblDangThucHien;
	private JLabel lblChoBatDau;

	public BaoCaoKyThuatVienGUI(NhanVien nhanVien) {
		maKyThuatVien = nhanVien == null ? null : nhanVien.getMaNV();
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
		JLabel lblTitle = new JLabel("Báo cáo thống kê – Kỹ thuật viên");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		JLabel lblSub = new JLabel("Tổng hợp khối lượng công việc và tiến độ sửa chữa theo khoảng thời gian lựa chọn.");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);
		header.add(tieuDe, BorderLayout.WEST);

		ActionButton btnTrangChu = new ActionButton("Trang chủ kỹ thuật viên",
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
		themO(form, labeledFixed(" ", btnXemBaoCao), 2, 1, 8);
		themO(form, labeledFixed(" ", btnLamMoi), 3, 1, 0);
		card.getBody().add(form, BorderLayout.CENTER);
		return card;
	}

	private JPanel taoKhuVucKetQua() {
		JPanel ketQua = new JPanel();
		ketQua.setOpaque(false);
		ketQua.setLayout(new BoxLayout(ketQua, BoxLayout.Y_AXIS));

		JPanel hangKPI = new JPanel(new GridLayout(1, 4, 12, 0));
		hangKPI.setOpaque(false);
		hangKPI.setAlignmentX(Component.LEFT_ALIGNMENT);
		hangKPI.setPreferredSize(new Dimension(0, 116));
		hangKPI.setMaximumSize(new Dimension(Integer.MAX_VALUE, 116));
		lblDuocPhanCong = new JLabel("0");
		lblHoanThanh = new JLabel("0");
		lblDangThucHien = new JLabel("0");
		lblChoBatDau = new JLabel("0");
		hangKPI.add(taoTheKPI("Được phân công", lblDuocPhanCong, IMG_DC_PHAN_CONG));
		hangKPI.add(taoTheKPI("Hoàn thành", lblHoanThanh, IMG_HOAN_THANH));
		hangKPI.add(taoTheKPI("Đang thực hiện", lblDangThucHien, IMG_DANG_TT));
		hangKPI.add(taoTheKPI("Chờ bắt đầu", lblChoBatDau, IMG_CHO_BD));

		ketQua.add(hangKPI);
		ketQua.add(Box.createVerticalStrut(16));
		ketQua.add(taoKhuVucBieuDo());
		return ketQua;
	}

	private JPanel taoKhuVucBieuDo() {
		JPanel row = new JPanel(new GridLayout(1, 2, 14, 0));
		row.setOpaque(false);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setPreferredSize(new Dimension(0, 324));
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 324));

		CardPanel hoanThanhTheoNgay = new CardPanel("Công việc hoàn thành theo ngày", "Đơn vị: công việc");
		cardPhanBo = new CardPanel("Phân bổ công việc", "0 công việc trong kỳ");
		hoanThanhTheoNgay.getBody().setBorder(new EmptyBorder(0, 16, 16, 16));
		cardPhanBo.getBody().setBorder(new EmptyBorder(0, 16, 16, 16));
		pnlBieuDoHoanThanh = new JPanel(new BorderLayout());
		pnlBieuDoHoanThanh.setOpaque(false);
		pnlBieuDoPhanBo = new JPanel(new BorderLayout());
		pnlBieuDoPhanBo.setOpaque(false);
		hoanThanhTheoNgay.getBody().add(pnlBieuDoHoanThanh, BorderLayout.CENTER);
		cardPhanBo.getBody().add(pnlBieuDoPhanBo, BorderLayout.CENTER);
		row.add(hoanThanhTheoNgay);
		row.add(cardPhanBo);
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

		ThongKeKyThuatVien thongKe;
		try {
			thongKe = baoCaoBUS.layThongKe(maKyThuatVien, tuNgay, denNgay);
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

		lblDuocPhanCong.setText(FMT_SO_LUONG.format(thongKe.getTongCongViec()));
		lblHoanThanh.setText(FMT_SO_LUONG.format(thongKe.getCongViecHoanThanh()));
		lblDangThucHien.setText(FMT_SO_LUONG.format(thongKe.getCongViecDangThucHien()));
		lblChoBatDau.setText(FMT_SO_LUONG.format(thongKe.getCongViecChoBatDau()));
		cardPhanBo.setNote(FMT_SO_LUONG.format(thongKe.getTongCongViec()) + " công việc trong kỳ");
		veBieuDoHoanThanh(thongKe, tuNgay, denNgay);
		veBieuDoPhanBo(thongKe);
		pnlKetQua.setVisible(true);
		revalidate();
		repaint();
	}

	private void veBieuDoHoanThanh(ThongKeKyThuatVien thongKe, LocalDate tuNgay, LocalDate denNgay) {
		Map<LocalDate, Long> soCongViecTheoNgay = new HashMap<>();
		for (ThongKeKyThuatVien.CongViecHoanThanhTheoNgay congViec : thongKe.getCongViecTheoNgay()) {
			soCongViecTheoNgay.put(congViec.getNgay(), congViec.getSoCongViec());
		}

		List<String> ngayHienThi = new ArrayList<>();
		List<Long> soCongViec = new ArrayList<>();
		LocalDate ngay = tuNgay;
		while (true) {
			ngayHienThi.add(ngay.format(FMT_NGAY_BIEU_DO));
			soCongViec.add(soCongViecTheoNgay.getOrDefault(ngay, 0L));
			if (ngay.equals(denNgay)) {
				break;
			}
			ngay = ngay.plusDays(1);
		}

		CategoryChart chart = new CategoryChartBuilder().width(520).height(280).build();
		chart.getStyler().setChartTitleVisible(false);
		chart.getStyler().setSeriesColors(new Color[] { PRIMARY_ACTIVE });
		chart.getStyler().setPlotGridHorizontalLinesVisible(true);
		chart.getStyler().setPlotGridVerticalLinesVisible(false);
		chart.getStyler().setYAxisDecimalPattern("#,##0");
		chart.getStyler().setXAxisMaxLabelCount(Math.min(8, ngayHienThi.size()));
		chart.getStyler().setLabelsVisible(true);
		chart.getStyler().setLabelsFont(FONT_BIEU_DO);
		chart.getStyler().setLabelsFontColor(PRIMARY);
		styleTrucBieuDo(chart.getStyler());
		chart.addSeries("Công việc hoàn thành", ngayHienThi, soCongViec);

		pnlBieuDoHoanThanh.removeAll();
		XChartPanel<CategoryChart> chartPanel = new XChartPanel<>(chart);
		chartPanel.setToolTipsEnabled(true);
		chartPanel.setBorder(null);
		chartPanel.setBackground(Color.WHITE);
		chartPanel.setOpaque(false);
		pnlBieuDoHoanThanh.add(chartPanel, BorderLayout.CENTER);
		pnlBieuDoHoanThanh.revalidate();
		pnlBieuDoHoanThanh.repaint();
	}

	private void veBieuDoPhanBo(ThongKeKyThuatVien thongKe) {
		pnlBieuDoPhanBo.removeAll();
		if (thongKe.getTongCongViec() == 0) {
			JLabel thongBao = new JLabel("Không có công việc trong khoảng thời gian này.", SwingConstants.CENTER);
			thongBao.setFont(FONT_BODY);
			thongBao.setForeground(TEXT_MUTED);
			pnlBieuDoPhanBo.add(thongBao, BorderLayout.CENTER);
			pnlBieuDoPhanBo.revalidate();
			pnlBieuDoPhanBo.repaint();
			return;
		}

		PieChart chart = new PieChartBuilder().width(520).height(280).build();
		chart.getStyler().setDefaultSeriesRenderStyle(PieSeries.PieSeriesRenderStyle.Donut);
		chart.getStyler().setDonutThickness(0.35);
		chart.getStyler().setSumVisible(true);
		chart.getStyler().setSumFormat("%.0f");
		chart.getStyler().setSumFont(FONT_BIEU_DO.deriveFont(Font.BOLD, 18f));
		chart.getStyler().setLabelsVisible(false);
		chart.getStyler().setLegendVisible(true);
		chart.getStyler().setLegendPosition(Styler.LegendPosition.OutsideE);
		chart.getStyler().setLegendFont(FONT_BIEU_DO);
		chart.getStyler().setLegendBackgroundColor(Color.WHITE);
		chart.getStyler().setLegendBorderColor(Color.WHITE);
		chart.getStyler().setSeriesColors(new Color[] { MAU_HOAN_THANH, PRIMARY_ACTIVE, MAU_CHO_BAT_DAU });
		chart.getStyler().setChartBackgroundColor(Color.WHITE);
		chart.getStyler().setChartFontColor(TEXT_MUTED);
		chart.getStyler().setPlotContentSize(0.9);
		chart.addSeries("Hoàn thành (" + FMT_SO_LUONG.format(thongKe.getCongViecHoanThanh()) + ")",
				thongKe.getCongViecHoanThanh());
		chart.addSeries("Đang thực hiện (" + FMT_SO_LUONG.format(thongKe.getCongViecDangThucHien()) + ")",
				thongKe.getCongViecDangThucHien());
		chart.addSeries("Chờ bắt đầu (" + FMT_SO_LUONG.format(thongKe.getCongViecChoBatDau()) + ")",
				thongKe.getCongViecChoBatDau());

		pnlBieuDoPhanBo.add(new XChartPanel<>(chart), BorderLayout.CENTER);
		pnlBieuDoPhanBo.revalidate();
		pnlBieuDoPhanBo.repaint();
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
