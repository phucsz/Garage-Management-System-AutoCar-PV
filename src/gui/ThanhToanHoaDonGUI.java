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
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.sql.SQLException;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import business.ThanhToanHoaDonBUS;
import entity.ChiTietDichVu;
import entity.ChiTietPhuTung;
import entity.ChuongTrinhKhuyenMai;
import entity.DichVu;
import entity.HoaDon;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.PhuTung;
import entity.Xe;
import report.ChiTietHoaDonIn;
import report.HoaDonIn;
import report.HoaDonPreviewGUI;

/**
 * Màn hình CHI TIẾT & THANH TOÁN HÓA ĐƠN của Thu ngân (JPanel) - nhúng vào CardLayout của TrangChuThuNganGUI.
 *
 * Mở từ DanhSachHoaDonGUI:
 *  - nút "Thanh toán" (hóa đơn chờ thanh toán)  -> napHoaDon(ma, false)
 *  - nút "Xem hóa đơn" (hóa đơn đã thanh toán)  -> napHoaDon(ma, true): chỉ xem, nút "Thanh toán hóa đơn" bị khóa
 *
 * Gồm (giống ảnh mẫu):
 *  1. Thông tin hóa đơn: Mã hóa đơn, Khách hàng / Số điện thoại, Biển số / Dòng xe (chỉ xem)
 *  2. Chi tiết dịch vụ và Chi tiết phụ tùng (chỉ xem)
 *  3. Chương trình khuyến mãi: chọn chương trình (nếu có); Loại và Giá trị khuyến mãi lấy từ CSDL, chỉ xem
 *  4. Tổng hợp thanh toán: Tổng tiền trước thuế, Tổng thuế GTGT, Giảm giá, Tổng số tiền phải thanh toán,
 *     Phương thức thanh toán ("Tiền mặt" | "Chuyển khoản")
 *
 * "Thanh toán hóa đơn" mở popup "Thanh toán hóa đơn":
 *  - Tiền mặt: nhập "Số tiền khách trả" hoặc chọn gợi ý (đúng số tiền / làm tròn trăm nghìn / làm tròn triệu);
 *    "Số tiền phải thối" tự tính; chỉ xác nhận được khi khách trả đủ
 *  - Chuyển khoản: hiển thị mã QR (taoMaQR)
 *  - Bấm "Xác nhận thanh toán" -> lưu (thanhToanHoaDon) -> popup "Thanh toán thành công" với "Hoàn thành" /
 *    "In hóa đơn"; đóng popup thì quay về DanhSachHoaDonGUI (quayVeDanhSach).
 *
 * Công thức: Thành tiền = Đơn giá x Số lượng; Tổng thuế GTGT = tổng (Thành tiền x Thuế GTGT / 100);
 * Giảm giá: "Phần trăm" = giá trị% x tiền trước thuế; "Trừ tiền" = giá trị (tối đa bằng tiền trước thuế);
 * Tổng phải thanh toán = trước thuế + thuế GTGT - giảm giá.
 *
 * Thông tin hóa đơn, chi tiết và khuyến mãi được nạp qua BUS/DAO; hóa đơn in cũng được nạp lại từ BUS/DAO.
 */
public class ThanhToanHoaDonGUI extends JPanel {
	private static final long serialVersionUID = 1L;

	// Hình ảnh icon sử dụng
	private static final String ICON_THANH_TOAN = "/images/icon_gioHang.png"; 
	private static final String ICON_XAC_NHAN = "/images/icon_check.png"; 
	private static final String ICON_DONG = "/images/icon_dong.png"; 
	private static final String ICON_IN = "/images/icon_in.png"; 

	// ====== Giá trị cột HoaDon.hinhThucThanhToan trong CSDL ======
	public static final String HT_TIEN_MAT = "Tiền mặt";
	public static final String HT_CHUYEN_KHOAN = "Chuyển khoản";

	// ====== Giá trị cột ChuongTrinhKhuyenMai.loaiKhuyenMai trong CSDL ======
	public static final String LOAI_PHAN_TRAM = "Phần trăm";
	public static final String LOAI_TRU_TIEN = "Trừ tiền";

	private static final String KM_KHONG = "Không áp dụng";

	private static final int CAO_DONG = 58;
	private static final int CAO_HEADER = 40;
	private static final int SO_DONG_TOI_THIEU = 2;
	private static final int PAD_TRAI = 16;
	private static final Color XANH_LA = new Color(22, 163, 74);

	private static final NumberFormat FMT_TIEN = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final NumberFormat FMT_PHAN_TRAM = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
	static {
		FMT_PHAN_TRAM.setMaximumFractionDigits(2);
	}
	private static final Border O_BANG = new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(236, 240, 245)),
			new EmptyBorder(0, PAD_TRAI, 0, 8));

	/** Thông tin hóa đơn. TODO: có thể thay bằng entity.HoaDon (JOIN KhachHang, PhieuSuaChua, PhieuTiepNhan, Xe). */
	private static class ThongTinRow {
		final String maHoaDon, tenKhach, sdtKhach, bienSo, hangXe, trangThai, hinhThuc, maChuongTrinh;

		ThongTinRow(String maHoaDon, String tenKhach, String sdtKhach, String bienSo, String hangXe,
				String trangThai, String hinhThuc, String maChuongTrinh) {
			this.maHoaDon = maHoaDon;
			this.tenKhach = tenKhach == null ? "" : tenKhach;
			this.sdtKhach = sdtKhach == null ? "" : sdtKhach;
			this.bienSo = bienSo == null ? "" : bienSo;
			this.hangXe = hangXe == null ? "" : hangXe;
			this.trangThai = trangThai;
			this.hinhThuc = hinhThuc; // null nếu chưa thanh toán
			this.maChuongTrinh = maChuongTrinh; // null nếu không áp dụng khuyến mãi
		}
	}

	/** Một dòng dịch vụ của hóa đơn (ChiTietDichVu). */
	private static class DichVuRow {
		final String ma, ten;
		final int soLuong;
		final double donGia, thueSuat;

		DichVuRow(String ma, String ten, int soLuong, double donGia, double thueSuat) {
			this.ma = ma;
			this.ten = ten;
			this.soLuong = soLuong;
			this.donGia = donGia;
			this.thueSuat = thueSuat;
		}

		double thanhTien() {
			return donGia * soLuong;
		}
	}

	/** Một dòng phụ tùng của hóa đơn (ChiTietPhuTung, soLuong = số lượng đã dùng). */
	private static class PhuTungRow {
		final String ma, ten, donViTinh;
		final int soLuong;
		final double donGia, thueSuat;

		PhuTungRow(String ma, String ten, String donViTinh, int soLuong, double donGia, double thueSuat) {
			this.ma = ma;
			this.ten = ten;
			this.donViTinh = donViTinh == null ? "" : donViTinh;
			this.soLuong = soLuong;
			this.donGia = donGia;
			this.thueSuat = thueSuat;
		}

		double thanhTien() {
			return donGia * soLuong;
		}
	}

	/** Một chương trình khuyến mãi (ma = null nghĩa là "Không áp dụng"). */
	private static class KhuyenMaiRow {
		final String ma, ten, loai;
		final double giaTri;
		final ChuongTrinhKhuyenMai entity;

		KhuyenMaiRow(ChuongTrinhKhuyenMai entity) {
			this.entity = entity;
			this.ma = entity == null ? null : entity.getMaChuongTrinh();
			this.ten = entity == null ? KM_KHONG : entity.getTenChuongTrinh();
			this.loai = entity == null || entity.getLoaiKhuyenMai() == null ? "" : entity.getLoaiKhuyenMai();
			this.giaTri = entity == null ? 0 : entity.getGiaTriKhuyenMai();
		}

		String hienGiaTri() {
			if (ma == null) {
				return "";
			}
			return LOAI_PHAN_TRAM.equalsIgnoreCase(loai) ? FMT_PHAN_TRAM.format(giaTri) + "%"
					: FMT_TIEN.format(Math.round(giaTri)) + " đ";
		}

		@Override
		public String toString() {
			return ten;
		}
	}

	private final Runnable quayVeDanhSach;
	private final ThanhToanHoaDonBUS thanhToanHoaDonBUS = new ThanhToanHoaDonBUS();
	private String maHoaDonHienTai = null;
	private boolean chiXem = false;
	private ThongTinRow thongTin = null;
	private HoaDon hoaDonHienTai;
	private String maNVThuNgan = "";
	private final List<DichVuRow> dsDichVu = new ArrayList<>();
	private final List<PhuTungRow> dsPhuTung = new ArrayList<>();
	private boolean dangNap = false;
	private long tongPhaiTra = 0;

	// ---- Thông tin ----
	private Input txtMaHoaDon, txtKhachHang, txtBienSo;

	// ---- Chi tiết ----
	private CardPanel cardDichVu, cardPhuTung;
	private BangCoThongBao tblDichVu, tblPhuTung;
	private DefaultTableModel modelDichVu, modelPhuTung;
	private JScrollPane spDichVu, spPhuTung;

	// ---- Khuyến mãi + tổng hợp ----
	private JComboBox<KhuyenMaiRow> cboKhuyenMai;
	private Input txtLoaiKM, txtGiaTriKM;
	private JLabel lblTruocThue, lblThue, lblGiamGia, lblTong;
	private JComboBox<String> cboPhuongThuc;
	private NutDialog btnThanhToan;

	/**
	 * @param quayVeDanhSach hành động quay về DanhSachHoaDonGUI (nút "Danh sách hóa đơn", "Quay lại" và sau khi
	 *                       thanh toán xong)
	 */
	public ThanhToanHoaDonGUI(Runnable quayVeDanhSach) {
		this.quayVeDanhSach = quayVeDanhSach;
		setLayout(new BorderLayout());
		setBackground(BG);

		ScrollablePanel trangND = new ScrollablePanel(new BorderLayout(0, 16));
		trangND.setBackground(BG);
		trangND.setBorder(new EmptyBorder(22, 28, 28, 28));
		trangND.add(taoTieuDeTrang(), BorderLayout.NORTH);

		JPanel cacThe = new JPanel(new GridBagLayout());
		cacThe.setOpaque(false);
		themDong(cacThe, taoTheThongTin(), 0, 16);
		themDong(cacThe, taoTheDichVu(), 1, 16);
		themDong(cacThe, taoThePhuTung(), 2, 16);
		themDong(cacThe, taoHangKhuyenMaiVaTongHop(), 3, 16);
		themDong(cacThe, taoHangNut(), 4, 0);
		trangND.add(cacThe, BorderLayout.CENTER);

		JScrollPane sp = new JScrollPane(trangND, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sp.setBorder(null);
		sp.getVerticalScrollBar().setUnitIncrement(16);
		add(sp, BorderLayout.CENTER);

		refresh();
	}

	/**
	 * Gán thu ngân đang đăng nhập (người thanh toán). Gọi sau khi tạo màn hình.
	 * @param maNV mã nhân viên thu ngân (lưu vào HoaDon.maNVThuNgan khi thanh toán)
	 */
	public void setThuNgan(String maNV) {
		this.maNVThuNgan = maNV == null ? "" : maNV;
	}

	/**
	 * Chọn hóa đơn cần xử lý (chỉ ghi nhớ). Dữ liệu được tải khi màn hình hiển thị (refresh()).
	 * @param maHoaDon mã hóa đơn (lấy từ DanhSachHoaDonGUI)
	 * @param chiXem   true = chỉ xem (hóa đơn đã thanh toán), nút "Thanh toán hóa đơn" bị khóa
	 */
	public void napHoaDon(String maHoaDon, boolean chiXem) {
		this.maHoaDonHienTai = maHoaDon;
		this.chiXem = chiXem;
	}

	/** Gọi mỗi khi chuyển sang màn hình này: tải thông tin, chi tiết, khuyến mãi của hóa đơn đã chọn. */
	public void refresh() {
		dsDichVu.clear();
		dsPhuTung.clear();
		hoaDonHienTai = null;
		thongTin = null;
		try {
			thongTin = (maHoaDonHienTai == null || maHoaDonHienTai.isEmpty()) ? null
					: layThongTinHoaDon(maHoaDonHienTai);
			if (thongTin != null) {
				txtMaHoaDon.setText(thongTin.maHoaDon);
				txtKhachHang.setText(thongTin.tenKhach + " • " + thongTin.sdtKhach);
				txtBienSo.setText(thongTin.bienSo + " • " + thongTin.hangXe);
				dsDichVu.addAll(layChiTietDichVu(thongTin.maHoaDon));
				dsPhuTung.addAll(layChiTietPhuTung(thongTin.maHoaDon));
				chiXem = chiXem || "Đã thanh toán".equals(thongTin.trangThai);
			}
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(this, "Không thể tải dữ liệu hóa đơn: " + e.getMessage(),
					"Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
			thongTin = null;
			hoaDonHienTai = null;
		} finally {
			if (thongTin == null) {
				txtMaHoaDon.setText("");
				txtKhachHang.setText("");
				txtBienSo.setText("");
			}
		}
		String khongCo = "Chưa chọn hóa đơn. Hãy chọn \"Thanh toán\" hoặc \"Xem hóa đơn\" ở Danh sách hóa đơn.";
		tblDichVu.setThongBaoTrong(thongTin == null ? khongCo : "Hóa đơn này không có dịch vụ nào.");
		tblPhuTung.setThongBaoTrong(thongTin == null ? khongCo : "Hóa đơn này không có phụ tùng nào.");

		boolean taiKhuyenMaiThanhCong = true;
		try {
			napComboKhuyenMai();
		} catch (SQLException e) {
			taiKhuyenMaiThanhCong = false;
			dangNap = true;
			cboKhuyenMai.setModel(new DefaultComboBoxModel<>(
					new KhuyenMaiRow[] { new KhuyenMaiRow(null) }));
			dangNap = false;
			JOptionPane.showMessageDialog(this, "Không thể tải chương trình khuyến mãi: " + e.getMessage(),
					"Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
		}
		dangNap = true;
		cboPhuongThuc.setSelectedItem(thongTin != null && thongTin.hinhThuc != null ? thongTin.hinhThuc : HT_TIEN_MAT);
		dangNap = false;

		// Chế độ chỉ xem: khóa chọn khuyến mãi, phương thức thanh toán và nút thanh toán
		boolean choPhep = thongTin != null && !chiXem && taiKhuyenMaiThanhCong;
		cboKhuyenMai.setEnabled(choPhep);
		cboPhuongThuc.setEnabled(choPhep);
		btnThanhToan.setEnabled(choPhep);

		hienThiDichVu();
		hienThiPhuTung();
		capNhatKhuyenMai();
	}

	/**
	 * Thông tin hóa đơn; null nếu không tìm thấy.
	 */
	private ThongTinRow layThongTinHoaDon(String maHoaDon) throws SQLException {
		hoaDonHienTai = thanhToanHoaDonBUS.layHoaDon(maHoaDon);
		if (hoaDonHienTai == null) {
			return null;
		}
		PhieuSuaChua psc = hoaDonHienTai.getPhieuSuaChua();
		String bienSo = "";
		String hangXe = "";
		if (psc != null && psc.getPhieuTiepNhan() != null && psc.getPhieuTiepNhan().getXe() != null) {
			bienSo = psc.getPhieuTiepNhan().getXe().getBienSoXe();
			hangXe = psc.getPhieuTiepNhan().getXe().getHangXe();
		}
		return new ThongTinRow(hoaDonHienTai.getMaHoaDon(),
				hoaDonHienTai.getKhachHang() == null ? "" : hoaDonHienTai.getKhachHang().getHoTenKH(),
				hoaDonHienTai.getKhachHang() == null ? "" : hoaDonHienTai.getKhachHang().getSdt(),
				bienSo, hangXe, hoaDonHienTai.getTrangThai(), hoaDonHienTai.getHinhThucThanhToan(),
				hoaDonHienTai.getChuongTrinhKhuyenMai() == null ? null
						: hoaDonHienTai.getChuongTrinhKhuyenMai().getMaChuongTrinh());
	}

	/**
	 * Chi tiết dịch vụ của hóa đơn, lấy đơn giá/thuế lưu tại thời điểm lập phiếu sửa chữa.
	 */
	private List<DichVuRow> layChiTietDichVu(String maHoaDon) {
		List<DichVuRow> ds = new ArrayList<>();
		PhieuSuaChua psc = hoaDonHienTai == null ? null : hoaDonHienTai.getPhieuSuaChua();
		if (psc == null || psc.getChiTietDichVu() == null) {
			return ds;
		}
		for (ChiTietDichVu chiTiet : psc.getChiTietDichVu()) {
			if (chiTiet == null) {
				continue;
			}
			DichVu dichVu = chiTiet.getDichVu();
			ds.add(new DichVuRow(dichVu == null ? "" : dichVu.getMaDichVu(),
					dichVu == null ? "" : dichVu.getTenDichVu(), chiTiet.getSoLuong(), chiTiet.getDonGia(),
					chiTiet.getThueSuatVAT()));
		}
		return ds;
	}

	/**
	 * Chi tiết phụ tùng hóa đơn dùng số lượng thực tế đã dùng, không dùng số lượng dự kiến/cấp phát.
	 */
	private List<PhuTungRow> layChiTietPhuTung(String maHoaDon) {
		List<PhuTungRow> ds = new ArrayList<>();
		PhieuSuaChua psc = hoaDonHienTai == null ? null : hoaDonHienTai.getPhieuSuaChua();
		if (psc == null || psc.getChiTietPhuTung() == null) {
			return ds;
		}
		for (ChiTietPhuTung chiTiet : psc.getChiTietPhuTung()) {
			if (chiTiet == null) {
				continue;
			}
			PhuTung phuTung = chiTiet.getPhuTung();
			ds.add(new PhuTungRow(phuTung == null ? "" : phuTung.getMaPhuTung(),
					phuTung == null ? "" : phuTung.getTenPhuTung(),
					phuTung == null ? "" : phuTung.getDonViTinh(), chiTiet.getSoLuongDaDung(),
					chiTiet.getDonGia(), chiTiet.getThueSuatVAT()));
		}
		return ds;
	}

	/**
	 * Các chương trình khuyến mãi đang áp dụng (ngayBatDau <= hôm nay <= ngayKetThuc).
	 */
	private List<KhuyenMaiRow> layDanhSachKhuyenMai() throws SQLException {
		List<KhuyenMaiRow> ds = new ArrayList<>();
		for (ChuongTrinhKhuyenMai khuyenMai : thanhToanHoaDonBUS.layKhuyenMaiDangApDung()) {
			ds.add(new KhuyenMaiRow(khuyenMai));
		}
		return ds;
	}

	/**
	 * Lấy một chương trình khuyến mãi theo mã (kể cả đã hết hạn) - dùng khi xem hóa đơn đã thanh toán.
	 * @return null nếu không tìm thấy
	 */
	private KhuyenMaiRow layKhuyenMaiTheoMa(String maChuongTrinh) throws SQLException {
		ChuongTrinhKhuyenMai khuyenMai = thanhToanHoaDonBUS.layKhuyenMaiTheoMa(maChuongTrinh);
		return khuyenMai == null ? null : new KhuyenMaiRow(khuyenMai);
	}

	/**
	 * Thanh toán hóa đơn. Nên chạy trong MỘT transaction:
	 *   UPDATE HoaDon SET trangThai = N'Đã thanh toán', hinhThucThanhToan = ?, maChuongTrinh = ?,
	 *          maNVThuNgan = ?, <ngày thanh toán> = GETDATE()
	 *   WHERE maHoaDon = ? AND trangThai = N'Chưa thanh toán'   (kiểm tra số dòng bị ảnh hưởng = 1)
	 * ngayThanhToan được ghi cùng các thông tin thanh toán trong cùng transaction.
	 * @param hinhThuc       HT_TIEN_MAT hoặc HT_CHUYEN_KHOAN
	 * @param maChuongTrinh  mã khuyến mãi đã chọn, null nếu không áp dụng
	 * @return true nếu thanh toán thành công
	 */
	private boolean thanhToanHoaDon(String maHoaDon, String hinhThuc, String maChuongTrinh, String maNVThuNgan)
			throws SQLException {
		return thanhToanHoaDonBUS.thanhToan(maHoaDon, hinhThuc, maChuongTrinh, maNVThuNgan);
	}

	/**
	 * Tạo ảnh mã QR để khách chuyển khoản (nội dung gồm số tiền và mã hóa đơn).
	 * QR được tạo cục bộ; cấu hình tài khoản nhận qua biến môi trường GARAGE_VIETQR_BANK_BIN và
	 * GARAGE_VIETQR_ACCOUNT_NUMBER.
	 * @return ảnh QR VietQR
	 */
	private BufferedImage taoMaQR(String maHoaDon, long soTien) {
		//String bankBin = System.getenv("GARAGE_VIETQR_BANK_BIN");
		//String accountNumber = System.getenv("GARAGE_VIETQR_ACCOUNT_NUMBER");
		String bankBin = "970436";
		String accountNumber = "9949101885";
		if (bankBin == null || !bankBin.matches("\\d{6}") || accountNumber == null
				|| !accountNumber.matches("[A-Za-z0-9]{5,25}")) {
			throw new IllegalStateException("Chưa cấu hình GARAGE_VIETQR_BANK_BIN (6 chữ số) và "
					+ "GARAGE_VIETQR_ACCOUNT_NUMBER (5–25 ký tự chữ/số).");
		}
		if (soTien <= 0 || maHoaDon == null || !maHoaDon.matches("[A-Za-z0-9]{1,25}")) {
			throw new IllegalArgumentException("Số tiền hoặc mã hóa đơn không hợp lệ để tạo mã QR.");
		}

		String bankAccount = tlv("00", bankBin) + tlv("01", accountNumber);
		String merchant = tlv("00", "A000000727") + tlv("01", bankAccount) + tlv("02", "QRIBFTTA");
		String noiDung = tlv("08", "Thanh toan" + maHoaDon);
		String payload = tlv("00", "01") + tlv("01", "12") + tlv("38", merchant)
				+ tlv("53", "704") + tlv("54", Long.toString(soTien)) + tlv("58", "VN")
				+ tlv("62", noiDung) + "6304";
		payload += crc16(payload);

		Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
		hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
		hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
		hints.put(EncodeHintType.MARGIN, 2);
		try {
			BitMatrix matrix = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 280, 280, hints);
			BufferedImage image = new BufferedImage(matrix.getWidth(), matrix.getHeight(), BufferedImage.TYPE_INT_RGB);
			for (int y = 0; y < matrix.getHeight(); y++) {
				for (int x = 0; x < matrix.getWidth(); x++) {
					image.setRGB(x, y, matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF);
				}
			}
			return image;
		} catch (WriterException e) {
			throw new IllegalStateException("Không thể tạo mã QR chuyển khoản.", e);
		}
	}

	private static String tlv(String id, String value) {
		if (value == null || value.length() > 99) {
			throw new IllegalArgumentException("Trường dữ liệu VietQR không hợp lệ.");
		}
		return id + String.format(Locale.ROOT, "%02d", value.length()) + value;
	}

	private static String crc16(String value) {
		int crc = 0xFFFF;
		for (byte b : value.getBytes(StandardCharsets.UTF_8)) {
			crc ^= (b & 0xFF) << 8;
			for (int bit = 0; bit < 8; bit++) {
				crc = (crc & 0x8000) != 0 ? (crc << 1) ^ 0x1021 : crc << 1;
				crc &= 0xFFFF;
			}
		}
		return String.format(Locale.ROOT, "%04X", crc);
	}

	public void inHoaDon(String maHoaDon) {
		if (maHoaDon == null || maHoaDon.trim().isEmpty()) {
			JOptionPane.showMessageDialog(this, "Vui lòng chọn hóa đơn cần in.",
					"Không thể in hóa đơn", JOptionPane.WARNING_MESSAGE);
			return;
		}
		try {
			HoaDon hoaDon = thanhToanHoaDonBUS.layHoaDon(maHoaDon.trim());
			if (hoaDon == null) {
				JOptionPane.showMessageDialog(this, "Không tìm thấy hóa đơn " + maHoaDon + ".",
						"Không thể in hóa đơn", JOptionPane.WARNING_MESSAGE);
				return;
			}
			if (!"Đã thanh toán".equals(hoaDon.getTrangThai())) {
				JOptionPane.showMessageDialog(this, "Chỉ có thể in hóa đơn sau khi đã thanh toán.",
						"Không thể in hóa đơn", JOptionPane.WARNING_MESSAGE);
				return;
			}

			PhieuSuaChua phieu = hoaDon.getPhieuSuaChua();
			if (phieu == null) {
				throw new SQLException("Hóa đơn không có phiếu sửa chữa liên kết.");
			}
			List<ChiTietHoaDonIn> dichVu = new ArrayList<>();
			List<ChiTietHoaDonIn> phuTung = new ArrayList<>();
			double tongDichVu = 0;
			double tongPhuTung = 0;
			if (phieu.getChiTietDichVu() != null) {
				for (ChiTietDichVu chiTiet : phieu.getChiTietDichVu()) {
					if (chiTiet == null) {
						continue;
					}
					DichVu dichVuEntity = chiTiet.getDichVu();
					String ten = dichVuEntity == null ? "" : dichVuEntity.getTenDichVu();
					dichVu.add(new ChiTietHoaDonIn(ten, chiTiet.getSoLuong(), "",
							chiTiet.getDonGia(), chiTiet.getThueSuatVAT()));
					tongDichVu += chiTiet.tinhThanhTien();
				}
			}
			if (phieu.getChiTietPhuTung() != null) {
				for (ChiTietPhuTung chiTiet : phieu.getChiTietPhuTung()) {
					if (chiTiet == null || chiTiet.getSoLuongDaDung() <= 0) {
						continue;
					}
					PhuTung phuTungEntity = chiTiet.getPhuTung();
					String ten = phuTungEntity == null ? "" : phuTungEntity.getTenPhuTung();
					String donVi = phuTungEntity == null ? "" : phuTungEntity.getDonViTinh();
					phuTung.add(new ChiTietHoaDonIn(ten, chiTiet.getSoLuongDaDung(), donVi,
							chiTiet.getDonGia(), chiTiet.getThueSuatVAT()));
					tongPhuTung += chiTiet.tinhThanhTien();
				}
			}

			PhieuTiepNhan tiepNhan = phieu.getPhieuTiepNhan();
			Xe xe = tiepNhan == null ? null : tiepNhan.getXe();
			String bienSo = xe == null ? "" : xe.getBienSoXe();
			StringJoiner thongTinXe = new StringJoiner(" • ");
			if (xe != null) {
				themThongTin(thongTinXe, xe.getHangXe());
				themThongTin(thongTinXe, xe.getLoaiXe());
				themThongTin(thongTinXe, xe.getMauXe());
			}
			String tenThuNgan = hoaDon.getNhanVienThuNgan() == null
					? "" : hoaDon.getNhanVienThuNgan().getHoTenNV();
			String tenKyThuatVien = phieu.getNhanVienPhuTrach() == null
					? "" : phieu.getNhanVienPhuTrach().getHoTenNV();
			HoaDonIn duLieuIn = new HoaDonIn(hoaDon.getMaHoaDon(), hoaDon.getNgayLap(),
					hoaDon.getNgayThanhToan(), hoaDon.getTrangThai(), phieu.getMaPSC(),
					hoaDon.getKhachHang() == null ? "" : hoaDon.getKhachHang().getHoTenKH(),
					hoaDon.getKhachHang() == null ? "" : hoaDon.getKhachHang().getSdt(),
					bienSo, thongTinXe.toString(), tenKyThuatVien, tenThuNgan, dichVu, phuTung,
					tongDichVu, tongPhuTung, hoaDon.getTongTienTruocThue(), hoaDon.tinhTongThueGTGT(),
					hoaDon.getSoTienGiamGia(), hoaDon.getTongTienThanhToan());
			new HoaDonPreviewGUI(SwingUtilities.getWindowAncestor(this), duLieuIn).setVisible(true);
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(this, "Không thể tải dữ liệu hóa đơn: " + e.getMessage(),
					"Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
		} catch (IllegalStateException e) {
			JOptionPane.showMessageDialog(this, "Không thể tạo bản xem trước hóa đơn: " + e.getMessage(),
					"Lỗi hóa đơn", JOptionPane.ERROR_MESSAGE);
		}
	}

	private static void themThongTin(StringJoiner thongTin, String giaTri) {
		if (giaTri != null && !giaTri.trim().isEmpty()) {
			thongTin.add(giaTri.trim());
		}
	}

	// =====================================================================
	// TIÊU ĐỀ TRANG
	// =====================================================================
	private JPanel taoTieuDeTrang() {
		JPanel header = new JPanel(new BorderLayout());
		header.setOpaque(false);

		JLabel lblTitle = new JLabel("Thanh toán hóa đơn");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		header.add(lblTitle, BorderLayout.WEST);

		ActionButton btnDanhSach = new ActionButton("Danh sách hóa đơn", ActionButton.KIEU_VIEN_XANH, IMG_QUAY_LAI);
		btnDanhSach.addActionListener(e -> quayLai());
		JPanel wrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		wrap.setOpaque(false);
		wrap.add(btnDanhSach);
		header.add(wrap, BorderLayout.EAST);
		return header;
	}

	private void quayLai() {
		if (quayVeDanhSach != null) {
			quayVeDanhSach.run();
		}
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
	// THẺ 1: THÔNG TIN HÓA ĐƠN (chỉ xem)
	// =====================================================================
	private CardPanel taoTheThongTin() {
		CardPanel the = new CardPanel("Thông tin hóa đơn", "");
		the.getBody().setBorder(new EmptyBorder(16, 20, 20, 20));

		txtMaHoaDon = new Input(null, true);
		txtKhachHang = new Input(null, true);
		txtBienSo = new Input(null, true);

		JPanel hang = new JPanel(new GridLayout(1, 3, 16, 0));
		hang.setOpaque(false);
		hang.add(labeled("Mã hóa đơn", txtMaHoaDon));
		hang.add(labeled("Khách hàng / Số điện thoại", txtKhachHang));
		hang.add(labeled("Biển số / Dòng xe", txtBienSo));
		the.getBody().add(hang, BorderLayout.CENTER);
		return the;
	}

	// =====================================================================
	// THẺ 2, 3: CHI TIẾT DỊCH VỤ / PHỤ TÙNG (chỉ xem)
	// =====================================================================
	private CardPanel taoTheDichVu() {
		cardDichVu = new CardPanel("Chi tiết dịch vụ", "");
		cardDichVu.getBody().setBorder(new EmptyBorder(0, 0, 0, 0));

		modelDichVu = new DefaultTableModel(new String[] { "Mã dịch vụ", "Dịch vụ", "Số lượng",
				"Đơn giá (đ)", "Thành tiền (đ)", "Thuế GTGT (%)" }, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		tblDichVu = new BangCoThongBao(modelDichVu);
		tuyChinhBang(tblDichVu, new int[] { 120, 400, 110, 160, 170, 150 },
				new TableCellRenderer[] { new CellRenderer(true), new CellRenderer(false), new CellRenderer(false),
						new CellRenderer(false), new CellRenderer(false), new CellRenderer(false) });
		spDichVu = new JScrollPane(tblDichVu);
		spDichVu.setBorder(null);
		spDichVu.getViewport().setBackground(Color.WHITE);
		cardDichVu.getBody().add(spDichVu, BorderLayout.CENTER);
		return cardDichVu;
	}

	private CardPanel taoThePhuTung() {
		cardPhuTung = new CardPanel("Chi tiết phụ tùng", "");
		cardPhuTung.getBody().setBorder(new EmptyBorder(0, 0, 0, 0));

		modelPhuTung = new DefaultTableModel(new String[] { "Mã phụ tùng", "Phụ tùng / Vật tư", "ĐVT", "Số lượng",
				"Đơn giá (đ)", "Thành tiền (đ)", "Thuế GTGT (%)" }, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		tblPhuTung = new BangCoThongBao(modelPhuTung);
		tuyChinhBang(tblPhuTung, new int[] { 120, 360, 80, 110, 160, 170, 150 },
				new TableCellRenderer[] { new CellRenderer(true), new CellRenderer(false), new CellRenderer(false),
						new CellRenderer(false), new CellRenderer(false), new CellRenderer(false),
						new CellRenderer(false) });
		spPhuTung = new JScrollPane(tblPhuTung);
		spPhuTung.setBorder(null);
		spPhuTung.getViewport().setBackground(Color.WHITE);
		cardPhuTung.getBody().add(spPhuTung, BorderLayout.CENTER);
		return cardPhuTung;
	}

	private void hienThiDichVu() {
		modelDichVu.setRowCount(0);
		for (DichVuRow d : dsDichVu) {
			modelDichVu.addRow(new Object[] { d.ma, d.ten, d.soLuong, FMT_TIEN.format(d.donGia),
					FMT_TIEN.format(d.thanhTien()), phanTram(d.thueSuat) });
		}
		int n = Math.max(SO_DONG_TOI_THIEU, dsDichVu.size());
		spDichVu.setPreferredSize(new Dimension(100, CAO_HEADER + n * CAO_DONG));
		cardDichVu.revalidate();
		cardDichVu.repaint();
	}

	private void hienThiPhuTung() {
		modelPhuTung.setRowCount(0);
		for (PhuTungRow p : dsPhuTung) {
			modelPhuTung.addRow(new Object[] { p.ma, p.ten, p.donViTinh, p.soLuong, FMT_TIEN.format(p.donGia),
					FMT_TIEN.format(p.thanhTien()), phanTram(p.thueSuat) });
		}
		int n = Math.max(SO_DONG_TOI_THIEU, dsPhuTung.size());
		spPhuTung.setPreferredSize(new Dimension(100, CAO_HEADER + n * CAO_DONG));
		cardPhuTung.revalidate();
		cardPhuTung.repaint();
	}

	private static String phanTram(double v) {
		return FMT_PHAN_TRAM.format(v) + "%";
	}

	private static String tien(double v) {
		return FMT_TIEN.format(Math.round(v)) + " đ";
	}

	// =====================================================================
	// THẺ KHUYẾN MÃI + TỔNG HỢP THANH TOÁN
	// =====================================================================
	private JPanel taoHangKhuyenMaiVaTongHop() {
		JPanel hang = new JPanel(new GridBagLayout());
		hang.setOpaque(false);

		// --- Chương trình khuyến mãi ---
		CardPanel cardKM = new CardPanel("Chương trình khuyến mãi", "");
		cardKM.getBody().setBorder(new EmptyBorder(18, 20, 20, 20));
		cboKhuyenMai = new JComboBox<>();
		cboKhuyenMai.setFont(FONT_BODY);
		cboKhuyenMai.setBackground(Color.WHITE);
		cboKhuyenMai.addActionListener(e -> {
			if (!dangNap) {
				capNhatKhuyenMai();
			}
		});
		txtLoaiKM = new Input(null, true);
		txtGiaTriKM = new Input(null, true);

		JPanel dsKM = new JPanel(new GridBagLayout());
		dsKM.setOpaque(false);
		themDong(dsKM, labeled("Chương trình khuyến mãi", cboKhuyenMai), 0, 14);
		themDong(dsKM, labeled("Loại khuyến mãi", txtLoaiKM), 1, 14);
		themDong(dsKM, labeled("Giá trị khuyến mãi", txtGiaTriKM), 2, 0);
		cardKM.getBody().add(dsKM, BorderLayout.CENTER);

		// --- Tổng hợp thanh toán ---
		CardPanel cardTong = new CardPanel("Tổng hợp thanh toán", "");
		cardTong.getBody().setBorder(new EmptyBorder(18, 20, 20, 20));
		lblTruocThue = giaTriTien(FONT_BOLD, TITLE);
		lblThue = giaTriTien(FONT_BOLD, TITLE);
		lblGiamGia = giaTriTien(FONT_BOLD, XANH_LA);
		lblTong = giaTriTien(FONT_TITLE.deriveFont(26f), TITLE);
		cboPhuongThuc = createComboBox(HT_TIEN_MAT, HT_CHUYEN_KHOAN);

		JPanel ds = new JPanel(new GridBagLayout());
		ds.setOpaque(false);
		themDongTong(ds, 0, "Tổng tiền trước thuế", FONT_LABEL, lblTruocThue);
		themDongTong(ds, 1, "Tổng Thuế GTGT", FONT_LABEL, lblThue);
		themDongTong(ds, 2, "Giảm giá", FONT_LABEL, lblGiamGia);
		themDongTong(ds, 3, "Tổng số tiền phải thanh toán", FONT_SECTION, lblTong);

		GridBagConstraints g = new GridBagConstraints();
		g.gridx = 0;
		g.gridy = 4;
		g.gridwidth = 2;
		g.weightx = 1;
		g.fill = GridBagConstraints.HORIZONTAL;
		g.anchor = GridBagConstraints.NORTHWEST;
		g.insets = new Insets(4, 0, 0, 0);
		ds.add(labeled(batBuoc("Phương thức thanh toán"), cboPhuongThuc), g);
		cardTong.getBody().add(ds, BorderLayout.CENTER);

		GridBagConstraints g1 = new GridBagConstraints();
		g1.gridx = 0;
		g1.weightx = 4;
		g1.fill = GridBagConstraints.BOTH;
		g1.insets = new Insets(0, 0, 0, 16);
		hang.add(cardKM, g1);
		GridBagConstraints g2 = new GridBagConstraints();
		g2.gridx = 1;
		g2.weightx = 6;
		g2.fill = GridBagConstraints.BOTH;
		hang.add(cardTong, g2);
		return hang;
	}

	private static String batBuoc(String nhan) {
		return "<html>" + nhan + " <span style='color:#E53935'>*</span></html>";
	}

	private static JLabel giaTriTien(Font font, Color mau) {
		JLabel l = new JLabel("0 đ");
		l.setFont(font);
		l.setForeground(mau);
		return l;
	}

	private static void themDongTong(JPanel p, int y, String nhan, Font fontNhan, JLabel giaTri) {
		JLabel l = new JLabel(nhan);
		l.setFont(fontNhan);
		l.setForeground(TEXT_DARK);
		GridBagConstraints g = new GridBagConstraints();
		g.gridx = 0;
		g.gridy = y;
		g.weightx = 1;
		g.anchor = GridBagConstraints.WEST;
		g.insets = new Insets(0, 0, 14, 12);
		p.add(l, g);
		GridBagConstraints g2 = new GridBagConstraints();
		g2.gridx = 1;
		g2.gridy = y;
		g2.anchor = GridBagConstraints.EAST;
		g2.insets = new Insets(0, 0, 14, 0);
		p.add(giaTri, g2);
	}

	/** Đổ danh sách khuyến mãi vào ô chọn và chọn sẵn chương trình đã gắn với hóa đơn (nếu có). */
	private void napComboKhuyenMai() throws SQLException {
		DefaultComboBoxModel<KhuyenMaiRow> m = new DefaultComboBoxModel<>();
		KhuyenMaiRow khong = new KhuyenMaiRow(null);
		m.addElement(khong);
		List<KhuyenMaiRow> ds = layDanhSachKhuyenMai();
		for (KhuyenMaiRow k : ds) {
			m.addElement(k);
		}

		KhuyenMaiRow chon = khong;
		String maDaGan = thongTin == null ? null : thongTin.maChuongTrinh;
		if (maDaGan != null) {
			for (int i = 0; i < m.getSize(); i++) {
				if (maDaGan.equals(m.getElementAt(i).ma)) {
					chon = m.getElementAt(i);
				}
			}
			if (chon == khong) { // chương trình đã hết hạn nên không có trong danh sách đang áp dụng
				KhuyenMaiRow cu = layKhuyenMaiTheoMa(maDaGan);
				if (cu != null) {
					m.addElement(cu);
					chon = cu;
				}
			}
		}
		dangNap = true;
		cboKhuyenMai.setModel(m);
		cboKhuyenMai.setSelectedItem(chon);
		dangNap = false;
	}

	/** Hiện loại / giá trị của chương trình đang chọn và tính lại các tổng. */
	private void capNhatKhuyenMai() {
		KhuyenMaiRow km = (KhuyenMaiRow) cboKhuyenMai.getSelectedItem();
		boolean coKM = km != null && km.ma != null;
		txtLoaiKM.setText(coKM ? km.loai : "");
		txtGiaTriKM.setText(coKM ? km.hienGiaTri() : "");
		capNhatTong();
	}

	/** Tính tổng từ các phương thức dẫn xuất của entity HoaDon. */
	private void capNhatTong() {
		KhuyenMaiRow km = (KhuyenMaiRow) cboKhuyenMai.getSelectedItem();
		if (hoaDonHienTai != null) {
			hoaDonHienTai.setChuongTrinhKhuyenMai(km == null ? null : km.entity);
		}
		double truocThue = hoaDonHienTai == null ? 0 : hoaDonHienTai.getTongTienTruocThue();
		double thue = hoaDonHienTai == null ? 0 : hoaDonHienTai.tinhTongThueGTGT();
		double giam = hoaDonHienTai == null ? 0 : hoaDonHienTai.getSoTienGiamGia();
		tongPhaiTra = hoaDonHienTai == null ? 0 : Math.round(hoaDonHienTai.getTongTienThanhToan());

		lblTruocThue.setText(tien(truocThue));
		lblThue.setText(tien(thue));
		lblGiamGia.setText(giam > 0 ? "-" + tien(giam) : "0 đ");
		lblTong.setText(FMT_TIEN.format(tongPhaiTra) + " đ");
	}

	// =====================================================================
	// NÚT: THANH TOÁN HÓA ĐƠN / QUAY LẠI
	// =====================================================================
	private JPanel taoHangNut() {
		JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
		p.setOpaque(false);

		btnThanhToan = new NutDialog("Thanh toán hóa đơn", NutDialog.CHINH, ICON_THANH_TOAN);
		NutDialog btnQuayLai = new NutDialog("Quay lại", NutDialog.VIEN_XANH, null);
		btnThanhToan.addActionListener(e -> thanhToan());
		btnQuayLai.addActionListener(e -> quayLai());
		p.add(btnThanhToan);
		p.add(btnQuayLai);
		return p;
	}

	private void thanhToan() {
		if (thongTin == null || chiXem) {
			return;
		}
		if (maNVThuNgan.isEmpty()) {
			JOptionPane.showMessageDialog(this, "Chưa xác định thu ngân (gọi setThuNgan sau khi tạo màn hình)!",
					"Thông báo", JOptionPane.WARNING_MESSAGE);
			return;
		}
		if (dsDichVu.isEmpty() && dsPhuTung.isEmpty()) {
			JOptionPane.showMessageDialog(this, "Hóa đơn không có dịch vụ hoặc phụ tùng nào để thanh toán!",
					"Thông báo", JOptionPane.WARNING_MESSAGE);
			return;
		}
		String hinhThuc = (String) cboPhuongThuc.getSelectedItem();
		KhuyenMaiRow km = (KhuyenMaiRow) cboKhuyenMai.getSelectedItem();
		String maKM = km == null ? null : km.ma;
		BufferedImage maQR = null;
		if (HT_CHUYEN_KHOAN.equals(hinhThuc)) {
			try {
				maQR = taoMaQR(thongTin.maHoaDon, tongPhaiTra);
			} catch (IllegalArgumentException | IllegalStateException e) {
				JOptionPane.showMessageDialog(this, e.getMessage(), "Không thể tạo mã QR",
						JOptionPane.ERROR_MESSAGE);
				return;
			}
		}
		new HopThoaiThanhToan(hinhThuc, tongPhaiTra, maKM, maQR).setVisible(true);
	}

	// =====================================================================
	// POPUP: THANH TOÁN HÓA ĐƠN (tiền mặt / chuyển khoản -> thanh toán thành công)
	// =====================================================================
	private class HopThoaiThanhToan extends JDialog {
		private static final long serialVersionUID = 1L;

		private final String hinhThuc, maChuongTrinh;
		private final long tong;
		private final BufferedImage maQR;
		private boolean daThanhToan = false;

		private Input txtKhachTra, txtThoi;
		private JLabel lblCanhBao;
		private NutDialog btnXacNhan;

		HopThoaiThanhToan(String hinhThuc, long tong, String maChuongTrinh, BufferedImage maQR) {
			super(SwingUtilities.getWindowAncestor(ThanhToanHoaDonGUI.this), "Thanh toán hóa đơn",
					Dialog.ModalityType.APPLICATION_MODAL);
			this.hinhThuc = hinhThuc;
			this.tong = tong;
			this.maChuongTrinh = maChuongTrinh;
			this.maQR = maQR;
			setResizable(false);

			// Đóng popup sau khi đã thanh toán (nút hoặc dấu X) thì quay về Danh sách hóa đơn
			addWindowListener(new WindowAdapter() {
				@Override
				public void windowClosed(WindowEvent e) {
					if (daThanhToan) {
						quayLai();
					}
				}
			});

			hienBuoc(HT_CHUYEN_KHOAN.equals(hinhThuc) ? taoBuocChuyenKhoan() : taoBuocTienMat());
		}

		/** Thay nội dung popup bằng một bước mới (tiền mặt / chuyển khoản / thành công) và căn giữa lại. */
		private void hienBuoc(JPanel body) {
			JPanel root = new JPanel(new BorderLayout());
			root.setBackground(Color.WHITE);
			root.add(taoDauHop(), BorderLayout.NORTH);
			root.add(body, BorderLayout.CENTER);
			root.setPreferredSize(new Dimension(460, root.getPreferredSize().height));
			setContentPane(root);
			pack();
			setLocationRelativeTo(getOwner());
			revalidate();
			repaint();
		}

		private JPanel taoDauHop() {
			JPanel band = new JPanel(new BorderLayout());
			band.setBackground(PRIMARY_LIGHT);
			band.setBorder(new EmptyBorder(15, 22, 15, 22));
			JLabel t = new JLabel("Thanh toán hóa đơn");
			t.setFont(FONT_SECTION);
			t.setForeground(PRIMARY);
			band.add(t, BorderLayout.WEST);
			return band;
		}

		/** Khối "Mã hóa đơn" + "Tổng số tiền phải thanh toán" dùng chung cho tiền mặt và chuyển khoản. */
		private JPanel taoThongTinChung() {
			JPanel p = new JPanel();
			p.setOpaque(false);
			p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

			JLabel nhan = new JLabel("Mã hóa đơn");
			nhan.setFont(FONT_LABEL);
			nhan.setForeground(TEXT_MUTED);
			nhan.setAlignmentX(Component.LEFT_ALIGNMENT);
			JLabel ma = new JLabel(thongTin == null ? "" : thongTin.maHoaDon);
			ma.setFont(new Font(FONT_NAME, Font.BOLD, 15));
			ma.setForeground(PRIMARY);
			ma.setBorder(new EmptyBorder(8, 0, 0, 0));
			ma.setAlignmentX(Component.LEFT_ALIGNMENT);

			JPanel dong = new JPanel(new BorderLayout());
			dong.setOpaque(false);
			dong.setBorder(new EmptyBorder(24, 0, 0, 0));
			dong.setAlignmentX(Component.LEFT_ALIGNMENT);
			JLabel lblNhan = new JLabel("Tổng số tiền phải thanh toán");
			lblNhan.setFont(new Font(FONT_NAME, Font.BOLD, 15));
			lblNhan.setForeground(TEXT_DARK);
			JLabel lblTien = new JLabel(FMT_TIEN.format(tong) + " đ");
			lblTien.setFont(FONT_TITLE.deriveFont(26f));
			lblTien.setForeground(TITLE);
			dong.add(lblNhan, BorderLayout.WEST);
			dong.add(lblTien, BorderLayout.EAST);

			p.add(nhan);
			p.add(ma);
			p.add(dong);
			return p;
		}

		private JPanel hangNutXacNhan() {
			btnXacNhan = new NutDialog("Xác nhận thanh toán", NutDialog.CHINH, ICON_XAC_NHAN);
			NutDialog btnHuy = new NutDialog("Hủy", NutDialog.VIEN_XAM, ICON_DONG);
			btnXacNhan.addActionListener(e -> xacNhan());
			btnHuy.addActionListener(e -> dispose());
			JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
			p.setOpaque(false);
			p.add(btnXacNhan);
			p.add(btnHuy);
			return p;
		}

		// ---------- Bước: tiền mặt ----------
		private JPanel taoBuocTienMat() {
			JPanel p = new JPanel();
			p.setOpaque(false);
			p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
			p.setBorder(new EmptyBorder(20, 22, 22, 22));

			JPanel chung = taoThongTinChung();
			chung.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(chung);
			p.add(Box.createVerticalStrut(24));

			txtKhachTra = new Input(null, false);
			txtThoi = new Input(null, true);
			JPanel pKhach = labeled("Số tiền khách trả (đ)", txtKhachTra, 42);
			pKhach.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(pKhach);
			p.add(Box.createVerticalStrut(10));

			// Gợi ý: đúng số tiền, làm tròn trăm nghìn, làm tròn triệu
			Set<Long> goiY = new LinkedHashSet<>();
			if (tong > 0) {
				goiY.add(tong);
				goiY.add(lamTronLen(tong, 100_000L));
				goiY.add(lamTronLen(tong, 1_000_000L));
			}
			JPanel hangGoiY = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
			hangGoiY.setOpaque(false);
			hangGoiY.setBorder(new EmptyBorder(0, -10, 0, 0));
			hangGoiY.setAlignmentX(Component.LEFT_ALIGNMENT);
			for (long v : goiY) {
				NutGoiY n = new NutGoiY(FMT_TIEN.format(v) + " đ");
				n.addActionListener(e -> {
					txtKhachTra.setText(FMT_TIEN.format(v));
					tinhTienThoi();
				});
				hangGoiY.add(n);
			}
			p.add(hangGoiY);
			p.add(Box.createVerticalStrut(10));

			JPanel pThoi = labeled("Số tiền phải thối (đ)", txtThoi, 42);
			pThoi.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(pThoi);

			lblCanhBao = new JLabel(" ");
			lblCanhBao.setFont(FONT_LABEL);
			lblCanhBao.setForeground(DO_CANH_BAO);
			lblCanhBao.setBorder(new EmptyBorder(8, 2, 8, 0));
			lblCanhBao.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(lblCanhBao);

			JPanel nut = hangNutXacNhan();
			nut.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(nut);

			txtKhachTra.getDocument().addDocumentListener(new DocumentListener() {
				@Override
				public void insertUpdate(DocumentEvent e) {
					tinhTienThoi();
				}

				@Override
				public void removeUpdate(DocumentEvent e) {
					tinhTienThoi();
				}

				@Override
				public void changedUpdate(DocumentEvent e) {
					tinhTienThoi();
				}
			});
			// Rời ô thì định dạng lại có dấu phân cách hàng nghìn
			txtKhachTra.addFocusListener(new FocusAdapter() {
				@Override
				public void focusLost(FocusEvent e) {
					long v = docSo(txtKhachTra.getText());
					if (v > 0) {
						txtKhachTra.setText(FMT_TIEN.format(v));
					}
				}
			});
			tinhTienThoi();
			return p;
		}

		private final Color DO_CANH_BAO = new Color(214, 40, 40);

		private long lamTronLen(long v, long don) {
			return ((v + don - 1) / don) * don;
		}

		/** Đọc số nguyên từ chuỗi (bỏ mọi ký tự không phải chữ số); rỗng -> 0. */
		private long docSo(String s) {
			String d = s == null ? "" : s.replaceAll("\\D", "");
			if (d.isEmpty()) {
				return 0;
			}
			return d.length() > 15 ? Long.MAX_VALUE / 4 : Long.parseLong(d);
		}

		/** Tính số tiền phải thối; chỉ cho "Xác nhận thanh toán" khi khách trả đủ. */
		private void tinhTienThoi() {
			long khach = docSo(txtKhachTra.getText());
			boolean coNhap = !txtKhachTra.getText().trim().isEmpty();
			if (!coNhap) {
				txtThoi.setText("");
				lblCanhBao.setText(" ");
				btnXacNhan.setEnabled(false);
			} else if (khach < tong) {
				txtThoi.setText("");
				lblCanhBao.setText("Số tiền khách trả chưa đủ (còn thiếu " + FMT_TIEN.format(tong - khach) + " đ).");
				btnXacNhan.setEnabled(false);
			} else {
				txtThoi.setText(FMT_TIEN.format(khach - tong));
				lblCanhBao.setText(" ");
				btnXacNhan.setEnabled(true);
			}
		}

		// ---------- Bước: chuyển khoản (mã QR) ----------
		private JPanel taoBuocChuyenKhoan() {
			JPanel p = new JPanel();
			p.setOpaque(false);
			p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
			p.setBorder(new EmptyBorder(20, 22, 22, 22));

			JPanel chung = taoThongTinChung();
			chung.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(chung);
			p.add(Box.createVerticalStrut(22));

			KhungQR khung = new KhungQR(maQR);
			JPanel wrapQR = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
			wrapQR.setOpaque(false);
			wrapQR.setAlignmentX(Component.LEFT_ALIGNMENT);
			wrapQR.add(khung);
			p.add(wrapQR);
			p.add(Box.createVerticalStrut(22));

			JPanel nut = hangNutXacNhan();
			nut.setAlignmentX(Component.LEFT_ALIGNMENT);
			p.add(nut);
			return p;
		}

		// ---------- Bước: thanh toán thành công ----------
		private JPanel taoBuocThanhCong() {
			JPanel p = new JPanel();
			p.setOpaque(false);
			p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
			p.setBorder(new EmptyBorder(24, 22, 24, 22));

			DauTichXanh dau = new DauTichXanh();
			dau.setAlignmentX(Component.CENTER_ALIGNMENT);
			JLabel lbl = new JLabel("Thanh toán thành công");
			lbl.setFont(FONT_TITLE.deriveFont(22f));
			lbl.setForeground(TITLE);
			lbl.setBorder(new EmptyBorder(26, 0, 18, 0));
			lbl.setAlignmentX(Component.CENTER_ALIGNMENT);

			NutDialog btnHoanThanh = new NutDialog("Hoàn thành", NutDialog.CHINH, ICON_XAC_NHAN);
			NutDialog btnIn = new NutDialog("In hóa đơn", NutDialog.VIEN_XAM, ICON_IN);
			btnHoanThanh.addActionListener(e -> dispose());
			btnIn.addActionListener(e -> {
				inHoaDon(thongTin == null ? "" : thongTin.maHoaDon);
				dispose();
			});
			JPanel nut = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
			nut.setOpaque(false);
			nut.setAlignmentX(Component.CENTER_ALIGNMENT);
			nut.add(btnHoanThanh);
			nut.add(btnIn);

			p.add(dau);
			p.add(lbl);
			p.add(nut);
			return p;
		}

		/** Xác nhận thanh toán: lưu vào CSDL rồi chuyển sang bước "Thanh toán thành công". */
		private void xacNhan() {
			if (HT_TIEN_MAT.equals(hinhThuc) && docSo(txtKhachTra.getText()) < tong) {
				JOptionPane.showMessageDialog(this, "Số tiền khách trả chưa đủ!", "Thông báo",
						JOptionPane.WARNING_MESSAGE);
				return;
			}
			try {
				if (thanhToanHoaDon(thongTin.maHoaDon, hinhThuc, maChuongTrinh, maNVThuNgan)) {
					daThanhToan = true;
					hienBuoc(taoBuocThanhCong());
				} else {
					JOptionPane.showMessageDialog(this,
							"Hóa đơn đã được thanh toán hoặc không còn ở trạng thái chờ thanh toán. Hãy tải lại danh sách.",
							"Không thể thanh toán", JOptionPane.WARNING_MESSAGE);
				}
			} catch (SQLException | IllegalArgumentException e) {
				JOptionPane.showMessageDialog(this,
						"Thanh toán thất bại: " + e.getMessage(),
						"Lỗi", JOptionPane.ERROR_MESSAGE);
			}
		}
	}

	// =====================================================================
	// THÀNH PHẦN VẼ RIÊNG
	// =====================================================================

	/** Khung chứa ảnh mã QR; chưa có ảnh thì hiện khung nét đứt (xem hàm taoMaQR). */
	private static class KhungQR extends JComponent {
		private static final long serialVersionUID = 1L;
		private final BufferedImage anh;

		KhungQR(BufferedImage anh) {
			this.anh = anh;
			setPreferredSize(new Dimension(250, 250));
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, getWidth(), getHeight());
			if (anh != null) {
				g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
				g2.drawImage(anh, 0, 0, getWidth(), getHeight(), null);
			} else {
				g2.setColor(new Color(150, 155, 165));
				g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
						new float[] { 4f, 4f }, 0f));
				g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
				String s = "Mã QR chuyển khoản";
				g2.setFont(FONT_BODY);
				FontMetrics fm = g2.getFontMetrics();
				g2.setColor(TEXT_MUTED);
				g2.drawString(s, (getWidth() - fm.stringWidth(s)) / 2, getHeight() / 2 + fm.getAscent() / 2);
			}
			g2.dispose();
		}
	}

	/** Dấu tích trắng trong hình tròn xanh lá (thanh toán thành công). */
	private static class DauTichXanh extends JComponent {
		private static final long serialVersionUID = 1L;

		DauTichXanh() {
			setPreferredSize(new Dimension(150, 150));
			setMaximumSize(new Dimension(150, 150));
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(XANH_LA);
			g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
			g2.setColor(Color.WHITE);
			g2.setStroke(new BasicStroke(13f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g2.drawLine(44, 78, 66, 100);
			g2.drawLine(66, 100, 108, 52);
			g2.dispose();
		}
	}

	/** Nút gợi ý số tiền (nền trắng, viền xám, chữ xanh). */
	private static class NutGoiY extends JButton {
		private static final long serialVersionUID = 1L;
		private boolean hover = false;

		NutGoiY(String text) {
			super(text);
			setFont(FONT_BOLD);
			setForeground(PRIMARY);
			setFocusPainted(false);
			setBorderPainted(false);
			setContentAreaFilled(false);
			setOpaque(false);
			setBorder(new EmptyBorder(0, 14, 0, 14));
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
			Dimension d = super.getPreferredSize();
			return new Dimension(d.width, 36);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(hover ? new Color(238, 244, 252) : Color.WHITE);
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
			g2.setColor(new Color(175, 185, 200));
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/**
	 * Nút tự vẽ cả chữ và icon để hỗ trợ trạng thái vô hiệu hóa (xám). iconPath = null thì không có icon.
	 * CHINH: nền xanh, chữ trắng; VIEN_XANH: nền trắng, chữ xanh; VIEN_XAM: nền xám nhạt, chữ xám đậm.
	 */
	private static class NutDialog extends JButton {
		private static final long serialVersionUID = 1L;
		static final int CHINH = 0;
		static final int VIEN_XANH = 1;
		static final int VIEN_XAM = 2;

		private final String nhan;
		private final int kieu;
		private final SlotIcon icon; // có thể null
		private boolean hover = false;

		NutDialog(String nhan, int kieu, String iconPath) {
			super();
			this.nhan = nhan;
			this.kieu = kieu;
			this.icon = iconPath == null ? null
					: new SlotIcon(iconPath, 16, 16,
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
			int icoW = icon == null ? 0 : 16 + 8;
			return new Dimension(fm.stringWidth(nhan) + icoW + 40, 40);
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
			int icoW = icon == null ? 0 : 16 + 8;
			int noiDung = icoW + fm.stringWidth(nhan);
			int x = (getWidth() - noiDung) / 2;
			if (icon != null) {
				icon.paintIcon(this, g2, x, (getHeight() - 16) / 2);
			}
			g2.setFont(getFont());
			g2.setColor(chu);
			g2.drawString(nhan, x + icoW, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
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
}
