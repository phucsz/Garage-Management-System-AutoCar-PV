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

import business.BaoCaoThuNganBUS;
import entity.NhanVien;
import entity.ThongKeThuNgan;
import gui.TrangChuBaseGUI.MucMenu;

public class TrangChuThuNganGUI extends TrangChuBaseGUI {
	private static final long serialVersionUID = 1L;
	private static final Color MAU_CHU = new Color(26, 35, 126);
	private static final Color MAU_CHU_TOI = new Color(55, 71, 110);
	private static final Color MAU_CHU_PHU = new Color(96, 115, 140);
	private static final Color MAU_XANH_DAM = new Color(21, 101, 192);
	private static final Color MAU_NEN = new Color(239, 243, 247);
	private static final Color MAU_VIEN = new Color(215, 228, 242);
	private static final Color MAU_DO = new Color(211, 47, 47);
	private static final Color MAU_DOANH_THU = new Color(255, 243, 224);
	private static final Color MAU_CHO_THANH_TOAN = new Color(255, 243, 224);
	private static final Color MAU_DA_THANH_TOAN = new Color(232, 245, 233);
	private static final String FONT = "Segoe UI";
	private static final NumberFormat FMT_TIEN = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final NumberFormat FMT_SO_LUONG = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

	private static final String ICON_TRANG_CHU = IMG_TRANG_CHU;
	private static final String ICON_THANH_TOAN = "/images/icon_thanhToan.png";
	private static final String ICON_BAO_CAO = IMG_BAO_CAO;

	public static final String KEY_CHI_TIET_THANH_TOAN = "chitietthanhtoan";

	private static final MucMenu[] MENU = {
			new MucMenu(KEY_TRANG_CHU, "Trang Chủ", ICON_TRANG_CHU),
			new MucMenu(KEY_THANH_TOAN, "Thanh Toán Hóa Đơn", ICON_THANH_TOAN),
			new MucMenu(KEY_BAO_CAO, "Báo Cáo Thống Kê", ICON_BAO_CAO),
			new MucMenu(KEY_TRO_LY_AI, "Trợ lý AI", IMG_TRO_LY) };

	private final String tenThuNgan;
	private final String maThuNgan;
	private final DanhSachHoaDonGUI danhSachGUI;
	private final ThanhToanHoaDonGUI thanhToanGUI;
	private final BaoCaoThuNganGUI baoCaoGUI;
	private final ChatbotGUI troLyAI;
	
	private final BaoCaoThuNganBUS baoCaoBUS = new BaoCaoThuNganBUS();

	private JLabel lblDongHo;
	private JLabel lblNgayHienTai;
	private JLabel lblDoanhThuHomNay;
	private JLabel lblHoaDonChoThanhToan;
	private JLabel lblHoaDonDaThanhToan;
	private Timer timerDongHo;

	public TrangChuThuNganGUI(NhanVien nv) {
		super(nv, "Thu ngân", MENU);
		tenThuNgan = nv.getHoTenNV();
		maThuNgan = nv.getMaNV();

		themCard(KEY_TRANG_CHU, taoTrangChu());

		thanhToanGUI = new ThanhToanHoaDonGUI(() -> hienThi(KEY_THANH_TOAN));
		thanhToanGUI.setThuNgan(maThuNgan);
		baoCaoGUI = new BaoCaoThuNganGUI(nv);
		danhSachGUI = new DanhSachHoaDonGUI(
				() -> hienThi(KEY_TRANG_CHU),
				maHD -> {
					thanhToanGUI.napHoaDon(maHD, false);
					hienThi(KEY_CHI_TIET_THANH_TOAN, KEY_THANH_TOAN);
				},
				maHD -> {
					thanhToanGUI.napHoaDon(maHD, true);
					hienThi(KEY_CHI_TIET_THANH_TOAN, KEY_THANH_TOAN);
				},
				maHD -> {
					thanhToanGUI.inHoaDon(maHD);
				});
		themCard(KEY_THANH_TOAN, danhSachGUI);
		themCard(KEY_CHI_TIET_THANH_TOAN, thanhToanGUI);
		themCard(KEY_BAO_CAO, baoCaoGUI);
		
		troLyAI = new ChatbotGUI("THUNGAN");
		themCard(KEY_TRO_LY_AI, troLyAI);

		hoanTat();
		khoiDongDongHo();
	}

	@Override
	protected void onHienThi(String key) {
		if (KEY_TRANG_CHU.equals(key)) {
			taiThongKeHomNay();
		} else if (KEY_THANH_TOAN.equals(key)) {
			danhSachGUI.refresh();
		} else if (KEY_CHI_TIET_THANH_TOAN.equals(key)) {
			thanhToanGUI.refresh();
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
		noiDung.add(taoTieuDe("Theo dõi hóa đơn hôm nay"));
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
		JLabel lblChao = taoLabel("Xin chào " + tenThuNgan, 28, Font.BOLD, MAU_CHU);
		lblChao.setAlignmentX(Component.LEFT_ALIGNMENT);
		pnlChiTiet.add(lblChao);
		pnlChiTiet.add(Box.createVerticalStrut(4));
		JPanel pnlVaiTro = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		pnlVaiTro.setOpaque(false);
		pnlVaiTro.setAlignmentX(Component.LEFT_ALIGNMENT);
		pnlVaiTro.add(new ImageSlot(IMG_VAI_TRO, 16, 16, false));
		pnlVaiTro.add(taoLabel("Vai trò: Thu ngân", 13, Font.BOLD, Color.BLACK));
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
		pnl.add(taoTheChucNang("<html>Thanh toán<br>hóa đơn</html>",
				ICON_THANH_TOAN, this::moDanhSachHoaDon));
		pnl.add(taoTheChucNang("Xem thống kê", ICON_BAO_CAO, this::moBaoCao));
		pnl.setAlignmentX(Component.LEFT_ALIGNMENT);
		return pnl;
	}

	private ActionButton taoTheChucNang(String tieuDe, String iconPath, Runnable hanhDong) {
		ActionButton button = new ActionButton(tieuDe, ActionButton.KIEU_CHINH, iconPath);
		button.setPreferredSize(new Dimension(184, 70));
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

		lblDoanhThuHomNay = taoGiaTriThongKe("—", 26);
		lblHoaDonChoThanhToan = taoGiaTriThongKe("—", 30);
		lblHoaDonDaThanhToan = taoGiaTriThongKe("—", 30);
		pnl.add(taoTheThongKe("Doanh thu hôm nay", lblDoanhThuHomNay,
				IMG_DOANH_THU, MAU_DOANH_THU, false,
				() -> moHoaDonHomNay(DanhSachHoaDonGUI.DB_CHUA_THANH_TOAN)));
		pnl.add(taoTheThongKe("<html>Hóa đơn đang chờ<br>thanh toán</html>",
				lblHoaDonChoThanhToan, IMG_HD_TT, MAU_CHO_THANH_TOAN, true,
				() -> moHoaDonHomNay(DanhSachHoaDonGUI.DB_CHUA_THANH_TOAN)));
		pnl.add(taoTheThongKe("<html>Hóa đơn đã thanh<br>toán</html>",
				lblHoaDonDaThanhToan, IMG_HOAN_THANH, MAU_DA_THANH_TOAN, true,
				() -> moHoaDonHomNay(DanhSachHoaDonGUI.DB_DA_THANH_TOAN)));
		return pnl;
	}

	private JLabel taoGiaTriThongKe(String giaTri, int coChu) {
		JLabel lbl = new JLabel(giaTri, SwingConstants.LEFT);
		lbl.setFont(new Font(FONT, Font.BOLD, coChu));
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

		JPanel pnlDau = new JPanel(new BorderLayout(6, 0));
		pnlDau.setOpaque(false);
		RoundedPanel nenIcon = new RoundedPanel(20, mauNenIcon);
		nenIcon.setLayout(new GridBagLayout());
		nenIcon.setPreferredSize(new Dimension(36, 36));
		nenIcon.add(new ImageSlot(iconPath, 18, 18, false));
		pnlDau.add(nenIcon, BorderLayout.WEST);
		pnlDau.add(taoLabel(tieuDe, 11, Font.BOLD, MAU_CHU_TOI), BorderLayout.CENTER);
		if (coNutXem) {
			ActionButton btnXem = new ActionButton("Xem", ActionButton.KIEU_VIEN_XANH);
			btnXem.setPreferredSize(new Dimension(66, 28));
			btnXem.setFont(new Font(FONT, Font.BOLD, 11));
			btnXem.addActionListener(e -> hanhDong.run());
			pnlDau.add(btnXem, BorderLayout.EAST);
		}

		lblGiaTri.setForeground(MAU_CHU);
		card.add(pnlDau, BorderLayout.NORTH);
		card.add(lblGiaTri, BorderLayout.CENTER);
		return card;
	}

	private void taiThongKeHomNay() {
		lblDoanhThuHomNay.setText("—");
		lblHoaDonChoThanhToan.setText("—");
		lblHoaDonDaThanhToan.setText("—");
		try {
			ThongKeThuNgan thongKe = baoCaoBUS.layThongKeTrangChu(maThuNgan);
			lblDoanhThuHomNay.setText(FMT_TIEN.format(thongKe.getTongDoanhThu()) + " đ");
			lblHoaDonChoThanhToan.setText(FMT_SO_LUONG.format(thongKe.getTongHoaDonChoThanhToan()));
			lblHoaDonDaThanhToan.setText(FMT_SO_LUONG.format(thongKe.getTongHoaDonDaThanhToan()));
		} catch (IllegalArgumentException e) {
			JOptionPane.showMessageDialog(this, e.getMessage(), "Thông báo", JOptionPane.WARNING_MESSAGE);
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(this, "Không thể tải thống kê hóa đơn hôm nay:\n" + e.getMessage(),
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

	private void moDanhSachHoaDon() {
		hienThi(KEY_THANH_TOAN);
	}

	private void moHoaDonHomNay(String trangThaiDB) {
		hienThi(KEY_THANH_TOAN);
		danhSachGUI.locTheoNgayVaTrangThai(LocalDate.now(), trangThaiDB);
	}

	private void moBaoCao() {
		hienThi(KEY_BAO_CAO);
	}
}
