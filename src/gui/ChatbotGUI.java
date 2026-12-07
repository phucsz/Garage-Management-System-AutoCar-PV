package gui;

import static gui.UITheme.*;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.MediaTracker;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import business.ChatbotBUS;

/**
 * Màn hình TRỢ LÝ AI (JPanel) - nhúng vào CardLayout của trang chủ (VD: TrangChuQuanLyGUI), đồng bộ giao diện với
 * các màn hình khác. Gửi câu hỏi qua ChatbotBUS trong SwingWorker, khóa nút gửi khi AI đang xử lý
 * và báo lỗi khi không kết nối được AI.
 *
 * Giao diện: tiêu đề trang, khung hội thoại (tin nhắn của AI bên trái - bong bóng trắng; tin nhắn của bạn bên phải -
 * bong bóng xanh nhạt; mỗi tin có avatar), dòng "Đang trả lời…" khi chờ AI, ô nhập tin nhắn có nút gửi.
 *
 * Ảnh avatar và icon nút gửi là vùng chèn hình (khung nét đứt) - điền đường dẫn vào các hằng ICON_... bên dưới.
 */
public class ChatbotGUI extends JPanel {
	private static final long serialVersionUID = 1L;

	// =====================================================================
	// ẢNH / ICON CỦA MÀN HÌNH NÀY - TỰ NHẬP ĐƯỜNG DẪN VÀO GIỮA CẶP DẤU "".
	// Ví dụ: "/images/avatar_bot.png" hoặc chỉ "avatar_bot.png" (tự hiểu là nằm trong /images/).
	// Để rỗng thì hiện khung viền nét đứt.
	// =====================================================================
	private static final String ICON_AVATAR_BOT = "/images/assistant.png";
	private static final String ICON_AVATAR_NGUOI_DUNG = "/images/icon_user_chat.png"; 
	private static final String ICON_GUI = "/images/icon_send.png"; 

	private static final int RONG_BONG_BONG_TOI_DA = 520;
	private static final int KICH_THUOC_AVATAR = 32;

	private static final Color MAU_CHU = new Color(35, 45, 60);
	private static final Color NEN_TIN_NGUOI_DUNG = new Color(219, 234, 254);
	private static final Color VIEN_O_NHAP = new Color(40, 48, 66);

	// ====== Thành phần nghiệp vụ (giữ nguyên) ======
	private final ChatbotBUS chatbotBUS;
	private SwingWorker<String, Void> worker;
	private long sessionGeneration;

	// ====== Thành phần giao diện ======
	private JPanel pnlTinNhan;
	private TruongNhap txtNoiDung;
	private NutGui btnGui;
	private JScrollPane scrollPane;

	public ChatbotGUI() {
		this(null);
	}

	public ChatbotGUI(String role) {
		chatbotBUS = new ChatbotBUS(role);
		setLayout(new BorderLayout());
		setBackground(BG);

		taoTieuDe();
		taoKhuVucTinNhan();
		taoKhuVucNhap();

		// Tin nhắn chào mừng
		themTinNhan("Xin chào! Tôi là trợ lý AI của hệ thống gara. " + "Bạn cần tôi hỗ trợ vấn đề gì?", false);
	}

	// ================= TIÊU ĐỀ TRANG =================

	private void taoTieuDe() {
		JPanel tieuDe = new JPanel();
		tieuDe.setOpaque(false);
		tieuDe.setLayout(new BoxLayout(tieuDe, BoxLayout.Y_AXIS));
		tieuDe.setBorder(new EmptyBorder(22, 28, 8, 28));

		JLabel lblTitle = new JLabel("Trợ lý AI");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		JLabel lblSub = new JLabel("Giúp giải đáp các thắc mắc");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);

		add(tieuDe, BorderLayout.NORTH);
	}

	// ================= KHUNG HỘI THOẠI =================

	private void taoKhuVucTinNhan() {
		pnlTinNhan = new JPanel();
		pnlTinNhan.setLayout(new BoxLayout(pnlTinNhan, BoxLayout.Y_AXIS));
		pnlTinNhan.setBackground(BG);
		pnlTinNhan.setBorder(new EmptyBorder(12, 28, 12, 28));

		scrollPane = new JScrollPane(pnlTinNhan, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scrollPane.setBorder(null);
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);
		scrollPane.getViewport().setBackground(BG);

		add(scrollPane, BorderLayout.CENTER);
	}

	// ================= Ô NHẬP TIN NHẮN =================

	private void taoKhuVucNhap() {
		txtNoiDung = new TruongNhap("Nhập câu hỏi của bạn...");
		btnGui = new NutGui(() -> guiTinNhan());
		txtNoiDung.addActionListener(e -> guiTinNhan());

		OTinNhan oNhap = new OTinNhan(txtNoiDung, btnGui);
		oNhap.setPreferredSize(new Dimension(100, 64));

		JPanel pnlNhap = new JPanel(new BorderLayout());
		pnlNhap.setOpaque(false);
		pnlNhap.setBorder(new EmptyBorder(10, 28, 6, 28));
		pnlNhap.add(oNhap, BorderLayout.CENTER);

		JLabel lblLuuY = new JLabel("AI có thể đưa ra câu trả lời chưa chính xác.");
		lblLuuY.setFont(FONT_SMALL);
		lblLuuY.setForeground(TEXT_MUTED);
		lblLuuY.setHorizontalAlignment(SwingConstants.CENTER);
		lblLuuY.setBorder(new EmptyBorder(0, 0, 12, 0));

		JPanel pnlBottom = new JPanel(new BorderLayout());
		pnlBottom.setOpaque(false);
		pnlBottom.add(pnlNhap, BorderLayout.CENTER);
		pnlBottom.add(lblLuuY, BorderLayout.SOUTH);

		add(pnlBottom, BorderLayout.SOUTH);
	}

	// ================= GỬI TIN NHẮN =================

	private void guiTinNhan() {
		if (worker != null && !worker.isDone()) {
			return;
		}

		String noiDung = txtNoiDung.getText().trim();

		if (noiDung.isEmpty()) {
			return;
		}

		// Hiển thị tin nhắn người dùng
		themTinNhan(noiDung, true);

		txtNoiDung.setText("");

		// Khóa nút gửi trong khi AI đang xử lý
		btnGui.setEnabled(false);

		// Dòng "Đang trả lời…" trong lúc chờ AI
		JPanel dongCho = themDongDangTraLoi();

		long requestGeneration = sessionGeneration;
		SwingWorker<String, Void> currentWorker = new SwingWorker<String, Void>() {

			@Override
			protected String doInBackground() throws Exception {

				return chatbotBUS.hoiAI(noiDung);
			}

			@Override
			protected void done() {

				if (requestGeneration != sessionGeneration || isCancelled()) {
					return;
				}
				xoaDong(dongCho);

				try {

					String cauTraLoi = get();

					if (cauTraLoi == null || cauTraLoi.isBlank()) {
						cauTraLoi = "AI chưa trả về nội dung.";
					}

					themTinNhan(cauTraLoi, false);

				} catch (Exception e) {

					themTinNhan("Không thể kết nối AI. Vui lòng thử lại.\n" + "Chi tiết: " + e.getMessage(), false);

				} finally {
					worker = null;
					btnGui.setEnabled(true);
					txtNoiDung.requestFocusInWindow();
				}
			}

		};
		worker = currentWorker;
		currentWorker.execute();
	}

	public void resetSession() {
		sessionGeneration++;
		if (worker != null) {
			worker.cancel(true);
			worker = null;
		}
		chatbotBUS.resetSession();
		pnlTinNhan.removeAll();
		pnlTinNhan.revalidate();
		pnlTinNhan.repaint();
		txtNoiDung.setText("");
		btnGui.setEnabled(true);
	}

	// ================= THÊM TIN NHẮN =================

	/** Thêm một tin nhắn vào khung hội thoại. laNguoiDung = true: tin của bạn (bên phải); false: tin của AI (bên trái). */
	private JPanel themTinNhan(String noiDung, boolean laNguoiDung) {
		return themDong(taoBongBong(noiDung, laNguoiDung, false), laNguoiDung);
	}

	private JPanel themDongDangTraLoi() {
		return themDong(taoBongBong("Đang trả lời…", false, true), false);
	}

	private JPanel themDong(BongBong bong, boolean laNguoiDung) {
		DongTinNhan dong = new DongTinNhan(bong, laNguoiDung);
		pnlTinNhan.add(dong);
		capNhatKhungHoiThoai();
		return dong;
	}

	private void xoaDong(JPanel dong) {
		if (dong != null) {
			pnlTinNhan.remove(dong);
			capNhatKhungHoiThoai();
		}
	}

	private void capNhatKhungHoiThoai() {
		pnlTinNhan.revalidate();
		pnlTinNhan.repaint();

		// Cuộn xuống tin nhắn mới nhất (sau khi bố cục đã cập nhật xong)
		SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> {
			JScrollBar bar = scrollPane.getVerticalScrollBar();
			bar.setValue(bar.getMaximum());
		}));
	}

	/** Tạo bong bóng chat: chữ tự xuống dòng, rộng tối đa RONG_BONG_BONG_TOI_DA và không quá 65% bề rộng khung. */
	private BongBong taoBongBong(String noiDung, boolean laNguoiDung, boolean dangCho) {
		Font font = new Font(FONT_NAME, dangCho ? Font.ITALIC : Font.PLAIN, 13);

		int rongKhung = scrollPane.getViewport().getWidth();
		int toiDa = rongKhung > 0 ? (int) (rongKhung * 0.65) : RONG_BONG_BONG_TOI_DA;
		toiDa = Math.max(220, Math.min(RONG_BONG_BONG_TOI_DA, toiDa));

		// Bề rộng cần thiết: dòng dài nhất, nhưng không vượt quá mức tối đa
		FontMetrics fm = getFontMetrics(font);
		int rongChu = 0;
		for (String dong : noiDung.split("\n")) {
			rongChu = Math.max(rongChu, fm.stringWidth(dong));
		}
		int w = Math.min(toiDa - 28, rongChu + 6);

		JTextArea ta = new JTextArea(noiDung);
		ta.setFont(font);
		ta.setForeground(dangCho ? TEXT_MUTED : MAU_CHU);
		ta.setLineWrap(true);
		ta.setWrapStyleWord(true);
		ta.setEditable(false);
		ta.setOpaque(false);
		ta.setBorder(null);
		ta.setSize(new Dimension(w, Short.MAX_VALUE)); // để tính đúng chiều cao khi xuống dòng
		ta.setPreferredSize(new Dimension(w, ta.getPreferredSize().height));

		BongBong bong = new BongBong(laNguoiDung ? NEN_TIN_NGUOI_DUNG : Color.WHITE);
		bong.add(ta, BorderLayout.CENTER);
		return bong;
	}

	// ================= CÁC THÀNH PHẦN VẼ RIÊNG =================

	/** Bong bóng chat bo góc có bóng đổ nhẹ. */
	private static class BongBong extends JPanel {
		private static final long serialVersionUID = 1L;
		private final Color nen;

		BongBong(Color nen) {
			super(new BorderLayout());
			this.nen = nen;
			setOpaque(false);
			setBorder(new EmptyBorder(11, 14, 13, 14));
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int w = getWidth() - 1;
			int h = getHeight() - 2;
			g2.setColor(new Color(0, 0, 0, 22)); // bóng đổ
			g2.fillRoundRect(0, 2, w, h, 16, 16);
			g2.setColor(nen);
			g2.fillRoundRect(0, 0, w, h, 16, 16);
			g2.setColor(new Color(220, 226, 236));
			g2.drawRoundRect(0, 0, w, h, 16, 16);
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/** Một dòng trong hội thoại: avatar + bong bóng, căn trái (AI) hoặc căn phải (người dùng). */
	private static class DongTinNhan extends JPanel {
		private static final long serialVersionUID = 1L;

		DongTinNhan(BongBong bong, boolean laNguoiDung) {
			super(new BorderLayout());
			setOpaque(false);
			setBorder(new EmptyBorder(7, 0, 7, 0));
			setAlignmentX(Component.LEFT_ALIGNMENT);

			AvatarVuong avatar = new AvatarVuong(laNguoiDung ? ICON_AVATAR_NGUOI_DUNG : ICON_AVATAR_BOT,
					KICH_THUOC_AVATAR);
			avatar.setAlignmentY(Component.TOP_ALIGNMENT);
			bong.setAlignmentY(Component.TOP_ALIGNMENT);

			JPanel trong = new JPanel();
			trong.setOpaque(false);
			trong.setLayout(new BoxLayout(trong, BoxLayout.X_AXIS));
			if (laNguoiDung) {
				trong.add(bong);
				trong.add(Box.createHorizontalStrut(12));
				trong.add(avatar);
				add(trong, BorderLayout.EAST);
			} else {
				trong.add(avatar);
				trong.add(Box.createHorizontalStrut(12));
				trong.add(bong);
				add(trong, BorderLayout.WEST);
			}
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
		}
	}

	/** Avatar hình vuông bo góc. Chưa có ảnh thì hiện khung nét đứt (VÙNG CHÈN ẢNH). */
	private static class AvatarVuong extends JComponent {
		private static final long serialVersionUID = 1L;
		private final Image anh;
		private final int d;

		AvatarVuong(String duongDan, int d) {
			this.d = d;
			this.anh = napAnh(duongDan);
			Dimension kt = new Dimension(d, d);
			setPreferredSize(kt);
			setMinimumSize(kt);
			setMaximumSize(kt);
			setToolTipText(duongDan);
		}

		private static Image napAnh(String duongDan) {
			if (duongDan == null || duongDan.trim().isEmpty()) {
				return null;
			}
			String p = duongDan.trim();
			if (!p.startsWith("/")) {
				p = IMG_DIR + p;
			}
			URL url = ChatbotGUI.class.getResource(p);
			if (url == null) {
				return null;
			}
			ImageIcon ic = new ImageIcon(url);
			return ic.getImageLoadStatus() == MediaTracker.COMPLETE ? ic.getImage() : null;
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			RoundRectangle2D.Float hinh = new RoundRectangle2D.Float(0, 0, d - 1, d - 1, 10, 10);
			if (anh != null) {
				g2.setClip(hinh);
				g2.drawImage(anh, 0, 0, d, d, null);
				g2.setClip(null);
			} else {
				g2.setColor(new Color(225, 232, 248));
				g2.fill(hinh);
				g2.setColor(new Color(150, 160, 185));
				g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
						new float[] { 3f, 3f }, 0f));
				g2.draw(hinh);
			}
			g2.dispose();
		}
	}

	/** Ô nhập tin nhắn: viền đậm bo góc, chứa ô chữ và nút gửi ở bên phải. */
	private static class OTinNhan extends JPanel {
		private static final long serialVersionUID = 1L;

		OTinNhan(TruongNhap truong, NutGui nut) {
			super(new BorderLayout(10, 0));
			setOpaque(false);
			setBorder(new EmptyBorder(0, 24, 0, 16));
			JPanel wrapNut = new JPanel(new java.awt.GridBagLayout());
			wrapNut.setOpaque(false);
			wrapNut.add(nut);
			add(truong, BorderLayout.CENTER);
			add(wrapNut, BorderLayout.EAST);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(Color.WHITE);
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
			g2.setColor(VIEN_O_NHAP);
			g2.setStroke(new BasicStroke(1.6f));
			g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
			g2.dispose();
		}
	}

	/** Ô chữ không viền, có gợi ý mờ khi còn trống. */
	private static class TruongNhap extends JTextField {
		private static final long serialVersionUID = 1L;
		private final String goiY;

		TruongNhap(String goiY) {
			this.goiY = goiY;
			setOpaque(false);
			setBorder(null);
			setFont(FONT_BODY);
			setForeground(MAU_CHU);
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			if (getText().isEmpty()) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
				g2.setColor(new Color(150, 156, 165));
				g2.setFont(getFont());
				FontMetrics fm = g2.getFontMetrics();
				g2.drawString(goiY, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
				g2.dispose();
			}
		}
	}

	/** Nút gửi: icon máy bay giấy (VÙNG CHÈN ẢNH). Mờ đi và không bấm được khi AI đang xử lý. */
	private static class NutGui extends JComponent {
		private static final long serialVersionUID = 1L;
		private final SlotIcon icon = new SlotIcon(ICON_GUI, 28, 28, new Color(90, 98, 115));
		private final Runnable khiBam;

		NutGui(Runnable khiBam) {
			this.khiBam = khiBam;
			setPreferredSize(new Dimension(40, 40));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			setToolTipText("Gửi");
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					if (isEnabled() && NutGui.this.khiBam != null) {
						NutGui.this.khiBam.run();
					}
				}
			});
		}

		@Override
		public void setEnabled(boolean b) {
			super.setEnabled(b);
			setCursor(Cursor.getPredefinedCursor(b ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			if (!isEnabled()) {
				g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
			}
			icon.paintIcon(this, g2, (getWidth() - 28) / 2, (getHeight() - 28) / 2);
			g2.dispose();
		}
	}
}
