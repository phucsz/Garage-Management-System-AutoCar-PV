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
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

import business.NhapKhoBUS;
import entity.LoPhuTung;
import entity.NhaCungCap;
import entity.PhuTung;

/**
 * Màn hình NHẬP KHO (JPanel) - lập phiếu nhập phụ tùng từ nhà cung cấp.
 * Được nhúng vào CardLayout của TrangChuQuanLyGUI, mở từ nút "Nhập kho" của QuanLyPhuTungGUI.
 *
 * Gồm các thẻ (giống ảnh mẫu): Thông tin phiếu nhập, Chi tiết lô phụ tùng nhập, Ghi chú nhập kho,
 * Tổng hợp phiếu nhập, cùng hai nút "Xác nhận nhập kho" / "Làm mới".
 *
 * Mỗi "lô phụ tùng" gồm: Mã lô (tự đánh số), Phụ tùng, Ngày sản xuất, Hạn sử dụng, Số lượng nhập, Đơn giá nhập.
 *
 * Dữ liệu nhà cung cấp và phiếu nhập được xử lý theo ba tầng GUI -> BUS -> DAO.
 */
public class NhapKhoGUI extends JPanel {
	private static final long serialVersionUID = 1L;

	// =====================================================================
	// ICON CỦA MÀN HÌNH NÀY - TỰ NHẬP ĐƯỜNG DẪN VÀO GIỮA CẶP DẤU "".
	// Ví dụ: "/images/icon_sua.png" hoặc chỉ "icon_sua.png" (tự hiểu là nằm trong /images/).
	// Để rỗng thì hiện khung viền nét đứt. (Các icon dùng chung như IMG_THEM, IMG_LUU... nằm trong UITheme.)
	// =====================================================================
	private static final String ICON_SUA = "/images/icon_sua.png"; // TODO: icon "Sửa" (cây bút)
	private static final String ICON_XOA = "/images/icon_xoa.png"; // TODO: icon "Xóa" (thùng rác, màu đỏ)
	private static final String ICON_XAC_NHAN = "/images/icon_check.png"; // TODO: icon dấu tích ở nút "Xác nhận nhập kho"
	private static final String ICON_THEM_XANH = "/images/icon_plus_xanh.png";

	private static final int CAO_DONG = 58;
	private static final int CAO_HEADER = 40;
	private static final int SO_DONG_TOI_THIEU = 3;
	private static final int PAD_TRAI = 16;
	private static final int NUT = 32;
	private static final int KHOANG = 8;
	private static final int COL_THAO_TAC = 8;
	private static final Color DASH = new Color(150, 155, 165);

	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);
	private static final DateTimeFormatter FMT_MA = DateTimeFormatter.ofPattern("ddMMyyyy");
	private static final NumberFormat FMT_TIEN = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final Border O_BANG = new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(236, 240, 245)),
			new EmptyBorder(0, PAD_TRAI, 0, 8));

	/** Một mục chọn (mã - tên) cho ô danh sách. */
	private static class MucChon {
		final String ma, ten;

		MucChon(String ma, String ten) {
			this.ma = ma;
			this.ten = ten;
		}

		@Override
		public String toString() {
			return ten;
		}
	}

	/** Một phụ tùng có thể chọn khi thêm lô. */
	private static class PhuTungChon {
		final String ma, ten, donViTinh;
		final PhuTung entity;

		PhuTungChon(PhuTung phuTung) {
			this.entity = phuTung;
			this.ma = phuTung.getMaPhuTung();
			this.ten = phuTung.getTenPhuTung();
			this.donViTinh = phuTung.getDonViTinh();
		}

		@Override
		public String toString() {
			return ma + " - " + ten;
		}
	}

	/** Một lô phụ tùng nhập. */
	private static class LoNhapRow {
		String maLo;
		final PhuTungChon phuTung;
		LocalDate ngaySanXuat, hanSuDung;
		int soLuong;
		double donGiaNhap;

		LoNhapRow(String maLo, PhuTungChon phuTung, LocalDate ngaySanXuat, LocalDate hanSuDung, int soLuong,
				double donGiaNhap) {
			this.maLo = maLo;
			this.phuTung = phuTung;
			this.ngaySanXuat = ngaySanXuat;
			this.hanSuDung = hanSuDung;
			this.soLuong = soLuong;
			this.donGiaNhap = donGiaNhap;
		}

		double thanhTien() {
			return soLuong * donGiaNhap;
		}
	}

	private final Runnable quayVeQuanLyKho;
	private final NhapKhoBUS nhapKhoBUS = new NhapKhoBUS();
	private final List<LoNhapRow> dsLo = new ArrayList<>();
	private String maNVLap = "";

	// ---- Thẻ thông tin phiếu ----
	private Input txtMaPhieu, txtNguoiLap;
	private NgayChonField dtNgayNhap;
	private JComboBox<MucChon> cboNhaCungCap;
	private ActionButton btnThemNhaCungCap;

	// ---- Thẻ chi tiết lô ----
	private CardPanel cardChiTiet;
	private BangCoThongBao tblLo;
	private DefaultTableModel model;
	private JScrollPane spLo;

	// ---- Ghi chú + tổng hợp ----
	private JTextArea txtGhiChu;
	private JLabel lblTongTien;

	/**
	 * @param quayVeQuanLyKho hành động của nút "Quản lý kho" (quay về màn hình QuanLyPhuTungGUI)
	 */
	public NhapKhoGUI(Runnable quayVeQuanLyKho) {
		this.quayVeQuanLyKho = quayVeQuanLyKho;
		setLayout(new BorderLayout());
		setBackground(BG);

		ScrollablePanel trangND = new ScrollablePanel(new BorderLayout(0, 16));
		trangND.setBackground(BG);
		trangND.setBorder(new EmptyBorder(22, 28, 28, 28));
		trangND.add(taoTieuDeTrang(), BorderLayout.NORTH);

		JPanel cacThe = new JPanel(new GridBagLayout());
		cacThe.setOpaque(false);
		themDong(cacThe, taoTheThongTin(), 0, 16);
		themDong(cacThe, taoTheChiTiet(), 1, 16);
		themDong(cacThe, taoHangGhiChuVaTongHop(), 2, 16);
		themDong(cacThe, taoHangNut(), 3, 0);
		trangND.add(cacThe, BorderLayout.CENTER);

		JScrollPane sp = new JScrollPane(trangND, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sp.setBorder(null);
		sp.getVerticalScrollBar().setUnitIncrement(16);
		add(sp, BorderLayout.CENTER);

		lamMoi();
		refresh();
	}

	/**
	 * Gán người lập phiếu (nhân viên đang đăng nhập). Gọi sau khi tạo màn hình.
	 * @param maNV  mã nhân viên (lưu cùng phiếu nhập)
	 * @param hoTen họ tên hiển thị ở ô "Người lập"
	 */
	public void setNguoiLap(String maNV, String hoTen) {
		this.maNVLap = maNV == null ? "" : maNV;
		txtNguoiLap.setText(hoTen == null ? "" : hoTen);
	}

	/** Gọi mỗi khi chuyển sang màn hình này: tải lại nhà cung cấp, cập nhật mã phiếu / mã lô (giữ nguyên các lô đã nhập). */
	public void refresh() {
		napNhaCungCap();
		capNhatMaPhieu();
		danhSoLaiLo();
		hienThiLo();
	}

	// =====================================================================
	// TRUY CẬP DỮ LIỆU NHÀ CUNG CẤP QUA BUS
	// =====================================================================

	private List<MucChon> layDanhSachNhaCungCap() throws SQLException {
		List<MucChon> ds = new ArrayList<>();
		for (NhaCungCap nhaCungCap : nhapKhoBUS.layDanhSachNhaCungCap()) {
			ds.add(new MucChon(nhaCungCap.getMaNCC(), nhaCungCap.getTenNCC()));
		}
		return ds;
	}

	/** Nạp danh sách phụ tùng qua BUS. */
	private List<PhuTungChon> layDanhSachPhuTung() throws SQLException {
		List<PhuTungChon> ds = new ArrayList<>();
		for (PhuTung phuTung : nhapKhoBUS.layDanhSachPhuTung()) {
			ds.add(new PhuTungChon(phuTung));
		}
		return ds;
	}

	private boolean luuPhieuNhapKho(String maPhieu, LocalDate ngayNhap, String maNVLap, String maNCC, String ghiChu,
			List<LoNhapRow> cacLo) throws SQLException {
		List<LoPhuTung> chiTiet = new ArrayList<>();
		for (LoNhapRow row : cacLo) {
			chiTiet.add(new LoPhuTung(row.maLo, row.ngaySanXuat, row.hanSuDung, row.donGiaNhap, row.soLuong,
					row.soLuong, row.phuTung.entity, null));
		}
		return nhapKhoBUS.luuPhieuNhapKho(maPhieu, ngayNhap, maNVLap, maNCC, ghiChu, chiTiet);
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
		JLabel lblTitle = new JLabel("Nhập kho");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		JLabel lblSub = new JLabel("Lập phiếu nhập phụ tùng từ nhà cung cấp và xác nhận số lượng thực nhận tại kho.");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);
		header.add(tieuDe, BorderLayout.WEST);

		ActionButton btnQuayLai = new ActionButton("Quản lý kho", ActionButton.KIEU_VIEN_XANH, IMG_QUAY_LAI);
		btnQuayLai.addActionListener(e -> {
			if (quayVeQuanLyKho != null) {
				quayVeQuanLyKho.run();
			}
		});
		JPanel wrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		wrap.setOpaque(false);
		wrap.add(btnQuayLai);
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
	// THẺ 1: THÔNG TIN PHIẾU NHẬP
	// =====================================================================
	private CardPanel taoTheThongTin() {
		CardPanel the = new CardPanel("Thông tin phiếu nhập", "");
		the.getBody().setBorder(new EmptyBorder(16, 20, 8, 20));

		txtMaPhieu = new Input(null, true);
		dtNgayNhap = new NgayChonField();
		dtNgayNhap.setKhiDoiNgay(this::capNhatMaPhieu); // đổi ngày thì mã phiếu đổi theo
		txtNguoiLap = new Input(null, true);
		cboNhaCungCap = new JComboBox<>();
		cboNhaCungCap.setFont(FONT_BODY);
		cboNhaCungCap.setBackground(Color.WHITE);
		btnThemNhaCungCap = new ActionButton("Thêm nhà cung cấp", ActionButton.KIEU_VIEN_XANH, ICON_THEM_XANH);
		btnThemNhaCungCap.addActionListener(e -> moPopupThemNhaCungCap());
		JPanel chonNhaCungCap = new JPanel(new BorderLayout(12, 0));
		chonNhaCungCap.setOpaque(false);
		chonNhaCungCap.add(cboNhaCungCap, BorderLayout.CENTER);
		chonNhaCungCap.add(btnThemNhaCungCap, BorderLayout.EAST);

		JPanel luoi = new JPanel(new GridBagLayout());
		luoi.setOpaque(false);
		for (int c = 0; c < 6; c++) {
			GridBagConstraints g = new GridBagConstraints();
			g.gridx = c;
			g.gridy = 0;
			g.weightx = 1;
			g.fill = GridBagConstraints.HORIZONTAL;
			JPanel thuoc = new JPanel();
			thuoc.setOpaque(false);
			thuoc.setPreferredSize(new Dimension(1, 0));
			luoi.add(thuoc, g);
		}
		themO(luoi, labeled("Mã phiếu nhập", txtMaPhieu), 1, 0, 2, 16, 12);
		themO(luoi, labeled("Ngày nhập *", dtNgayNhap), 1, 2, 2, 16, 12);
		themO(luoi, labeled("Người lập", txtNguoiLap), 1, 4, 2, 0, 12);
		themO(luoi, labeled("Nhà cung cấp *", chonNhaCungCap), 2, 0, 6, 0, 0);

		the.getBody().add(luoi, BorderLayout.CENTER);
		return the;
	}

	private static void themO(JPanel p, Component c, int row, int col, int span, int phai, int duoi) {
		GridBagConstraints g = new GridBagConstraints();
		g.gridx = col;
		g.gridy = row;
		g.gridwidth = span;
		g.weightx = span;
		g.fill = GridBagConstraints.HORIZONTAL;
		g.anchor = GridBagConstraints.NORTHWEST;
		g.insets = new Insets(0, 0, duoi, phai);
		p.add(c, g);
	}

	/** Đổ danh sách nhà cung cấp từ CSDL vào ô chọn, cố gắng giữ lại lựa chọn hiện tại. */
	private void napNhaCungCap() {
		MucChon dangChon = (MucChon) cboNhaCungCap.getSelectedItem();
		String maCu = (dangChon == null) ? null : dangChon.ma;
		List<MucChon> ds;
		try {
			ds = layDanhSachNhaCungCap();
		} catch (SQLException e) {
			ds = new ArrayList<>();
			e.printStackTrace();
			String thongBao = e.getMessage() == null ? e.toString() : e.getMessage();
			JOptionPane.showMessageDialog(this, "Không thể tải danh sách nhà cung cấp: " + thongBao,
					"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
		}

		DefaultComboBoxModel<MucChon> m = new DefaultComboBoxModel<>();
		m.addElement(new MucChon(null, "-- Chọn nhà cung cấp --"));
		if (ds != null) {
			for (MucChon c : ds) {
				m.addElement(c);
			}
		}
		cboNhaCungCap.setModel(m);
		cboNhaCungCap.setSelectedIndex(0);
		for (int i = 0; i < m.getSize() && maCu != null; i++) {
			if (maCu.equals(m.getElementAt(i).ma)) {
				cboNhaCungCap.setSelectedIndex(i);
			}
		}
	}

	private void moPopupThemNhaCungCap() {
		try {
			String maMoi = nhapKhoBUS.taoMaNhaCungCap();
			new HopThoaiThemNhaCungCap(maMoi).setVisible(true);
		} catch (SQLException e) {
			e.printStackTrace();
			String thongBao = e.getMessage() == null ? e.toString() : e.getMessage();
			JOptionPane.showMessageDialog(this, "Không thể tạo mã nhà cung cấp mới: " + thongBao,
					"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
		}
	}

	private class HopThoaiThemNhaCungCap extends JDialog {
		private static final long serialVersionUID = 1L;
		private final String maNCC;
		private final Input txtTen = new Input(null, false);
		private final Input txtSdt = new Input(null, false);
		private final Input txtEmail = new Input(null, false);
		private final Input txtDiaChi = new Input(null, false);

		HopThoaiThemNhaCungCap(String maNCC) {
			super(SwingUtilities.getWindowAncestor(NhapKhoGUI.this), "Thêm nhà cung cấp",
					Dialog.ModalityType.APPLICATION_MODAL);
			this.maNCC = maNCC;

			JPanel root = new JPanel(new BorderLayout());
			root.setBackground(Color.WHITE);
			root.add(taoDauHop(), BorderLayout.NORTH);
			root.add(taoThan(), BorderLayout.CENTER);
			root.add(taoChanHop(), BorderLayout.SOUTH);
			setContentPane(root);
			pack();
			setSize(Math.max(getWidth(), 560), getHeight());
			setResizable(false);
			setLocationRelativeTo(getOwner());
		}

		private JPanel taoDauHop() {
			JPanel band = new JPanel(new BorderLayout());
			band.setBackground(PRIMARY_LIGHT);
			band.setBorder(new EmptyBorder(15, 22, 15, 22));
			JLabel tieuDe = new JLabel("Thêm nhà cung cấp mới");
			tieuDe.setFont(FONT_SECTION);
			tieuDe.setForeground(PRIMARY);
			band.add(tieuDe, BorderLayout.WEST);
			return band;
		}

		private JPanel taoThan() {
			JPanel than = new JPanel(new GridBagLayout());
			than.setBackground(Color.WHITE);
			than.setBorder(new EmptyBorder(24, 28, 12, 28));

			Input txtMa = new Input(null, true);
			txtMa.setText(maNCC);
			txtMa.setBackground(new Color(225, 238, 251));
			themTruong(than, "Mã nhà cung cấp", txtMa, 0, 0, 1);
			themTruong(than, nhanBatBuoc("Tên nhà cung cấp"), txtTen, 0, 1, 1);
			themTruong(than, nhanBatBuoc("Số điện thoại"), txtSdt, 1, 0, 1);
			themTruong(than, "Email", txtEmail, 1, 1, 1);
			themTruong(than, "Địa chỉ liên lạc", txtDiaChi, 2, 0, 2);
			return than;
		}

		private JPanel taoChanHop() {
			JPanel chan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
			chan.setBackground(Color.WHITE);
			chan.setBorder(new EmptyBorder(8, 24, 20, 24));
			ActionButton btnThem = new ActionButton("Thêm nhà cung cấp", ActionButton.KIEU_CHINH, IMG_THEM);
			ActionButton btnDong = new ActionButton("Đóng", ActionButton.KIEU_VIEN_XAM);
			btnThem.addActionListener(e -> themNhaCungCap());
			btnDong.addActionListener(e -> dispose());
			chan.add(btnThem);
			chan.add(btnDong);
			getRootPane().setDefaultButton(btnThem);
			return chan;
		}

		private void themNhaCungCap() {
			String ten = txtTen.getText().trim();
			String sdt = txtSdt.getText().trim();
			if (ten.isEmpty()) {
				JOptionPane.showMessageDialog(this, "Vui lòng nhập tên nhà cung cấp.",
						"Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
				txtTen.requestFocusInWindow();
				return;
			}
			if (sdt.isEmpty()) {
				JOptionPane.showMessageDialog(this, "Vui lòng nhập số điện thoại.",
						"Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
				txtSdt.requestFocusInWindow();
				return;
			}

			try {
				if (!nhapKhoBUS.themNhaCungCap(maNCC, ten, sdt,
						txtEmail.getText(), txtDiaChi.getText())) {
					JOptionPane.showMessageDialog(this, "Không thể thêm nhà cung cấp.",
							"Lỗi", JOptionPane.ERROR_MESSAGE);
					return;
				}
				dispose();
				napNhaCungCap();
				for (int i = 0; i < cboNhaCungCap.getItemCount(); i++) {
					MucChon muc = cboNhaCungCap.getItemAt(i);
					if (maNCC.equals(muc.ma)) {
						cboNhaCungCap.setSelectedIndex(i);
						break;
					}
				}
				JOptionPane.showMessageDialog(NhapKhoGUI.this,
						"Đã thêm nhà cung cấp " + maNCC + ".", "Thông báo",
						JOptionPane.INFORMATION_MESSAGE);
			} catch (IllegalArgumentException e) {
				JOptionPane.showMessageDialog(this, e.getMessage(), "Thông tin không hợp lệ",
						JOptionPane.WARNING_MESSAGE);
			} catch (SQLException e) {
				e.printStackTrace();
				String thongBao = e.getMessage() == null ? e.toString() : e.getMessage();
				JOptionPane.showMessageDialog(this, "Không thể thêm nhà cung cấp: " + thongBao,
						"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
			}
		}
	}

	private static void themTruong(JPanel panel, String nhan, JComponent truong,
			int hang, int cot, int span) {
		GridBagConstraints g = new GridBagConstraints();
		g.gridx = cot;
		g.gridy = hang;
		g.gridwidth = span;
		g.weightx = span;
		g.fill = GridBagConstraints.HORIZONTAL;
		g.anchor = GridBagConstraints.NORTHWEST;
		g.insets = new Insets(0, cot == 1 ? 18 : 0, 16, 0);
		panel.add(labeled(nhan, truong), g);
	}

	private static String nhanBatBuoc(String nhan) {
		return "<html>" + nhan + " <font color='#D32F2F'>*</font></html>";
	}

	/** Sinh lại mã phiếu theo ngày nhập đang chọn. */
	private void capNhatMaPhieu() {
		LocalDate ngay = dtNgayNhap.getNgay();
		if (ngay == null) {
			ngay = LocalDate.now();
		}
		String maMoi;
		try {
			maMoi = "PNK" + ngay.format(FMT_MA)
					+ String.format(Locale.ROOT, "%03d", nhapKhoBUS.laySoThuTuPhieuNhapMoi(ngay));
		} catch (SQLException e) {
			e.printStackTrace();
			txtMaPhieu.setText("");
			JOptionPane.showMessageDialog(this, "Không thể tạo mã phiếu nhập: " + thongTinLoi(e),
					"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
			return;
		}
		if (!maMoi.equals(txtMaPhieu.getText())) {
			txtMaPhieu.setText(maMoi);
			danhSoLaiLo();
			if (model != null && !dsLo.isEmpty()) {
				hienThiLo();
			}
		}
	}

	// =====================================================================
	// THẺ 2: CHI TIẾT LÔ PHỤ TÙNG NHẬP
	// =====================================================================
	private CardPanel taoTheChiTiet() {
		cardChiTiet = new CardPanel("Chi tiết lô phụ tùng nhập", "");
		cardChiTiet.getBody().setBorder(new EmptyBorder(0, 0, 0, 0));

		model = new DefaultTableModel(new String[] { "Mã lô", "Tên phụ tùng", "Ngày sản xuất", "Hạn sử dụng", "ĐVT",
				"Số lượng nhập", "Đơn giá nhập (đ)", "Thành tiền (đ)", "Thao tác" }, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		tblLo = new BangCoThongBao(model);
		tblLo.setThongBaoTrong("Chưa có lô phụ tùng nào. Bấm \"Thêm lô phụ tùng\" để bắt đầu.");
		tuyChinhBang(tblLo, new int[] { 100, 230, 115, 115, 70, 115, 130, 130, 110 },
				new TableCellRenderer[] { new CellRenderer(true), new CellRenderer(false), new CellRenderer(false),
						new CellRenderer(false), new CellRenderer(false), new CellRenderer(false),
						new CellRenderer(false), new CellRenderer(false),
						new ThaoTacRenderer(new SlotIcon(ICON_SUA, 16, 16, DASH), ThaoTacRenderer.NEN_VIEN,
								new SlotIcon(ICON_XOA, 16, 16, DASH), ThaoTacRenderer.NEN_XANH_NHAT) });

		tblLo.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				int row = tblLo.rowAtPoint(e.getPoint());
				if (row < 0 || row >= dsLo.size()) {
					return;
				}
				int v = vungIcon(tblLo, e, COL_THAO_TAC);
				if (v == 1) {
					suaLo(dsLo.get(row));
				} else if (v == 2) {
					xoaLo(dsLo.get(row));
				}
			}
		});
		tblLo.addMouseMotionListener(new MouseMotionAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				tblLo.setCursor(Cursor.getPredefinedCursor(
						vungIcon(tblLo, e, COL_THAO_TAC) != 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			}
		});

		spLo = new JScrollPane(tblLo);
		spLo.setBorder(null);
		spLo.getViewport().setBackground(Color.WHITE);
		cardChiTiet.getBody().add(spLo, BorderLayout.CENTER);

		ActionButton btnThemLo = new ActionButton("Thêm lô phụ tùng", ActionButton.KIEU_VIEN_XANH, ICON_THEM_XANH);
		btnThemLo.addActionListener(e -> themLo());
		JPanel chan = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		chan.setOpaque(false);
		chan.setBorder(new EmptyBorder(16, 16, 16, 16));
		chan.add(btnThemLo);
		cardChiTiet.getBody().add(chan, BorderLayout.SOUTH);
		return cardChiTiet;
	}

	/** Đánh lại mã lô theo mã phiếu hiện tại và thứ tự hiển thị. */
	private void danhSoLaiLo() {
		for (int i = 0; i < dsLo.size(); i++) {
			dsLo.get(i).maLo = maLoTheoViTri(i);
		}
	}

	private String maLoTheoViTri(int viTri) {
		String maPhieu = txtMaPhieu == null ? "" : txtMaPhieu.getText().trim();
		return maPhieu.isEmpty() ? "" : "LO" + maPhieu + String.format(Locale.ROOT, "%03d", viTri + 1);
	}

	/** Đổ danh sách lô vào bảng và cập nhật tổng tiền. */
	private void hienThiLo() {
		model.setRowCount(0);
		double tong = 0;
		for (LoNhapRow lo : dsLo) {
			PhuTungChon p = lo.phuTung;
			model.addRow(new Object[] { lo.maLo, p.ten, lo.ngaySanXuat.format(FMT_NGAY), lo.hanSuDung.format(FMT_NGAY),
					p.donViTinh == null ? "" : p.donViTinh, lo.soLuong, FMT_TIEN.format(lo.donGiaNhap),
					FMT_TIEN.format(lo.thanhTien()), "" });
			tong += lo.thanhTien();
		}
		lblTongTien.setText(FMT_TIEN.format(tong) + " đ");

		int n = Math.max(SO_DONG_TOI_THIEU, dsLo.size());
		spLo.setPreferredSize(new Dimension(100, CAO_HEADER + n * CAO_DONG));
		cardChiTiet.revalidate();
		cardChiTiet.repaint();
	}

	private double tongTien() {
		double t = 0;
		for (LoNhapRow lo : dsLo) {
			t += lo.thanhTien();
		}
		return t;
	}

	// =====================================================================
	// THẺ 3 + 4: GHI CHÚ & TỔNG HỢP
	// =====================================================================
	private JPanel taoHangGhiChuVaTongHop() {
		JPanel hang = new JPanel(new GridBagLayout());
		hang.setOpaque(false);

		// --- Ghi chú ---
		CardPanel cardGhiChu = new CardPanel("Ghi chú nhập kho", "");
		cardGhiChu.getBody().setBorder(new EmptyBorder(16, 20, 20, 20));
		txtGhiChu = new JTextArea(3, 20);
		txtGhiChu.setFont(FONT_BODY);
		txtGhiChu.setLineWrap(true);
		txtGhiChu.setWrapStyleWord(true);
		txtGhiChu.setBackground(new Color(250, 251, 253));
		txtGhiChu.setBorder(new EmptyBorder(8, 12, 8, 12));
		JScrollPane spGhiChu = new JScrollPane(txtGhiChu);
		spGhiChu.setBorder(new LineBorder(BORDER, 1, true));
		spGhiChu.setPreferredSize(new Dimension(100, 90));
		cardGhiChu.getBody().add(spGhiChu, BorderLayout.CENTER);

		// --- Tổng hợp ---
		CardPanel cardTong = new CardPanel("Tổng hợp phiếu nhập", "");
		cardTong.getBody().setBorder(new EmptyBorder(20, 20, 20, 20));
		JPanel dong = new JPanel(new BorderLayout());
		dong.setOpaque(false);
		JLabel lblNhan = new JLabel("Tổng tiền nhập kho");
		lblNhan.setFont(FONT_SECTION);
		lblNhan.setForeground(TEXT_DARK);
		lblTongTien = new JLabel("0 đ");
		lblTongTien.setFont(FONT_TITLE.deriveFont(26f));
		lblTongTien.setForeground(TITLE);
		dong.add(lblNhan, BorderLayout.WEST);
		dong.add(lblTongTien, BorderLayout.EAST);
		JLabel lblGhiChuTong = new JLabel("Giá vốn nhập kho không bao gồm thuế GTGT.");
		lblGhiChuTong.setFont(FONT_SMALL);
		lblGhiChuTong.setForeground(TEXT_MUTED);
		lblGhiChuTong.setBorder(new EmptyBorder(16, 0, 0, 0));
		cardTong.getBody().add(dong, BorderLayout.NORTH);
		cardTong.getBody().add(lblGhiChuTong, BorderLayout.CENTER);

		GridBagConstraints g1 = new GridBagConstraints();
		g1.gridx = 0;
		g1.weightx = 1;
		g1.fill = GridBagConstraints.BOTH;
		g1.insets = new Insets(0, 0, 0, 16);
		hang.add(cardGhiChu, g1);
		GridBagConstraints g2 = new GridBagConstraints();
		g2.gridx = 1;
		g2.weightx = 1;
		g2.fill = GridBagConstraints.BOTH;
		hang.add(cardTong, g2);
		return hang;
	}

	private JPanel taoHangNut() {
		JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
		p.setOpaque(false);

		ActionButton btnXacNhan = new ActionButton("Xác nhận nhập kho", ActionButton.KIEU_CHINH, ICON_XAC_NHAN);
		ActionButton btnLamMoi = new ActionButton("Làm mới", ActionButton.KIEU_VIEN_XANH, IMG_DAT_LAI);
		btnXacNhan.addActionListener(e -> xacNhanNhapKho());
		btnLamMoi.addActionListener(e -> {
			if (dsLo.isEmpty() || JOptionPane.showConfirmDialog(this, "Xóa toàn bộ dữ liệu đang nhập?", "Xác nhận",
					JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION) {
				lamMoi();
			}
		});
		p.add(btnXacNhan);
		p.add(btnLamMoi);
		return p;
	}

	// =====================================================================
	// THÊM / SỬA / XÓA LÔ
	// =====================================================================
	private void themLo() {
		if (txtMaPhieu.getText().trim().isEmpty()) {
			JOptionPane.showMessageDialog(this, "Không thể tạo mã phiếu nhập. Vui lòng kiểm tra kết nối CSDL.",
					"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
			return;
		}
		List<PhuTungChon> ds;
		try {
			ds = layDanhSachPhuTung();
		} catch (SQLException e) {
			e.printStackTrace();
			JOptionPane.showMessageDialog(this, "Không thể tải danh sách phụ tùng: " + thongTinLoi(e),
					"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
			return;
		}
		if (ds.isEmpty()) {
			JOptionPane.showMessageDialog(this, "Chưa có phụ tùng nào để chọn. Vui lòng kiểm tra danh mục phụ tùng!",
					"Thông báo", JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		HopThoaiLoPhuTung hopThoai = new HopThoaiLoPhuTung(maLoTheoViTri(dsLo.size()), ds, null);
		hopThoai.setVisible(true);
		if (hopThoai.getKetQua() != null) {
			dsLo.add(hopThoai.getKetQua());
			hienThiLo();
		}
	}

	private void suaLo(LoNhapRow lo) {
		try {
			HopThoaiLoPhuTung hopThoai = new HopThoaiLoPhuTung(lo.maLo, layDanhSachPhuTung(), lo);
			hopThoai.setVisible(true);
			if (hopThoai.getKetQua() != null) {
				hienThiLo();
			}
		} catch (SQLException e) {
			e.printStackTrace();
			JOptionPane.showMessageDialog(this, "Không thể tải danh sách phụ tùng: " + thongTinLoi(e),
					"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
		}
	}

	private class HopThoaiLoPhuTung extends JDialog {
		private static final long serialVersionUID = 1L;
		private final String maLo;
		private final LoNhapRow loDangSua;
		private final JComboBox<PhuTungChon> cboPhuTung;
		private final Input txtDonVi = new Input(null, true);
		private final Input txtSoLuong = new Input(null, false);
		private final Input txtDonGia = new Input(null, false);
		private final NgayChonField dtNgaySanXuat = new NgayChonField();
		private final NgayChonField dtHanSuDung = new NgayChonField();
		private LoNhapRow ketQua;

		HopThoaiLoPhuTung(String maLo, List<PhuTungChon> dsPhuTung, LoNhapRow loDangSua) {
			super(SwingUtilities.getWindowAncestor(NhapKhoGUI.this),
					loDangSua == null ? "Thêm lô phụ tùng" : "Sửa lô phụ tùng",
					Dialog.ModalityType.APPLICATION_MODAL);
			this.maLo = maLo;
			this.loDangSua = loDangSua;
			this.cboPhuTung = new JComboBox<>(dsPhuTung.toArray(new PhuTungChon[0]));
			taoGiaoDien();
		}

		LoNhapRow getKetQua() {
			return ketQua;
		}

		private void taoGiaoDien() {
			JPanel root = new JPanel(new BorderLayout());
			root.setBackground(Color.WHITE);
			JPanel dau = new JPanel(new BorderLayout());
			dau.setBackground(PRIMARY_LIGHT);
			dau.setBorder(new EmptyBorder(15, 22, 15, 22));
			JLabel tieuDe = new JLabel(loDangSua == null ? "Thêm lô phụ tùng" : "Cập nhật lô phụ tùng");
			tieuDe.setFont(FONT_SECTION);
			tieuDe.setForeground(PRIMARY);
			dau.add(tieuDe, BorderLayout.WEST);
			root.add(dau, BorderLayout.NORTH);

			JPanel than = new JPanel(new GridBagLayout());
			than.setBackground(Color.WHITE);
			than.setBorder(new EmptyBorder(24, 28, 12, 28));
			Input txtMaLo = new Input(null, true);
			txtMaLo.setText(maLo);
			txtMaLo.setBackground(new Color(225, 238, 251));
			cboPhuTung.setFont(FONT_BODY);
			cboPhuTung.setBackground(Color.WHITE);
			cboPhuTung.setEnabled(loDangSua == null);
			txtDonVi.setBackground(new Color(245, 247, 250));

			themTruong(than, "Mã lô phụ tùng", txtMaLo, 0, 0, 1);
			themTruong(than, nhanBatBuoc("Phụ tùng"), cboPhuTung, 0, 1, 1);
			themTruong(than, nhanBatBuoc("Ngày sản xuất"), dtNgaySanXuat, 1, 0, 1);
			themTruong(than, nhanBatBuoc("Hạn sử dụng"), dtHanSuDung, 1, 1, 1);
			themTruong(than, nhanBatBuoc("Số lượng"), txtSoLuong, 2, 0, 1);
			themTruong(than, nhanBatBuoc("Đơn vị tính"), txtDonVi, 2, 1, 1);
			themTruong(than, nhanBatBuoc("Đơn giá nhập (đ)"), txtDonGia, 3, 0, 1);
			root.add(than, BorderLayout.CENTER);

			LocalDate ngayHienTai = LocalDate.now();
			dtNgaySanXuat.setNgay(loDangSua == null ? ngayHienTai : loDangSua.ngaySanXuat);
			dtNgaySanXuat.setGioiHan(null, ngayHienTai);
			dtHanSuDung.setNgay(loDangSua == null ? ngayHienTai : loDangSua.hanSuDung);
			dtNgaySanXuat.setKhiDoiNgay(this::capNhatGioiHanHanSuDung);
			capNhatGioiHanHanSuDung();

			if (loDangSua != null) {
				boolean timThay = false;
				for (int i = 0; i < cboPhuTung.getItemCount(); i++) {
					if (loDangSua.phuTung.ma.equals(cboPhuTung.getItemAt(i).ma)) {
						cboPhuTung.setSelectedIndex(i);
						timThay = true;
						break;
					}
				}
				if (!timThay) {
					cboPhuTung.addItem(loDangSua.phuTung);
					cboPhuTung.setSelectedItem(loDangSua.phuTung);
				}
				txtSoLuong.setText(String.valueOf(loDangSua.soLuong));
				txtDonGia.setText(String.valueOf((long) loDangSua.donGiaNhap));
			}
			cboPhuTung.addActionListener(e -> capNhatDonViTinh());
			capNhatDonViTinh();

			JPanel chan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
			chan.setBackground(Color.WHITE);
			chan.setBorder(new EmptyBorder(8, 24, 20, 24));
			ActionButton btnDong = new ActionButton("Đóng", ActionButton.KIEU_VIEN_XAM);
			ActionButton btnLuu = new ActionButton(loDangSua == null ? "Thêm phụ tùng" : "Cập nhật lô",
					ActionButton.KIEU_CHINH, loDangSua == null ? IMG_THEM : IMG_LUU);
			btnDong.addActionListener(e -> dispose());
			btnLuu.addActionListener(e -> luuLo());
			chan.add(btnDong);
			chan.add(btnLuu);
			root.add(chan, BorderLayout.SOUTH);
			setContentPane(root);
			getRootPane().setDefaultButton(btnLuu);
			pack();
			setSize(Math.max(getWidth(), 650), getHeight());
			setResizable(false);
			setLocationRelativeTo(getOwner());
		}

		private void capNhatGioiHanHanSuDung() {
			LocalDate nsx = dtNgaySanXuat.getNgay();
			LocalDate toiThieu = nsx == null || nsx.isBefore(LocalDate.now()) ? LocalDate.now() : nsx;
			dtHanSuDung.setGioiHan(toiThieu, null);
		}

		private void capNhatDonViTinh() {
			PhuTungChon chon = (PhuTungChon) cboPhuTung.getSelectedItem();
			txtDonVi.setText(chon == null || chon.donViTinh == null ? "" : chon.donViTinh);
		}

		private void luuLo() {
			PhuTungChon phuTung = (PhuTungChon) cboPhuTung.getSelectedItem();
			String donVi = txtDonVi.getText().trim();
			String soLuongText = txtSoLuong.getText().trim();
			String donGiaText = txtDonGia.getText().trim();
			LocalDate ngaySanXuat = dtNgaySanXuat.getNgay();
			LocalDate hanSuDung = dtHanSuDung.getNgay();

			if (phuTung == null) {
				baoLoiPopup("Vui lòng chọn phụ tùng.", cboPhuTung);
				return;
			}
			if (donVi.isEmpty()) {
				baoLoiPopup("Đơn vị tính của phụ tùng không được bỏ trống.", cboPhuTung);
				return;
			}
			if (ngaySanXuat == null || ngaySanXuat.isAfter(LocalDate.now())) {
				baoLoiPopup("Ngày sản xuất không được sau ngày hiện tại.", dtNgaySanXuat);
				return;
			}
			if (hanSuDung == null || hanSuDung.isBefore(LocalDate.now())
					|| hanSuDung.isBefore(ngaySanXuat)) {
				baoLoiPopup("Hạn sử dụng không được trước ngày hiện tại hoặc trước ngày sản xuất.",
						dtHanSuDung);
				return;
			}
			if (!soLuongText.matches("\\d{1,9}") || Integer.parseInt(soLuongText) <= 0) {
				baoLoiPopup("Số lượng phải là số nguyên lớn hơn 0.", txtSoLuong);
				return;
			}
			String donGiaSo = donGiaText.replaceAll("[.,\\s]", "");
			if (!donGiaSo.matches("\\d{1,12}") || docTien(donGiaSo) <= 0) {
				baoLoiPopup("Đơn giá nhập phải là số lớn hơn 0.", txtDonGia);
				return;
			}
			int soLuong = Integer.parseInt(soLuongText);
			double donGia = docTien(donGiaSo);
			if (loDangSua == null) {
				ketQua = new LoNhapRow(maLo, phuTung, ngaySanXuat, hanSuDung, soLuong, donGia);
			} else {
				loDangSua.ngaySanXuat = ngaySanXuat;
				loDangSua.hanSuDung = hanSuDung;
				loDangSua.soLuong = soLuong;
				loDangSua.donGiaNhap = donGia;
				ketQua = loDangSua;
			}
			dispose();
		}

		private void baoLoiPopup(String thongBao, Component focus) {
			JOptionPane.showMessageDialog(this, thongBao, "Thông tin không hợp lệ",
					JOptionPane.WARNING_MESSAGE);
			focus.requestFocusInWindow();
		}
	}

	private void xoaLo(LoNhapRow lo) {
		int c = JOptionPane.showConfirmDialog(this,
				"Xóa lô " + lo.maLo + " - " + lo.phuTung.ten + " khỏi phiếu nhập?", "Xác nhận xóa",
				JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
		if (c == JOptionPane.YES_OPTION) {
			dsLo.remove(lo);
			danhSoLaiLo();
			hienThiLo();
		}
	}

	private static double docTien(String s) {
		return Double.parseDouble(s.replaceAll("[.,\\s]", ""));
	}

	private static String thongTinLoi(Exception e) {
		return e.getMessage() == null ? e.toString() : e.getMessage();
	}

	// =====================================================================
	// XÁC NHẬN NHẬP KHO / LÀM MỚI
	// =====================================================================
	private void xacNhanNhapKho() {
		LocalDate ngay = dtNgayNhap.getNgay();
		if (ngay == null) {
			baoLoi("Vui lòng chọn ngày nhập!", dtNgayNhap);
			return;
		}
		if (ngay.isAfter(LocalDate.now())) {
			baoLoi("Ngày nhập không được sau ngày hiện tại!", dtNgayNhap);
			return;
		}
		MucChon ncc = (MucChon) cboNhaCungCap.getSelectedItem();
		if (ncc == null || ncc.ma == null) {
			baoLoi("Vui lòng chọn nhà cung cấp!", cboNhaCungCap);
			return;
		}
		if (maNVLap.isEmpty()) {
			baoLoi("Chưa xác định người lập phiếu (gọi setNguoiLap sau khi tạo màn hình)!", txtNguoiLap);
			return;
		}
		if (dsLo.isEmpty()) {
			baoLoi("Vui lòng thêm ít nhất một lô phụ tùng!", cboNhaCungCap);
			return;
		}

		capNhatMaPhieu(); // đảm bảo mã khớp với ngày nhập
		String ma = txtMaPhieu.getText();
		if (ma.isEmpty()) {
			baoLoi("Không thể tạo mã phiếu nhập từ dữ liệu CSDL.", dtNgayNhap);
			return;
		}
		double tong = tongTien();
		int c = JOptionPane.showConfirmDialog(this,
				"Xác nhận nhập kho phiếu " + ma + "?\nSố lô: " + dsLo.size() + "\nTổng tiền: " + FMT_TIEN.format(tong)
						+ " đ",
				"Xác nhận nhập kho", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
		if (c != JOptionPane.YES_OPTION) {
			return;
		}

		try {
			if (luuPhieuNhapKho(ma, ngay, maNVLap, ncc.ma, txtGhiChu.getText().trim(), new ArrayList<>(dsLo))) {
				JOptionPane.showMessageDialog(this, "Đã lập phiếu nhập kho " + ma + ".", "Thông báo",
						JOptionPane.INFORMATION_MESSAGE);
				lamMoi();
				refresh();
			} else {
				JOptionPane.showMessageDialog(this, "Lập phiếu nhập kho thất bại!", "Lỗi",
						JOptionPane.ERROR_MESSAGE);
			}
		} catch (IllegalArgumentException e) {
			JOptionPane.showMessageDialog(this, e.getMessage(), "Thông tin không hợp lệ",
					JOptionPane.WARNING_MESSAGE);
		} catch (SQLException e) {
			e.printStackTrace();
			JOptionPane.showMessageDialog(this, "Không thể lưu phiếu nhập kho: " + thongTinLoi(e),
					"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
		}
	}

	/** Đưa form về trạng thái ban đầu: xóa lô, ghi chú, bỏ chọn nhà cung cấp, ngày nhập = hôm nay. */
	private void lamMoi() {
		dsLo.clear();
		txtGhiChu.setText("");
		dtNgayNhap.setNgay(LocalDate.now());
		if (cboNhaCungCap.getItemCount() > 0) {
			cboNhaCungCap.setSelectedIndex(0);
		}
		capNhatMaPhieu();
		hienThiLo();
	}

	private void baoLoi(String msg, Component focus) {
		JOptionPane.showMessageDialog(this, msg, "Thông báo", JOptionPane.WARNING_MESSAGE);
		focus.requestFocusInWindow();
	}

	// =====================================================================
	// Ô CHỌN NGÀY DẠNG DROPDOWN (giống ảnh mẫu: ô có mũi tên, bấm vào hiện lịch)
	// =====================================================================
	private static class NgayChonField extends Input {
		private static final long serialVersionUID = 1L;
		private LocalDate ngay;
		private LocalDate ngayToiThieu;
		private LocalDate ngayToiDa = LocalDate.now();
		private Runnable khiDoiNgay;

		NgayChonField() {
			super(null, false);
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

		void setKhiDoiNgay(Runnable r) {
			this.khiDoiNgay = r;
		}

		LocalDate getNgay() {
			return ngay;
		}

		void setNgay(LocalDate d) {
			this.ngay = d;
			setText(d == null ? "" : d.format(FMT_NGAY));
		}

		void setGioiHan(LocalDate toiThieu, LocalDate toiDa) {
			this.ngayToiThieu = toiThieu;
			this.ngayToiDa = toiDa;
			if (ngay != null && toiThieu != null && ngay.isBefore(toiThieu)) {
				setNgay(toiThieu);
			} else if (ngay != null && toiDa != null && ngay.isAfter(toiDa)) {
				setNgay(toiDa);
			}
		}

		private void hienLich() {
			JPopupMenu popup = new JPopupMenu();
			popup.setBorder(new LineBorder(BORDER));
			popup.add(new LichPanel(ngay == null ? LocalDate.now() : ngay, ngayToiThieu, ngayToiDa, d -> {
				setNgay(d);
				popup.setVisible(false);
				if (khiDoiNgay != null) {
					khiDoiNgay.run();
				}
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

	/** Bảng lịch tháng với giới hạn ngày tối thiểu và tối đa. */
	private static class LichPanel extends JPanel {
		private static final long serialVersionUID = 1L;
		private YearMonth thang;
		private final LocalDate dangChon, toiThieu, toiDa;
		private final Consumer<LocalDate> khiChon;
		private final JLabel lblThang = new JLabel("", SwingConstants.CENTER);
		private final JPanel luoi = new JPanel(new GridLayout(0, 7, 2, 2));

		LichPanel(LocalDate dangChon, LocalDate toiThieu, LocalDate toiDa, Consumer<LocalDate> khiChon) {
			super(new BorderLayout(0, 8));
			this.dangChon = dangChon;
			this.toiThieu = toiThieu;
			this.toiDa = toiDa;
			this.khiChon = khiChon;
			this.thang = YearMonth.from(dangChon);
			setBackground(Color.WHITE);
			setBorder(new EmptyBorder(10, 10, 10, 10));
			setPreferredSize(new Dimension(290, 270));

			JPanel top = new JPanel(new BorderLayout());
			top.setOpaque(false);
			lblThang.setFont(FONT_BOLD);
			lblThang.setForeground(TITLE);
			top.add(nutThang("‹", -1), BorderLayout.WEST);
			top.add(lblThang, BorderLayout.CENTER);
			top.add(nutThang("›", 1), BorderLayout.EAST);

			luoi.setOpaque(false);
			add(top, BorderLayout.NORTH);
			add(luoi, BorderLayout.CENTER);
			capNhat();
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
				boolean tatDi = (toiThieu != null && ngay.isBefore(toiThieu))
						|| (toiDa != null && ngay.isAfter(toiDa));
				NgayCell cell = new NgayCell(d, ngay.equals(dangChon), tatDi);
				if (!tatDi) {
					cell.addMouseListener(new MouseAdapter() {
						@Override
						public void mouseClicked(MouseEvent e) {
							khiChon.accept(ngay);
						}
					});
				}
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

		NgayCell(int ngay, boolean chon, boolean tatDi) {
			super(String.valueOf(ngay), SwingConstants.CENTER);
			this.chon = chon;
			setFont(FONT_BODY);
			setForeground(chon ? Color.WHITE : (tatDi ? new Color(190, 195, 205) : TEXT_DARK));
			setOpaque(false);
			setPreferredSize(new Dimension(34, 30));
			if (!tatDi) {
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

	/** Vị trí click trong ô "Thao tác": 0 = ngoài, 1 = nút thứ nhất (Sửa), 2 = nút thứ hai (Xóa). */
	private static int vungIcon(JTable t, MouseEvent e, int colThaoTac) {
		int row = t.rowAtPoint(e.getPoint());
		int col = t.columnAtPoint(e.getPoint());
		if (row < 0 || col != colThaoTac) {
			return 0;
		}
		Rectangle rc = t.getCellRect(row, col, false);
		int x = e.getX() - rc.x - PAD_TRAI;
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

	/** Ô "Thao tác": hai nút vuông bo góc có icon (VÙNG CHÈN ẢNH). */
	private static class ThaoTacRenderer extends JPanel implements TableCellRenderer {
		private static final long serialVersionUID = 1L;
		static final int NEN_XANH_NHAT = 0; // nút Xóa (nền xanh nhạt, icon đỏ)
		static final int NEN_VIEN = 1; // nút Sửa: nền trắng, viền xám

		private final SlotIcon icon1, icon2;
		private final int kieu1, kieu2;

		ThaoTacRenderer(SlotIcon icon1, int kieu1, SlotIcon icon2, int kieu2) {
			this.icon1 = icon1;
			this.kieu1 = kieu1;
			this.icon2 = icon2;
			this.kieu2 = kieu2;
			setOpaque(true);
		}

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			setBackground(mauNen(sel, r));
			return this;
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int y = (getHeight() - NUT) / 2;
			int x1 = PAD_TRAI;
			int x2 = x1 + NUT + KHOANG;
			veNut(g2, x1, y, kieu1);
			veNut(g2, x2, y, kieu2);
			icon1.paintIcon(this, g2, x1 + (NUT - 16) / 2, y + (NUT - 16) / 2);
			icon2.paintIcon(this, g2, x2 + (NUT - 16) / 2, y + (NUT - 16) / 2);

			g2.setColor(new Color(236, 240, 245));
			g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
			g2.dispose();
		}

		private void veNut(Graphics2D g2, int x, int y, int kieu) {
			if (kieu == NEN_VIEN) {
				g2.setColor(Color.WHITE);
				g2.fillRoundRect(x, y, NUT, NUT, 10, 10);
				g2.setColor(new Color(175, 185, 200));
				g2.drawRoundRect(x, y, NUT - 1, NUT - 1, 10, 10);
			} else {
				g2.setColor(PRIMARY_LIGHT);
				g2.fillRoundRect(x, y, NUT, NUT, 10, 10);
			}
		}
	}
}
