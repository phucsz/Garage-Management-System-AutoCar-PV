package gui;

import static gui.UITheme.*;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.MediaTracker;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;

import business.XemThongTinCaNhanBUS;
import entity.ThongTinCaNhan;

/**
 * Màn hình THÔNG TIN CÁ NHÂN - DÙNG CHUNG cho cả 4 vai trò (Quản lý, Tiếp nhận viên, Kỹ thuật viên, Thu ngân).
 * Nhúng vào CardLayout của trang chủ, mở từ nút "Xem thông tin cá nhân" ở cuối sidebar (khóa KEY_CA_NHAN).
 *
 * Gồm (giống ảnh mẫu):
 *  1. Nút "Đổi mật khẩu" (mở popup có nút hiện / ẩn mật khẩu) và "Về trang chủ"
 *  2. Banner hồ sơ: avatar, họ tên, mã nhân viên • vai trò, trạng thái làm việc
 *  3. "Thông tin định danh" (CHỈ XEM): Mã nhân viên, Họ tên, Ngày sinh, Giới tính, Nơi sinh, CCCD (che bớt, bấm
 *     biểu tượng mắt để hiện), Vai trò, Trạng thái
 *  4. "Thông tin liên hệ" (CHỈNH SỬA ĐƯỢC): Số điện thoại *, Email, Địa chỉ liên lạc
 *     - "Lưu thay đổi": kiểm tra rồi cập nhật vào CSDL
 *     - "Hủy thay đổi": bỏ những gì vừa nhập, trả về thông tin đã lưu
 *
 * Cách dùng: setNguoiDung(maNV) rồi hiển thị card; thông tin được tải trong {@link #refresh()}.
 *
 * Ánh xạ CSDL (QuanLyGaraOto_v3): NhanVien (hoTenNV, noiSinh, ngaySinh, gioiTinh, CCCD, sdt, diaChi, email,
 * trangThai) + TaiKhoan (tenDangNhap = maNV, matKhau VARBINARY, maVaiTro) + VaiTro (tenVaiTro).
 *
 * Thông tin hồ sơ và thao tác cập nhật được xử lý qua BUS/DAO.
 */
public class XemThongTinCaNhanGUI extends JPanel {
	private static final long serialVersionUID = 1L;

	// =====================================================================
	// ICON / ẢNH CỦA MÀN HÌNH NÀY - TỰ NHẬP ĐƯỜNG DẪN VÀO GIỮA CẶP DẤU "".
	// Ví dụ: "/images/icon_dienThoai.png" hoặc chỉ "icon_dienThoai.png" (tự hiểu là nằm trong /images/).
	// Để rỗng thì hiện khung viền nét đứt. (Các icon dùng chung như IMG_LUU, IMG_QUAY_LAI... nằm trong UITheme.)
	// =====================================================================
	private static final String ICON_AVATAR = IMG_AVATAR; 
	private static final String ICON_DOI_MAT_KHAU = "/images/icon_doiMatKhau.png"; 
	private static final String ICON_TICK = "/images/icon_check.png"; 
	private static final String ICON_NGUOI_DUNG = "/images/icon_nguoiDung.png"; 
	private static final String ICON_KHOA = "/images/icon_oKhoa.png"; 
	private static final String ICON_KHIEN = "/images/icon_shield.png"; 
	private static final String ICON_BUT = "/images/icon_pen.png"; 
	private static final String ICON_DIEN_THOAI = "/images/icon_phone.png";
	private static final String ICON_THU = "/images/icon_mail.png"; 
	private static final String ICON_VI_TRI = "/images/icon_location.png"; 
	private static final String ICON_MAT = "/images/icon_xem.png"; 
	private static final String ICON_MAT_GACH = "/images/icon_xem_gach.png"; 
	private static final String ICON_DONG = "/images/icon_dong.png"; 

	/** Giá trị cột NhanVien.trangThai được coi là đang làm việc. */
	private static final String TT_DANG_LAM_VIEC = "Đang làm việc";
	/** Độ dài tối thiểu của mật khẩu mới. */
	private static final int MIN_DO_DAI_MAT_KHAU = 6;
	private static final int MAX_DO_DAI_MAT_KHAU = 100;

	private static final Color NEN_BANNER = new Color(27, 43, 78);
	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final Color MAU_TIEU_DE = new Color(30, 40, 70);

	/** Dữ liệu hồ sơ đã tải để hiển thị và khôi phục thông tin liên hệ đã lưu. */
	private static class ThongTinRow {
		final String maNV, hoTen, gioiTinh, noiSinh, cccd, sdt, email, diaChi, trangThai, tenVaiTro;
		final LocalDate ngaySinh;

		ThongTinRow(String maNV, String hoTen, LocalDate ngaySinh, String gioiTinh, String noiSinh, String cccd,
				String sdt, String email, String diaChi, String trangThai, String tenVaiTro) {
			this.maNV = maNV;
			this.hoTen = hoTen == null ? "" : hoTen;
			this.ngaySinh = ngaySinh;
			this.gioiTinh = gioiTinh == null ? "" : gioiTinh;
			this.noiSinh = noiSinh == null ? "" : noiSinh;
			this.cccd = cccd == null ? "" : cccd;
			this.sdt = sdt == null ? "" : sdt;
			this.email = email == null ? "" : email;
			this.diaChi = diaChi == null ? "" : diaChi;
			this.trangThai = trangThai == null ? "" : trangThai;
			this.tenVaiTro = tenVaiTro == null ? "" : tenVaiTro;
		}
	}

	private final Runnable veTrangChu;
	private final XemThongTinCaNhanBUS thongTinBUS = new XemThongTinCaNhanBUS();
	private String maNV = "";
	private ThongTinRow thongTin = null; // dữ liệu đã lưu trong CSDL
	private boolean hienCCCD = false;

	// ---- Banner ----
	private AvatarTron avatar;
	private JLabel lblBannerTen, lblBannerMa;
	private Pill pillBanner;

	// ---- Thông tin định danh (chỉ xem) ----
	private JLabel lblMaNV, lblHoTen, lblNgaySinh, lblGioiTinh, lblNoiSinh, lblCCCD, lblVaiTro;
	private Pill pillTrangThai;

	// ---- Thông tin liên hệ (sửa được) ----
	private OLienHe oSdt, oEmail, oDiaChi;

	/**
	 * @param veTrangChu hành động của nút "Về trang chủ" (thường là hienThi(KEY_TRANG_CHU))
	 */
	public XemThongTinCaNhanGUI(Runnable veTrangChu) {
		this.veTrangChu = veTrangChu;
		setLayout(new BorderLayout());
		setBackground(BG);

		ScrollablePanel trangND = new ScrollablePanel(new BorderLayout(0, 20));
		trangND.setBackground(BG);
		trangND.setBorder(new EmptyBorder(22, 28, 28, 28));
		trangND.add(taoTieuDeTrang(), BorderLayout.NORTH);

		JPanel noiDung = new JPanel(new GridBagLayout());
		noiDung.setOpaque(false);
		themDong(noiDung, taoBanner(), 0, 24);
		JPanel haiThe = new JPanel(new GridLayout(1, 2, 24, 0));
		haiThe.setOpaque(false);
		haiThe.add(taoTheDinhDanh());
		haiThe.add(taoTheLienHe());
		themDong(noiDung, haiThe, 1, 0);
		trangND.add(noiDung, BorderLayout.CENTER);

		JScrollPane sp = new JScrollPane(trangND, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sp.setBorder(null);
		sp.getVerticalScrollBar().setUnitIncrement(16);
		add(sp, BorderLayout.CENTER);

		refresh();
	}

	/**
	 * Gán nhân viên đang đăng nhập. Gọi sau khi tạo màn hình, rồi hiển thị card (refresh() sẽ tải thông tin).
	 * @param maNV mã nhân viên (cũng là tên đăng nhập)
	 */
	public void setNguoiDung(String maNV) {
		this.maNV = maNV == null ? "" : maNV.trim();
	}

	/** Gọi mỗi khi chuyển sang màn hình này: tải lại thông tin nhân viên từ CSDL, bỏ mọi chỉnh sửa dang dở. */
	public void refresh() {
		thongTin = null;
		if (!maNV.isEmpty()) {
			try {
				thongTin = layThongTinNhanVien(maNV);
				if (thongTin == null) {
					JOptionPane.showMessageDialog(this, "Không tìm thấy hồ sơ nhân viên đang đăng nhập.",
							"Thông báo", JOptionPane.WARNING_MESSAGE);
				}
			} catch (SQLException e) {
				JOptionPane.showMessageDialog(this, "Không thể tải thông tin cá nhân:\n" + e.getMessage(),
						"Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
			}
		}
		hienCCCD = false;
		hienThiThongTin();
	}

	// =====================================================================
	// NGHIỆP VỤ HỒ SƠ
	// =====================================================================

	private ThongTinRow layThongTinNhanVien(String maNV) throws SQLException {
		ThongTinCaNhan row = thongTinBUS.layThongTinNhanVien(maNV);
		if (row == null) {
			return null;
		}
		return new ThongTinRow(row.getMaNV(), row.getHoTenNV(), row.getNgaySinh(), row.getGioiTinh(),
				row.getNoiSinh(), row.getCccd(), row.getSdt(), row.getEmail(), row.getDiaChi(),
				row.getTrangThai(), row.getTenVaiTro());
	}

	/**
	 * Cập nhật thông tin liên hệ, chuỗi rỗng của email/địa chỉ được lưu thành NULL.
	 * @param email   chuỗi rỗng nghĩa là không có email (nên lưu NULL)
	 * @param diaChi  chuỗi rỗng nghĩa là không có địa chỉ (nên lưu NULL)
	 * @return true nếu cập nhật thành công
	 */
	private boolean capNhatThongTinLienHe(String maNV, String sdt, String email, String diaChi)
			throws SQLException {
		return thongTinBUS.capNhatThongTinLienHe(maNV, sdt, email, diaChi);
	}

	/**
	 * Đổi mật khẩu theo cơ chế mã hóa tài khoản hiện có; không lưu mật khẩu thô.
	 * @return null nếu đổi thành công; ngược lại là thông báo lỗi để hiển thị
	 *         (ví dụ "Mật khẩu hiện tại không đúng!")
	 */
	private String doiMatKhau(String maNV, String matKhauHienTai, String matKhauMoi)
			throws SQLException {
		return thongTinBUS.doiMatKhau(maNV, matKhauHienTai, matKhauMoi);
	}

	// =====================================================================
	// TIÊU ĐỀ TRANG
	// =====================================================================
	private JPanel taoTieuDeTrang() {
		JPanel header = new JPanel(new BorderLayout());
		header.setOpaque(false);

		JPanel tieuDe = new JPanel();
		tieuDe.setOpaque(false);
		tieuDe.setLayout(new BoxLayout(tieuDe, BoxLayout.Y_AXIS));
		JLabel lblTitle = new JLabel("Thông tin cá nhân");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		JLabel lblSub = new JLabel("Xem hồ sơ nhân viên và cập nhật thông tin liên hệ của bạn.");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);
		header.add(tieuDe, BorderLayout.WEST);

		ActionButton btnDoiMk = new ActionButton("Đổi mật khẩu", ActionButton.KIEU_CHINH, ICON_DOI_MAT_KHAU);
		ActionButton btnVe = new ActionButton("Về trang chủ", ActionButton.KIEU_VIEN_XANH, IMG_QUAY_LAI);
		btnDoiMk.addActionListener(e -> {
			if (maNV.isEmpty()) {
				JOptionPane.showMessageDialog(this, "Chưa xác định người dùng (gọi setNguoiDung sau khi tạo màn hình)!",
						"Thông báo", JOptionPane.WARNING_MESSAGE);
				return;
			}
			new HopThoaiDoiMatKhau().setVisible(true);
		});
		btnVe.addActionListener(e -> {
			if (veTrangChu != null) {
				veTrangChu.run();
			}
		});
		JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
		nut.setOpaque(false);
		nut.add(btnDoiMk);
		nut.add(btnVe);
		header.add(nut, BorderLayout.EAST);
		return header;
	}

	private static void themDong(JPanel p, Component c, int y, int duoi) {
		GridBagConstraints g = new GridBagConstraints();
		g.gridx = 0;
		g.gridy = y;
		g.weightx = 1;
		g.fill = GridBagConstraints.HORIZONTAL;
		g.anchor = GridBagConstraints.NORTHWEST;
		g.insets = new Insets(0, 0, duoi, 0);
		p.add(c, g);
	}

	// =====================================================================
	// BANNER HỒ SƠ
	// =====================================================================
	private JPanel taoBanner() {
		JPanel banner = new JPanel(new BorderLayout(24, 0)) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(NEN_BANNER);
				g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
				g2.dispose();
				super.paintComponent(g);
			}
		};
		banner.setOpaque(false);
		banner.setBorder(new EmptyBorder(28, 28, 28, 28));

		avatar = new AvatarTron(ICON_AVATAR, 84);
		JPanel wrapAvatar = new JPanel(new GridBagLayout());
		wrapAvatar.setOpaque(false);
		wrapAvatar.add(avatar);
		banner.add(wrapAvatar, BorderLayout.WEST);

		JPanel chu = new JPanel();
		chu.setOpaque(false);
		chu.setLayout(new BoxLayout(chu, BoxLayout.Y_AXIS));
		JLabel nhan = new JLabel("HỒ SƠ NHÂN VIÊN");
		nhan.setFont(FONT_SMALL);
		nhan.setForeground(new Color(170, 185, 215));
		lblBannerTen = new JLabel(" ");
		lblBannerTen.setFont(FONT_TITLE.deriveFont(26f));
		lblBannerTen.setForeground(Color.WHITE);
		lblBannerTen.setBorder(new EmptyBorder(6, 0, 6, 0));
		lblBannerMa = new JLabel(" ");
		lblBannerMa.setFont(FONT_BODY);
		lblBannerMa.setForeground(new Color(200, 210, 230));
		chu.add(Box.createVerticalGlue());
		chu.add(nhan);
		chu.add(lblBannerTen);
		chu.add(lblBannerMa);
		chu.add(Box.createVerticalGlue());
		banner.add(chu, BorderLayout.CENTER);

		pillBanner = new Pill(ICON_TICK);
		JPanel wrapPill = new JPanel(new GridBagLayout());
		wrapPill.setOpaque(false);
		GridBagConstraints g = new GridBagConstraints();
		g.anchor = GridBagConstraints.NORTHEAST;
		g.weighty = 1;
		g.weightx = 1;
		wrapPill.add(pillBanner, g);
		banner.add(wrapPill, BorderLayout.EAST);
		return banner;
	}

	// =====================================================================
	// THẺ THÔNG TIN ĐỊNH DANH (chỉ xem)
	// =====================================================================
	private JPanel taoTheDinhDanh() {
		TheTrang the = new TheTrang();
		the.setLayout(new BoxLayout(the, BoxLayout.Y_AXIS));
		the.setBorder(new EmptyBorder(24, 24, 24, 24));

		Pill chiXem = new Pill(ICON_KHOA);
		chiXem.datMau(new Color(238, 240, 244), TEXT_MUTED);
		chiXem.setText("Chỉ xem");
		JPanel dau = taoDauThe(ICON_NGUOI_DUNG, "Thông tin định danh", chiXem);
		dau.setAlignmentX(Component.LEFT_ALIGNMENT);
		the.add(dau);

		JLabel sub = new JLabel("Thông tin do Quản lý cập nhật trên hệ thống.");
		sub.setFont(FONT_LABEL);
		sub.setForeground(TEXT_MUTED);
		sub.setBorder(new EmptyBorder(14, 0, 18, 0));
		sub.setAlignmentX(Component.LEFT_ALIGNMENT);
		the.add(sub);

		lblMaNV = giaTri();
		lblHoTen = giaTri();
		lblNgaySinh = giaTri();
		lblGioiTinh = giaTri();
		lblNoiSinh = giaTri();
		lblCCCD = giaTri();
		lblVaiTro = giaTri();
		pillTrangThai = new Pill(null);

		// CCCD: chữ đã che + biểu tượng con mắt để hiện / ẩn
		JPanel cccd = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
		cccd.setOpaque(false);
		cccd.add(lblCCCD);
		cccd.add(new NutMat(ICON_MAT, ICON_MAT_GACH, false, hien -> {
			hienCCCD = hien;
			hienThiCCCD();
		}));

		JPanel luoi = new JPanel(new GridLayout(0, 2, 24, 20));
		luoi.setOpaque(false);
		luoi.add(oThongTin("Mã nhân viên", lblMaNV));
		luoi.add(oThongTin("Họ tên", lblHoTen));
		luoi.add(oThongTin("Ngày sinh", lblNgaySinh));
		luoi.add(oThongTin("Giới tính", lblGioiTinh));
		luoi.add(oThongTin("Nơi sinh", lblNoiSinh));
		luoi.add(oThongTin("CCCD", cccd));
		luoi.add(oThongTin("Vai trò", lblVaiTro));
		luoi.add(oThongTin("Trạng thái", boc(pillTrangThai)));
		luoi.setAlignmentX(Component.LEFT_ALIGNMENT);
		the.add(luoi);

		the.add(Box.createVerticalStrut(22));
		JPanel kT = new JPanel();
		kT.setOpaque(false);
		kT.setLayout(new BoxLayout(kT, BoxLayout.Y_AXIS));
		kT.setBorder(new MatteBorderTren());
		kT.setAlignmentX(Component.LEFT_ALIGNMENT);
		the.add(kT);

		the.add(Box.createVerticalStrut(16));
		the.add(taoLuuY());
		the.add(Box.createVerticalGlue());
		return the;
	}

	/** Đường kẻ mỏng phía trên (ngăn cách phần thông tin với dòng lưu ý). */
	private static class MatteBorderTren extends EmptyBorder {
		private static final long serialVersionUID = 1L;

		MatteBorderTren() {
			super(1, 0, 0, 0);
		}

		@Override
		public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
			g.setColor(new Color(228, 232, 238));
			g.fillRect(x, y, w, 1);
		}
	}

	private JPanel taoLuuY() {
		JPanel p = new JPanel(new BorderLayout(10, 0)) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(new Color(243, 245, 249));
				g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
				g2.dispose();
				super.paintComponent(g);
			}
		};
		p.setOpaque(false);
		p.setBorder(new EmptyBorder(14, 16, 14, 16));
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
		JPanel icon = new JPanel(new GridBagLayout());
		icon.setOpaque(false);
		icon.add(new ImageSlot(ICON_KHIEN, 18, 18, false));
		JLabel l = new JLabel("Bạn chỉ có thể xem các thông tin này. Nếu cần điều chỉnh, vui lòng liên hệ Quản lý.");
		l.setFont(FONT_LABEL);
		l.setForeground(TEXT_MUTED);
		p.add(icon, BorderLayout.WEST);
		p.add(l, BorderLayout.CENTER);
		return p;
	}

	private static JLabel giaTri() {
		JLabel l = new JLabel(" ");
		l.setFont(new Font(FONT_NAME, Font.BOLD, 14));
		l.setForeground(MAU_TIEU_DE);
		return l;
	}

	private static JPanel boc(JComponent c) {
		JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		p.setOpaque(false);
		p.add(c);
		return p;
	}

	/** Một ô thông tin: nhãn nhỏ xám phía trên, giá trị đậm phía dưới. */
	private static JPanel oThongTin(String nhan, JComponent giaTri) {
		JPanel p = new JPanel();
		p.setOpaque(false);
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		JLabel l = new JLabel(nhan);
		l.setFont(FONT_LABEL);
		l.setForeground(TEXT_MUTED);
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		giaTri.setAlignmentX(Component.LEFT_ALIGNMENT);
		p.add(l);
		p.add(Box.createVerticalStrut(8));
		p.add(giaTri);
		return p;
	}

	/** Dòng đầu của thẻ: icon + tiêu đề bên trái, huy hiệu bên phải. */
	private static JPanel taoDauThe(String iconPath, String tieuDe, Pill huyHieu) {
		JPanel p = new JPanel(new BorderLayout());
		p.setOpaque(false);
		JPanel trai = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
		trai.setOpaque(false);
		trai.add(new ImageSlot(iconPath, 20, 20, false));
		JLabel t = new JLabel(tieuDe);
		t.setFont(FONT_SECTION.deriveFont(18f));
		t.setForeground(MAU_TIEU_DE);
		trai.add(t);
		p.add(trai, BorderLayout.WEST);
		p.add(huyHieu, BorderLayout.EAST);
		return p;
	}

	// =====================================================================
	// THẺ THÔNG TIN LIÊN HỆ (chỉnh sửa được)
	// =====================================================================
	private JPanel taoTheLienHe() {
		TheTrang the = new TheTrang();
		the.setLayout(new BoxLayout(the, BoxLayout.Y_AXIS));
		the.setBorder(new EmptyBorder(24, 24, 24, 24));

		Pill coTheSua = new Pill(null);
		coTheSua.datMau(new Color(226, 246, 233), OK_FG);
		coTheSua.setText("Có thể chỉnh sửa");
		JPanel dau = taoDauThe(ICON_BUT, "Thông tin liên hệ", coTheSua);
		dau.setAlignmentX(Component.LEFT_ALIGNMENT);
		the.add(dau);

		JLabel sub = new JLabel("Bạn có thể tự cập nhật 3 thông tin bên dưới.");
		sub.setFont(FONT_LABEL);
		sub.setForeground(TEXT_MUTED);
		sub.setBorder(new EmptyBorder(14, 0, 18, 0));
		sub.setAlignmentX(Component.LEFT_ALIGNMENT);
		the.add(sub);

		oSdt = new OLienHe(ICON_DIEN_THOAI, false);
		oEmail = new OLienHe(ICON_THU, false);
		oDiaChi = new OLienHe(ICON_VI_TRI, true);

		JPanel pSdt = labeled(batBuoc("Số điện thoại"), oSdt, 48);
		JPanel pEmail = labeled("Email", oEmail, 48);
		JPanel pDiaChi = labeled("Địa chỉ liên lạc", oDiaChi, 100);
		for (JPanel p : new JPanel[] { pSdt, pEmail, pDiaChi }) {
			p.setAlignmentX(Component.LEFT_ALIGNMENT);
		}
		the.add(pSdt);
		the.add(Box.createVerticalStrut(14));
		the.add(pEmail);
		the.add(Box.createVerticalStrut(14));
		the.add(pDiaChi);
		the.add(Box.createVerticalStrut(18));

		ActionButton btnHuy = new ActionButton("Hủy thay đổi", ActionButton.KIEU_VIEN_XANH);
		ActionButton btnLuu = new ActionButton("Lưu thay đổi", ActionButton.KIEU_CHINH, IMG_LUU);
		btnHuy.addActionListener(e -> huyThayDoi());
		btnLuu.addActionListener(e -> luuThayDoi());
		JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
		nut.setOpaque(false);
		nut.setAlignmentX(Component.LEFT_ALIGNMENT);
		nut.add(btnHuy);
		nut.add(btnLuu);
		the.add(nut);
		the.add(Box.createVerticalGlue());
		return the;
	}

	private static String batBuoc(String nhan) {
		return "<html>" + nhan + " <span style='color:#E53935'>*</span></html>";
	}

	// =====================================================================
	// HIỂN THỊ DỮ LIỆU
	// =====================================================================

	/** Đổ dữ liệu đã lưu (thongTin) lên banner, thẻ định danh và các ô liên hệ. */
	private void hienThiThongTin() {
		ThongTinRow t = thongTin;
		lblBannerTen.setText(t == null ? " " : t.hoTen);
		lblBannerMa.setText(t == null ? " " : t.maNV + "   •   " + t.tenVaiTro);
		capNhatHuyHieuTrangThai(pillBanner, t == null ? "" : t.trangThai, true);

		lblMaNV.setText(t == null ? " " : t.maNV);
		lblHoTen.setText(t == null ? " " : t.hoTen);
		lblNgaySinh.setText(t == null || t.ngaySinh == null ? " " : t.ngaySinh.format(FMT_NGAY));
		lblGioiTinh.setText(t == null ? " " : t.gioiTinh);
		lblNoiSinh.setText(t == null ? " " : t.noiSinh);
		lblVaiTro.setText(t == null ? " " : t.tenVaiTro);
		capNhatHuyHieuTrangThai(pillTrangThai, t == null ? "" : t.trangThai, false);
		hienThiCCCD();

		oSdt.setText(t == null ? "" : dinhDangSdt(t.sdt));
		oEmail.setText(t == null ? "" : t.email);
		oDiaChi.setText(t == null ? "" : t.diaChi);
	}

	/** Huy hiệu trạng thái: "Đang làm việc" màu xanh lá, trạng thái khác màu đỏ nhạt. */
	private static void capNhatHuyHieuTrangThai(Pill pill, String trangThai, boolean nenToi) {
		boolean lam = TT_DANG_LAM_VIEC.equalsIgnoreCase(trangThai);
		pill.setText(trangThai.isEmpty() ? " " : trangThai);
		if (nenToi) {
			pill.datMau(lam ? new Color(38, 78, 74) : new Color(92, 48, 56), lam ? new Color(130, 224, 160)
					: new Color(255, 170, 170));
		} else {
			pill.datMau(lam ? new Color(226, 246, 233) : new Color(253, 232, 232), lam ? OK_FG : ERR_FG);
		}
		pill.setVisible(!trangThai.isEmpty());
	}

	/** CCCD che bớt (giữ 4 số đầu và 2 số cuối), bấm biểu tượng mắt để hiện đầy đủ. */
	private void hienThiCCCD() {
		if (thongTin == null || thongTin.cccd.isEmpty()) {
			lblCCCD.setText(" ");
			return;
		}
		String s = thongTin.cccd;
		if (hienCCCD || s.length() <= 6) {
			lblCCCD.setText(s);
		} else {
			StringBuilder sb = new StringBuilder(s.substring(0, 4));
			for (int i = 0; i < s.length() - 6; i++) {
				sb.append('*');
			}
			lblCCCD.setText(sb.append(s.substring(s.length() - 2)).toString());
		}
	}

	/** "0949101885" -> "0949 101 885". */
	private static String dinhDangSdt(String s) {
		return s != null && s.matches("\\d{10}") ? s.substring(0, 4) + " " + s.substring(4, 7) + " " + s.substring(7)
				: (s == null ? "" : s);
	}

	// =====================================================================
	// LƯU / HỦY THAY ĐỔI THÔNG TIN LIÊN HỆ
	// =====================================================================
	private void luuThayDoi() {
		if (thongTin == null) {
			JOptionPane.showMessageDialog(this, "Chưa tải được thông tin nhân viên nên không thể lưu!", "Thông báo",
					JOptionPane.WARNING_MESSAGE);
			return;
		}
		String sdt = oSdt.getText().trim().replaceAll("\\s", "");
		String email = oEmail.getText().trim();
		String diaChi = oDiaChi.getText().trim();

		if (sdt.isEmpty()) {
			baoLoi("Vui lòng nhập số điện thoại!", oSdt);
			return;
		}
		if (!sdt.matches("0\\d{9}")) {
			baoLoi("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0!", oSdt);
			return;
		}
		if (!email.isEmpty() && !email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
			baoLoi("Email không hợp lệ (ví dụ: ten@autocarpv.vn)!", oEmail);
			return;
		}
		if (email.length() > 100) {
			baoLoi("Email tối đa 100 ký tự!", oEmail);
			return;
		}
		if (diaChi.length() > 255) {
			baoLoi("Địa chỉ liên lạc tối đa 255 ký tự!", oDiaChi);
			return;
		}
		if (sdt.equals(thongTin.sdt) && email.equals(thongTin.email) && diaChi.equals(thongTin.diaChi)) {
			JOptionPane.showMessageDialog(this, "Bạn chưa thay đổi thông tin nào.", "Thông báo",
					JOptionPane.INFORMATION_MESSAGE);
			return;
		}

		try {
			if (capNhatThongTinLienHe(thongTin.maNV, sdt, email, diaChi)) {
				thongTin = new ThongTinRow(thongTin.maNV, thongTin.hoTen, thongTin.ngaySinh, thongTin.gioiTinh,
						thongTin.noiSinh, thongTin.cccd, sdt, email, diaChi, thongTin.trangThai, thongTin.tenVaiTro);
				hienThiThongTin();
				JOptionPane.showMessageDialog(this, "Đã cập nhật thông tin liên hệ.", "Thông báo",
						JOptionPane.INFORMATION_MESSAGE);
			} else {
				JOptionPane.showMessageDialog(this, "Cập nhật thông tin thất bại!", "Lỗi",
						JOptionPane.ERROR_MESSAGE);
			}
		} catch (IllegalArgumentException e) {
			JOptionPane.showMessageDialog(this, e.getMessage(), "Thông tin không hợp lệ",
					JOptionPane.WARNING_MESSAGE);
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(this, "Không thể cập nhật thông tin liên hệ:\n" + e.getMessage(),
					"Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
		}
	}

	/** Bỏ những gì vừa nhập, trả các ô về thông tin đã lưu. */
	private void huyThayDoi() {
		ThongTinRow t = thongTin;
		oSdt.setText(t == null ? "" : dinhDangSdt(t.sdt));
		oEmail.setText(t == null ? "" : t.email);
		oDiaChi.setText(t == null ? "" : t.diaChi);
	}

	private void baoLoi(String msg, OLienHe focus) {
		JOptionPane.showMessageDialog(this, msg, "Thông báo", JOptionPane.WARNING_MESSAGE);
		focus.requestFocusInWindow();
	}

	// =====================================================================
	// POPUP: ĐỔI MẬT KHẨU
	// =====================================================================
	private class HopThoaiDoiMatKhau extends JDialog {
		private static final long serialVersionUID = 1L;

		private final OMatKhau oHienTai = new OMatKhau();
		private final OMatKhau oMoi = new OMatKhau();
		private final OMatKhau oXacNhan = new OMatKhau();

		HopThoaiDoiMatKhau() {
			super(SwingUtilities.getWindowAncestor(XemThongTinCaNhanGUI.this), "Đổi mật khẩu",
					Dialog.ModalityType.APPLICATION_MODAL);

			JPanel root = new JPanel(new BorderLayout());
			root.setBackground(Color.WHITE);

			JPanel band = new JPanel(new BorderLayout());
			band.setBackground(PRIMARY_LIGHT);
			band.setBorder(new EmptyBorder(15, 22, 15, 22));
			JLabel t = new JLabel("Đổi mật khẩu");
			t.setFont(FONT_SECTION);
			t.setForeground(PRIMARY);
			band.add(t, BorderLayout.WEST);
			root.add(band, BorderLayout.NORTH);

			JPanel than = new JPanel();
			than.setOpaque(false);
			than.setLayout(new BoxLayout(than, BoxLayout.Y_AXIS));
			than.setBorder(new EmptyBorder(22, 24, 14, 24));
			than.add(them(labeled(batBuoc("Mật khẩu hiện tại"), oHienTai, 44)));
			than.add(Box.createVerticalStrut(14));
			than.add(them(labeled(batBuoc("Mật khẩu mới"), oMoi, 44)));
			than.add(Box.createVerticalStrut(14));
			than.add(them(labeled(batBuoc("Xác nhận mật khẩu mới"), oXacNhan, 44)));
			root.add(than, BorderLayout.CENTER);

			NutDialog btnCapNhat = new NutDialog("Cập nhật mật khẩu", NutDialog.CHINH, IMG_LUU);
			NutDialog btnDong = new NutDialog("Đóng", NutDialog.VIEN_XAM, ICON_DONG);
			btnCapNhat.addActionListener(e -> capNhat());
			btnDong.addActionListener(e -> dispose());
			JPanel nut = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
			nut.setOpaque(false);
			nut.setBorder(new EmptyBorder(8, 14, 22, 14));
			nut.add(btnCapNhat);
			nut.add(btnDong);
			root.add(nut, BorderLayout.SOUTH);

			root.setPreferredSize(new Dimension(360, root.getPreferredSize().height));
			setContentPane(root);
			getRootPane().setDefaultButton(btnCapNhat);
			pack();
			setResizable(false);
			setLocationRelativeTo(getOwner());
		}

		private JPanel them(JPanel p) {
			p.setAlignmentX(Component.LEFT_ALIGNMENT);
			return p;
		}

		private void capNhat() {
			String hienTai = oHienTai.getMatKhau();
			String moi = oMoi.getMatKhau();
			String xacNhan = oXacNhan.getMatKhau();

			if (hienTai.isEmpty()) {
				canhBao("Vui lòng nhập mật khẩu hiện tại!", oHienTai);
				return;
			}
			if (moi.length() < MIN_DO_DAI_MAT_KHAU) {
				canhBao("Mật khẩu mới phải có ít nhất " + MIN_DO_DAI_MAT_KHAU + " ký tự!", oMoi);
				return;
			}
			if (moi.length() > MAX_DO_DAI_MAT_KHAU) {
				canhBao("Mật khẩu mới không được vượt quá " + MAX_DO_DAI_MAT_KHAU + " ký tự!", oMoi);
				return;
			}
			if (moi.equals(hienTai)) {
				canhBao("Mật khẩu mới phải khác mật khẩu hiện tại!", oMoi);
				return;
			}
			if (!moi.equals(xacNhan)) {
				canhBao("Xác nhận mật khẩu mới không khớp!", oXacNhan);
				return;
			}
			try {
				String loi = doiMatKhau(maNV, hienTai, moi);
				if (loi == null) {
					JOptionPane.showMessageDialog(this, "Đã đổi mật khẩu thành công.", "Thông báo",
							JOptionPane.INFORMATION_MESSAGE);
					dispose();
				} else {
					JOptionPane.showMessageDialog(this, loi, "Đổi mật khẩu thất bại", JOptionPane.ERROR_MESSAGE);
				}
			} catch (SQLException e) {
				JOptionPane.showMessageDialog(this, "Không thể đổi mật khẩu:\n" + e.getMessage(),
						"Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
			}
		}

		private void canhBao(String msg, OMatKhau focus) {
			JOptionPane.showMessageDialog(this, msg, "Thông báo", JOptionPane.WARNING_MESSAGE);
			focus.requestFocusInWindow();
		}
	}

	// =====================================================================
	// THÀNH PHẦN VẼ RIÊNG
	// =====================================================================

	/** Thẻ trắng bo góc có viền mảnh. */
	private static class TheTrang extends JPanel {
		private static final long serialVersionUID = 1L;

		TheTrang() {
			setOpaque(false);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(Color.WHITE);
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
			g2.setColor(CARD_BORDER);
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/** Huy hiệu bo tròn (viên thuốc) có thể kèm icon nhỏ bên trái. */
	private static class Pill extends JLabel {
		private static final long serialVersionUID = 1L;
		private Color nen = new Color(226, 246, 233);

		Pill(String iconPath) {
			setFont(FONT_SMALL_BOLD);
			setForeground(OK_FG);
			setBorder(new EmptyBorder(5, 12, 5, 12));
			setOpaque(false);
			if (iconPath != null) {
				setIcon(new SlotIcon(iconPath, 14, 14, new Color(150, 155, 165)));
				setIconTextGap(6);
			}
		}

		void datMau(Color nen, Color chu) {
			this.nen = nen;
			setForeground(chu);
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(nen);
			g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/** Ảnh đại diện hình tròn. Chưa có ảnh thì hiện vòng nét đứt (VÙNG CHÈN ẢNH). */
	private static class AvatarTron extends JComponent {
		private static final long serialVersionUID = 1L;
		private final Image anh;
		private final int d;

		AvatarTron(String duongDan, int d) {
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
			URL url = XemThongTinCaNhanGUI.class.getResource(p);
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
			g2.setColor(new Color(225, 232, 248));
			g2.fill(new Ellipse2D.Float(0, 0, d, d));
			if (anh != null) {
				g2.setClip(new Ellipse2D.Float(0, 0, d, d));
				g2.drawImage(anh, 0, 0, d, d, null);
				g2.setClip(null);
				g2.setColor(Color.WHITE);
				g2.setStroke(new BasicStroke(3f));
				g2.draw(new Ellipse2D.Float(1.5f, 1.5f, d - 3, d - 3));
			} else {
				g2.setColor(new Color(150, 160, 185));
				g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
						new float[] { 4f, 4f }, 0f));
				g2.draw(new Ellipse2D.Float(1, 1, d - 3, d - 3));
			}
			g2.dispose();
		}
	}

	/** Nút con mắt hiện / ẩn: bấm để đổi trạng thái, gọi khiDoi(true = đang hiện). */
	private static class NutMat extends JComponent {
		private static final long serialVersionUID = 1L;
		private final SlotIcon iconAn, iconHien;
		private final java.util.function.Consumer<Boolean> khiDoi;
		private boolean dangHien;

		NutMat(String iconMat, String iconMatGach, boolean dangHien, java.util.function.Consumer<Boolean> khiDoi) {
			Color dash = new Color(150, 155, 165);
			this.iconAn = new SlotIcon(iconMat, 18, 18, dash);
			this.iconHien = new SlotIcon(iconMatGach, 18, 18, dash);
			this.dangHien = dangHien;
			this.khiDoi = khiDoi;
			setPreferredSize(new Dimension(26, 24));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					doi();
				}
			});
		}

		void doi() {
			dangHien = !dangHien;
			repaint();
			if (khiDoi != null) {
				khiDoi.accept(dangHien);
			}
		}

		@Override
		protected void paintComponent(Graphics g) {
			(dangHien ? iconHien : iconAn).paintIcon(this, g, (getWidth() - 18) / 2, (getHeight() - 18) / 2);
		}
	}

	/** Ô nhập có icon bên trái và viền bo góc (một dòng hoặc nhiều dòng). */
	private static class OLienHe extends JPanel {
		private static final long serialVersionUID = 1L;
		private final JTextComponent text;
		private boolean focus = false;

		OLienHe(String iconPath, boolean nhieuDong) {
			setOpaque(false);
			setLayout(new BorderLayout(10, 0));
			setBorder(new EmptyBorder(nhieuDong ? 12 : 0, 14, nhieuDong ? 12 : 0, 14));

			JPanel bieuTuong = new JPanel(new GridBagLayout());
			bieuTuong.setOpaque(false);
			GridBagConstraints g = new GridBagConstraints();
			g.anchor = nhieuDong ? GridBagConstraints.NORTH : GridBagConstraints.CENTER;
			g.weighty = 1;
			bieuTuong.add(new ImageSlot(iconPath, 18, 18, false), g);
			add(bieuTuong, BorderLayout.WEST);

			if (nhieuDong) {
				JTextArea ta = new JTextArea(3, 20);
				ta.setLineWrap(true);
				ta.setWrapStyleWord(true);
				text = ta;
			} else {
				text = new JTextField();
			}
			text.setOpaque(false);
			text.setBorder(null);
			text.setFont(FONT_BODY);
			text.setForeground(TEXT_DARK);
			text.addFocusListener(new FocusAdapter() {
				@Override
				public void focusGained(FocusEvent e) {
					focus = true;
					repaint();
				}

				@Override
				public void focusLost(FocusEvent e) {
					focus = false;
					repaint();
				}
			});
			if (nhieuDong) {
				JScrollPane sp = new JScrollPane(text);
				sp.setBorder(null);
				sp.setOpaque(false);
				sp.getViewport().setOpaque(false);
				add(sp, BorderLayout.CENTER);
			} else {
				add(text, BorderLayout.CENTER);
			}
		}

		String getText() {
			return text.getText();
		}

		void setText(String s) {
			text.setText(s);
			text.setCaretPosition(0);
		}

		@Override
		public boolean requestFocusInWindow() {
			return text.requestFocusInWindow();
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(Color.WHITE);
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
			g2.setColor(focus ? PRIMARY : BORDER);
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
			g2.dispose();
		}
	}

	/** Ô nhập mật khẩu bo góc có nút con mắt hiện / ẩn mật khẩu ở bên phải. */
	private static class OMatKhau extends JPanel {
		private static final long serialVersionUID = 1L;
		private final JPasswordField truong = new JPasswordField();
		private boolean focus = false;

		OMatKhau() {
			setOpaque(false);
			setLayout(new BorderLayout(8, 0));
			setBorder(new EmptyBorder(0, 14, 0, 12));
			truong.setOpaque(false);
			truong.setBorder(null);
			truong.setFont(FONT_BODY);
			truong.setForeground(TEXT_DARK);
			truong.addFocusListener(new FocusAdapter() {
				@Override
				public void focusGained(FocusEvent e) {
					focus = true;
					repaint();
				}

				@Override
				public void focusLost(FocusEvent e) {
					focus = false;
					repaint();
				}
			});
			char macDinh = truong.getEchoChar();
			NutMat mat = new NutMat(ICON_MAT, ICON_MAT_GACH, false, hien -> truong.setEchoChar(hien ? (char) 0 : macDinh));
			add(truong, BorderLayout.CENTER);
			JPanel wrap = new JPanel(new GridBagLayout());
			wrap.setOpaque(false);
			wrap.add(mat);
			add(wrap, BorderLayout.EAST);
		}

		String getMatKhau() {
			return new String(truong.getPassword());
		}

		@Override
		public boolean requestFocusInWindow() {
			return truong.requestFocusInWindow();
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(Color.WHITE);
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
			g2.setColor(focus ? PRIMARY : BORDER);
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
			g2.dispose();
		}
	}

	/** Nút của popup, tự vẽ cả chữ và icon. CHINH: nền xanh; VIEN_XAM: nền xám nhạt. */
	private static class NutDialog extends JButton {
		private static final long serialVersionUID = 1L;
		static final int CHINH = 0;
		static final int VIEN_XAM = 1;

		private final String nhan;
		private final int kieu;
		private final SlotIcon icon;
		private boolean hover = false;

		NutDialog(String nhan, int kieu, String iconPath) {
			super();
			this.nhan = nhan;
			this.kieu = kieu;
			this.icon = new SlotIcon(iconPath, 16, 16,
					kieu == CHINH ? new Color(255, 255, 255, 190) : new Color(150, 155, 165));
			setFont(FONT_BOLD);
			setFocusPainted(false);
			setBorderPainted(false);
			setContentAreaFilled(false);
			setOpaque(false);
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
		public Dimension getPreferredSize() {
			FontMetrics fm = getFontMetrics(getFont());
			return new Dimension(fm.stringWidth(nhan) + 16 + 8 + 40, 40);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			int w = getWidth() - 1;
			int h = getHeight() - 1;
			Color nen, vien, chu;
			if (kieu == CHINH) {
				nen = hover ? PRIMARY_DARK : PRIMARY;
				vien = nen;
				chu = Color.WHITE;
			} else {
				nen = hover ? new Color(230, 233, 238) : new Color(238, 240, 243);
				vien = new Color(190, 196, 206);
				chu = new Color(70, 76, 88);
			}
			g2.setColor(nen);
			g2.fillRoundRect(0, 0, w, h, 10, 10);
			g2.setColor(vien);
			g2.drawRoundRect(0, 0, w, h, 10, 10);

			FontMetrics fm = g2.getFontMetrics(getFont());
			int noiDung = 16 + 8 + fm.stringWidth(nhan);
			int x = (getWidth() - noiDung) / 2;
			icon.paintIcon(this, g2, x, (getHeight() - 16) / 2);
			g2.setFont(getFont());
			g2.setColor(chu);
			g2.drawString(nhan, x + 16 + 8, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
			g2.dispose();
		}
	}
}
