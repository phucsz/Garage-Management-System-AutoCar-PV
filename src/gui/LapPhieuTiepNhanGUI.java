package gui;

import static gui.UITheme.*;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import business.LapPhieuTiepNhanBUS;
import connectDB.ConnectDB;

import javax.swing.table.DefaultTableCellRenderer;

import dao.HangMucKiemTraDAO;
import entity.HangMucKiemTra;
import entity.ChiTietHangMuc;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import entity.Xe;



/**
 * Màn hình LẬP PHIẾU TIẾP NHẬN (JPanel) - được nhúng vào CardLayout của TrangChuTiepNhanVienGUI.
 * Nút "Tra cứu phiếu tiếp nhận" ở góc trên phải sẽ gọi {@code moTraCuu} để chuyển sang màn hình tra cứu.
 */
public class LapPhieuTiepNhanGUI extends JPanel {
	private static final long serialVersionUID = 1L;

	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private String[] loaiXe = {"Xe 4 chỗ","Xe 5 chỗ","Xe 7 chỗ", "Xe 16 chỗ", "Xe khách 29 chỗ",
			"Xe khách 45 chỗ","Xe bán tải", "Xe tải nhỏ (<1.5 tấn)", "Xe tải nhẹ (1.5-3.5 tấn)", 
			"Xe tải trung (3.5-10 tấn)", "Xe tải nặng (>10 tấn)","Xe đầu kéo (Container)", "Khác"};

	private final Runnable moTraCuu;

	private Input txtMaPhieu, txtNgayTiepNhan;
	private Input txtSoDienThoai, txtKhachHang;
	private Input txtBienSo, txtHangXe,txtSoKm;
	private JTextArea txtYeuCau;
	private JComboBox<String> cboLoaiXe;
	private Input txtTiepNhanVien;

	private final HangMucKiemTraDAO hangMucDAO = new HangMucKiemTraDAO();
	private final Set<String> maHangMucDaChon = new HashSet<>();
	private final List<HangMucKiemTra> dsNoiThat = new ArrayList<>();
	private final List<HangMucKiemTra> dsNgoaiThat = new ArrayList<>();
	private final java.util.Map<String, String> tinhTrangTheoHangMuc = new java.util.HashMap<>();
	private JTable tblNoiThat;
	private JTable tblNgoaiThat;
	private DefaultTableModel modelNoiThat;
	private DefaultTableModel modelNgoaiThat;
	private JScrollPane scrollNoiThat;
	private JScrollPane scrollNgoaiThat;
	private boolean dangNapGoiY;
	
	private LapPhieuTiepNhanBUS ptn_bus;
	/**
	 * @param nguoiTiepNhan tên người tiếp nhận hiện trên ô "Kỹ thuật viên tiếp nhận" (chỉ đọc)
	 * @param moTraCuu      hành động chuyển sang màn hình Tra cứu phiếu tiếp nhận
	 * @throws SQLException 
	 */
	public LapPhieuTiepNhanGUI(NhanVien nv, Runnable moTraCuu) throws SQLException {	
		this.moTraCuu = moTraCuu;
		ConnectDB.getInstance().connect();
		ptn_bus = new LapPhieuTiepNhanBUS();
		setLayout(new BorderLayout());
		setBackground(BG);

		ScrollablePanel trang = new ScrollablePanel(new BorderLayout(0, 16));
		trang.setBackground(BG);
		trang.setBorder(new EmptyBorder(22, 28, 28, 28));
		trang.add(taoTieuDeTrang(), BorderLayout.NORTH);
		trang.add(taoTheThongTin(), BorderLayout.CENTER);

		JScrollPane sp = new JScrollPane(trang, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sp.setBorder(null);
		sp.getVerticalScrollBar().setUnitIncrement(16);
		add(sp, BorderLayout.CENTER);

		txtTiepNhanVien.setText(nv.getMaNV());
		refresh();
	}

	/** Gọi mỗi khi màn hình được hiển thị: cập nhật mã phiếu, ngày, giờ (không xóa dữ liệu đang nhập). 
	 * @throws SQLException */
	public void refresh() throws SQLException {
		LocalDate homNay = LocalDate.now();
		txtMaPhieu.setText(taoMaPhieu(homNay));
		txtNgayTiepNhan.setText(homNay.format(FMT_NGAY));
	}

	// =====================================================================
	// TIÊU ĐỀ TRANG
	// =====================================================================
	private JPanel taoTieuDeTrang() {
		JPanel header = new JPanel(new BorderLayout());
		header.setOpaque(false);

		JPanel tieuDe = new JPanel();
		tieuDe.setOpaque(false);
		tieuDe.setLayout(new javax.swing.BoxLayout(tieuDe, javax.swing.BoxLayout.Y_AXIS));
		JLabel lblTitle = new JLabel("Lập Phiếu Tiếp Nhận");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		JLabel lblSub = new JLabel("Nhập thông tin khách hàng, thông tin xe và lưu phiếu tiếp nhận mới.");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);
		header.add(tieuDe, BorderLayout.WEST);

		ActionButton btnTraCuu = new ActionButton("Tra cứu phiếu tiếp nhận", ActionButton.KIEU_VIEN_XANH);
		btnTraCuu.addActionListener(e -> {
			if (moTraCuu != null) {
				moTraCuu.run();
			}
		});
		JPanel wrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		wrap.setOpaque(false);
		wrap.add(btnTraCuu);
		header.add(wrap, BorderLayout.EAST);
		return header;
	}

	// =====================================================================
	// THẺ THÔNG TIN TIẾP NHẬN
	// =====================================================================
	private CardPanel taoTheThongTin() {
		CardPanel the = new CardPanel("Thông Tin Tiếp Nhận", "Phiếu tiếp nhận mới");
		the.getBody().setBorder(new EmptyBorder(20, 20, 20, 20));

		JPanel ngan = new JPanel(new GridBagLayout());
		ngan.setOpaque(false);
		themDong(ngan, taoFormThongTin(), 0, 6);
		themDong(ngan, taoBangKiemTra(), 1, 16);
		themDong(ngan, taoPhanYeuCau(), 2, 12);
		themDong(ngan, taoPhanKyThuatVien(), 3, 14);
		themDong(ngan, taoPhanNut(), 4, 0);

		the.getBody().add(ngan, BorderLayout.CENTER);
		return the;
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

	// ---------------------------------------------------------------------
	// Form thông tin phiếu / khách hàng / xe (lưới 6 cột)
	// ---------------------------------------------------------------------
	private JPanel taoFormThongTin() {
		JPanel form = new JPanel(new GridBagLayout());
		form.setOpaque(false);

		// Hàng "thước" giữ cho 6 cột luôn chia đều
		for (int c = 0; c < 6; c++) {
			GridBagConstraints g = new GridBagConstraints();
			g.gridx = c;
			g.gridy = 0;
			g.weightx = 1;
			g.fill = GridBagConstraints.HORIZONTAL;
			JPanel thuoc = new JPanel();
			thuoc.setOpaque(false);
			thuoc.setPreferredSize(new Dimension(1, 0));
			form.add(thuoc, g);
		}

		txtMaPhieu = new Input(null, true);
		txtNgayTiepNhan = new Input(null, true);

		txtSoDienThoai = new Input("Nhập số điện thoại khách hàng", false);
		txtSoDienThoai.themIconBenPhai("/images/icon_timKiemBlack.png", () -> {
			try {
				timKhachHang();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		});
		txtKhachHang = new Input(null, false);

		txtBienSo = new Input("Nhập biển số xe", false);
		txtBienSo.themIconBenPhai("/images/icon_timKiemBlack.png", () -> {try {timXe();} catch (SQLException e) {e.printStackTrace();}});
		txtHangXe = new Input("Nhập hãng / dòng xe", false);
		txtSoKm = new Input("Nhập số km", false);
		cboLoaiXe = new JComboBox<String>(loaiXe);

		txtSoDienThoai.addActionListener(e -> {
			try {
				timKhachHang();
			} catch (SQLException e1) {
				e1.printStackTrace();
			}
		});
		txtBienSo.addActionListener(e -> {
			try {
				timXe();
			} catch (SQLException e1) {		
				e1.printStackTrace();
			}
		});

		themO(form, labeled("Mã phiếu tiếp nhận", txtMaPhieu), 1, 0, 3);
		themO(form, labeled("Ngày tiếp nhận", txtNgayTiepNhan), 1, 3, 3);

		themO(form, labeled("Số điện thoại", txtSoDienThoai), 2, 0, 3);
		themO(form, labeled("Họ tên khách hàng", txtKhachHang), 2, 3, 3);

		themO(form, labeled("Biển số xe", txtBienSo), 4, 0, 2);
		themO(form, labeled("Hãng xe", txtHangXe), 4, 2, 2);
		themO(form, labeled("Loại xe", cboLoaiXe), 4, 4, 2);
		themO(form, labeled("Số km đã đi", txtSoKm), 5, 0, 2);
		return form;
	}

	private static void themO(JPanel form, Component comp, int row, int col, int span) {
		GridBagConstraints g = new GridBagConstraints();
		g.gridx = col;
		g.gridy = row;
		g.gridwidth = span;
		g.weightx = span;
		g.fill = GridBagConstraints.HORIZONTAL;
		g.anchor = GridBagConstraints.NORTHWEST;
		g.insets = new Insets(0, 0, 10, (col + span == 6) ? 0 : 16);
		form.add(comp, g);
	}

	// ---------------------------------------------------------------------
	// Bảng kiểm tra tình trạng xe
	// ---------------------------------------------------------------------
	private JPanel taoBangKiemTra() {
		JPanel khung = new JPanel(new BorderLayout());
		khung.setOpaque(false);
		JPanel cacNhom = new JPanel(new GridBagLayout());
		cacNhom.setOpaque(false);
		themDong(cacNhom, taoNhomHangMuc("NỘI THẤT", "Nội thất", true), 0, 10);
		themDong(cacNhom, taoNhomHangMuc("NGOẠI THẤT", "Ngoại thất", false), 1, 0);
		khung.add(cacNhom, BorderLayout.CENTER);
		return khung;
	}

	private JPanel taoNhomHangMuc(String tieuDe, String loai, boolean noiThat) {
		JPanel nhom = new JPanel(new BorderLayout(0, 6));
		nhom.setOpaque(false);

		JPanel dau = new JPanel(new BorderLayout());
		dau.setOpaque(false);
		JLabel lbl = new JLabel(tieuDe);
		lbl.setFont(FONT_SECTION);
		lbl.setForeground(TITLE);
		JButton btnThem = new JButton("+");
		btnThem.setFont(FONT_SECTION);
		btnThem.setForeground(PRIMARY);
		btnThem.setFocusPainted(false);
		btnThem.setToolTipText("Chọn hạng mục có sẵn");
		btnThem.addActionListener(e -> moBoChonHangMuc(nhom, loai, noiThat));
		ActionButton btnThemMoi = new ActionButton("Thêm hạng mục kiểm tra",
				ActionButton.KIEU_VIEN_XANH, "/images/icon_plus_xanh.png");
		btnThemMoi.addActionListener(e -> moPopupThemHangMuc(loai));
		JPanel cacNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		cacNut.setOpaque(false);
		cacNut.add(btnThemMoi);
		cacNut.add(btnThem);
		dau.add(lbl, BorderLayout.WEST);
		dau.add(cacNut, BorderLayout.EAST);
		nhom.add(dau, BorderLayout.NORTH);

		DefaultTableModel model = taoModelHangMuc();
		JTable bang = new JTable(model);
		if (noiThat) {
			modelNoiThat = model;
			tblNoiThat = bang;
		} else {
			modelNgoaiThat = model;
			tblNgoaiThat = bang;
		}
		tuyChinhBangHangMuc(bang, model);
		JScrollPane scroll = new JScrollPane(bang);
		scroll.getViewport().setBackground(Color.WHITE);
		if (noiThat) {
			scrollNoiThat = scroll;
		} else {
			scrollNgoaiThat = scroll;
		}
		capNhatChieuCaoBang(scroll, 0);
		nhom.add(scroll, BorderLayout.CENTER);
		return nhom;
	}

	private DefaultTableModel taoModelHangMuc() {
		return new DefaultTableModel(
				new Object[] { "STT", "HẠNG MỤC KIỂM TRA", "TÌNH TRẠNG LÚC KIỂM TRA", "", "Mã hạng mục" }, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return column == 2;
			}
		};
	}

	private void tuyChinhBangHangMuc(JTable bang, DefaultTableModel model) {
		bang.setRowHeight(38);
		bang.setShowGrid(false);
		bang.setIntercellSpacing(new Dimension(0, 0));
		bang.setFont(FONT_BODY);
		bang.setForeground(TEXT_DARK);
		bang.setSelectionBackground(ROW_SELECTED);
		bang.setFillsViewportHeight(true);
		bang.setFocusable(false);
		bang.getColumnModel().getColumn(0).setPreferredWidth(55);
		bang.getColumnModel().getColumn(1).setPreferredWidth(300);
		bang.getColumnModel().getColumn(2).setPreferredWidth(500);
		bang.getColumnModel().getColumn(3).setPreferredWidth(55);
		bang.getColumnModel().getColumn(4).setMinWidth(0);
		bang.getColumnModel().getColumn(4).setMaxWidth(0);
		bang.getColumnModel().getColumn(4).setPreferredWidth(0);
		bang.getColumnModel().getColumn(0).setCellRenderer(new BangRenderer(javax.swing.SwingConstants.CENTER));
		bang.getColumnModel().getColumn(1).setCellRenderer(new BangRenderer(javax.swing.SwingConstants.LEFT));
		bang.getColumnModel().getColumn(2).setCellRenderer(new BangRenderer(javax.swing.SwingConstants.LEFT));
		bang.getColumnModel().getColumn(3).setCellRenderer(new XoaRenderer());
		JTextField editor = new JTextField();
		editor.setFont(FONT_BODY);
		editor.setBorder(new CompoundBorder(new LineBorder(new Color(190, 205, 220)), new EmptyBorder(5, 8, 5, 8)));
		bang.getColumnModel().getColumn(2).setCellEditor(new javax.swing.DefaultCellEditor(editor));
		bang.getTableHeader().setReorderingAllowed(false);
		bang.getTableHeader().setResizingAllowed(false);
		bang.getTableHeader().setDefaultRenderer(new HeaderRenderer());
		bang.getTableHeader().setPreferredSize(new Dimension(100, 38));
		bang.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				int row = bang.rowAtPoint(e.getPoint());
				int col = bang.columnAtPoint(e.getPoint());
				if (row >= 0 && col == 3) {
					xoaHangMuc(bang, model, row);
				}
			}
		});
	}

	private void moBoChonHangMuc(JPanel nhom, String loai, boolean noiThat) {
		JPanel boChon = new JPanel(new BorderLayout(8, 0));
		boChon.setBackground(Color.WHITE);
		boChon.setBorder(new CompoundBorder(new LineBorder(PRIMARY), new EmptyBorder(6, 8, 6, 8)));
		JComboBox<HangMucKiemTra> combo = new JComboBox<>();
		combo.setEditable(true);
		combo.setRenderer(new DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
					boolean selected, boolean focus) {
				super.getListCellRendererComponent(list, value, index, selected, focus);
				setText(value instanceof HangMucKiemTra ? ((HangMucKiemTra) value).getTenHangMuc() : "");
				return this;
			}
		});
		JButton btnHuy = new JButton("Hủy");
		JButton btnThem = new JButton("Thêm");
		boChon.add(combo, BorderLayout.CENTER);
		JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
		nut.setOpaque(false);
		nut.add(btnHuy);
		nut.add(btnThem);
		boChon.add(nut, BorderLayout.EAST);
		nhom.add(boChon, BorderLayout.SOUTH);
		nhom.revalidate();
		nhom.repaint();

		Timer timerNapGoiY = new Timer(250, e -> napGoiY(combo, loai));
		timerNapGoiY.setRepeats(false);
		JTextField editor = (JTextField) combo.getEditor().getEditorComponent();
		editor.getDocument().addDocumentListener(new DocumentListener() {
			public void insertUpdate(DocumentEvent e) { timerNapGoiY.restart(); }
			public void removeUpdate(DocumentEvent e) { timerNapGoiY.restart(); }
			public void changedUpdate(DocumentEvent e) { timerNapGoiY.restart(); }
		});
		btnHuy.addActionListener(e -> dongBoChon(nhom, boChon));
		btnThem.addActionListener(e -> {
			Object selected = combo.getSelectedItem();
			if (!(selected instanceof HangMucKiemTra)) {
				JOptionPane.showMessageDialog(this, "Vui lòng chọn một hạng mục trong danh sách gợi ý.", "Thông báo",
						JOptionPane.WARNING_MESSAGE);
				return;
			}
			themHangMuc((HangMucKiemTra) selected, noiThat, nhom, boChon);
		});
		timerNapGoiY.setInitialDelay(0);
		timerNapGoiY.start();
		SwingUtilities.invokeLater(editor::requestFocusInWindow);
	}

	private void moPopupThemHangMuc(String loaiMacDinh) {
		JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
				"Thêm hạng mục kiểm tra", Dialog.ModalityType.APPLICATION_MODAL);
		dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

		JPanel content = new JPanel(new BorderLayout());
		content.setBackground(Color.WHITE);
		JPanel header = new JPanel(new BorderLayout());
		header.setBackground(new Color(226, 241, 250));
		header.setBorder(new EmptyBorder(15, 20, 15, 20));
		JLabel title = new JLabel("Thêm hạng mục kiểm tra");
		title.setFont(FONT_BOLD);
		title.setForeground(PRIMARY_DARK);
		header.add(title, BorderLayout.CENTER);

		JPanel form = new JPanel(new GridBagLayout());
		form.setOpaque(false);
		form.setBorder(new EmptyBorder(18, 22, 12, 22));
		JComboBox<String> cboLoai = new JComboBox<>(new String[] { "Nội thất", "Ngoại thất" });
		cboLoai.setFont(FONT_BODY);
		cboLoai.setBackground(Color.WHITE);
		cboLoai.setPreferredSize(new Dimension(280, 40));
		cboLoai.setSelectedItem(loaiMacDinh);
		JTextField txtTen = new JTextField();
		txtTen.setFont(FONT_BODY);
		txtTen.setBorder(new CompoundBorder(new LineBorder(new Color(190, 205, 220)),
				new EmptyBorder(8, 10, 8, 10)));
		txtTen.setPreferredSize(new Dimension(280, 40));

		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.weightx = 1;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.anchor = GridBagConstraints.WEST;
		gbc.insets = new Insets(0, 0, 6, 0);
		JLabel lblLoai = new JLabel("Loại hạng mục *");
		lblLoai.setFont(FONT_LABEL);
		form.add(lblLoai, gbc);
		gbc.gridy = 1;
		gbc.insets = new Insets(0, 0, 16, 0);
		form.add(cboLoai, gbc);
		gbc.gridy = 2;
		gbc.insets = new Insets(0, 0, 6, 0);
		JLabel lblTen = new JLabel("Tên hạng mục");
		lblTen.setFont(FONT_LABEL);
		form.add(lblTen, gbc);
		gbc.gridy = 3;
		gbc.insets = new Insets(0, 0, 0, 0);
		form.add(txtTen, gbc);

		ActionButton btnThem = new ActionButton("Thêm hạng mục", ActionButton.KIEU_CHINH,
				"/images/icon_plus_xanh.png");
		ActionButton btnDong = new ActionButton("Đóng", ActionButton.KIEU_VIEN_XAM,
				"/images/icon_dong.png");
		btnThem.setPreferredSize(new Dimension(180, 40));
		btnDong.setPreferredSize(new Dimension(105, 40));
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 12));
		buttons.setOpaque(false);
		buttons.add(btnThem);
		buttons.add(btnDong);
		btnDong.addActionListener(e -> dialog.dispose());
		btnThem.addActionListener(e -> {
			btnThem.setEnabled(false);
			try {
				String loai = (String) cboLoai.getSelectedItem();
				HangMucKiemTra item = ptn_bus.themHangMucKiemTra(txtTen.getText(), loai);
				boolean noiThat = "Nội thất".equals(item.getLoaiHangMuc());
				if (themHangMucVaoPhieu(item, noiThat)) {
					dialog.dispose();
				}
			} catch (IllegalArgumentException e1) {
				JOptionPane.showMessageDialog(dialog, e1.getMessage(), "Thông tin chưa hợp lệ",
						JOptionPane.WARNING_MESSAGE);
				txtTen.requestFocusInWindow();
			} catch (SQLException e1) {
				JOptionPane.showMessageDialog(dialog, e1.getMessage(), "Không thể thêm hạng mục",
						JOptionPane.ERROR_MESSAGE);
				e1.printStackTrace();
			} finally {
				btnThem.setEnabled(true);
			}
		});
		content.add(header, BorderLayout.NORTH);
		content.add(form, BorderLayout.CENTER);
		content.add(buttons, BorderLayout.SOUTH);
		dialog.setContentPane(content);
		dialog.getRootPane().setDefaultButton(btnThem);
		dialog.pack();
		dialog.setSize(new Dimension(360, 330));
		dialog.setLocationRelativeTo(this);
		dialog.setVisible(true);
	}

	private void napGoiY(JComboBox<HangMucKiemTra> combo, String loai) {
		if (dangNapGoiY) {
			return;
		}
		dangNapGoiY = true;
		JTextField editor = (JTextField) combo.getEditor().getEditorComponent();
		String tuKhoa = editor.getText();
		try {
			List<HangMucKiemTra> goiY = hangMucDAO.timTheoLoai(loai, tuKhoa);
			DefaultComboBoxModel<HangMucKiemTra> model = new DefaultComboBoxModel<>();
			for (HangMucKiemTra item : goiY) {
				if (!maHangMucDaChon.contains(item.getMaHangMuc())) {
					model.addElement(item);
				}
			}
			combo.setModel(model);
			editor = (JTextField) combo.getEditor().getEditorComponent();
			editor.setText(tuKhoa);
			editor.setCaretPosition(editor.getDocument().getLength());
			if (!goiY.isEmpty() && editor.hasFocus()) {
				combo.showPopup();
			}
		} catch (java.sql.SQLException e) {
			JOptionPane.showMessageDialog(this, "Không thể tải danh sách hạng mục kiểm tra.", "Lỗi",
					JOptionPane.ERROR_MESSAGE);
			e.printStackTrace();
		} finally {
			dangNapGoiY = false;
		}
	}

	private void themHangMuc(HangMucKiemTra item, boolean noiThat, JPanel nhom, JPanel boChon) {
		if (themHangMucVaoPhieu(item, noiThat)) {
			dongBoChon(nhom, boChon);
		}
	}

	private boolean themHangMucVaoPhieu(HangMucKiemTra item, boolean noiThat) {
		if (!maHangMucDaChon.add(item.getMaHangMuc())) {
			JOptionPane.showMessageDialog(this, "Hạng mục này đã được chọn trong phiếu tiếp nhận.", "Thông báo",
					JOptionPane.WARNING_MESSAGE);
			return false;
		}
		List<HangMucKiemTra> danhSach = noiThat ? dsNoiThat : dsNgoaiThat;
		danhSach.add(item);
		capNhatBangHangMuc(noiThat ? modelNoiThat : modelNgoaiThat, danhSach);
		return true;
	}

	private void xoaHangMuc(JTable bang, DefaultTableModel model, int row) {
		List<HangMucKiemTra> danhSach = bang == tblNoiThat ? dsNoiThat : dsNgoaiThat;
		if (row < 0 || row >= danhSach.size()) {
			return;
		}
		HangMucKiemTra item = danhSach.remove(row);
		maHangMucDaChon.remove(item.getMaHangMuc());
		tinhTrangTheoHangMuc.remove(item.getMaHangMuc());
		capNhatBangHangMuc(model, danhSach);
	}

	private void capNhatBangHangMuc(DefaultTableModel model, List<HangMucKiemTra> danhSach) {
		JTable bang = model == modelNoiThat ? tblNoiThat : tblNgoaiThat;
		if (bang.isEditing()) {
			bang.getCellEditor().stopCellEditing();
		}
		for (int i = 0; i < model.getRowCount(); i++) {
			String ma = (String) model.getValueAt(i, 4);
			if (ma != null && maHangMucDaChon.contains(ma)) {
				tinhTrangTheoHangMuc.put(ma, String.valueOf(model.getValueAt(i, 2)));
			}
		}
		model.setRowCount(0);
		for (int i = 0; i < danhSach.size(); i++) {
			HangMucKiemTra item = danhSach.get(i);
			model.addRow(new Object[] { i + 1, item.getTenHangMuc(),
					tinhTrangTheoHangMuc.getOrDefault(item.getMaHangMuc(), ""), "X", item.getMaHangMuc() });
		}
		JScrollPane scroll = model == modelNoiThat ? scrollNoiThat : scrollNgoaiThat;
		capNhatChieuCaoBang(scroll, danhSach.size());
	}

	private void capNhatChieuCaoBang(JScrollPane scroll, int soDong) {
		if (scroll == null) {
			return;
		}
		int soDongHienThi = Math.max(5, soDong);
		scroll.setPreferredSize(new Dimension(100, 38 + soDongHienThi * 42 + 2));
		scroll.revalidate();
	}

	private void dongBoChon(JPanel nhom, JPanel boChon) {
		nhom.remove(boChon);
		nhom.revalidate();
		nhom.repaint();
	}

	private static class BangRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;

		BangRenderer(int align) {
			setHorizontalAlignment(align);
			setBorder(new EmptyBorder(0, 8, 0, 8));
		}

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused,
				int row, int column) {
			Component c = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
			c.setBackground(selected ? ROW_SELECTED : (row % 2 == 0 ? Color.WHITE : new Color(250, 251, 253)));
			c.setForeground(TEXT_DARK);
			return c;
		}
	}

	private static class XoaRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;

		XoaRenderer() {
			setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
			setFont(FONT_SMALL_BOLD);
			setForeground(new Color(190, 60, 60));
		}

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused,
				int row, int column) {
			Component c = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
			c.setBackground(selected ? ROW_SELECTED : (row % 2 == 0 ? Color.WHITE : new Color(250, 251, 253)));
			return c;
		}
	}

	private static class HeaderRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;

		HeaderRenderer() {
			setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
			setFont(FONT_SMALL_BOLD);
			setForeground(Color.WHITE);
			setBackground(PRIMARY);
			setBorder(new EmptyBorder(0, 8, 0, 8));
		}
	}

	// ---------------------------------------------------------------------
	// Yêu cầu khách hàng, kỹ thuật viên, nút
	// ---------------------------------------------------------------------
	private JPanel taoPhanYeuCau() {
		txtYeuCau = new JTextArea(4, 20);
		txtYeuCau.setFont(FONT_BODY);
		txtYeuCau.setLineWrap(true);
		txtYeuCau.setWrapStyleWord(true);
		txtYeuCau.setBackground(new Color(250, 251, 253));
		txtYeuCau.setBorder(new EmptyBorder(8, 12, 8, 12));

		JScrollPane sp = new JScrollPane(txtYeuCau);
		sp.setBorder(new LineBorder(BORDER, 1, true));
		return labeled("Yêu cầu khách hàng / Lưu ý", sp, 96);
	}

	private JPanel taoPhanKyThuatVien() {
		txtTiepNhanVien = new Input(null, true);
		return labeled("Mã nhân viên tiếp nhận", txtTiepNhanVien);
	}

	private JPanel taoPhanNut() {
		JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
		p.setOpaque(false);

		ActionButton btnLap = new ActionButton("Lập phiếu tiếp nhận", ActionButton.KIEU_CHINH);
		ActionButton btnNhapLai = new ActionButton("Nhập lại", ActionButton.KIEU_VIEN_XANH);
		btnLap.addActionListener(e -> lapPhieu());
		btnNhapLai.addActionListener(e -> {
			try {
				nhapLai();
			} catch (SQLException e1) {
				// TODO Auto-generated catch block
				e1.printStackTrace();
			}
		});
		p.add(btnLap);
		p.add(btnNhapLai);
		return p;
	}

	// =====================================================================
	// XỬ LÝ NGHIỆP VỤ
	// =====================================================================
	/** tự động phát sinh mã phiếu */
	public String taoMaPhieu(LocalDate ngay) throws SQLException {
		return ptn_bus.taoMaPhieu(ngay);
	}

	/** Tìm khách hàng theo số điện thoại và điền Khách hàng . 
	 * @throws SQLException */
	private void timKhachHang() throws SQLException {
		String so = txtSoDienThoai.getText().trim();
		if (so.isEmpty()) {
			baoLoi("Vui lòng nhập số điện thoại cần tìm!", txtSoDienThoai);
			return;
		}
		if (!so.matches("0\\d{9}")) {
			baoLoi("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0.", txtSoDienThoai);
			return;
		}
		KhachHang kh = ptn_bus.timKHTheoSDT(so);
		if (kh == null) {
			txtKhachHang.setText("");
			JOptionPane.showMessageDialog(this, "Không tìm thấy khách hàng có số điện thoại " + so + ".",
					"Thông báo", JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		txtKhachHang.setText(kh.getHoTenKH());
		txtBienSo.requestFocusInWindow();
	}

	/** Tìm xe theo biển số và điền Hãng / dòng xe + Số km. 
	 * @throws SQLException */
	private void timXe() throws SQLException {
		String bs = txtBienSo.getText().trim();
		if (bs.isEmpty()) {
			baoLoi("Vui lòng nhập biển số xe cần tìm!", txtBienSo);
			return;
		}
		if (!bs.matches("\\d{2}[A-Z]-\\d{5}")) {
		    baoLoi("Biển số xe phải đúng định dạng (ví dụ: 51G-12345).", txtBienSo);
		    return;
		}
		Xe xe = ptn_bus.timXeTheoBienSo(bs);
		if (xe == null) {
			JOptionPane.showMessageDialog(this,
					"Biển số này chưa có trong hệ thống. Vui lòng nhập hãng / dòng xe và số km.", "Thông báo",
					JOptionPane.INFORMATION_MESSAGE);
			txtHangXe.requestFocusInWindow();
			return;
		}
		txtHangXe.setText(xe.getHangXe());
		if (xe.getLoaiXe() != null) {
			cboLoaiXe.setSelectedItem(xe.getLoaiXe());
		}
	}

	private void lapPhieu() {
		String sdt = txtSoDienThoai.getText().trim();
		String hoTen = txtKhachHang.getText().trim();
		String bienSo = txtBienSo.getText().trim();
		String hangXe = txtHangXe.getText().trim();
		String loaiXeChon = (String) cboLoaiXe.getSelectedItem();
		String soKmText = txtSoKm.getText().trim();

		if (!sdt.matches("0\\d{9}")) {
			baoLoi("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0.", txtSoDienThoai);
			return;
		}
		if (hoTen.isEmpty()) {
			baoLoi("Vui lòng nhập họ tên khách hàng.", txtKhachHang);
			return;
		}
		if (bienSo.isEmpty()) {
			baoLoi("Vui lòng nhập biển số xe.", txtBienSo);
			return;
		}
		if (!bienSo.matches("\\d{2}[A-Z]-\\d{5}")) {
		    baoLoi("Biển số xe phải đúng định dạng (ví dụ: 51G-12345).", txtBienSo);
		    return;
		}
		if (hangXe.isEmpty()) {
			baoLoi("Vui lòng nhập hãng / dòng xe.", txtHangXe);
			return;
		}
		if (loaiXeChon == null || loaiXeChon.trim().isEmpty()) {
			baoLoi("Vui lòng chọn loại xe.", cboLoaiXe);
			return;
		}
		if (!soKmText.matches("\\d+(\\.\\d+)?")) {
			baoLoi("Số km đã đi phải là số không âm.", txtSoKm);
			return;
		}
		if (modelNoiThat.getRowCount() + modelNgoaiThat.getRowCount() == 0) {
			JOptionPane.showMessageDialog(this, "Vui lòng thêm ít nhất một hạng mục kiểm tra.", "Thông báo",
					JOptionPane.WARNING_MESSAGE);
			return;
		}

		if (tblNoiThat.isEditing()) {
			tblNoiThat.getCellEditor().stopCellEditing();
		}
		if (tblNgoaiThat.isEditing()) {
			tblNgoaiThat.getCellEditor().stopCellEditing();
		}

		double soKm = Double.parseDouble(soKmText);
		String maPhieu = txtMaPhieu.getText().trim();
		PhieuTiepNhan phieu = new PhieuTiepNhan(maPhieu, LocalDateTime.now(), txtYeuCau.getText().trim(), soKm,
				"Chờ phân công", new NhanVien(txtTiepNhanVien.getText().trim()), null, null,
				new Xe(bienSo), new KhachHang(), new ArrayList<>());
		phieu.setChiTietHangMuc(new ArrayList<>());
		themChiTietTuBang(phieu, modelNoiThat);
		themChiTietTuBang(phieu, modelNgoaiThat);

		try {
			if (ptn_bus.lapPhieu(phieu, sdt, hoTen, hangXe, loaiXeChon)) {
				JOptionPane.showMessageDialog(this, "Đã lập phiếu tiếp nhận " + maPhieu + ".", "Thông báo",
						JOptionPane.INFORMATION_MESSAGE);
				nhapLai();
			} else {
				JOptionPane.showMessageDialog(this, "Lập phiếu tiếp nhận thất bại.", "Lỗi",
						JOptionPane.ERROR_MESSAGE);
			}
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(this, e.getMessage(), "Không thể lập phiếu tiếp nhận",
					JOptionPane.ERROR_MESSAGE);
			e.printStackTrace();
		}
	}

	private void themChiTietTuBang(PhieuTiepNhan phieu, DefaultTableModel model) {
		for (int i = 0; i < model.getRowCount(); i++) {
			String maHangMuc = String.valueOf(model.getValueAt(i, 4));
			String tenHangMuc = String.valueOf(model.getValueAt(i, 1));
			String tinhTrang = String.valueOf(model.getValueAt(i, 2)).trim();
			phieu.getChiTietHangMuc().add(new ChiTietHangMuc(phieu,
					new HangMucKiemTra(maHangMuc, tenHangMuc, null), tinhTrang.isEmpty() ? null : tinhTrang));
		}
	}

	/** Xóa các ô nhập và sinh mã phiếu mới. 
	 * @throws SQLException */
	private void nhapLai() throws SQLException {
		txtSoDienThoai.setText("");
		txtKhachHang.setText("");
		txtBienSo.setText("");
		txtHangXe.setText("");
		txtSoKm.setText("");
		txtYeuCau.setText("");
		dsNoiThat.clear();
		dsNgoaiThat.clear();
		maHangMucDaChon.clear();
		tinhTrangTheoHangMuc.clear();
		modelNoiThat.setRowCount(0);
		modelNgoaiThat.setRowCount(0);
		refresh();
		txtSoDienThoai.requestFocusInWindow();
	}

	private void baoLoi(String msg, Component focus) {
		JOptionPane.showMessageDialog(this, msg, "Thông báo", JOptionPane.WARNING_MESSAGE);
		focus.requestFocusInWindow();
	}
}
