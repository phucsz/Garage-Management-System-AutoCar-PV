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
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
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

import business.PhanCongCongViecBUS;
import entity.NhanVien;
import entity.PhieuTiepNhan;

/**
 * Màn hình PHÂN CÔNG CÔNG VIỆC của Quản lý (JPanel) - nhúng vào CardLayout của TrangChuQuanLyGUI.
 *
 * Gồm:
 *  1. Thẻ "Tra cứu phiếu tiếp nhận": Mã phiếu / Biển số / Khách hàng, Ngày tiếp nhận, Trạng thái
 *     ("Chờ phân công" | "Đã phân công"); nút Tìm kiếm, Làm mới
 *  2. Thẻ "Danh sách phiếu tiếp nhận": Mã phiếu, Biển số xe, Khách hàng, Nội dung tiếp nhận, Trạng thái, Thao tác
 *  3. Popup "Phân công kỹ thuật viên" (HopThoaiPhanCong): chọn kỹ thuật viên phụ trách (tối đa 3 người mỗi trang)
 *
 * QUY TẮC:
 *  - Mỗi lần màn hình được mở (refresh()), chỉ hiện sẵn các phiếu "Chờ phân công". Nếu không có phiếu nào và
 *    quản lý không tra cứu "Đã phân công" thì bảng không có kết quả nào.
 *  - Phiếu "Chờ phân công": thao tác "Phân công" -> popup chọn kỹ thuật viên (có tìm theo họ tên / mã nhân viên,
 *    phân trang 3 người, nút "Xác nhận phân công").
 *  - Phiếu "Đã phân công": thao tác "Xem chi tiết" -> cùng popup nhưng chỉ xem: ô tìm kiếm, Tìm kiếm, Làm mới,
 *    Xác nhận phân công bị vô hiệu hóa; chỉ hiện đúng kỹ thuật viên đã được phân công.
 *
 * Ánh xạ CSDL (QuanLyGaraOto_v3): PhieuTiepNhan (trangThai, maNVKyThuatPhuTrach, ngayPhanCong), KhachHang, Xe,
 * NhanVien + TaiKhoan (maVaiTro = 'KYTHUATVIEN').
 *
 * Dữ liệu danh sách và phân công được xử lý qua BUS, DAO và CSDL.
 */
public class PhanCongCongViecGUI extends JPanel {
	private static final long serialVersionUID = 1L;

	// =====================================================================
	// ICON CỦA MÀN HÌNH NÀY - TỰ NHẬP ĐƯỜNG DẪN VÀO GIỮA CẶP DẤU "".
	// Ví dụ: "/images/icon_xacNhan.png" hoặc chỉ "icon_xacNhan.png" (tự hiểu là nằm trong /images/).
	// Để rỗng thì hiện khung viền nét đứt. (Các icon dùng chung như IMG_TIM_KIEM... nằm trong UITheme.)
	// =====================================================================
	private static final String ICON_XAC_NHAN = "/images/icon_check.png"; // TODO: icon dấu tích ở nút "Xác nhận phân công"
	private static final String ICON_DONG = "/images/icon_dong.png"; // TODO: icon dấu X ở nút "Đóng"

	// ====== Giá trị cột PhieuTiepNhan.trangThai trong CSDL ======
	public static final String TT_CHO_PHAN_CONG = "Chờ phân công";
	public static final String TT_DA_PHAN_CONG = "Đã phân công";

	private static final int SO_DONG_TRANG = 8;
	private static final int CAO_DONG = 66;
	private static final int CAO_HEADER = 40;
	private static final int PAD_TRAI = 16;
	private static final int COL_THAO_TAC = 5;
	private static final int SO_KY_THUAT_MOI_TRANG = 3;

	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);
	private static final Border O_BANG = new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(236, 240, 245)),
			new EmptyBorder(0, PAD_TRAI, 0, 8));
	private static final Color MAU_CHO = new Color(176, 112, 0);

	/** Một phiếu tiếp nhận trong danh sách, ánh xạ từ entity.PhieuTiepNhan. */
	private static class PhieuTiepNhanRow {
		final String maPTN, bienSo, hangXe, loaiXe, tenKhach, sdtKhach, noiDung, trangThai;
		// Kỹ thuật viên đã được phân công (null nếu chưa phân công)
		final String maNVKyThuat, tenNVKyThuat, trangThaiNVKyThuat;

		PhieuTiepNhanRow(String maPTN, String bienSo, String hangXe, String loaiXe, String tenKhach, String sdtKhach,
				String noiDung, String trangThai, String maNVKyThuat, String tenNVKyThuat,
				String trangThaiNVKyThuat) {
			this.maPTN = maPTN;
			this.bienSo = bienSo == null ? "" : bienSo;
			this.hangXe = hangXe == null ? "" : hangXe;
			this.loaiXe = loaiXe == null ? "" : loaiXe;
			this.tenKhach = tenKhach == null ? "" : tenKhach;
			this.sdtKhach = sdtKhach == null ? "" : sdtKhach;
			this.noiDung = noiDung == null ? "" : noiDung;
			this.trangThai = trangThai;
			this.maNVKyThuat = maNVKyThuat;
			this.tenNVKyThuat = tenNVKyThuat;
			this.trangThaiNVKyThuat = trangThaiNVKyThuat;
		}

		boolean daPhanCong() {
			return TT_DA_PHAN_CONG.equals(trangThai);
		}
	}

	/** Một kỹ thuật viên có thể được phân công. */
	private static class KyThuatVienRow {
		final String maNV, hoTen, trangThai;

		KyThuatVienRow(String maNV, String hoTen, String trangThai) {
			this.maNV = maNV;
			this.hoTen = hoTen;
			this.trangThai = trangThai == null ? "" : trangThai;
		}

		String nhan() {
			return hoTen + " • " + maNV;
		}
	}

	private final Runnable quayVeTrangChu;
	private final PhanCongCongViecBUS phanCongBUS = new PhanCongCongViecBUS();
	private final List<PhieuTiepNhanRow> dsPhieu = new ArrayList<>();
	private int trang = 1;

	// ---- Tra cứu ----
	private Input txtTuKhoa;
	private NgayChonField dtNgay;
	private JComboBox<String> cboTrangThai;

	// ---- Danh sách ----
	private CardPanel cardDanhSach;
	private BangCoThongBao tblPhieu;
	private DefaultTableModel model;
	private JScrollPane spBang;
	private JLabel lblHienThi, lblSoTrang;
	private JButton btnTruoc, btnSau;

	/**
	 * @param quayVeTrangChu hành động của nút "Trang chủ quản lý"
	 */
	public PhanCongCongViecGUI(Runnable quayVeTrangChu) {
		this.quayVeTrangChu = quayVeTrangChu;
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
	 * Gọi mỗi khi chuyển sang màn hình này (và nút "Làm mới"): xóa bộ lọc, đặt trạng thái "Chờ phân công" và chỉ
	 * hiển thị các phiếu đang chờ phân công.
	 */
	public void refresh() {
		txtTuKhoa.setText("");
		dtNgay.setNgay(null);
		cboTrangThai.setSelectedIndex(0); // "Chờ phân công"
		taiLaiDanhSach();
	}

	// =====================================================================
	// TRUY CẬP DỮ LIỆU QUA BUS
	// =====================================================================

	/**
	 * Tìm các phiếu tiếp nhận theo bộ lọc.
	 * Điều kiện gợi ý:
	 *   PhieuTiepNhan.trangThai = trangThai   (N'Chờ phân công' hoặc N'Đã phân công')
	 *   AND (tuKhoa rỗng OR maPTN LIKE %tuKhoa% OR bienSoXe LIKE %tuKhoa% OR hoTenKH LIKE %tuKhoa% OR sdt LIKE ...)
	 *   AND (ngay = null OR CAST(ngayTiepNhan AS DATE) = ngay)
	 * JOIN KhachHang (maKH) -> hoTenKH, sdt; JOIN Xe (bienSoXe) -> hangXe, loaiXe;
	 * LEFT JOIN NhanVien (maNVKyThuatPhuTrach) -> maNV, hoTenNV, trangThai (chỉ có với phiếu đã phân công).
	 * @param ngay ngày tiếp nhận cần lọc, null = mọi ngày
	 */
	private List<PhieuTiepNhanRow> timPhieuTiepNhan(String tuKhoa, LocalDate ngay, String trangThai)
			throws SQLException {
		List<PhieuTiepNhanRow> ds = new ArrayList<>();
		for (PhieuTiepNhan ptn : phanCongBUS.timPhieuTiepNhan(tuKhoa, ngay, trangThai)) {
			NhanVien kyThuatVien = ptn.getKyThuatVienPhuTrach();
			ds.add(new PhieuTiepNhanRow(
					ptn.getMaPTN(),
					ptn.getXe() == null ? "" : ptn.getXe().getBienSoXe(),
					ptn.getXe() == null ? "" : ptn.getXe().getHangXe(),
					ptn.getXe() == null ? "" : ptn.getXe().getLoaiXe(),
					ptn.getKhachHang() == null ? "" : ptn.getKhachHang().getHoTenKH(),
					ptn.getKhachHang() == null ? "" : ptn.getKhachHang().getSdt(),
					ptn.getYeuCauKhachHang(), ptn.getTrangThai(),
					kyThuatVien == null ? null : kyThuatVien.getMaNV(),
					kyThuatVien == null ? null : kyThuatVien.getHoTenNV(),
					kyThuatVien == null ? null : kyThuatVien.getTrangThai()));
		}
		return ds;
	}

	/**
	 * Lấy các kỹ thuật viên có thể phân công (tìm theo họ tên hoặc mã nhân viên).
	 * Gợi ý: NhanVien JOIN TaiKhoan (tenDangNhap = maNV) WHERE maVaiTro = 'KYTHUATVIEN'
	 *        AND NhanVien.trangThai = N'Đang làm việc'
	 *        AND (tuKhoa rỗng OR hoTenNV LIKE %tuKhoa% OR maNV LIKE %tuKhoa%) ORDER BY hoTenNV.
	 */
	private List<KyThuatVienRow> layDanhSachKyThuatVien(String tuKhoa) throws SQLException {
		List<KyThuatVienRow> ds = new ArrayList<>();
		for (NhanVien nv : phanCongBUS.layDanhSachKyThuatVien(tuKhoa)) {
			ds.add(new KyThuatVienRow(nv.getMaNV(), nv.getHoTenNV(), nv.getTrangThai()));
		}
		return ds;
	}

	/**
	 * Phân công kỹ thuật viên cho phiếu tiếp nhận:
	 *   UPDATE PhieuTiepNhan SET maNVKyThuatPhuTrach = ?, ngayPhanCong = GETDATE(), trangThai = N'Đã phân công'
	 *   WHERE maPTN = ? AND trangThai = N'Chờ phân công'
	 * Nên kiểm tra số dòng bị ảnh hưởng = 1 (tránh hai quản lý phân công cùng lúc cho một phiếu).
	 * @return true nếu phân công thành công
	 */
	private boolean phanCongKyThuatVien(String maPTN, String maNVKyThuat) throws SQLException {
		return phanCongBUS.phanCongKyThuatVien(maPTN, maNVKyThuat);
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
		JLabel lblTitle = new JLabel("Phân công công việc");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		JLabel lblSub = new JLabel("Phân công kỹ thuật viên phụ trách các phiếu tiếp nhận đang chờ xử lý.");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);
		header.add(tieuDe, BorderLayout.WEST);

		ActionButton btnTrangChu = new ActionButton("Trang chủ quản lý", ActionButton.KIEU_VIEN_XANH, IMG_QUAY_LAI);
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
	// THẺ 1: TRA CỨU PHIẾU TIẾP NHẬN
	// =====================================================================
	private CardPanel taoTheTraCuu() {
		CardPanel the = new CardPanel("Tra cứu phiếu tiếp nhận", "");
		the.getBody().setBorder(new EmptyBorder(16, 20, 20, 20));

		txtTuKhoa = new Input("Nhập thông tin tìm kiếm", false);
		dtNgay = new NgayChonField();
		cboTrangThai = createComboBox(TT_CHO_PHAN_CONG, TT_DA_PHAN_CONG); // mặc định: Chờ phân công

		ActionButton btnTim = new ActionButton("Tìm kiếm", ActionButton.KIEU_CHINH, IMG_TIM_KIEM);
		ActionButton btnLamMoi = new ActionButton("Làm mới", ActionButton.KIEU_VIEN_XANH, IMG_DAT_LAI);
		btnTim.addActionListener(e -> taiLaiDanhSach());
		btnLamMoi.addActionListener(e -> refresh());
		txtTuKhoa.addActionListener(e -> taiLaiDanhSach());

		JPanel hang = new JPanel(new GridBagLayout());
		hang.setOpaque(false);
		themCot(hang, labeled("Mã phiếu / Biển số / Khách hàng", txtTuKhoa), 0, 1.7, 16);
		themCot(hang, labeled("Ngày tiếp nhận", dtNgay), 1, 1.0, 16);
		themCot(hang, labeled("Trạng thái", cboTrangThai), 2, 1.0, 16);
		themCot(hang, labeledFixed(" ", btnTim), 3, 0, 16);
		themCot(hang, labeledFixed(" ", btnLamMoi), 4, 0, 0);

		the.getBody().add(hang, BorderLayout.CENTER);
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
	// THẺ 2: DANH SÁCH PHIẾU TIẾP NHẬN
	// =====================================================================
	private CardPanel taoTheDanhSach() {
		cardDanhSach = new CardPanel("Danh sách phiếu tiếp nhận", "");
		cardDanhSach.getBody().setBorder(new EmptyBorder(0, 0, 0, 0));

		model = new DefaultTableModel(new String[] { "Mã phiếu", "Biển số xe", "Khách hàng", "Nội dung tiếp nhận",
				"Trạng thái", "Thao tác" }, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		tblPhieu = new BangCoThongBao(model);
		tuyChinhBang(tblPhieu, new int[] { 170, 200, 220, 300, 150, 150 },
				new TableCellRenderer[] { new CellRenderer(true), new HaiDongRenderer(true),
						new HaiDongRenderer(false), new CellRenderer(false), new TrangThaiRenderer(),
						new ThaoTacRenderer() });

		tblPhieu.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				PhieuTiepNhanRow p = phieuTaiDiem(e);
				if (p != null) {
					new HopThoaiPhanCong(p, p.daPhanCong()).setVisible(true);
				}
			}
		});
		tblPhieu.addMouseMotionListener(new MouseMotionAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				tblPhieu.setCursor(Cursor.getPredefinedCursor(
						phieuTaiDiem(e) != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			}
		});

		spBang = new JScrollPane(tblPhieu);
		spBang.setBorder(null);
		spBang.getViewport().setBackground(Color.WHITE);

		cardDanhSach.getBody().add(spBang, BorderLayout.CENTER);
		cardDanhSach.getBody().add(taoChanThe(), BorderLayout.SOUTH);
		return cardDanhSach;
	}

	/** Trả về phiếu nếu điểm click nằm trên chữ trong cột "Thao tác" (Phân công / Xem chi tiết), ngược lại null. */
	private PhieuTiepNhanRow phieuTaiDiem(MouseEvent e) {
		int row = tblPhieu.rowAtPoint(e.getPoint());
		int col = tblPhieu.columnAtPoint(e.getPoint());
		if (row < 0 || col != COL_THAO_TAC) {
			return null;
		}
		PhieuTiepNhanRow p = (PhieuTiepNhanRow) model.getValueAt(row, COL_THAO_TAC);
		FontMetrics fm = tblPhieu.getFontMetrics(FONT_BOLD);
		Rectangle rc = tblPhieu.getCellRect(row, col, false);
		int x = e.getX() - rc.x - PAD_TRAI;
		return (x >= 0 && x <= fm.stringWidth(nhanThaoTac(p))) ? p : null;
	}

	private static String nhanThaoTac(PhieuTiepNhanRow p) {
		return p.daPhanCong() ? "Xem chi tiết" : "Phân công  →";
	}

	private JPanel taoChanThe() {
		JPanel p = new JPanel(new BorderLayout());
		p.setOpaque(false);
		p.setBorder(new EmptyBorder(14, 20, 14, 20));

		lblHienThi = new JLabel();
		lblHienThi.setFont(FONT_SMALL);
		lblHienThi.setForeground(TEXT_MUTED);
		p.add(lblHienThi, BorderLayout.WEST);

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
	private void taiLaiDanhSach() {
		String trangThai = (String) cboTrangThai.getSelectedItem();
		List<PhieuTiepNhanRow> ds = new ArrayList<>();
		String loiTaiDuLieu = null;
		try {
			ds = timPhieuTiepNhan(txtTuKhoa.getText().trim(), dtNgay.getNgay(), trangThai);
		} catch (SQLException e) {
			loiTaiDuLieu = e.getMessage() == null ? e.toString() : e.getMessage();
			e.printStackTrace();
		}
		dsPhieu.clear();
		if (ds != null) {
			dsPhieu.addAll(ds);
		}
		boolean cho = TT_CHO_PHAN_CONG.equals(trangThai);
		tblPhieu.setThongBaoTrong(loiTaiDuLieu != null ? "Không thể tải danh sách phiếu tiếp nhận."
				: cho ? "Hiện không có phiếu tiếp nhận nào đang chờ phân công."
						: "Không tìm thấy phiếu tiếp nhận đã phân công phù hợp với điều kiện tra cứu.");
		cardDanhSach.setNote(loiTaiDuLieu != null ? "Lỗi tải dữ liệu"
				: dsPhieu.size() + (cho ? " phiếu đang chờ" : " phiếu đã phân công"));
		trang = 1;
		hienThiTrang();
		if (loiTaiDuLieu != null) {
			JOptionPane.showMessageDialog(this, "Không thể tải danh sách phiếu tiếp nhận: " + loiTaiDuLieu,
					"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
		}
	}

	private int tongSoTrang() {
		return Math.max(1, (dsPhieu.size() + SO_DONG_TRANG - 1) / SO_DONG_TRANG);
	}

	private void chuyenTrang(int trangMoi) {
		if (trangMoi < 1 || trangMoi > tongSoTrang()) {
			return;
		}
		trang = trangMoi;
		hienThiTrang();
	}

	private void hienThiTrang() {
		int tong = dsPhieu.size();
		trang = Math.min(Math.max(1, trang), tongSoTrang());
		int tu = (trang - 1) * SO_DONG_TRANG;
		int den = Math.min(tong, tu + SO_DONG_TRANG);

		model.setRowCount(0);
		for (int i = tu; i < den; i++) {
			PhieuTiepNhanRow p = dsPhieu.get(i);
			model.addRow(new Object[] { p.maPTN, p, p, p.noiDung, p.trangThai, p });
		}

		lblHienThi.setText("Hiển thị " + (den - tu) + " / " + tong + " phiếu tiếp nhận");
		lblSoTrang.setText(String.valueOf(trang));
		btnTruoc.setEnabled(trang > 1);
		btnSau.setEnabled(trang < tongSoTrang());

		int n = Math.max(2, den - tu); // tối thiểu 2 dòng để chừa chỗ cho dòng thông báo
		spBang.setPreferredSize(new Dimension(100, CAO_HEADER + n * CAO_DONG));
		cardDanhSach.revalidate();
		cardDanhSach.repaint();
	}

	// =====================================================================
	// POPUP: PHÂN CÔNG KỸ THUẬT VIÊN
	// =====================================================================
	private class HopThoaiPhanCong extends JDialog {
		private static final long serialVersionUID = 1L;

		private final PhieuTiepNhanRow phieu;
		private final boolean chiXem;
		private final List<KyThuatVienRow> dsKyThuat = new ArrayList<>();
		private KyThuatVienRow daChon;
		private int trangKT = 1;

		private Input txtTimKT;
		private JPanel khuDanhSach;
		private JLabel lblSoTrangKT, lblDaChon, btnTruocKT, btnSauKT;
		private JPanel hangPhanTrangKT;
		private NutDialog btnTim, btnLamMoi, btnXacNhan, btnDong;

		HopThoaiPhanCong(PhieuTiepNhanRow phieu, boolean chiXem) {
			super(SwingUtilities.getWindowAncestor(PhanCongCongViecGUI.this), "Phân công kỹ thuật viên",
					Dialog.ModalityType.APPLICATION_MODAL);
			this.phieu = phieu;
			this.chiXem = chiXem;

			JPanel root = new JPanel(new BorderLayout());
			root.setBackground(Color.WHITE);
			root.setPreferredSize(new Dimension(900, 590));
			root.add(taoDauHop(), BorderLayout.NORTH);

			JPanel than = new JPanel(new BorderLayout(28, 0));
			than.setOpaque(false);
			than.setBorder(new EmptyBorder(22, 22, 18, 22));
			than.add(taoCotThongTin(), BorderLayout.WEST);
			than.add(taoCotChonKyThuat(), BorderLayout.CENTER);
			root.add(than, BorderLayout.CENTER);

			setContentPane(root);
			pack();
			setResizable(false);
			setLocationRelativeTo(getOwner());

			if (chiXem) {
				// Chỉ xem: hiện đúng kỹ thuật viên đã được phân công, vô hiệu hóa các nút chức năng
				if (phieu.maNVKyThuat != null) {
					daChon = new KyThuatVienRow(phieu.maNVKyThuat,
							phieu.tenNVKyThuat == null ? "" : phieu.tenNVKyThuat, phieu.trangThaiNVKyThuat);
					dsKyThuat.add(daChon);
				}
				txtTimKT.setEnabled(false);
				txtTimKT.setEditable(false);
				txtTimKT.setBackground(READONLY_BG);
				btnTim.setEnabled(false);
				btnLamMoi.setEnabled(false);
				btnXacNhan.setEnabled(false);
				btnTruocKT.setVisible(false);
				btnSauKT.setVisible(false);
				hangPhanTrangKT.setVisible(false);
			} else {
				napKyThuat(""); // tải danh sách kỹ thuật viên ban đầu
			}
			veDanhSach();
		}

		// ---------- Đầu hộp thoại ----------
		private JPanel taoDauHop() {
			JPanel band = new JPanel(new BorderLayout());
			band.setBackground(PRIMARY_LIGHT);
			band.setBorder(new EmptyBorder(15, 22, 15, 22));
			JLabel t = new JLabel("Phân công kỹ thuật viên");
			t.setFont(FONT_SECTION);
			t.setForeground(PRIMARY);
			JLabel n = new JLabel("Thông tin phiếu đang chọn");
			n.setFont(FONT_SMALL);
			n.setForeground(TEXT_MUTED);
			band.add(t, BorderLayout.WEST);
			band.add(n, BorderLayout.EAST);
			return band;
		}

		// ---------- Cột trái: thông tin phiếu ----------
		private JPanel taoCotThongTin() {
			JPanel p = new JPanel();
			p.setOpaque(false);
			p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
			p.setPreferredSize(new Dimension(230, 100));

			JLabel ma = new JLabel(phieu.maPTN);
			ma.setFont(FONT_SECTION.deriveFont(18f));
			ma.setForeground(PRIMARY);
			ma.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(ma);
			themThongTin(p, "Khách hàng", phieu.tenKhach);
			themThongTin(p, "Biển số", phieu.bienSo);
			themThongTin(p, "Hãng xe", phieu.hangXe);
			themThongTin(p, "Nội dung tiếp nhận", phieu.noiDung);
			p.add(Box.createVerticalGlue());
			return p;
		}

		private void themThongTin(JPanel p, String nhan, String giaTri) {
			JLabel l = new JLabel(nhan);
			l.setFont(FONT_LABEL);
			l.setForeground(TEXT_MUTED);
			l.setBorder(new EmptyBorder(14, 0, 4, 0));
			l.setAlignmentX(Component.LEFT_ALIGNMENT);
			String s = giaTri == null ? "" : giaTri.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
			JLabel v = new JLabel("<html><body style='width:200px'>" + s + "</body></html>");
			v.setFont(new Font(FONT_NAME, Font.BOLD, 14));
			v.setForeground(TEXT_DARK);
			v.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(l);
			p.add(v);
		}

		// ---------- Cột phải: chọn kỹ thuật viên ----------
		private JPanel taoCotChonKyThuat() {
			JPanel p = new JPanel();
			p.setOpaque(false);
			p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

			JLabel tieuDe = new JLabel("Chọn kỹ thuật viên phụ trách *");
			tieuDe.setFont(FONT_SECTION);
			tieuDe.setForeground(TITLE);
			tieuDe.setBorder(new EmptyBorder(0, 0, 18, 0));
			tieuDe.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(tieuDe);

			// --- Hàng tìm kiếm ---
			txtTimKT = new Input("Nhập họ tên/mã nhân viên", false);
			btnTim = new NutDialog("Tìm kiếm", NutDialog.CHINH, IMG_TIM_KIEM);
			btnLamMoi = new NutDialog("Làm mới", NutDialog.VIEN_XANH, IMG_DAT_LAI);
			btnTim.addActionListener(e -> napKyThuat(txtTimKT.getText().trim()));
			txtTimKT.addActionListener(e -> napKyThuat(txtTimKT.getText().trim()));
			btnLamMoi.addActionListener(e -> {
				txtTimKT.setText("");
				napKyThuat("");
			});
			btnTim.setMinimumSize(btnTim.getPreferredSize());
			btnLamMoi.setMinimumSize(btnLamMoi.getPreferredSize());

			JPanel nhomNutTim = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
			nhomNutTim.setOpaque(false);
			nhomNutTim.add(btnTim);
			nhomNutTim.add(btnLamMoi);

			JPanel hangTim = new JPanel(new GridBagLayout());
			hangTim.setOpaque(false);
			hangTim.setAlignmentX(Component.LEFT_ALIGNMENT);
			GridBagConstraints gbcTim = new GridBagConstraints();
			gbcTim.gridx = 0;
			gbcTim.gridy = 0;
			gbcTim.weightx = 1;
			gbcTim.fill = GridBagConstraints.HORIZONTAL;
			gbcTim.anchor = GridBagConstraints.WEST;
			hangTim.add(labeled("Họ tên/Mã nhân viên phụ trách", txtTimKT), gbcTim);
			gbcTim.gridx = 1;
			gbcTim.weightx = 0;
			gbcTim.fill = GridBagConstraints.NONE;
			gbcTim.anchor = GridBagConstraints.SOUTHWEST;
			gbcTim.insets = new Insets(0, 14, 0, 0);
			hangTim.add(nhomNutTim, gbcTim);
			p.add(hangTim);
			p.add(Box.createVerticalStrut(18));

			// --- Danh sách tối đa 3 kỹ thuật viên / trang ---
			khuDanhSach = new JPanel();
			khuDanhSach.setOpaque(false);
			khuDanhSach.setLayout(new BoxLayout(khuDanhSach, BoxLayout.Y_AXIS));
			Dimension dd = new Dimension(100, SO_KY_THUAT_MOI_TRANG * 55 + (SO_KY_THUAT_MOI_TRANG - 1) * 12);
			khuDanhSach.setPreferredSize(dd);
			khuDanhSach.setMinimumSize(dd);
			khuDanhSach.setMaximumSize(new Dimension(Integer.MAX_VALUE, dd.height));
			khuDanhSach.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(khuDanhSach);
			p.add(Box.createVerticalStrut(14));

			// --- Phân trang ---
			JPanel pt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
			pt.setOpaque(false);
			pt.setAlignmentX(Component.LEFT_ALIGNMENT);
			btnTruocKT = mui("‹", () -> chuyenTrangKT(trangKT - 1));
			btnSauKT = mui("›", () -> chuyenTrangKT(trangKT + 1));
			RoundedPanel chip = new RoundedPanel(8, PRIMARY);
			chip.setLayout(new GridBagLayout());
			chip.setPreferredSize(new Dimension(34, 34));
			lblSoTrangKT = new JLabel("1");
			lblSoTrangKT.setFont(FONT_BOLD);
			lblSoTrangKT.setForeground(Color.WHITE);
			chip.add(lblSoTrangKT);
			pt.add(btnTruocKT);
			pt.add(chip);
			pt.add(btnSauKT);
			hangPhanTrangKT = pt; // để ẩn cả hàng phân trang ở chế độ chỉ xem
			p.add(pt);
			p.add(Box.createVerticalStrut(18));

			// --- Đã chọn ---
			lblDaChon = new JLabel(" ");
			lblDaChon.setFont(FONT_LABEL);
			lblDaChon.setForeground(TEXT_MUTED);
			lblDaChon.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(lblDaChon);
			p.add(Box.createVerticalStrut(12));

			// --- Nút chức năng ---
			btnXacNhan = new NutDialog("Xác nhận phân công", NutDialog.CHINH, ICON_XAC_NHAN);
			btnDong = new NutDialog("Đóng", NutDialog.VIEN_XAM, ICON_DONG);
			btnXacNhan.addActionListener(e -> xacNhan());
			btnDong.addActionListener(e -> dispose());
			JPanel hangNut = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
			hangNut.setOpaque(false);
			hangNut.setAlignmentX(Component.LEFT_ALIGNMENT);
			hangNut.add(btnXacNhan);
			hangNut.add(btnDong);
			p.add(hangNut);
			p.add(Box.createVerticalStrut(18));

			// --- Gợi ý ---
			JLabel goiY = new JLabel(chiXem ? "Phiếu tiếp nhận này đã được phân công cho kỹ thuật viên ở trên."
					: "Kiểm tra thông tin và chọn kỹ thuật viên trước khi xác nhận.");
			goiY.setFont(FONT_LABEL);
			goiY.setForeground(OK_FG);
			goiY.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(goiY);
			p.add(Box.createVerticalGlue());
			return p;
		}

		/** Nhãn mũi tên ‹ › bấm được. */
		private JLabel mui(String text, Runnable hanhDong) {
			JLabel l = new JLabel(text, SwingConstants.CENTER);
			l.setFont(FONT_SECTION);
			l.setForeground(TEXT_MUTED);
			l.setPreferredSize(new Dimension(20, 30));
			l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			l.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					if (l.isEnabled()) {
						hanhDong.run();
					}
				}
			});
			return l;
		}

		// ---------- Dữ liệu & hiển thị ----------
		private void napKyThuat(String tuKhoa) {
			dsKyThuat.clear();
			try {
				List<KyThuatVienRow> ds = layDanhSachKyThuatVien(tuKhoa);
				if (ds != null) {
					dsKyThuat.addAll(ds);
				}
			} catch (SQLException e) {
				e.printStackTrace();
				String thongBao = e.getMessage() == null ? e.toString() : e.getMessage();
				JOptionPane.showMessageDialog(this, "Không thể tải danh sách kỹ thuật viên: " + thongBao,
						"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
			}
			trangKT = 1;
			veDanhSach();
		}

		private int tongTrangKT() {
			return Math.max(1, (dsKyThuat.size() + SO_KY_THUAT_MOI_TRANG - 1) / SO_KY_THUAT_MOI_TRANG);
		}

		private void chuyenTrangKT(int trangMoi) {
			if (trangMoi < 1 || trangMoi > tongTrangKT()) {
				return;
			}
			trangKT = trangMoi;
			veDanhSach();
		}

		/** Vẽ tối đa 3 kỹ thuật viên của trang hiện tại, cập nhật phân trang và dòng "Đã chọn". */
		private void veDanhSach() {
			trangKT = Math.min(Math.max(1, trangKT), tongTrangKT());
			int tu = (trangKT - 1) * SO_KY_THUAT_MOI_TRANG;
			int den = Math.min(dsKyThuat.size(), tu + SO_KY_THUAT_MOI_TRANG);

			khuDanhSach.removeAll();
			if (dsKyThuat.isEmpty()) {
				JLabel trong = new JLabel("Không tìm thấy kỹ thuật viên phù hợp.", SwingConstants.CENTER);
				trong.setFont(FONT_BODY);
				trong.setForeground(TEXT_MUTED);
				trong.setAlignmentX(Component.LEFT_ALIGNMENT);
				trong.setBorder(new EmptyBorder(60, 0, 0, 0));
				khuDanhSach.add(trong);
			}
			for (int i = tu; i < den; i++) {
				KyThuatVienRow kt = dsKyThuat.get(i);
				boolean chon = daChon != null && daChon.maNV.equals(kt.maNV);
				khuDanhSach.add(new TheKyThuatVien(kt, chon, !chiXem, () -> {
					daChon = kt;
					veDanhSach();
				}));
				if (i < den - 1) {
					khuDanhSach.add(Box.createVerticalStrut(12));
				}
			}
			khuDanhSach.revalidate();
			khuDanhSach.repaint();

			lblSoTrangKT.setText(String.valueOf(trangKT));
			btnTruocKT.setEnabled(trangKT > 1);
			btnSauKT.setEnabled(trangKT < tongTrangKT());
			btnTruocKT.setForeground(trangKT > 1 ? TEXT_DARK : new Color(190, 195, 205));
			btnSauKT.setForeground(trangKT < tongTrangKT() ? TEXT_DARK : new Color(190, 195, 205));

			lblDaChon.setText(daChon == null ? "Chưa chọn kỹ thuật viên"
					: "<html><span style='color:#6E7887'>Đã chọn:</span>&nbsp;&nbsp;<b style='color:#1565C0'>"
							+ daChon.nhan().replace("&", "&amp;").replace("<", "&lt;") + "</b></html>");
		}

		private void xacNhan() {
			if (daChon == null) {
				JOptionPane.showMessageDialog(this, "Vui lòng chọn kỹ thuật viên phụ trách!", "Thông báo",
						JOptionPane.WARNING_MESSAGE);
				return;
			}
			int c = JOptionPane.showConfirmDialog(this,
					"Phân công kỹ thuật viên " + daChon.nhan() + " phụ trách phiếu " + phieu.maPTN + "?",
					"Xác nhận phân công", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
			if (c != JOptionPane.YES_OPTION) {
				return;
			}
			try {
				if (phanCongKyThuatVien(phieu.maPTN, daChon.maNV)) {
					JOptionPane.showMessageDialog(this, "Đã phân công " + daChon.hoTen
							+ " phụ trách phiếu " + phieu.maPTN + ".", "Thông báo",
							JOptionPane.INFORMATION_MESSAGE);
					dispose();
					taiLaiDanhSach();
				} else {
					JOptionPane.showMessageDialog(this,
							"Phân công thất bại! Phiếu có thể đã được phân công trước đó hoặc kỹ thuật viên không còn đủ điều kiện. Hãy làm mới danh sách.",
							"Lỗi", JOptionPane.ERROR_MESSAGE);
				}
			} catch (SQLException e) {
				e.printStackTrace();
				String thongBao = e.getMessage() == null ? e.toString() : e.getMessage();
				JOptionPane.showMessageDialog(this, "Không thể phân công kỹ thuật viên: " + thongBao,
						"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
			}
		}
	}

	/** Thẻ một kỹ thuật viên có nút chọn (radio) bên trái và trạng thái làm việc bên phải. */
	private static class TheKyThuatVien extends JPanel {
		private static final long serialVersionUID = 1L;
		private final boolean chon;

		TheKyThuatVien(KyThuatVienRow kt, boolean chon, boolean choPhepChon, Runnable khiChon) {
			this.chon = chon;
			setOpaque(false);
			setLayout(new BorderLayout(14, 0));
			setBorder(new EmptyBorder(0, 18, 0, 18));
			setPreferredSize(new Dimension(100, 55));
			setMinimumSize(new Dimension(100, 55));
			setMaximumSize(new Dimension(Integer.MAX_VALUE, 55));
			setAlignmentX(Component.LEFT_ALIGNMENT);

			JComponent radio = new JComponent() {
				private static final long serialVersionUID = 1L;

				@Override
				protected void paintComponent(Graphics g) {
					Graphics2D g2 = (Graphics2D) g.create();
					g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
					int d = 16;
					int x = (getWidth() - d) / 2;
					int y = (getHeight() - d) / 2;
					if (chon) {
						g2.setColor(PRIMARY);
						g2.fillOval(x, y, d, d);
					} else {
						g2.setColor(Color.WHITE);
						g2.fillOval(x, y, d, d);
						g2.setColor(PRIMARY);
						g2.setStroke(new BasicStroke(1.6f));
						g2.drawOval(x, y, d - 1, d - 1);
					}
					g2.dispose();
				}
			};
			radio.setPreferredSize(new Dimension(22, 22));

			JLabel ten = new JLabel(kt.nhan());
			ten.setFont(new Font(FONT_NAME, Font.BOLD, 14));
			ten.setForeground(TEXT_DARK);
			JLabel tt = new JLabel(kt.trangThai);
			tt.setFont(FONT_LABEL);
			tt.setForeground("Đang làm việc".equalsIgnoreCase(kt.trangThai) ? OK_FG : TEXT_MUTED);

			add(radio, BorderLayout.WEST);
			add(ten, BorderLayout.CENTER);
			add(tt, BorderLayout.EAST);

			if (choPhepChon) {
				setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				addMouseListener(new MouseAdapter() {
					@Override
					public void mouseClicked(MouseEvent e) {
						khiChon.run();
					}
				});
			}
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(chon ? new Color(247, 250, 255) : Color.WHITE);
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
			g2.setColor(chon ? new Color(160, 195, 240) : new Color(226, 230, 236));
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/**
	 * Nút của popup, tự vẽ cả chữ và icon để hỗ trợ trạng thái vô hiệu hóa (xám).
	 * CHINH: nền xanh, chữ trắng; VIEN_XANH: nền trắng, chữ xanh; VIEN_XAM: nền xám nhạt, chữ xám đậm.
	 */
	private static class NutDialog extends JButton {
		private static final long serialVersionUID = 1L;
		static final int CHINH = 0;
		static final int VIEN_XANH = 1;
		static final int VIEN_XAM = 2;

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
		public void setEnabled(boolean b) {
			super.setEnabled(b);
			setCursor(Cursor.getPredefinedCursor(b ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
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
			if (!isEnabled()) {
				nen = new Color(232, 235, 240);
				vien = new Color(212, 217, 225);
				chu = new Color(150, 157, 168);
			} else if (kieu == CHINH) {
				nen = hover ? PRIMARY_DARK : PRIMARY;
				vien = nen;
				chu = Color.WHITE;
			} else if (kieu == VIEN_XANH) {
				nen = hover ? new Color(238, 244, 252) : Color.WHITE;
				vien = new Color(175, 185, 200);
				chu = PRIMARY;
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

	/** Ô hai dòng. bienSo = true: biển số / hãng · loại xe; false: tên khách hàng / số điện thoại. */
	private static class HaiDongRenderer implements TableCellRenderer {
		private final boolean bienSo;
		private final JPanel panel = new JPanel();
		private final JLabel lblTren = new JLabel();
		private final JLabel lblDuoi = new JLabel();

		HaiDongRenderer(boolean bienSo) {
			this.bienSo = bienSo;
			panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
			panel.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(236, 240, 245)),
					new EmptyBorder(8, PAD_TRAI, 8, 8)));
			lblTren.setFont(FONT_BODY);
			lblTren.setForeground(TEXT_DARK);
			lblDuoi.setFont(FONT_SMALL);
			lblDuoi.setForeground(TEXT_MUTED);
			panel.add(Box.createVerticalGlue());
			panel.add(lblTren);
			panel.add(lblDuoi);
			panel.add(Box.createVerticalGlue());
		}

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			PhieuTiepNhanRow p = (PhieuTiepNhanRow) v;
			panel.setBackground(mauNen(sel, r));
			if (bienSo) {
				lblTren.setText(p.bienSo);
				lblDuoi.setText(p.hangXe + (p.loaiXe.isEmpty() ? "" : " · " + p.loaiXe));
			} else {
				lblTren.setText(p.tenKhach);
				lblDuoi.setText(p.sdtKhach);
			}
			return panel;
		}
	}

	/** Trạng thái hiển thị bằng chữ màu: Chờ phân công (vàng nâu), Đã phân công (xanh lá). */
	private static class TrangThaiRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			super.getTableCellRendererComponent(t, v, false, false, r, c);
			setOpaque(true);
			setBackground(mauNen(sel, r));
			setForeground(TT_DA_PHAN_CONG.equals(String.valueOf(v)) ? OK_FG : MAU_CHO);
			setFont(FONT_LABEL);
			setBorder(O_BANG);
			return this;
		}
	}

	/** Cột "Thao tác": "Phân công →" (phiếu chờ phân công) hoặc "Xem chi tiết" (phiếu đã phân công). */
	private static class ThaoTacRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			super.getTableCellRendererComponent(t, nhanThaoTac((PhieuTiepNhanRow) v), false, false, r, c);
			setOpaque(true);
			setBackground(mauNen(sel, r));
			setForeground(PRIMARY);
			setFont(FONT_BOLD);
			setBorder(O_BANG);
			return this;
		}
	}

	// =====================================================================
	// Ô CHỌN NGÀY DẠNG DROPDOWN (bấm vào hiện lịch tháng; có thể xóa ngày để tra cứu mọi ngày)
	// =====================================================================
	private static class NgayChonField extends Input {
		private static final long serialVersionUID = 1L;
		private LocalDate ngay;

		NgayChonField() {
			super("Tất cả ngày", false);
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

		/** @return ngày đã chọn, hoặc null nếu chưa chọn (tra cứu mọi ngày). */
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
