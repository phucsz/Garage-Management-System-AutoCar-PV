package gui;

import static gui.UITheme.*;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import business.BaoCaoTiepNhanVienBUS;
import entity.NhanVien;
import entity.ThongKeTiepNhanVien;

public class TrangChuTiepNhanVienGUI extends TrangChuBaseGUI {
	private static final long serialVersionUID = 1L;
	private static final Color MAU_CHU = new Color(26, 35, 126);
	private static final Color MAU_CHU_TOI = new Color(55, 71, 110);
	private static final Color MAU_CHU_PHU = new Color(96, 115, 140);
	private static final Color MAU_XANH_DAM = new Color(21, 101, 192);
	private static final Color MAU_NEN = new Color(239, 243, 247);
	private static final Color MAU_VIEN = new Color(215, 228, 242);
	private static final Color MAU_DO = new Color(211, 47, 47);
	private static final Color MAU_TONG_NEN = new Color(255, 243, 224);
	private static final Color MAU_XE_NEN = new Color(255, 243, 224);
	private static final Color MAU_KHACH_NEN = new Color(232, 245, 233);
	private static final String FONT = "Segoe UI";
	private static final NumberFormat FMT_SO_LUONG = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

	private static final String ICON_TRANG_CHU = IMG_TRANG_CHU;
	private static final String ICON_KHACH_HANG = IMG_KHACH_HANG;
	private static final String ICON_TIEP_NHAN = IMG_TIEP_NHAN;
	private static final String ICON_BAO_CAO = IMG_BAO_CAO;

	private static final MucMenu[] MENU = {
			new MucMenu(KEY_TRANG_CHU, "Trang Chủ", ICON_TRANG_CHU),
			new MucMenu(KEY_TIEP_NHAN, "Tiếp Nhận Xe", ICON_TIEP_NHAN),
			new MucMenu(KEY_KHACH_HANG, "Khách Hàng & Xe", ICON_KHACH_HANG),
			new MucMenu(KEY_BAO_CAO, "Báo Cáo Thống Kê", ICON_BAO_CAO),
			new MucMenu(KEY_TRO_LY_AI, "Trợ lý AI", IMG_TRO_LY) };

	private final String tenNhanVien;
	private final String maNhanVien;
	private final LapPhieuTiepNhanGUI lapPhieuGUI;
	private final TraCuuPhieuTiepNhanGUI traCuuGUI;
	private final KhachHangVaXeGUI khachHangVaXeGUI;
	private final BaoCaoTiepNhanVienGUI baoCaoGUI;
	private final ChatbotGUI troLyAI;
	
	private final BaoCaoTiepNhanVienBUS baoCaoBUS = new BaoCaoTiepNhanVienBUS();

	private JLabel lblDongHo;
	private JLabel lblNgayHienTai;
	private JLabel lblTongPhieuTiepNhan;
	private JLabel lblTongXeTiepNhan;
	private JLabel lblTongKhachTiepNhan;
	private Timer timerDongHo;

	public TrangChuTiepNhanVienGUI(NhanVien nv) throws SQLException {
		super(nv, "Tiếp nhận viên", MENU);
		tenNhanVien = nv.getHoTenNV();
		maNhanVien = nv.getMaNV();

		themCard(KEY_TRANG_CHU, taoTrangChu());

		lapPhieuGUI = new LapPhieuTiepNhanGUI(nv,
				() -> hienThi(KEY_TRA_CUU_TIEP_NHAN, KEY_TIEP_NHAN));
		traCuuGUI = new TraCuuPhieuTiepNhanGUI(() -> hienThi(KEY_TIEP_NHAN));
		khachHangVaXeGUI = new KhachHangVaXeGUI(() -> hienThi(KEY_TRANG_CHU));
		baoCaoGUI = new BaoCaoTiepNhanVienGUI(nv);

		themCard(KEY_TIEP_NHAN, lapPhieuGUI);
		themCard(KEY_TRA_CUU_TIEP_NHAN, traCuuGUI);
		themCard(KEY_KHACH_HANG, khachHangVaXeGUI);
		themCard(KEY_BAO_CAO, baoCaoGUI);

		troLyAI = new ChatbotGUI("TIEPNHANVIEN");
		themCard(KEY_TRO_LY_AI, troLyAI);
		
		hoanTat();
		khoiDongDongHo();
	}

	@Override
	protected void onHienThi(String key) {
		if (KEY_TRANG_CHU.equals(key)) {
			taiThongKeHomNay();
		} else if (KEY_TIEP_NHAN.equals(key)) {
			try {
				lapPhieuGUI.refresh();
			} catch (SQLException e) {
				JOptionPane.showMessageDialog(this, "Không thể tải màn hình tiếp nhận xe:\n" + e.getMessage(),
						"Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
			}
		} else if (KEY_TRA_CUU_TIEP_NHAN.equals(key)) {
			traCuuGUI.datLai();
		} else if (KEY_KHACH_HANG.equals(key)) {
			khachHangVaXeGUI.refresh();
		} else if (KEY_BAO_CAO.equals(key)) {
			baoCaoGUI.datLai();
		}
	}

	private JPanel taoTrangChu() {
		ScrollablePanel noiDung = new ScrollablePanel(new BorderLayout());
		noiDung.setLayout(new BoxLayout(noiDung, BoxLayout.Y_AXIS));
		noiDung.setBackground(MAU_NEN);
		noiDung.setBorder(new EmptyBorder(22, 24, 26, 24));
		noiDung.add(taoTieuDeTrang());
		noiDung.add(Box.createVerticalStrut(18));
		noiDung.add(taoKhuVucThongTin());
		noiDung.add(Box.createVerticalStrut(20));
		noiDung.add(taoTieuDe("Điều hướng nhanh"));
		noiDung.add(Box.createVerticalStrut(10));
		noiDung.add(taoKhuVucChucNang());
		noiDung.add(Box.createVerticalStrut(16));
		noiDung.add(taoTieuDe("Theo dõi tiến độ công việc hôm nay"));
		noiDung.add(Box.createVerticalStrut(10));
		noiDung.add(taoKhuVucThongKe());

		JScrollPane scroll = new JScrollPane(noiDung,
				ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(null);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		scroll.getViewport().setBackground(MAU_NEN);
		JPanel root = new JPanel(new BorderLayout());
		root.setBackground(MAU_NEN);
		root.add(scroll, BorderLayout.CENTER);
		return root;
	}

	private JPanel taoTieuDeTrang() {
		JPanel pnl = new JPanel();
		pnl.setOpaque(false);
		pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
		pnl.add(taoLabel("Trang Chủ", 24, Font.BOLD, MAU_CHU));
		pnl.add(Box.createVerticalStrut(4));
		pnl.add(taoLabel("Tổng hợp nhanh các chỉ số vận hành và điều hướng nhanh.",
				12, Font.PLAIN, MAU_CHU_PHU));
		pnl.setAlignmentX(Component.LEFT_ALIGNMENT);
		return pnl;
	}

	private JPanel taoKhuVucThongTin() {
		RoundedPanel card = new RoundedPanel(14, Color.WHITE);
		card.setLayout(new BorderLayout(16, 0));
		card.setBorder(new CompoundBorder(new LineBorder(MAU_VIEN, 1, true),
				new EmptyBorder(12, 14, 12, 18)));
		card.setPreferredSize(new Dimension(0, 104));
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
		card.setAlignmentX(Component.LEFT_ALIGNMENT);

		RoundedPanel avatarNen = new RoundedPanel(42, PRIMARY_LIGHT);
		avatarNen.setLayout(new GridBagLayout());
		avatarNen.setPreferredSize(new Dimension(80, 80));
		avatarNen.add(new ImageSlot(IMG_AVATAR, 72, 72, false));

		JPanel pnlChiTiet = new JPanel();
		pnlChiTiet.setOpaque(false);
		pnlChiTiet.setLayout(new BoxLayout(pnlChiTiet, BoxLayout.Y_AXIS));
		JLabel lblChao = taoLabel("Xin chào " + tenNhanVien, 28, Font.BOLD, MAU_CHU);
		lblChao.setAlignmentX(Component.LEFT_ALIGNMENT);
		pnlChiTiet.add(lblChao);
		pnlChiTiet.add(Box.createVerticalStrut(4));
		JPanel pnlVaiTro = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		pnlVaiTro.setOpaque(false);
		pnlVaiTro.setAlignmentX(Component.LEFT_ALIGNMENT);
		pnlVaiTro.add(new ImageSlot(IMG_VAI_TRO, 16, 16, false));
		pnlVaiTro.add(taoLabel("Vai trò: Tiếp nhận viên", 13, Font.BOLD, Color.BLACK));
		pnlChiTiet.add(pnlVaiTro);

		JPanel pnlDongHo = new JPanel();
		pnlDongHo.setOpaque(false);
		pnlDongHo.setLayout(new BoxLayout(pnlDongHo, BoxLayout.Y_AXIS));
		lblDongHo = taoLabel("00:00:00", 34, Font.BOLD, MAU_DO);
		lblDongHo.setAlignmentX(Component.RIGHT_ALIGNMENT);
		lblNgayHienTai = taoLabel("", 12, Font.PLAIN, MAU_XANH_DAM);
		lblNgayHienTai.setAlignmentX(Component.RIGHT_ALIGNMENT);
		pnlDongHo.add(Box.createVerticalGlue());
		pnlDongHo.add(lblDongHo);
		pnlDongHo.add(lblNgayHienTai);
		pnlDongHo.add(Box.createVerticalGlue());

		card.add(avatarNen, BorderLayout.WEST);
		card.add(pnlChiTiet, BorderLayout.CENTER);
		card.add(pnlDongHo, BorderLayout.EAST);
		return card;
	}

	private JPanel taoTieuDe(String text) {
		JPanel pnl = new JPanel(new BorderLayout());
		pnl.setOpaque(false);
		pnl.add(taoLabel(text, 16, Font.BOLD, MAU_CHU), BorderLayout.WEST);
		pnl.setAlignmentX(Component.LEFT_ALIGNMENT);
		return pnl;
	}

	private JPanel taoKhuVucChucNang() {
		JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
		pnl.setOpaque(false);
		pnl.add(taoTheChucNang("<html>Tiếp nhận<br>xe</html>",
				ICON_TIEP_NHAN, () -> hienThi(KEY_TIEP_NHAN)));
		pnl.add(taoTheChucNang("<html>Tra cứu<br>PTN</html>",
				IMG_TIM_KIEM, () -> hienThi(KEY_TRA_CUU_TIEP_NHAN, KEY_TIEP_NHAN)));
		pnl.add(taoTheChucNang("<html>Khách hàng<br>&amp; Xe</html>",
				ICON_KHACH_HANG, () -> hienThi(KEY_KHACH_HANG)));
		pnl.add(taoTheChucNang("<html>Xem thống<br>kê</html>",
				ICON_BAO_CAO, () -> hienThi(KEY_BAO_CAO)));
		pnl.setAlignmentX(Component.LEFT_ALIGNMENT);
		return pnl;
	}

	private ActionButton taoTheChucNang(String tieuDe, String iconPath, Runnable hanhDong) {
		ActionButton button = new ActionButton(tieuDe, ActionButton.KIEU_CHINH, iconPath);
		button.setPreferredSize(new Dimension(172, 70));
		button.setFont(new Font(FONT, Font.BOLD, 15));
		button.addActionListener(e -> hanhDong.run());
		return button;
	}

	private JPanel taoKhuVucThongKe() {
		JPanel pnl = new JPanel(new GridLayout(1, 3, 12, 0));
		pnl.setOpaque(false);
		pnl.setPreferredSize(new Dimension(0, 150));
		pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
		pnl.setAlignmentX(Component.LEFT_ALIGNMENT);

		lblTongPhieuTiepNhan = taoGiaTriThongKe("—");
		lblTongXeTiepNhan = taoGiaTriThongKe("—");
		lblTongKhachTiepNhan = taoGiaTriThongKe("—");
		pnl.add(taoTheThongKe("<html>Số phiếu đã tiếp<br>nhận</html>",
				lblTongPhieuTiepNhan, IMG_TONG_PTN, MAU_TONG_NEN, true, this::moDanhSachPhieuHomNay));
		pnl.add(taoTheThongKe("Số xe đã tiếp nhận",
				lblTongXeTiepNhan, IMG_XE_TN, MAU_XE_NEN, false, null));
		pnl.add(taoTheThongKe("<html>Số khách hàng đã<br>tiếp nhận</html>",
				lblTongKhachTiepNhan, IMG_KH_TN, MAU_KHACH_NEN, false, null));
		return pnl;
	}

	private JLabel taoGiaTriThongKe(String giaTri) {
		JLabel lbl = new JLabel(giaTri, SwingConstants.LEFT);
		lbl.setFont(new Font(FONT, Font.BOLD, 30));
		lbl.setForeground(MAU_CHU);
		return lbl;
	}

	private JPanel taoTheThongKe(String tieuDe, JLabel lblGiaTri, String iconPath,
			Color mauNenIcon, boolean coNutXem, Runnable hanhDong) {
		RoundedPanel card = new RoundedPanel(12, Color.WHITE);
		card.setLayout(new BorderLayout(0, 10));
		card.setBorder(new CompoundBorder(new LineBorder(MAU_VIEN, 1, true),
				new EmptyBorder(12, 14, 12, 14)));
		card.setPreferredSize(new Dimension(0, 150));
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));

		JPanel pnlDau = new JPanel(new BorderLayout(8, 0));
		pnlDau.setOpaque(false);
		RoundedPanel nenIcon = new RoundedPanel(20, mauNenIcon);
		nenIcon.setLayout(new GridBagLayout());
		nenIcon.setPreferredSize(new Dimension(40, 40));
		nenIcon.add(new ImageSlot(iconPath, 20, 20, false));
		pnlDau.add(nenIcon, BorderLayout.WEST);
		pnlDau.add(taoLabel(tieuDe, 12, Font.BOLD, MAU_CHU_TOI), BorderLayout.CENTER);
		if (coNutXem) {
			ActionButton btnXem = new ActionButton("Xem", ActionButton.KIEU_VIEN_XANH);
			btnXem.setPreferredSize(new Dimension(72, 30));
			btnXem.setFont(new Font(FONT, Font.BOLD, 12));
			btnXem.addActionListener(e -> hanhDong.run());
			pnlDau.add(btnXem, BorderLayout.EAST);
		}

		lblGiaTri.setFont(new Font(FONT, Font.BOLD, 30));
		lblGiaTri.setForeground(MAU_CHU);
		card.add(pnlDau, BorderLayout.NORTH);
		card.add(lblGiaTri, BorderLayout.CENTER);
		return card;
	}

	private void taiThongKeHomNay() {
		lblTongPhieuTiepNhan.setText("—");
		lblTongXeTiepNhan.setText("—");
		lblTongKhachTiepNhan.setText("—");
		LocalDate homNay = LocalDate.now();
		try {
			ThongKeTiepNhanVien thongKe = baoCaoBUS.layThongKe(maNhanVien, homNay, homNay);
			lblTongPhieuTiepNhan.setText(FMT_SO_LUONG.format(thongKe.getTongPhieuTiepNhan()));
			lblTongXeTiepNhan.setText(FMT_SO_LUONG.format(thongKe.getTongXeTiepNhan()));
			lblTongKhachTiepNhan.setText(FMT_SO_LUONG.format(thongKe.getTongKhachTiepNhan()));
		} catch (IllegalArgumentException e) {
			JOptionPane.showMessageDialog(this, e.getMessage(), "Thông báo", JOptionPane.WARNING_MESSAGE);
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(this, "Không thể tải thống kê tiếp nhận hôm nay:\n" + e.getMessage(),
					"Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void khoiDongDongHo() {
		timerDongHo = new Timer(1000, (ActionEvent e) -> capNhatDongHo());
		timerDongHo.start();
		capNhatDongHo();
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosed(WindowEvent e) {
				timerDongHo.stop();
			}
		});
	}

	private void capNhatDongHo() {
		DateTimeFormatter dinhDangGio = DateTimeFormatter.ofPattern("HH:mm:ss");
		DateTimeFormatter dinhDangNgay = DateTimeFormatter.ofPattern(
				"EEEE, dd/MM/yyyy", Locale.forLanguageTag("vi-VN"));
		lblDongHo.setText(LocalTime.now().format(dinhDangGio));
		String ngay = LocalDate.now().format(dinhDangNgay);
		lblNgayHienTai.setText(ngay.isEmpty()
				? ngay
				: ngay.substring(0, 1).toUpperCase(Locale.forLanguageTag("vi-VN")) + ngay.substring(1));
	}

	private JLabel taoLabel(String text, int coChu, int kieuChu, Color mauChu) {
		JLabel label = new JLabel(text);
		label.setFont(new Font(FONT, kieuChu, coChu));
		label.setForeground(mauChu);
		return label;
	}

	private void moDanhSachPhieuHomNay() {
		hienThi(KEY_TRA_CUU_TIEP_NHAN, KEY_TIEP_NHAN);
		traCuuGUI.traCuuHomNayCuaNhanVien(maNhanVien);
	}
}
