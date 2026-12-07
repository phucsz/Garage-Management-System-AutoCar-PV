package report;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.print.PageFormat;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

public final class HoaDonPreviewGUI extends JDialog {
	private static final long serialVersionUID = 1L;
	private final HoaDonIn hoaDon;
	private final HoaDonPrintable printable;
	private final PageFormat pageFormat;
	private final JLabel lblTrang = new JLabel("", SwingConstants.CENTER);
	private final JButton btnTruoc = new JButton("‹ Trang trước");
	private final JButton btnSau = new JButton("Trang sau ›");
	private final PagePanel pagePanel;
	private final int tongSoTrang;
	private int trangHienTai;

	public HoaDonPreviewGUI(Window owner, HoaDonIn hoaDon) {
		super(owner, "Xem trước hóa đơn " + hoaDon.getMaHoaDon(), ModalityType.APPLICATION_MODAL);
		this.hoaDon = hoaDon;
		this.printable = new HoaDonPrintable(hoaDon);
		PrinterJob printerJob = PrinterJob.getPrinterJob();
		this.pageFormat = HoaDonPrinter.taoPageFormat(printerJob);
		this.tongSoTrang = printable.getSoTrang(pageFormat);
		this.pagePanel = new PagePanel();
		setLayout(new BorderLayout(8, 8));
		getRootPane().setBorder(new EmptyBorder(10, 12, 12, 12));
		add(taoThanhCongCu(), BorderLayout.NORTH);
		JScrollPane scroll = new JScrollPane(pagePanel);
		scroll.getViewport().setBackground(new Color(232, 235, 239));
		add(scroll, BorderLayout.CENTER);
		btnTruoc.addActionListener(e -> chuyenTrang(trangHienTai - 1));
		btnSau.addActionListener(e -> chuyenTrang(trangHienTai + 1));
		setSize(950, 850);
		setLocationRelativeTo(owner);
		capNhatTrang();
	}

	private JPanel taoThanhCongCu() {
		JPanel bar = new JPanel(new BorderLayout());
		JPanel phanTrang = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
		phanTrang.add(btnTruoc);
		phanTrang.add(lblTrang);
		phanTrang.add(btnSau);
		JButton btnIn = new JButton("In / Lưu PDF");
		btnIn.setToolTipText("Chọn máy in hoặc Microsoft Print to PDF trong hộp thoại in.");
		btnIn.addActionListener(e -> inHoaDon());
		bar.add(phanTrang, BorderLayout.CENTER);
		bar.add(btnIn, BorderLayout.EAST);
		return bar;
	}

	private void inHoaDon() {
		try {
			HoaDonPrinter.in(hoaDon, printable);
		} catch (PrinterException e) {
			JOptionPane.showMessageDialog(this, "Không thể in hóa đơn: " + e.getMessage(),
					"Lỗi in hóa đơn", JOptionPane.ERROR_MESSAGE);
		} catch (SecurityException e) {
			JOptionPane.showMessageDialog(this, "Không có quyền truy cập máy in: " + e.getMessage(),
					"Lỗi in hóa đơn", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void chuyenTrang(int trangMoi) {
		if (trangMoi < 0 || trangMoi >= tongSoTrang) {
			return;
		}
		trangHienTai = trangMoi;
		capNhatTrang();
	}

	private void capNhatTrang() {
		lblTrang.setText("Trang " + (trangHienTai + 1) + " / " + tongSoTrang);
		btnTruoc.setEnabled(trangHienTai > 0);
		btnSau.setEnabled(trangHienTai + 1 < tongSoTrang);
		pagePanel.repaint();
	}

	private final class PagePanel extends JPanel {
		private static final long serialVersionUID = 1L;
		private static final double SCALE = 1.05;
		private final int width = (int) Math.ceil(pageFormat.getWidth() * SCALE);
		private final int height = (int) Math.ceil(pageFormat.getHeight() * SCALE);

		PagePanel() {
			setBackground(new Color(232, 235, 239));
			setPreferredSize(new Dimension(width + 32, height + 32));
		}

		@Override
		protected void paintComponent(Graphics graphics) {
			super.paintComponent(graphics);
			Graphics2D g = (Graphics2D) graphics.create();
			try {
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				int x = (getWidth() - width) / 2;
				int y = 16;
				g.setColor(Color.WHITE);
				g.fillRect(x, y, width, height);
				g.setColor(new Color(190, 195, 201));
				g.drawRect(x, y, width, height);
				Graphics2D pageGraphics = (Graphics2D) g.create();
				try {
					pageGraphics.translate(x, y);
					pageGraphics.scale(SCALE, SCALE);
					pageGraphics.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
					printable.print(pageGraphics, pageFormat, trangHienTai);
				} finally {
					pageGraphics.dispose();
				}
			} finally {
				g.dispose();
			}
		}
	}
}
