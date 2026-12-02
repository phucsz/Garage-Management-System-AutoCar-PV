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
import java.time.LocalDate;
import java.time.LocalDateTime;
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

/**
 * Màn hình DUYỆT YÊU CẦU XUẤT KHO của Quản lý (JPanel) - nhúng vào CardLayout của TrangChuQuanLyGUI.
 *
 * Gồm:
 *  1. Thẻ "Tra cứu phiếu yêu cầu xuất kho": Mã yêu cầu / Phiếu sửa chữa, Kỹ thuật viên yêu cầu, Trạng thái
 *     ("Chờ duyệt" | "Đã duyệt"), Ngày yêu cầu (mặc định để trống = "Tất cả ngày"); nút Tìm kiếm, Làm mới
 *  2. Thẻ "Danh sách phiếu xuất kho": Mã phiếu yêu cầu, Phiếu sửa chữa / Xe, Kỹ thuật viên, Ngày yêu cầu,
 *     Trạng thái, Thao tác
 *  3. Popup "Chi tiết yêu cầu xuất kho" (HopThoaiChiTiet): đối chiếu số lượng yêu cầu với số lượng tồn của lô
 *
 * QUY TẮC:
 *  - Mỗi lần màn hình được mở (refresh()) chỉ hiện sẵn các phiếu "Chờ duyệt". Nếu không có phiếu nào và quản lý
 *    không tra cứu "Đã duyệt" thì bảng không có kết quả nào. Phiếu "Đã duyệt" chỉ hiện khi tìm kiếm.
 *  - Phiếu "Chờ duyệt": thao tác "Duyệt" -> popup chi tiết; cột "Đánh giá" tự tính theo tồn kho thực tế:
 *      tồn = 0                      -> "Hết kho - vui lòng nhập kho"
 *      tồn >= số lượng yêu cầu      -> "Đủ để cấp phát"
 *      0 < tồn < số lượng yêu cầu   -> "Không đủ - chỉ còn X"
 *    Nút "Duyệt xuất kho" chỉ duyệt được khi mọi dòng đều "Đủ để cấp phát".
 *  - Phiếu "Đã duyệt": thao tác "Xem chi tiết" -> cùng popup nhưng chỉ xem: nút "Duyệt xuất kho" bị vô hiệu hóa,
 *    cột đánh giá hiện "Đã cấp phát".
 *
 * Ánh xạ CSDL (QuanLyGaraOto_v3): PhieuYeuCauXuatKho (trangThai, ngayYeuCau, ngayDuyet, maNVYeuCau, maNVDuyet, maPSC),
 * ChiTietYeuCauXuatKho (maYCXK, maLo, soLuongYeuCau), LoPhuTung (soLuongTon), PhuTung, PhieuSuaChua, NhanVien.
 *
 * KHÔNG có dữ liệu mẫu. Các hàm "TODO" (DAO): timYeuCau, layChiTietYeuCau, duyetYeuCau.
 */
public class DuyetYeuCauXuatKhoGUI extends JPanel {
	private static final long serialVersionUID = 1L;

	// =====================================================================
	// ICON CỦA MÀN HÌNH NÀY - TỰ NHẬP ĐƯỜNG DẪN VÀO GIỮA CẶP DẤU "".
	// Ví dụ: "/images/icon_xacNhan.png" hoặc chỉ "icon_xacNhan.png" (tự hiểu là nằm trong /images/).
	// Để rỗng thì hiện khung viền nét đứt. (Các icon dùng chung như IMG_TIM_KIEM... nằm trong UITheme.)
	// =====================================================================
	private static final String ICON_XAC_NHAN = ""; // TODO: icon dấu tích ở nút "Duyệt xuất kho"
	private static final String ICON_DONG = ""; // TODO: icon dấu X ở nút "Đóng"

	// ====== Giá trị cột PhieuYeuCauXuatKho.trangThai trong CSDL ======
	public static final String TT_CHO_DUYET = "Chờ duyệt";
	public static final String TT_DA_DUYET = "Đã duyệt";

	// ====== Cột "Đánh giá" trong popup ======
	private static final String DG_DU = "Đủ để cấp phát";
	private static final String DG_HET = "Hết kho - vui lòng nhập kho";
	private static final String DG_DA_CAP = "Đã cấp phát";
	private static final String DG_THIEU_TIEN_TO = "Không đủ - chỉ còn ";

	private static final int SO_DONG_TRANG = 8;
	private static final int CAO_DONG = 75;
	private static final int CAO_DONG_CT = 58;
	private static final int CAO_HEADER = 40;
	private static final int PAD_TRAI = 16;
	private static final int COL_THAO_TAC = 5;

	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);
	private static final DateTimeFormatter FMT_GIO = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter FMT_NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final Border O_BANG = new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(236, 240, 245)),
			new EmptyBorder(0, PAD_TRAI, 0, 8));
	private static final Color MAU_CHO = new Color(176, 112, 0);
	private static final Color XANH_DANH_GIA = new Color(34, 160, 56);
	private static final Color DO_DANH_GIA = new Color(230, 20, 20);
	private static final Color CAM_DANH_GIA = new Color(224, 112, 0);

	/** Một phiếu yêu cầu xuất kho. TODO: có thể thay bằng entity.PhieuYeuCauXuatKho (JOIN PhieuSuaChua, NhanVien...). */
	private static class YeuCauRow {
		final String maYCXK, maPSC, bienSo, maNVYeuCau, tenNVYeuCau, ghiChu, trangThai;
		final LocalDateTime ngayYeuCau;
		// Thông tin duyệt (null nếu chưa duyệt)
		final String maNVDuyet, tenNVDuyet;
		final LocalDateTime ngayDuyet;

		YeuCauRow(String maYCXK, String maPSC, String bienSo, String maNVYeuCau, String tenNVYeuCau,
				LocalDateTime ngayYeuCau, String trangThai, String ghiChu, String maNVDuyet, String tenNVDuyet,
				LocalDateTime ngayDuyet) {
			this.maYCXK = maYCXK;
			this.maPSC = maPSC == null ? "" : maPSC;
			this.bienSo = bienSo == null ? "" : bienSo;
			this.maNVYeuCau = maNVYeuCau == null ? "" : maNVYeuCau;
			this.tenNVYeuCau = tenNVYeuCau == null ? "" : tenNVYeuCau;
			this.ngayYeuCau = ngayYeuCau;
			this.trangThai = trangThai;
			this.ghiChu = ghiChu == null ? "" : ghiChu;
			this.maNVDuyet = maNVDuyet;
			this.tenNVDuyet = tenNVDuyet;
			this.ngayDuyet = ngayDuyet;
		}

		boolean daDuyet() {
			return TT_DA_DUYET.equals(trangThai);
		}
	}

	/** Một dòng chi tiết yêu cầu (một lô phụ tùng được yêu cầu xuất). */
	private static class ChiTietRow {
		final String maLo, maPhuTung, tenPhuTung, donViTinh;
		final int soLuongYeuCau, soLuongTon; // soLuongTon: tồn hiện tại của lô

		ChiTietRow(String maLo, String maPhuTung, String tenPhuTung, String donViTinh, int soLuongYeuCau,
				int soLuongTon) {
			this.maLo = maLo == null ? "" : maLo;
			this.maPhuTung = maPhuTung;
			this.tenPhuTung = tenPhuTung;
			this.donViTinh = donViTinh == null ? "" : donViTinh;
			this.soLuongYeuCau = soLuongYeuCau;
			this.soLuongTon = soLuongTon;
		}
	}

	private final Runnable quayVeTrangChu;
	private final List<YeuCauRow> dsYeuCau = new ArrayList<>();
	private int trang = 1;
	private boolean dangNap = false;
	private String maNVDuyet = "";
	private String hoTenNVDuyet = "";

	// ---- Tra cứu ----
	private Input txtMaYeuCau, txtKyThuat;
	private NgayChonField dtNgay;
	private JComboBox<String> cboTrangThai;

	// ---- Danh sách ----
	private CardPanel cardDanhSach;
	private BangCoThongBao tblYeuCau;
	private DefaultTableModel model;
	private JScrollPane spBang;
	private JLabel lblSoTrang;
	private JButton btnTruoc, btnSau;

	/**
	 * @param quayVeTrangChu hành động của nút "Trang chủ quản lý"
	 */
	public DuyetYeuCauXuatKhoGUI(Runnable quayVeTrangChu) {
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
	 * Gán quản lý đang đăng nhập (người duyệt). Gọi sau khi tạo màn hình.
	 * @param maNV  mã nhân viên (lưu vào maNVDuyet khi duyệt)
	 * @param hoTen họ tên
	 */
	public void setNguoiDuyet(String maNV, String hoTen) {
		this.maNVDuyet = maNV == null ? "" : maNV;
		this.hoTenNVDuyet = hoTen == null ? "" : hoTen;
	}

	/**
	 * Gọi mỗi khi chuyển sang màn hình này (và nút "Làm mới"): xóa bộ lọc, đặt trạng thái "Chờ duyệt", ngày để
	 * trống (Tất cả ngày) và chỉ hiển thị các phiếu đang chờ duyệt.
	 */
	public void refresh() {
		dangNap = true;
		txtMaYeuCau.setText("");
		txtKyThuat.setText("");
		dtNgay.setNgay(null);
		cboTrangThai.setSelectedIndex(0); // "Chờ duyệt"
		dangNap = false;
		taiLaiDanhSach();
	}

	// =====================================================================
	// TODO: KẾT NỐI CƠ SỞ DỮ LIỆU (DAO) - BẠN CHỈ CẦN SỬA CÁC HÀM TRONG KHỐI NÀY
	// =====================================================================

	/**
	 * Tìm các phiếu yêu cầu xuất kho theo bộ lọc.
	 * Điều kiện gợi ý:
	 *   PhieuYeuCauXuatKho.trangThai = trangThai   (N'Chờ duyệt' hoặc N'Đã duyệt')
	 *   AND (maYeuCau rỗng OR maYCXK LIKE %maYeuCau% OR maPSC LIKE %maYeuCau%)
	 *   AND (kyThuat rỗng OR hoTenNV LIKE %kyThuat% OR maNV LIKE %kyThuat%)   -- nhân viên yêu cầu (maNVYeuCau)
	 *   AND (ngay = null OR CAST(ngayYeuCau AS DATE) = ngay)
	 * JOIN PhieuSuaChua (maPSC) -> PhieuTiepNhan (maPTN) -> bienSoXe; JOIN NhanVien (maNVYeuCau) -> hoTenNV;
	 * LEFT JOIN NhanVien (maNVDuyet) -> hoTenNV (chỉ có với phiếu đã duyệt). ORDER BY ngayYeuCau.
	 * @param ngay ngày yêu cầu cần lọc, null = mọi ngày
	 * TODO: ds.add(new YeuCauRow(maYCXK, maPSC, bienSoXe, maNVYeuCau, hoTenNVYeuCau, ngayYeuCau, trangThai, ghiChu,
	 * maNVDuyet, hoTenNVDuyet, ngayDuyet)).
	 */
	private List<YeuCauRow> timYeuCau(String maYeuCau, String kyThuat, LocalDate ngay, String trangThai) {
		List<YeuCauRow> ds = new ArrayList<>();
		// TODO: ds.add(new YeuCauRow(...));
		return ds;
	}

	/**
	 * Lấy chi tiết một phiếu yêu cầu: mỗi dòng ChiTietYeuCauXuatKho là một lô phụ tùng.
	 * Gợi ý: ChiTietYeuCauXuatKho ct JOIN LoPhuTung lo ON ct.maLo = lo.maLo JOIN PhuTung pt ON lo.maPhuTung = pt.maPhuTung
	 *        WHERE ct.maYCXK = ?  ->  maLo, maPhuTung, tenPhuTung, donViTinh, soLuongYeuCau, lo.soLuongTon.
	 * TODO: ds.add(new ChiTietRow(maLo, maPhuTung, tenPhuTung, donViTinh, soLuongYeuCau, soLuongTon)).
	 */
	private List<ChiTietRow> layChiTietYeuCau(String maYCXK) {
		List<ChiTietRow> ds = new ArrayList<>();
		// TODO: ds.add(new ChiTietRow(...));
		return ds;
	}

	/**
	 * Duyệt phiếu yêu cầu xuất kho. PHẢI chạy trong MỘT transaction:
	 *  1) UPDATE PhieuYeuCauXuatKho SET trangThai = N'Đã duyệt', ngayDuyet = GETDATE(), maNVDuyet = ?
	 *     WHERE maYCXK = ? AND trangThai = N'Chờ duyệt'   (kiểm tra số dòng bị ảnh hưởng = 1)
	 *  2) Với mỗi ChiTietYeuCauXuatKho: UPDATE LoPhuTung SET soLuongTon = soLuongTon - soLuongYeuCau
	 *     WHERE maLo = ? AND soLuongTon >= soLuongYeuCau   (không đủ tồn -> rollback)
	 *  3) Với mỗi dòng: UPDATE ChiTietPhuTung SET soLuongCapPhat = soLuongCapPhat + soLuongYeuCau
	 *     WHERE maPSC = (maPSC của phiếu yêu cầu) AND maPhuTung = (phụ tùng của lô)
	 * @return true nếu duyệt thành công
	 */
	private boolean duyetYeuCau(String maYCXK, String maNVDuyet) {
		// TODO: return phieuYeuCauXuatKhoDAO.duyet(maYCXK, maNVDuyet);
		return false;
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
		JLabel lblTitle = new JLabel("Duyệt yêu cầu xuất kho");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		JLabel lblSub = new JLabel("Tra cứu yêu cầu từ kỹ thuật viên và kiểm tra vật tư trước khi duyệt xuất kho.");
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
	// THẺ 1: TRA CỨU PHIẾU YÊU CẦU XUẤT KHO
	// =====================================================================
	private CardPanel taoTheTraCuu() {
		CardPanel the = new CardPanel("Tra cứu phiếu yêu cầu xuất kho", "");
		the.getBody().setBorder(new EmptyBorder(16, 20, 20, 20));

		txtMaYeuCau = new Input("Nhập mã phiếu cần tra cứu", false);
		txtKyThuat = new Input("Nhập họ tên/mã nhân viên", false);
		cboTrangThai = createComboBox(TT_CHO_DUYET, TT_DA_DUYET); // mặc định: Chờ duyệt
		dtNgay = new NgayChonField(); // mặc định để trống = "Tất cả ngày"

		ActionButton btnTim = new ActionButton("Tìm kiếm", ActionButton.KIEU_CHINH, IMG_TIM_KIEM);
		ActionButton btnLamMoi = new ActionButton("Làm mới", ActionButton.KIEU_VIEN_XANH, IMG_DAT_LAI);
		btnTim.setPreferredSize(new Dimension(148, 36));
		btnTim.addActionListener(e -> taiLaiDanhSach());
		btnLamMoi.addActionListener(e -> refresh());
		txtMaYeuCau.addActionListener(e -> taiLaiDanhSach());
		txtKyThuat.addActionListener(e -> taiLaiDanhSach());
		cboTrangThai.addActionListener(e -> {
			if (!dangNap) {
				taiLaiDanhSach();
			}
		});

		// Hàng 1: 3 ô
		JPanel hang1 = new JPanel(new GridBagLayout());
		hang1.setOpaque(false);
		themCot(hang1, labeled("Mã yêu cầu / Phiếu sửa chữa", txtMaYeuCau), 0, 4.0, 16);
		themCot(hang1, labeled("Kỹ thuật viên yêu cầu", txtKyThuat), 1, 4.0, 16);
		themCot(hang1, labeled("Trạng thái", cboTrangThai), 2, 3.0, 0);

		// Hàng 2: Ngày yêu cầu + 2 nút
		JPanel pNgay = labeled("Ngày yêu cầu", dtNgay);
		dtNgay.setPreferredSize(new Dimension(244, 36));
		JPanel hang2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
		hang2.setOpaque(false);
		hang2.add(pNgay);
		hang2.add(labeledFixed(" ", btnTim));
		hang2.add(labeledFixed(" ", btnLamMoi));

		JPanel luoi = new JPanel(new GridBagLayout());
		luoi.setOpaque(false);
		themDong(luoi, hang1, 0, 14);
		GridBagConstraints g = new GridBagConstraints();
		g.gridx = 0;
		g.gridy = 1;
		g.weightx = 1;
		g.fill = GridBagConstraints.HORIZONTAL;
		g.anchor = GridBagConstraints.NORTHWEST;
		// FlowLayout có hgap 16 ở lề trái nên lùi 16px để thẳng hàng với các ô phía trên
		g.insets = new Insets(0, -16, 0, 0);
		luoi.add(hang2, g);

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
	// THẺ 2: DANH SÁCH PHIẾU XUẤT KHO
	// =====================================================================
	private CardPanel taoTheDanhSach() {
		cardDanhSach = new CardPanel("Danh sách phiếu xuất kho chờ duyệt", "");
		cardDanhSach.getBody().setBorder(new EmptyBorder(0, 0, 0, 0));

		model = new DefaultTableModel(new String[] { "Mã phiếu yêu cầu", "Phiếu sửa chữa / Xe", "Kỹ thuật viên",
				"Ngày yêu cầu", "Trạng thái", "Thao tác" }, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		tblYeuCau = new BangCoThongBao(model);
		tuyChinhBang(tblYeuCau, CAO_DONG, new int[] { 200, 200, 200, 170, 150, 150 },
				new TableCellRenderer[] { new CellRenderer(true), new HaiDongRenderer(HaiDongRenderer.PSC_XE),
						new HaiDongRenderer(HaiDongRenderer.KY_THUAT), new HaiDongRenderer(HaiDongRenderer.NGAY),
						new TrangThaiRenderer(), new ThaoTacRenderer() });

		tblYeuCau.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				YeuCauRow yc = yeuCauTaiDiem(e);
				if (yc != null) {
					new HopThoaiChiTiet(yc, yc.daDuyet()).setVisible(true);
				}
			}
		});
		tblYeuCau.addMouseMotionListener(new MouseMotionAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				tblYeuCau.setCursor(Cursor.getPredefinedCursor(
						yeuCauTaiDiem(e) != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			}
		});

		spBang = new JScrollPane(tblYeuCau);
		spBang.setBorder(null);
		spBang.getViewport().setBackground(Color.WHITE);

		cardDanhSach.getBody().add(spBang, BorderLayout.CENTER);
		cardDanhSach.getBody().add(taoChanThe(), BorderLayout.SOUTH);
		return cardDanhSach;
	}

	/** Trả về phiếu nếu điểm click nằm trên chữ trong cột "Thao tác" (Duyệt / Xem chi tiết), ngược lại null. */
	private YeuCauRow yeuCauTaiDiem(MouseEvent e) {
		int row = tblYeuCau.rowAtPoint(e.getPoint());
		int col = tblYeuCau.columnAtPoint(e.getPoint());
		if (row < 0 || col != COL_THAO_TAC) {
			return null;
		}
		YeuCauRow yc = (YeuCauRow) model.getValueAt(row, COL_THAO_TAC);
		FontMetrics fm = tblYeuCau.getFontMetrics(FONT_BOLD);
		Rectangle rc = tblYeuCau.getCellRect(row, col, false);
		int x = e.getX() - rc.x - PAD_TRAI;
		return (x >= 0 && x <= fm.stringWidth(nhanThaoTac(yc))) ? yc : null;
	}

	private static String nhanThaoTac(YeuCauRow yc) {
		return yc.daDuyet() ? "Xem chi tiết" : "Duyệt  →";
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
	private void taiLaiDanhSach() {
		String trangThai = (String) cboTrangThai.getSelectedItem();
		List<YeuCauRow> ds = timYeuCau(txtMaYeuCau.getText().trim(), txtKyThuat.getText().trim(), dtNgay.getNgay(),
				trangThai);
		dsYeuCau.clear();
		if (ds != null) {
			dsYeuCau.addAll(ds);
		}
		boolean cho = TT_CHO_DUYET.equals(trangThai);
		tblYeuCau.setThongBaoTrong(cho ? "Hiện không có phiếu yêu cầu xuất kho nào đang chờ duyệt."
				: "Không tìm thấy phiếu yêu cầu đã duyệt phù hợp với điều kiện tra cứu.");
		cardDanhSach.setTitle(cho ? "Danh sách phiếu xuất kho chờ duyệt" : "Danh sách phiếu xuất kho đã duyệt");
		cardDanhSach.setNote(dsYeuCau.size() + (cho ? " yêu cầu từ kỹ thuật viên" : " yêu cầu đã duyệt"));
		trang = 1;
		hienThiTrang();
	}

	private int tongSoTrang() {
		return Math.max(1, (dsYeuCau.size() + SO_DONG_TRANG - 1) / SO_DONG_TRANG);
	}

	private void chuyenTrang(int trangMoi) {
		if (trangMoi < 1 || trangMoi > tongSoTrang()) {
			return;
		}
		trang = trangMoi;
		hienThiTrang();
	}

	private void hienThiTrang() {
		int tong = dsYeuCau.size();
		trang = Math.min(Math.max(1, trang), tongSoTrang());
		int tu = (trang - 1) * SO_DONG_TRANG;
		int den = Math.min(tong, tu + SO_DONG_TRANG);

		model.setRowCount(0);
		for (int i = tu; i < den; i++) {
			YeuCauRow yc = dsYeuCau.get(i);
			model.addRow(new Object[] { yc.maYCXK, yc, yc, yc, yc.trangThai, yc });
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
	// ĐÁNH GIÁ TỒN KHO
	// =====================================================================
	/**
	 * Đánh giá một dòng chi tiết: tồn = 0 -> hết kho; tồn >= yêu cầu -> đủ cấp phát; còn lại -> không đủ.
	 * (Sửa điều kiện "tồn >= yêu cầu" thành "tồn > yêu cầu" nếu bạn muốn đúng như mô tả gốc.)
	 */
	private static String danhGia(ChiTietRow c, boolean daDuyet) {
		if (daDuyet) {
			return DG_DA_CAP;
		}
		if (c.soLuongTon <= 0) {
			return DG_HET;
		}
		if (c.soLuongTon >= c.soLuongYeuCau) {
			return DG_DU;
		}
		return DG_THIEU_TIEN_TO + c.soLuongTon;
	}

	// =====================================================================
	// POPUP: CHI TIẾT YÊU CẦU XUẤT KHO
	// =====================================================================
	private class HopThoaiChiTiet extends JDialog {
		private static final long serialVersionUID = 1L;

		private final YeuCauRow yc;
		private final boolean chiXem;
		private final List<ChiTietRow> dsCT = new ArrayList<>();

		HopThoaiChiTiet(YeuCauRow yc, boolean chiXem) {
			super(SwingUtilities.getWindowAncestor(DuyetYeuCauXuatKhoGUI.this), "Chi tiết yêu cầu xuất kho",
					Dialog.ModalityType.APPLICATION_MODAL);
			this.yc = yc;
			this.chiXem = chiXem;

			List<ChiTietRow> ds = layChiTietYeuCau(yc.maYCXK);
			if (ds != null) {
				dsCT.addAll(ds);
			}

			JPanel root = new JPanel(new BorderLayout());
			root.setBackground(Color.WHITE);
			root.add(taoDauHop(), BorderLayout.NORTH);
			root.add(taoThan(), BorderLayout.CENTER);
			root.add(taoChanHop(), BorderLayout.SOUTH);

			setContentPane(root);
			pack();
			setSize(Math.max(getWidth(), 1000), getHeight());
			setResizable(false);
			setLocationRelativeTo(getOwner());
		}

		private JPanel taoDauHop() {
			JPanel band = new JPanel(new BorderLayout());
			band.setBackground(PRIMARY_LIGHT);
			band.setBorder(new EmptyBorder(15, 24, 15, 24));
			JLabel t = new JLabel("Chi tiết yêu cầu xuất kho");
			t.setFont(FONT_SECTION);
			t.setForeground(PRIMARY);
			JLabel n = new JLabel("Đối chiếu vật tư trước khi duyệt");
			n.setFont(FONT_SMALL);
			n.setForeground(TEXT_MUTED);
			band.add(t, BorderLayout.WEST);
			band.add(n, BorderLayout.EAST);
			return band;
		}

		private JPanel taoThan() {
			JPanel p = new JPanel();
			p.setOpaque(false);
			p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
			p.setBorder(new EmptyBorder(20, 24, 8, 24));

			// --- Hàng thông tin ---
			JPanel hang = new JPanel(new GridLayout(1, 3, 24, 0));
			hang.setOpaque(false);
			hang.setAlignmentX(Component.LEFT_ALIGNMENT);
			hang.add(oThongTin("Mã yêu cầu", yc.maYCXK, PRIMARY));
			hang.add(oThongTin("Phiếu sửa chữa / Xe", yc.maPSC + " • " + yc.bienSo, TEXT_DARK));
			hang.add(oThongTin("Kỹ thuật viên yêu cầu", yc.tenNVYeuCau + " • " + yc.maNVYeuCau, TEXT_DARK));
			p.add(hang);

			// --- Ghi chú của phiếu yêu cầu ---
			if (!yc.ghiChu.isEmpty()) {
				String s = yc.ghiChu.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
				JLabel ghiChu = new JLabel("<html><body style='width:900px'>" + s + "</body></html>");
				ghiChu.setFont(FONT_BODY);
				ghiChu.setForeground(TEXT_DARK);
				ghiChu.setBorder(new EmptyBorder(14, 0, 0, 0));
				ghiChu.setAlignmentX(Component.LEFT_ALIGNMENT);
				p.add(ghiChu);
			}
			p.add(Box.createVerticalStrut(14));

			// --- Bảng chi tiết ---
			DefaultTableModel m = new DefaultTableModel(new String[] { "Phụ tùng yêu cầu", "Đơn vị tính", "Số lượng",
					"Số lượng tồn hiện tại", "Đánh giá" }, 0) {
				private static final long serialVersionUID = 1L;

				@Override
				public boolean isCellEditable(int row, int column) {
					return false;
				}
			};
			for (ChiTietRow c : dsCT) {
				m.addRow(new Object[] { c, c.donViTinh, c.soLuongYeuCau, c.soLuongTon, danhGia(c, chiXem) });
			}
			BangCoThongBao bang = new BangCoThongBao(m);
			bang.setThongBaoTrong("Phiếu yêu cầu này chưa có chi tiết.");
			tuyChinhBang(bang, CAO_DONG_CT, new int[] { 300, 130, 110, 180, 260 },
					new TableCellRenderer[] { new PhuTungRenderer(), new CellRenderer(false), new CellRenderer(false),
							new CellRenderer(false), new DanhGiaRenderer() });
			JScrollPane sp = new JScrollPane(bang);
			sp.setBorder(null);
			sp.getViewport().setBackground(Color.WHITE);
			int n = Math.max(2, Math.min(dsCT.size(), 6));
			sp.setPreferredSize(new Dimension(100, CAO_HEADER + n * CAO_DONG_CT));

			JPanel khung = new JPanel(new BorderLayout());
			khung.setOpaque(false);
			khung.setBorder(new LineBorder(new Color(222, 227, 235), 1, true));
			khung.setAlignmentX(Component.LEFT_ALIGNMENT);
			khung.add(sp, BorderLayout.CENTER);
			p.add(khung);
			return p;
		}

		private JPanel oThongTin(String nhan, String giaTri, Color mauGiaTri) {
			JPanel p = new JPanel();
			p.setOpaque(false);
			p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
			JLabel l = new JLabel(nhan);
			l.setFont(FONT_LABEL);
			l.setForeground(TEXT_MUTED);
			l.setAlignmentX(Component.LEFT_ALIGNMENT);
			JLabel v = new JLabel(giaTri);
			v.setFont(new Font(FONT_NAME, Font.BOLD, 15));
			v.setForeground(mauGiaTri);
			v.setBorder(new EmptyBorder(8, 0, 0, 0));
			v.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(l);
			p.add(v);
			return p;
		}

		private JPanel taoChanHop() {
			JPanel p = new JPanel(new BorderLayout());
			p.setOpaque(false);
			p.setBorder(new EmptyBorder(8, 24, 20, 24));

			String goiY;
			if (chiXem) {
				goiY = yc.tenNVDuyet != null
						? "Phiếu đã được duyệt bởi " + yc.tenNVDuyet + " • " + yc.maNVDuyet
								+ (yc.ngayDuyet == null ? "" : " lúc " + yc.ngayDuyet.format(FMT_NGAY_GIO)) + "."
						: "Phiếu yêu cầu này đã được duyệt.";
			} else {
				goiY = "Kiểm tra vật tư và số lượng trước khi xác nhận duyệt.";
			}
			JLabel lblGoiY = new JLabel(goiY);
			lblGoiY.setFont(FONT_LABEL);
			lblGoiY.setForeground(OK_FG);
			p.add(lblGoiY, BorderLayout.WEST);

			NutDialog btnDuyet = new NutDialog("Duyệt xuất kho", NutDialog.CHINH, ICON_XAC_NHAN);
			NutDialog btnDong = new NutDialog("Đóng", NutDialog.VIEN_XAM, ICON_DONG);
			btnDuyet.addActionListener(e -> duyet());
			btnDong.addActionListener(e -> dispose());
			if (chiXem) {
				btnDuyet.setEnabled(false);
			}
			JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
			nut.setOpaque(false);
			nut.add(btnDuyet);
			nut.add(btnDong);
			p.add(nut, BorderLayout.EAST);
			return p;
		}

		/** Duyệt phiếu: chỉ cho phép khi mọi dòng đều đủ tồn kho. */
		private void duyet() {
			if (maNVDuyet.isEmpty()) {
				JOptionPane.showMessageDialog(this,
						"Chưa xác định người duyệt (gọi setNguoiDuyet sau khi tạo màn hình)!", "Thông báo",
						JOptionPane.WARNING_MESSAGE);
				return;
			}
			if (dsCT.isEmpty()) {
				JOptionPane.showMessageDialog(this, "Phiếu yêu cầu này chưa có chi tiết nên không thể duyệt!",
						"Thông báo", JOptionPane.WARNING_MESSAGE);
				return;
			}
			StringBuilder thieu = new StringBuilder();
			for (ChiTietRow c : dsCT) {
				if (c.soLuongTon < c.soLuongYeuCau) {
					thieu.append("\n • ").append(c.maPhuTung).append(" - ").append(c.tenPhuTung).append(": cần ")
							.append(c.soLuongYeuCau).append(", tồn ").append(c.soLuongTon);
				}
			}
			if (thieu.length() > 0) {
				JOptionPane.showMessageDialog(this,
						"Không thể duyệt vì các phụ tùng sau không đủ tồn kho, vui lòng nhập kho trước:" + thieu,
						"Không đủ tồn kho", JOptionPane.WARNING_MESSAGE);
				return;
			}
			int c = JOptionPane.showConfirmDialog(this, "Xác nhận duyệt xuất kho phiếu " + yc.maYCXK + "?",
					"Duyệt xuất kho", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
			if (c != JOptionPane.YES_OPTION) {
				return;
			}
			if (duyetYeuCau(yc.maYCXK, maNVDuyet)) {
				JOptionPane.showMessageDialog(this, "Đã duyệt xuất kho phiếu " + yc.maYCXK
						+ (hoTenNVDuyet.isEmpty() ? "" : " (người duyệt: " + hoTenNVDuyet + ")") + ".", "Thông báo",
						JOptionPane.INFORMATION_MESSAGE);
				dispose();
				taiLaiDanhSach(); // phiếu vừa duyệt sẽ biến mất khỏi danh sách "Chờ duyệt"
			} else {
				JOptionPane.showMessageDialog(this,
						"Duyệt xuất kho thất bại! Phiếu có thể đã được duyệt hoặc tồn kho đã thay đổi. Hãy làm mới danh sách.",
						"Lỗi", JOptionPane.ERROR_MESSAGE);
			}
		}
	}

	/**
	 * Nút của popup, tự vẽ cả chữ và icon để hỗ trợ trạng thái vô hiệu hóa (xám).
	 * CHINH: nền xanh, chữ trắng; VIEN_XAM: nền xám nhạt, chữ xám đậm.
	 */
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
	private static void tuyChinhBang(JTable t, int caoDong, int[] rong, TableCellRenderer[] renderers) {
		t.setRowHeight(caoDong);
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

	/** Ô hai dòng của danh sách yêu cầu: PSC_XE (mã PSC / biển số), KY_THUAT (tên / mã NV), NGAY (ngày / giờ). */
	private static class HaiDongRenderer implements TableCellRenderer {
		static final int PSC_XE = 0;
		static final int KY_THUAT = 1;
		static final int NGAY = 2;

		private final int kieu;
		private final JPanel panel = new JPanel();
		private final JLabel lblTren = new JLabel();
		private final JLabel lblDuoi = new JLabel();

		HaiDongRenderer(int kieu) {
			this.kieu = kieu;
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
			YeuCauRow yc = (YeuCauRow) v;
			panel.setBackground(mauNen(sel, r));
			if (kieu == PSC_XE) {
				lblTren.setText(yc.maPSC);
				lblDuoi.setText(yc.bienSo);
			} else if (kieu == KY_THUAT) {
				lblTren.setText(yc.tenNVYeuCau);
				lblDuoi.setText(yc.maNVYeuCau);
			} else {
				lblTren.setText(yc.ngayYeuCau == null ? "" : yc.ngayYeuCau.format(FMT_NGAY));
				lblDuoi.setText(yc.ngayYeuCau == null ? "" : yc.ngayYeuCau.format(FMT_GIO));
			}
			return panel;
		}
	}

	/** Trạng thái hiển thị bằng chữ màu: Chờ duyệt (vàng nâu), Đã duyệt (xanh lá). */
	private static class TrangThaiRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			super.getTableCellRendererComponent(t, v, false, false, r, c);
			setOpaque(true);
			setBackground(mauNen(sel, r));
			setForeground(TT_DA_DUYET.equals(String.valueOf(v)) ? OK_FG : MAU_CHO);
			setFont(FONT_LABEL);
			setBorder(O_BANG);
			return this;
		}
	}

	/** Cột "Thao tác": "Duyệt →" (phiếu chờ duyệt) hoặc "Xem chi tiết" (phiếu đã duyệt). */
	private static class ThaoTacRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			super.getTableCellRendererComponent(t, nhanThaoTac((YeuCauRow) v), false, false, r, c);
			setOpaque(true);
			setBackground(mauNen(sel, r));
			setForeground(PRIMARY);
			setFont(FONT_BOLD);
			setBorder(O_BANG);
			return this;
		}
	}

	/** Cột "Phụ tùng yêu cầu" trong popup: "PT005 • Bánh xe" kèm dòng nhỏ "Lô: ...". */
	private static class PhuTungRenderer implements TableCellRenderer {
		private final JPanel panel = new JPanel();
		private final JLabel lblTren = new JLabel();
		private final JLabel lblDuoi = new JLabel();

		PhuTungRenderer() {
			panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
			panel.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(236, 240, 245)),
					new EmptyBorder(6, PAD_TRAI, 6, 8)));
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
			ChiTietRow ct = (ChiTietRow) v;
			panel.setBackground(mauNen(sel, r));
			lblTren.setText(ct.maPhuTung + " • " + ct.tenPhuTung);
			lblDuoi.setText(ct.maLo.isEmpty() ? " " : "Lô: " + ct.maLo);
			return panel;
		}
	}

	/** Cột "Đánh giá": chữ đậm - xanh lá (đủ / đã cấp phát), đỏ (hết kho), cam (không đủ). */
	private static class DanhGiaRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;

		@Override
		public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
			super.getTableCellRendererComponent(t, v, false, false, r, c);
			String s = String.valueOf(v);
			setOpaque(true);
			setBackground(mauNen(sel, r));
			if (DG_DU.equals(s) || DG_DA_CAP.equals(s)) {
				setForeground(XANH_DANH_GIA);
			} else if (DG_HET.equals(s)) {
				setForeground(DO_DANH_GIA);
			} else {
				setForeground(CAM_DANH_GIA);
			}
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
