package gui;

import static gui.UITheme.*;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import business.BaoCaoQuanLyBUS;
import entity.NhanVien;
import entity.ThongKeQuanLy;

public class TrangChuQuanLyGUI extends TrangChuBaseGUI {
	private static final long serialVersionUID = 1L;
	private static final String FONT = "Segoe UI";
	private static final Color MAU_CHU = new Color(26, 35, 126);
	private static final Color MAU_CHU_TOI = new Color(55, 71, 110);
	private static final Color MAU_CHU_PHU = new Color(96, 115, 140);
	private static final Color MAU_NEN = new Color(239, 243, 247);
	private static final Color MAU_VIEN = new Color(215, 228, 242);
	private static final Color MAU_DO = new Color(211, 47, 47);
	private static final NumberFormat FMT_TIEN = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final NumberFormat FMT_SO_LUONG = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

	private static final String ICON_TRANG_CHU = IMG_TRANG_CHU;
	private static final String ICON_PHAN_CONG = "/images/icon_cvphuTrach.png";
	private static final String ICON_YEU_CAU = "/images/icon_yeuCauXuatKho.png";
	private static final String ICON_PHU_TUNG = IMG_PHU_TUNG;
	private static final String ICON_DICH_VU = IMG_DICH_VU;
	private static final String ICON_NHAN_VIEN = IMG_NHAN_VIEN;
	private static final String ICON_KHUYEN_MAI = IMG_KHUYEN_MAI;
	private static final String ICON_BAO_CAO = IMG_BAO_CAO;

	private static final MucMenu[] MENU = {
			new MucMenu(KEY_TRANG_CHU, "Trang Chủ", ICON_TRANG_CHU),
			new MucMenu(KEY_PHAN_CONG, "Phân công công việc", ICON_PHAN_CONG),
			new MucMenu(KEY_YEU_CAU, "Yêu cầu xuất kho", ICON_YEU_CAU),
			new MucMenu(KEY_PHU_TUNG, "Quản Lý Phụ Tùng", ICON_PHU_TUNG),
			new MucMenu(KEY_DICH_VU, "Quản Lý Dịch Vụ", ICON_DICH_VU),
			new MucMenu(KEY_NHAN_VIEN, "Nhân Viên", ICON_NHAN_VIEN),
			new MucMenu(KEY_KHUYEN_MAI, "Khuyến Mãi", ICON_KHUYEN_MAI),
			new MucMenu(KEY_BAO_CAO, "Báo Cáo Thống Kê", ICON_BAO_CAO),
			new MucMenu(KEY_TRO_LY_AI, "Trợ lý AI", IMG_TRO_LY) }; 

	public static final String KEY_NHAP_KHO = "nhapkho";
	public static final String KEY_TRA_CUU_PHIEU_NHAP_KHO = "tracuuphieunhapkho";

	private final String tenQuanLy;
	private final NhanVienGUI nhanVienGUI;
	private final QuanLyPhuTungGUI phuTungGUI;
	private final QuanLyDichVuGUI dichVuGUI;
	private final NhapKhoGUI nhapKhoGUI;
	private final PhanCongCongViecGUI phanCongGUI;
	private final TraCuuPhieuNhapKhoGUI traCuuPhieuNhapGUI;
	private final KhuyenMaiGUI khuyenMaiGUI;
	private final DuyetYeuCauXuatKhoGUI yeuCauXuatKhoGUI;
	private final BaoCaoQuanLyGUI baoCaoThongKeGUI;
	private final ChatbotGUI troLyAI;
	
	private final BaoCaoQuanLyBUS baoCaoBUS = new BaoCaoQuanLyBUS();

	private JLabel lblDongHo;
	private JLabel lblNgayHienTai;
	private JLabel lblDoanhThuHomNay;
	private JLabel lblCongViecChoPhanCong;
	private JLabel lblYeuCauXuatKhoChoDuyet;
	private JLabel lblPhuTungHetHang;
	private Timer timerDongHo;

	public TrangChuQuanLyGUI(NhanVien nv) {
		super(nv, "Quản lý", MENU);
		tenQuanLy = nv.getHoTenNV();

		themCard(KEY_TRANG_CHU, taoTrangChu());

		nhanVienGUI = new NhanVienGUI(() -> hienThi(KEY_TRANG_CHU));
		themCard(KEY_NHAN_VIEN, nhanVienGUI);

		phuTungGUI = new QuanLyPhuTungGUI(
				() -> hienThi(KEY_TRANG_CHU),
				() -> hienThi(KEY_NHAP_KHO, KEY_PHU_TUNG),
				() -> hienThi(KEY_TRA_CUU_PHIEU_NHAP_KHO, KEY_PHU_TUNG));
		themCard(KEY_PHU_TUNG, phuTungGUI);

		nhapKhoGUI = new NhapKhoGUI(() -> hienThi(KEY_PHU_TUNG));
		traCuuPhieuNhapGUI = new TraCuuPhieuNhapKhoGUI(() -> hienThi(KEY_PHU_TUNG));
		nhapKhoGUI.setNguoiLap(nv.getMaNV(), nv.getHoTenNV());
		themCard(KEY_NHAP_KHO, nhapKhoGUI);
		themCard(KEY_TRA_CUU_PHIEU_NHAP_KHO, traCuuPhieuNhapGUI);

		phanCongGUI = new PhanCongCongViecGUI(() -> hienThi(KEY_TRANG_CHU));
		themCard(KEY_PHAN_CONG, phanCongGUI);

		yeuCauXuatKhoGUI = new DuyetYeuCauXuatKhoGUI(() -> hienThi(KEY_TRANG_CHU));
		yeuCauXuatKhoGUI.setNguoiDuyet(nv.getMaNV(), nv.getHoTenNV());
		themCard(KEY_YEU_CAU, yeuCauXuatKhoGUI);

		dichVuGUI = new QuanLyDichVuGUI(() -> hienThi(KEY_TRANG_CHU));
		themCard(KEY_DICH_VU, dichVuGUI);

		khuyenMaiGUI = new KhuyenMaiGUI(() -> hienThi(KEY_TRANG_CHU));
		themCard(KEY_KHUYEN_MAI, khuyenMaiGUI);

		baoCaoThongKeGUI = new BaoCaoQuanLyGUI();
		themCard(KEY_BAO_CAO, baoCaoThongKeGUI);
		
		troLyAI = new ChatbotGUI("QUANLY");
		themCard(KEY_TRO_LY_AI, troLyAI);

		hoanTat();
		khoiDongDongHo();
	}

	@Override
	protected void onHienThi(String key) {
		if (KEY_TRANG_CHU.equals(key)) {
			taiThongKeTongQuan();
		} else if (KEY_NHAN_VIEN.equals(key)) {
			nhanVienGUI.refresh();
		} else if (KEY_PHU_TUNG.equals(key)) {
			phuTungGUI.refresh();
		} else if (KEY_DICH_VU.equals(key)) {
			dichVuGUI.refresh();
		} else if (KEY_KHUYEN_MAI.equals(key)) {
			khuyenMaiGUI.refresh();
		} else if (KEY_PHAN_CONG.equals(key)) {
			phanCongGUI.refresh();
		} else if (KEY_YEU_CAU.equals(key)) {
			yeuCauXuatKhoGUI.refresh();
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
		noiDung.add(Box.createVerticalStrut(18));
		noiDung.add(taoTieuDe("Tổng quan hệ thống"));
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
		pnl.add(taoLabel("Tổng hợp nhanh hoạt động và tình hình gara.", 12, Font.PLAIN, MAU_CHU_PHU));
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
		JLabel lblChao = taoLabel("Xin chào " + tenQuanLy, 27, Font.BOLD, MAU_CHU);
		lblChao.setAlignmentX(Component.LEFT_ALIGNMENT);
		pnlChiTiet.add(lblChao);
		pnlChiTiet.add(Box.createVerticalStrut(4));
		JPanel pnlVaiTro = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		pnlVaiTro.setOpaque(false);
		pnlVaiTro.setAlignmentX(Component.LEFT_ALIGNMENT);
		pnlVaiTro.add(new ImageSlot(IMG_VAI_TRO, 16, 16, false));
		pnlVaiTro.add(taoLabel("Vai trò: Quản lý", 13, Font.BOLD, Color.BLACK));
		pnlChiTiet.add(pnlVaiTro);

		JPanel pnlDongHo = new JPanel();
		pnlDongHo.setOpaque(false);
		pnlDongHo.setLayout(new BoxLayout(pnlDongHo, BoxLayout.Y_AXIS));
		lblDongHo = taoLabel("00:00:00", 34, Font.BOLD, MAU_DO);
		lblDongHo.setAlignmentX(Component.RIGHT_ALIGNMENT);
		lblNgayHienTai = taoLabel("", 12, Font.PLAIN, MAU_CHU_PHU);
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
		JPanel pnl = new JPanel(new GridLayout(1, 6, 10, 0));
		pnl.setOpaque(false);
		pnl.setPreferredSize(new Dimension(0, 78));
		pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));
		pnl.setAlignmentX(Component.LEFT_ALIGNMENT);
		pnl.add(taoTheChucNang("<html>Quản lý<br>nhân viên</html>", ICON_NHAN_VIEN,
				new Color(21, 101, 192), () -> hienThi(KEY_NHAN_VIEN)));
		pnl.add(taoTheChucNang("<html>Quản lý<br>dịch vụ</html>", ICON_DICH_VU,
				new Color(0, 137, 123), () -> hienThi(KEY_DICH_VU)));
		pnl.add(taoTheChucNang("<html>Quản lý<br>phụ tùng</html>", ICON_PHU_TUNG,
				new Color(67, 160, 71), () -> hienThi(KEY_PHU_TUNG)));
		pnl.add(taoTheChucNang("<html>Nhập kho</html>", IMG_PHU_TUNG,
				new Color(239, 108, 0), () -> hienThi(KEY_NHAP_KHO, KEY_PHU_TUNG)));
		pnl.add(taoTheChucNang("<html>Tra cứu<br>nhập kho</html>", IMG_TIM_KIEM,
				new Color(123, 31, 162), () -> hienThi(KEY_TRA_CUU_PHIEU_NHAP_KHO, KEY_PHU_TUNG)));
		pnl.add(taoTheChucNang("<html>Khuyến mãi</html>", ICON_KHUYEN_MAI,
				new Color(198, 40, 40), () -> hienThi(KEY_KHUYEN_MAI)));
		return pnl;
	}

	private JPanel taoTheChucNang(String tieuDe, String iconPath, Color mauNen, Runnable hanhDong) {
		RoundedPanel card = new RoundedPanel(14, mauNen);
		card.setLayout(new BorderLayout(8, 0));
		card.setBorder(new EmptyBorder(10, 9, 10, 9));
		card.setPreferredSize(new Dimension(0, 78));
		card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

		JPanel iconWrap = new JPanel(new GridBagLayout());
		iconWrap.setOpaque(false);
		iconWrap.add(new ImageSlot(iconPath, 25, 25, false));
		JLabel lbl = new JLabel(tieuDe);
		lbl.setFont(new Font(FONT, Font.BOLD, 13));
		lbl.setForeground(Color.WHITE);

		card.add(iconWrap, BorderLayout.WEST);
		card.add(lbl, BorderLayout.CENTER);
		MouseAdapter click = new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (SwingUtilities.isLeftMouseButton(e)) {
					hanhDong.run();
				}
			}
		};
		themClick(card, click);
		themClick(iconWrap, click);
		themClick(lbl, click);
		return card;
	}

	private void themClick(Component component, MouseAdapter click) {
		component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		component.addMouseListener(click);
	}

	private JPanel taoKhuVucThongKe() {
		JPanel pnl = new JPanel(new GridLayout(1, 4, 12, 0));
		pnl.setOpaque(false);
		pnl.setPreferredSize(new Dimension(0, 158));
		pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 158));
		pnl.setAlignmentX(Component.LEFT_ALIGNMENT);

		lblDoanhThuHomNay = taoGiaTriThongKe("—", 22);
		lblCongViecChoPhanCong = taoGiaTriThongKe("—", 30);
		lblYeuCauXuatKhoChoDuyet = taoGiaTriThongKe("—", 30);
		lblPhuTungHetHang = taoGiaTriThongKe("—", 30);

		pnl.add(taoTheThongKe("<html>Doanh thu<br>hôm nay</html>", lblDoanhThuHomNay,
				IMG_DOANH_THU, new Color(226, 247, 233), () -> hienThi(KEY_BAO_CAO)));
		pnl.add(taoTheThongKe("<html>Công việc chờ<br>phân công</html>", lblCongViecChoPhanCong,
				ICON_PHAN_CONG, new Color(227, 242, 253), () -> hienThi(KEY_PHAN_CONG)));
		pnl.add(taoTheThongKe("<html>Yêu cầu xuất kho<br>chờ duyệt</html>", lblYeuCauXuatKhoChoDuyet,
				ICON_YEU_CAU, new Color(255, 243, 224), () -> hienThi(KEY_YEU_CAU)));
		pnl.add(taoTheThongKe("<html>Phụ tùng<br>hết hàng</html>", lblPhuTungHetHang,
				ICON_PHU_TUNG, new Color(255, 235, 238), () -> hienThi(KEY_PHU_TUNG)));
		return pnl;
	}

	private JLabel taoGiaTriThongKe(String giaTri, int coChu) {
		JLabel lbl = new JLabel(giaTri, SwingConstants.CENTER);
		lbl.setFont(new Font(FONT, Font.BOLD, coChu));
		lbl.setForeground(MAU_CHU);
		return lbl;
	}

	private JPanel taoTheThongKe(String tieuDe, JLabel lblGiaTri, String iconPath,
			Color mauNenIcon, Runnable hanhDong) {
		RoundedPanel card = new RoundedPanel(12, Color.WHITE);
		card.setLayout(new BorderLayout(0, 6));
		card.setBorder(new CompoundBorder(new LineBorder(MAU_VIEN, 1, true),
				new EmptyBorder(11, 12, 10, 12)));

		JPanel pnlDau = new JPanel(new BorderLayout(8, 0));
		pnlDau.setOpaque(false);
		RoundedPanel nenIcon = new RoundedPanel(20, mauNenIcon);
		nenIcon.setLayout(new GridBagLayout());
		nenIcon.setPreferredSize(new Dimension(38, 38));
		nenIcon.add(new ImageSlot(iconPath, 20, 20, false));
		pnlDau.add(nenIcon, BorderLayout.WEST);
		JLabel lblTieuDe = taoLabel(tieuDe, 12, Font.BOLD, MAU_CHU_TOI);
		pnlDau.add(lblTieuDe, BorderLayout.CENTER);

		JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		pnlNut.setOpaque(false);
		ActionButton btnXem = new ActionButton("Xem", ActionButton.KIEU_VIEN_XANH);
		btnXem.setPreferredSize(new Dimension(70, 27));
		btnXem.setFont(new Font(FONT, Font.BOLD, 11));
		btnXem.addActionListener(e -> hanhDong.run());
		pnlNut.add(btnXem);

		card.add(pnlDau, BorderLayout.NORTH);
		card.add(lblGiaTri, BorderLayout.CENTER);
		card.add(pnlNut, BorderLayout.SOUTH);
		return card;
	}

	private void taiThongKeTongQuan() {
		lblDoanhThuHomNay.setText("—");
		lblCongViecChoPhanCong.setText("—");
		lblYeuCauXuatKhoChoDuyet.setText("—");
		lblPhuTungHetHang.setText("—");
		try {
			ThongKeQuanLy thongKe = baoCaoBUS.layThongKeTrangChu();
			lblDoanhThuHomNay.setText(FMT_TIEN.format(thongKe.getTongDoanhThu()) + " đ");
			lblCongViecChoPhanCong.setText(FMT_SO_LUONG.format(thongKe.getCongViecChoPhanCong()));
			lblYeuCauXuatKhoChoDuyet.setText(FMT_SO_LUONG.format(thongKe.getYeuCauXuatKhoChoDuyet()));
			lblPhuTungHetHang.setText(FMT_SO_LUONG.format(thongKe.getPhuTungHetHang()));
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(this, "Không thể tải thống kê tổng quan:\n" + e.getMessage(),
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
}
