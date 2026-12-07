package gui;

import static gui.UITheme.*;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

import business.DanhSachHoaDonBUS;
import entity.HoaDon;
import entity.KhachHang;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.Xe;

/**
 * Màn hình DANH SÁCH HÓA ĐƠN của Thu ngân (JPanel) - nhúng vào CardLayout của TrangChuThuNganGUI.
 *
 * Gồm:
 *  1. Thẻ "Thông tin tra cứu hóa đơn": Mã hóa đơn, Khách hàng / Số điện thoại, Biển số xe, Ngày lập,
 *     Ngày thanh toán, Trạng thái thanh toán; nút Tra cứu, Làm mới
 *  2. Thẻ "Danh sách hóa đơn": Mã hóa đơn, Ngày lập, Khách hàng / SĐT, Biển số xe, Tổng tiền thanh toán,
 *     Trạng thái, Ngày thanh toán, Thao tác
 *
 * QUY TẮC:
 *  - Mỗi lần màn hình được mở (refresh()), bảng chỉ hiển thị các hóa đơn "Chờ thanh toán". Hóa đơn "Đã thanh toán"
 *    chỉ hiện khi thu ngân bấm "Tra cứu" (bộ lọc "Tất cả trạng thái" gồm cả hai loại).
 *  - Hóa đơn "Chờ thanh toán": cột Thao tác là "→ Thanh toán"  -> gọi {@code moThanhToan} (mở ThanhToanHoaDonGUI).
 *  - Hóa đơn "Đã thanh toán": cột Thao tác có hai nút "Xem hóa đơn" và "In hóa đơn".
 *
 * LƯU Ý CSDL (QuanLyGaraOto_v3): giá trị mặc định của HoaDon.trangThai là "Chưa thanh toán" còn trên giao diện hiển thị
 * "Chờ thanh toán" (hằng DB_CHUA_THANH_TOAN bên dưới).
 */
public class DanhSachHoaDonGUI extends JPanel {
	private static final long serialVersionUID = 1L;

	// ====== Giá trị cột HoaDon.trangThai trong CSDL ======
	public static final String DB_CHUA_THANH_TOAN = "Chưa thanh toán"; // hiển thị trên giao diện là "Chờ thanh toán"
	public static final String DB_DA_THANH_TOAN = "Đã thanh toán";

	private static final String NHAN_CHO = "Chờ thanh toán";
	private static final String NHAN_DA = "Đã thanh toán";
	private static final String TAT_CA_TRANG_THAI = "Tất cả trạng thái";

	private static final int SO_DONG_TRANG = 8;
	private static final int CAO_DONG = 60;
	private static final int CAO_HEADER = 40;
	private static final int PAD_TRAI = 16;
	private static final int NUT = 32;
	private static final int KHOANG = 8;
	private static final int COL_THAO_TAC = 7;
	private static final Color DASH = new Color(150, 155, 165);
	private static final String NHAN_THANH_TOAN = "→  Thanh toán";

	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);
	private static final NumberFormat FMT_TIEN = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final Border O_BANG = new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(236, 240, 245)),
			new EmptyBorder(0, PAD_TRAI, 0, 8));

	/** Một hóa đơn đã nạp đủ dữ liệu để hiển thị trong bảng. */
	private static class HoaDonRow {
		final String maHoaDon, tenKhach, sdtKhach, bienSo, trangThai; // trangThai = giá trị DB
		final LocalDateTime ngayLap, ngayThanhToan; // ngayThanhToan null nếu chưa thanh toán
		final double tongTien;

		HoaDonRow(String maHoaDon, LocalDateTime ngayLap, String tenKhach, String sdtKhach, String bienSo,
				double tongTien, String trangThai, LocalDateTime ngayThanhToan) {
			this.maHoaDon = maHoaDon;
			this.ngayLap = ngayLap;
			this.tenKhach = tenKhach == null ? "" : tenKhach;
			this.sdtKhach = sdtKhach == null ? "" : sdtKhach;
			this.bienSo = bienSo == null ? "" : bienSo;
			this.tongTien = tongTien;
			this.trangThai = trangThai;
			this.ngayThanhToan = ngayThanhToan;
		}

		boolean daThanhToan() {
			return DB_DA_THANH_TOAN.equals(trangThai);
		}
	}

	private final Runnable quayVeTrangChu;
	private final Consumer<String> moThanhToan;
	private final Consumer<String> moXemHoaDon;
	private final Consumer<String> moInHoaDon;
	private final DanhSachHoaDonBUS danhSachHoaDonBUS = new DanhSachHoaDonBUS();
	private final List<HoaDonRow> dsHoaDon = new ArrayList<>();
	private int trang = 1;
	private boolean daTraCuu = false;

	// ---- Tra cứu ----
	private Input txtMaHoaDon, txtKhachHang, txtBienSo;
	private NgayChonField dtNgayLap, dtNgayThanhToan;
	private JComboBox<String> cboTrangThai;

	// ---- Danh sách ----
	private CardPanel cardDanhSach;
	private BangCoThongBao tblHoaDon;
	private DefaultTableModel model;
	private JScrollPane spBang;
	private JLabel lblSoTrang;
	private JButton btnTruoc, btnSau;

	/**
	 * @param quayVeTrangChu hành động của nút "Trang chủ thu ngân"
	 * @param moThanhToan    nút "Thanh toán" - nhận mã hóa đơn, mở ThanhToanHoaDonGUI để thanh toán
	 * @param moXemHoaDon    nút "Xem hóa đơn" - nhận mã hóa đơn, mở ThanhToanHoaDonGUI ở chế độ chỉ xem
	 * @param moInHoaDon     nút "In hóa đơn" - nhận mã hóa đơn, mở bản xem trước để in hoặc lưu PDF
	 */
	public DanhSachHoaDonGUI(Runnable quayVeTrangChu, Consumer<String> moThanhToan,
			Consumer<String> moXemHoaDon) {
		this(quayVeTrangChu, moThanhToan, moXemHoaDon, null);
	}

	public DanhSachHoaDonGUI(Runnable quayVeTrangChu, Consumer<String> moThanhToan,
			Consumer<String> moXemHoaDon, Consumer<String> moInHoaDon) {
		this.quayVeTrangChu = quayVeTrangChu;
		this.moThanhToan = moThanhToan;
		this.moXemHoaDon = moXemHoaDon;
		this.moInHoaDon = moInHoaDon;
		setLayout(new BorderLayout());
		setBackground(BG);

		ScrollablePanel trangND = new ScrollablePanel(new BorderLayout(0, 16));
		trangND.setBackground(BG);
		trangND.setBorder(new EmptyBorder(22, 28, 28, 28));
		trangND.add(taoTieuDeTrang(), BorderLayout.NORTH);

		JPanel cacThe = new JPanel(new GridBagLayout());
		cacThe.setOpaque(false);
		themDong(cacThe, taoTheTraCuu(), 0, 16);
		themDong(cacThe, taoTheDanhSach(), 1, 0);
		trangND.add(cacThe, BorderLayout.CENTER);

		JScrollPane sp = new JScrollPane(trangND, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sp.setBorder(null);
		sp.getVerticalScrollBar().setUnitIncrement(16);
		add(sp, BorderLayout.CENTER);

		refresh();
	}

	/**
	 * Gọi mỗi khi chuyển sang màn hình này (và nút "Làm mới"): xóa bộ lọc và chỉ hiển thị các hóa đơn
	 * "Chờ thanh toán".
	 */
	public void refresh() {
		txtMaHoaDon.setText("");
		txtKhachHang.setText("");
		txtBienSo.setText("");
		dtNgayLap.setNgay(null);
		dtNgayThanhToan.setNgay(null);
		cboTrangThai.setSelectedIndex(0);
		daTraCuu = false;
		taiLaiDanhSach();
	}

	public void locTheoNgayVaTrangThai(LocalDate ngay, String trangThaiDB) {
		if (ngay == null) {
			throw new IllegalArgumentException("Ngày tra cứu không được để trống.");
		}
		if (!DB_CHUA_THANH_TOAN.equals(trangThaiDB) && !DB_DA_THANH_TOAN.equals(trangThaiDB)) {
			throw new IllegalArgumentException("Trạng thái hóa đơn không hợp lệ.");
		}

		txtMaHoaDon.setText("");
		txtKhachHang.setText("");
		txtBienSo.setText("");
		dtNgayLap.setNgay(DB_CHUA_THANH_TOAN.equals(trangThaiDB) ? ngay : null);
		dtNgayThanhToan.setNgay(DB_DA_THANH_TOAN.equals(trangThaiDB) ? ngay : null);
		cboTrangThai.setSelectedItem(DB_DA_THANH_TOAN.equals(trangThaiDB) ? NHAN_DA : NHAN_CHO);
		traCuu();
	}

	/**
	 * Tìm hóa đơn theo bộ lọc. Chuỗi rỗng / null nghĩa là KHÔNG lọc theo tiêu chí đó.
	 * @param trangThaiDB DB_CHUA_THANH_TOAN, DB_DA_THANH_TOAN hoặc null (cả hai loại)
	 */
	private List<HoaDonRow> timHoaDon(String maHoaDon, String khachHang, String bienSo, LocalDate ngayLap,
			LocalDate ngayThanhToan, String trangThaiDB) throws SQLException {
		List<HoaDonRow> ds = new ArrayList<>();
		for (HoaDon hoaDon : danhSachHoaDonBUS.timHoaDon(maHoaDon, khachHang, bienSo, ngayLap, ngayThanhToan,
				trangThaiDB)) {
			KhachHang kh = hoaDon.getKhachHang();
			PhieuSuaChua psc = hoaDon.getPhieuSuaChua();
			PhieuTiepNhan ptn = psc == null ? null : psc.getPhieuTiepNhan();
			Xe xe = ptn == null ? null : ptn.getXe();
			ds.add(new HoaDonRow(hoaDon.getMaHoaDon(), hoaDon.getNgayLap(),
					kh == null ? "" : kh.getHoTenKH(), kh == null ? "" : kh.getSdt(),
					xe == null ? "" : xe.getBienSoXe(), hoaDon.getTongTienThanhToan(), hoaDon.getTrangThai(),
					hoaDon.getNgayThanhToan()));
		}
		return ds;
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
		JLabel lblTitle = new JLabel("Danh sách hóa đơn");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		JLabel lblSub = new JLabel("Tra cứu hóa đơn sửa chữa, và thanh toán cho khách hàng.");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);
		header.add(tieuDe, BorderLayout.WEST);

		ActionButton btnTrangChu = new ActionButton("Trang chủ thu ngân", ActionButton.KIEU_VIEN_XANH, IMG_QUAY_LAI);
		btnTrangChu.addActionListener(e -> {
			if (quayVeTrangChu != null) {
				quayVeTrangChu.run();
			}
		});
		JPanel wrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		wrap.setOpaque(false);
		wrap.add(btnTrangChu);
		header.add(wrap, BorderLayout.EAST);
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
	// THẺ 1: THÔNG TIN TRA CỨU HÓA ĐƠN
	// =====================================================================
	private CardPanel taoTheTraCuu() {
		CardPanel the = new CardPanel("Thông tin tra cứu hóa đơn", "");
		the.getBody().setBorder(new EmptyBorder(16, 20, 20, 20));

		txtMaHoaDon = new Input("Nhập mã hóa đơn", false);
		txtKhachHang = new Input("Nhập tên hoặc số điện thoại", false);
		txtBienSo = new Input("Nhập biển số xe", false);
		dtNgayLap = new NgayChonField();
		dtNgayThanhToan = new NgayChonField();
		cboTrangThai = createComboBox(TAT_CA_TRANG_THAI, NHAN_CHO, NHAN_DA);

		ActionButton btnTraCuu = new ActionButton("Tra cứu", ActionButton.KIEU_CHINH, IMG_TIM_KIEM);
		ActionButton btnLamMoi = new ActionButton("Làm mới", ActionButton.KIEU_VIEN_XANH, IMG_DAT_LAI);
		btnTraCuu.addActionListener(e -> traCuu());
		btnLamMoi.addActionListener(e -> refresh());
		txtMaHoaDon.addActionListener(e -> traCuu());
		txtKhachHang.addActionListener(e -> traCuu());
		txtBienSo.addActionListener(e -> traCuu());

		// Hàng 1: 3 ô nhập
		JPanel hang1 = new JPanel(new GridLayout(1, 3, 16, 0));
		hang1.setOpaque(false);
		hang1.add(labeled("Mã hóa đơn", txtMaHoaDon));
		hang1.add(labeled("Khách hàng / Số điện thoại", txtKhachHang));
		hang1.add(labeled("Biển số xe", txtBienSo));

		// Hàng 2: 2 ô ngày, trạng thái, 2 nút
		JPanel hang2 = new JPanel(new GridBagLayout());
		hang2.setOpaque(false);
		themCot(hang2, labeled("Ngày lập", dtNgayLap), 0, 1.0, 16);
		themCot(hang2, labeled("Ngày thanh toán", dtNgayThanhToan), 1, 1.0, 16);
		themCot(hang2, labeled("Trạng thái thanh toán", cboTrangThai), 2, 1.0, 16);
		themCot(hang2, labeledFixed(" ", btnTraCuu), 3, 0, 16);
		themCot(hang2, labeledFixed(" ", btnLamMoi), 4, 0, 0);

		JPanel luoi = new JPanel(new GridBagLayout());
		luoi.setOpaque(false);
		themDong(luoi, hang1, 0, 14);
		themDong(luoi, hang2, 1, 0);
		the.getBody().add(luoi, BorderLayout.CENTER);
		return the;
	}

	private static void themCot(JPanel p, Component c, int x, double wx, int phai) {
		GridBagConstraints g = new GridBagConstraints();
		g.gridx = x;
		g.gridy = 0;
		g.weightx = wx;
		g.fill = GridBagConstraints.HORIZONTAL;
		g.anchor = GridBagConstraints.NORTH;
		g.insets = new Insets(0, 0, 0, phai);
		p.add(c, g);
	}

	// =====================================================================
	// THẺ 2: DANH SÁCH HÓA ĐƠN
	// =====================================================================
	private CardPanel taoTheDanhSach() {
		cardDanhSach = new CardPanel("Danh sách hóa đơn", "");
		cardDanhSach.getBody().setBorder(new EmptyBorder(0, 0, 0, 0));

		model = new DefaultTableModel(new String[] { "Mã hóa đơn", "Ngày lập", "Khách hàng / SĐT", "Biển số xe",
				"Tổng tiền thanh toán", "Trạng thái", "Ngày thanh toán", "Thao tác" }, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		tblHoaDon = new BangCoThongBao(model);
		tuyChinhBang(tblHoaDon, new int[] { 170, 110, 200, 120, 160, 150, 150, 130 },
				new TableCellRenderer[] { new CellRenderer(true), new CellRenderer(false), new KhachRenderer(),
						new CellRenderer(false), new CellRenderer(false), new BadgeRenderer(), new CellRenderer(false),
						new ThaoTacRenderer(new SlotIcon(IMG_XEM, 16, 16, DASH), new SlotIcon(IMG_IN, 16, 16, DASH)) });

		tblHoaDon.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				HoaDonRow hd = hoaDonTrenHang(tblHoaDon.rowAtPoint(e.getPoint()));
				int v = vungThaoTac(e, hd);
				if (hd == null || v == 0) {
					return;
				}
				if (!hd.daThanhToan()) {
					if (moThanhToan != null) {
						moThanhToan.accept(hd.maHoaDon);
					}
				} else if (v == 1) {
					if (moXemHoaDon != null) {
						moXemHoaDon.accept(hd.maHoaDon);
					}
				} else {
					inHoaDon(hd);
				}
			}
		});
		tblHoaDon.addMouseMotionListener(new MouseMotionAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				HoaDonRow hd = hoaDonTrenHang(tblHoaDon.rowAtPoint(e.getPoint()));
				tblHoaDon.setCursor(Cursor.getPredefinedCursor(
						hd != null && vungThaoTac(e, hd) != 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			}
		});

		spBang = new JScrollPane(tblHoaDon);
		spBang.setBorder(null);
		spBang.getViewport().setBackground(Color.WHITE);

		cardDanhSach.getBody().add(spBang, BorderLayout.CENTER);
		cardDanhSach.getBody().add(taoChanThe(), BorderLayout.SOUTH);
		return cardDanhSach;
	}

	private HoaDonRow hoaDonTrenHang(int r) {
		if (r < 0 || r >= model.getRowCount()) {
			return null;
		}
		return (HoaDonRow) model.getValueAt(r, COL_THAO_TAC);
	}

	/**
	 * Vị trí click trong cột Thao tác: 0 = ngoài; hóa đơn chờ thanh toán: 1 = chữ "Thanh toán";
	 * hóa đơn đã thanh toán: 1 = nút "Xem hóa đơn", 2 = nút "In hóa đơn".
	 */
	private int vungThaoTac(MouseEvent e, HoaDonRow hd) {
		int row = tblHoaDon.rowAtPoint(e.getPoint());
		int col = tblHoaDon.columnAtPoint(e.getPoint());
		if (hd == null || row < 0 || col != COL_THAO_TAC) {
			return 0;
		}
		Rectangle rc = tblHoaDon.getCellRect(row, col, false);
		int x = e.getX() - rc.x - PAD_TRAI;
		if (!hd.daThanhToan()) {
			FontMetrics fm = tblHoaDon.getFontMetrics(FONT_BOLD);
			return (x >= 0 && x <= fm.stringWidth(NHAN_THANH_TOAN)) ? 1 : 0;
		}
		int y = e.getY() - rc.y - (CAO_DONG - NUT) / 2;
		if (y < 0 || y > NUT) {
			return 0;
		}
		if (x >= 0 && x <= NUT) {
			return 1;
		}
		if (x >= NUT + KHOANG && x <= 2 * NUT + KHOANG) {
			return 2;
		}
		return 0;
	}

	private void inHoaDon(HoaDonRow hd) {
		if (moInHoaDon != null) {
			moInHoaDon.accept(hd.maHoaDon);
		}
	}

	private JPanel taoChanThe() {
		JPanel p = new JPanel(new BorderLayout());
		p.setOpaque(false);
		p.setBorder(new EmptyBorder(14, 20, 14, 20));

		JPanel pt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		pt.setOpaque(false);
		btnTruoc = taoNutTrang("‹");
		btnSau = taoNutTrang("›");
		btnTruoc.addActionListener(e -> chuyenTrang(trang - 1));
		btnSau.addActionListener(e -> chuyenTrang(trang + 1));

		RoundedPanel chip = new RoundedPanel(8, PRIMARY);
		chip.setLayout(new GridBagLayout());
		chip.setPreferredSize(new Dimension(32, 32));
		lblSoTrang = new JLabel("1");
		lblSoTrang.setFont(FONT_BOLD);
		lblSoTrang.setForeground(Color.WHITE);
		chip.add(lblSoTrang);

		pt.add(btnTruoc);
		pt.add(chip);
		pt.add(btnSau);
		p.add(pt, BorderLayout.EAST);
		return p;
	}

	private ActionButton taoNutTrang(String text) {
		ActionButton b = new ActionButton(text, ActionButton.KIEU_VIEN_XAM);
		b.setBorder(new EmptyBorder(0, 0, 0, 0));
		b.setFont(FONT_SECTION);
		b.setPreferredSize(new Dimension(32, 32));
		return b;
	}

	// =====================================================================
	// TẢI & HIỂN THỊ DANH SÁCH
	// =====================================================================

	/** Nút "Tra cứu": áp dụng đầy đủ bộ lọc ("Tất cả trạng thái" gồm cả hóa đơn đã thanh toán). */
	private void traCuu() {
		daTraCuu = true;
		taiLaiDanhSach();
	}

	/**
	 * Chưa tra cứu (vừa mở màn hình / Làm mới): chỉ lấy hóa đơn chờ thanh toán.
	 * Đã tra cứu: lấy theo các ô lọc.
	 */
	private void taiLaiDanhSach() {
		List<HoaDonRow> ds = new ArrayList<>();
		try {
			if (!daTraCuu) {
				ds = timHoaDon("", "", "", null, null, DB_CHUA_THANH_TOAN);
			} else {
				String tt = null; // "Tất cả trạng thái"
				if (cboTrangThai.getSelectedIndex() == 1) {
					tt = DB_CHUA_THANH_TOAN;
				} else if (cboTrangThai.getSelectedIndex() == 2) {
					tt = DB_DA_THANH_TOAN;
				}
				ds = timHoaDon(txtMaHoaDon.getText().trim(), txtKhachHang.getText().trim(),
						txtBienSo.getText().trim(), dtNgayLap.getNgay(), dtNgayThanhToan.getNgay(), tt);
			}
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(this, "Không thể tải danh sách hóa đơn: " + e.getMessage(),
					"Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
		}
		dsHoaDon.clear();
		dsHoaDon.addAll(ds);
		tblHoaDon.setThongBaoTrong(daTraCuu ? "Không tìm thấy hóa đơn nào phù hợp với điều kiện tra cứu."
				: "Hiện không có hóa đơn nào chờ thanh toán.");
		cardDanhSach.setNote(dsHoaDon.size() + (daTraCuu ? " hóa đơn" : " hóa đơn chờ thanh toán"));
		trang = 1;
		hienThiTrang();
	}

	private int tongSoTrang() {
		return Math.max(1, (dsHoaDon.size() + SO_DONG_TRANG - 1) / SO_DONG_TRANG);
	}

	private void chuyenTrang(int trangMoi) {
		if (trangMoi < 1 || trangMoi > tongSoTrang()) {
			return;
		}
		trang = trangMoi;
		hienThiTrang();
	}

	private void hienThiTrang() {
		int tong = dsHoaDon.size();
		trang = Math.min(Math.max(1, trang), tongSoTrang());
		int tu = (trang - 1) * SO_DONG_TRANG;
		int den = Math.min(tong, tu + SO_DONG_TRANG);

		model.setRowCount(0);
		for (int i = tu; i < den; i++) {
			HoaDonRow h = dsHoaDon.get(i);
			model.addRow(new Object[] { h.maHoaDon, h.ngayLap == null ? "" : h.ngayLap.format(FMT_NGAY), h,
					h.bienSo, FMT_TIEN.format(Math.round(h.tongTien)), h.trangThai,
					h.ngayThanhToan == null ? "-" : h.ngayThanhToan.format(FMT_NGAY), h });
		}

		lblSoTrang.setText(String.valueOf(trang));
		btnTruoc.setEnabled(trang > 1);
		btnSau.setEnabled(trang < tongSoTrang());

		int n = Math.max(2, den - tu); // tối thiểu 2 dòng để chừa chỗ cho dòng thông báo
		spBang.setPreferredSize(new Dimension(100, CAO_HEADER + n * CAO_DONG));
		cardDanhSach.revalidate();
		cardDanhSach.repaint();
	}

	// =====================================================================
	// BẢNG: ĐỊNH DẠNG, RENDERER
	// =====================================================================
	private static void tuyChinhBang(JTable t, int[] rong, TableCellRenderer[] renderers) {
		t.setRowHeight(CAO_DONG);
		t.setShowGrid(false);
		t.setIntercellSpacing(new Dimension(0, 0));
		t.setFont(FONT_BODY);
		t.setForeground(TEXT_DARK);
		t.setSelectionBackground(ROW_SELECTED);
		t.setSelectionForeground(TEXT_DARK);
		t.setFillsViewportHeight(true);
		t.setFocusable(false);

		JTableHeader th = t.getTableHeader();
		th.setReorderingAllowed(false);
		th.setResizingAllowed(false);
		th.setPreferredSize(new Dimension(100, CAO_HEADER));
		th.setDefaultRenderer(new HeaderRenderer());

		for (int i = 0; i < rong.length; i++) {
			t.getColumnModel().getColumn(i).setPreferredWidth(rong[i]);
			t.getColumnModel().getColumn(i).setCellRenderer(renderers[i]);
		}
	}

	private static Color mauNen(boolean chon, int row) {
		return chon ? ROW_SELECTED : (row % 2 == 1 ? ROW_ALT : Color.WHITE);
	}

	/** JTable tự vẽ dòng thông báo ở giữa khi không có dòng dữ liệu nào. */
	private static class BangCoThongBao extends JTable {
		private static final long serialVersionUID = 1L;
		private String thongBaoTrong = "";

		BangCoThongBao(DefaultTableModel m) {
			super(m);
		}

		void setThongBaoTrong(String s) {
			this.thongBaoTrong = s;
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			if (getRowCount() == 0) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
				g2.setFont(FONT_BODY);
				g2.setColor(TEXT_MUTED);
				FontMetrics fm = g2.getFontMetrics();
				Rectangle r = getVisibleRect();
				int x = r.x + (r.width - fm.stringWidth(thongBaoTrong)) / 2;
				int y = r.y + (r.height - fm.getHeight()) / 2 + fm.getAscent();
				g2.drawString(thongBaoTrong, x, y);
				g2.dispose();
			}
		}
	}

	private static class HeaderRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			super.getTableCellRendererComponent(t, v, false, false, r, c);
			setOpaque(true);
			setBackground(PRIMARY_LIGHT);
			setForeground(PRIMARY);
			setFont(FONT_BOLD);
			setBorder(new EmptyBorder(0, PAD_TRAI, 0, 8));
			return this;
		}
	}

	private static class CellRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;
		private final boolean nhanManh;

		CellRenderer(boolean nhanManh) {
			this.nhanManh = nhanManh;
		}

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			super.getTableCellRendererComponent(t, v, false, false, r, c);
			setOpaque(true);
			setBackground(mauNen(sel, r));
			setForeground(nhanManh ? PRIMARY : TEXT_DARK);
			setFont(nhanManh ? FONT_BOLD : FONT_BODY);
			setBorder(O_BANG);
			return this;
		}
	}

	/** Ô "Khách hàng / SĐT": tên ở trên, số điện thoại ở dưới. */
	private static class KhachRenderer implements TableCellRenderer {
		private final JPanel panel = new JPanel();
		private final JLabel lblTen = new JLabel();
		private final JLabel lblSdt = new JLabel();

		KhachRenderer() {
			panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
			panel.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(236, 240, 245)),
					new EmptyBorder(8, PAD_TRAI, 8, 8)));
			lblTen.setFont(FONT_LABEL);
			lblTen.setForeground(TEXT_DARK);
			lblSdt.setFont(FONT_LABEL);
			lblSdt.setForeground(TEXT_DARK);
			panel.add(Box.createVerticalGlue());
			panel.add(lblTen);
			panel.add(lblSdt);
			panel.add(Box.createVerticalGlue());
		}

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			HoaDonRow h = (HoaDonRow) v;
			panel.setBackground(mauNen(sel, r));
			lblTen.setText(h.tenKhach);
			lblSdt.setText(h.sdtKhach);
			return panel;
		}
	}

	/** Huy hiệu trạng thái bo tròn: "Chờ thanh toán" (cam), "Đã thanh toán" (xanh lá). */
	private static class Badge extends JLabel {
		private static final long serialVersionUID = 1L;
		private Color nen = Color.WHITE;

		Badge() {
			setFont(FONT_SMALL_BOLD);
			setBorder(new EmptyBorder(4, 10, 4, 10));
			setOpaque(false);
		}

		void datTrangThai(String trangThaiDB) {
			if (DB_DA_THANH_TOAN.equals(trangThaiDB)) {
				setText(NHAN_DA);
				nen = OK_BG;
				setForeground(OK_FG);
			} else {
				setText(NHAN_CHO);
				nen = new Color(255, 240, 220);
				setForeground(new Color(224, 112, 0));
			}
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(nen);
			g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
			g2.dispose();
			super.paintComponent(g);
		}
	}

	private static class BadgeRenderer implements TableCellRenderer {
		private final JPanel panel = new JPanel(new GridBagLayout());
		private final Badge badge = new Badge();

		BadgeRenderer() {
			panel.setBorder(O_BANG);
			GridBagConstraints g = new GridBagConstraints();
			g.anchor = GridBagConstraints.WEST;
			g.weightx = 1;
			panel.add(badge, g);
		}

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			panel.setBackground(mauNen(sel, r));
			badge.datTrangThai(String.valueOf(v));
			return panel;
		}
	}

	/**
	 * Cột "Thao tác": hóa đơn chờ thanh toán -> chữ "→ Thanh toán"; hóa đơn đã thanh toán -> hai nút
	 * vuông bo góc "Xem hóa đơn" (nền xanh nhạt) và "In hóa đơn" (nền trắng, viền xám) có icon (VÙNG CHÈN ẢNH).
	 */
	private static class ThaoTacRenderer extends JPanel implements TableCellRenderer {
		private static final long serialVersionUID = 1L;
		private final SlotIcon iconXem, iconIn;
		private HoaDonRow hd;

		ThaoTacRenderer(SlotIcon iconXem, SlotIcon iconIn) {
			this.iconXem = iconXem;
			this.iconIn = iconIn;
			setOpaque(true);
		}

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			hd = (HoaDonRow) v;
			setBackground(mauNen(sel, r));
			return this;
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			if (hd != null && hd.daThanhToan()) {
				int y = (getHeight() - NUT) / 2;
				int x1 = PAD_TRAI;
				int x2 = x1 + NUT + KHOANG;
				g2.setColor(PRIMARY_LIGHT);
				g2.fillRoundRect(x1, y, NUT, NUT, 10, 10);
				g2.setColor(Color.WHITE);
				g2.fillRoundRect(x2, y, NUT, NUT, 10, 10);
				g2.setColor(new Color(175, 185, 200));
				g2.drawRoundRect(x2, y, NUT - 1, NUT - 1, 10, 10);
				iconXem.paintIcon(this, g2, x1 + (NUT - 16) / 2, y + (NUT - 16) / 2);
				iconIn.paintIcon(this, g2, x2 + (NUT - 16) / 2, y + (NUT - 16) / 2);
			} else {
				FontMetrics fm = g2.getFontMetrics(FONT_BOLD);
				g2.setFont(FONT_BOLD);
				g2.setColor(PRIMARY);
				g2.drawString(NHAN_THANH_TOAN, PAD_TRAI, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
			}
			g2.setColor(new Color(236, 240, 245));
			g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
			g2.dispose();
		}
	}

	// =====================================================================
	// Ô CHỌN NGÀY DẠNG DROPDOWN (bấm vào hiện lịch tháng; để trống = không lọc theo ngày)
	// =====================================================================
	private static class NgayChonField extends Input {
		private static final long serialVersionUID = 1L;
		private LocalDate ngay;

		NgayChonField() {
			super("-", false);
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

		/** @return ngày đã chọn, hoặc null nếu để trống (không lọc theo ngày). */
		LocalDate getNgay() {
			return ngay;
		}

		void setNgay(LocalDate d) {
			this.ngay = d;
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

	/** Bảng lịch tháng; hàng dưới có "Xóa ngày" (chọn null) và "Hôm nay". */
	private static class LichPanel extends JPanel {
		private static final long serialVersionUID = 1L;
		private YearMonth thang;
		private final LocalDate dangChon; // có thể null
		private final Consumer<LocalDate> khiChon;
		private final JLabel lblThang = new JLabel("", SwingConstants.CENTER);
		private final JPanel luoi = new JPanel(new GridLayout(0, 7, 2, 2));

		LichPanel(LocalDate thangHienThi, LocalDate dangChon, Consumer<LocalDate> khiChon) {
			super(new BorderLayout(0, 8));
			this.dangChon = dangChon;
			this.khiChon = khiChon;
			this.thang = YearMonth.from(thangHienThi);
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
			JLabel l = new JLabel(text);
			l.setFont(FONT_SMALL_BOLD);
			l.setForeground(PRIMARY);
			l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			l.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					khiChon.accept(ngay);
				}
			});
			return l;
		}

		private JLabel nutThang(String text, int delta) {
			JLabel l = new JLabel(text, SwingConstants.CENTER);
			l.setFont(FONT_SECTION);
			l.setForeground(PRIMARY);
			l.setPreferredSize(new Dimension(34, 28));
			l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			l.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					thang = thang.plusMonths(delta);
					capNhat();
				}
			});
			return l;
		}

		private void capNhat() {
			lblThang.setText("Tháng " + thang.getMonthValue() + " / " + thang.getYear());
			luoi.removeAll();
			for (String t : new String[] { "T2", "T3", "T4", "T5", "T6", "T7", "CN" }) {
				JLabel l = new JLabel(t, SwingConstants.CENTER);
				l.setFont(FONT_SMALL_BOLD);
				l.setForeground(TEXT_MUTED);
				luoi.add(l);
			}
			int lech = thang.atDay(1).getDayOfWeek().getValue() - 1; // thứ Hai = 1
			for (int i = 0; i < lech; i++) {
				luoi.add(new JLabel(""));
			}
			for (int d = 1; d <= thang.lengthOfMonth(); d++) {
				LocalDate ngay = thang.atDay(d);
				NgayCell cell = new NgayCell(d, ngay.equals(dangChon));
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

	/** Một ô ngày trong lịch. */
	private static class NgayCell extends JLabel {
		private static final long serialVersionUID = 1L;
		private final boolean chon;
		private boolean hover = false;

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
			if (chon) {
				g2.setColor(PRIMARY);
				g2.fillRoundRect(2, 1, getWidth() - 4, getHeight() - 2, 10, 10);
			} else if (hover) {
				g2.setColor(PRIMARY_LIGHT);
				g2.fillRoundRect(2, 1, getWidth() - 4, getHeight() - 2, 10, 10);
			}
			g2.dispose();
			super.paintComponent(g);
		}
	}
}
