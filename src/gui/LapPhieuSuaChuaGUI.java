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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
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

import business.LapPhieuSuaChuaBUS;
import entity.ChiTietDichVu;
import entity.ChiTietPhuTung;
import entity.DichVu;
import entity.PhieuTiepNhan;
import entity.PhuTung;

/**
 * Màn hình LẬP PHIẾU SỬA CHỮA của kỹ thuật viên (JPanel) - nhúng vào CardLayout của TrangChuKyThuatVienGUI.
 *
 * LUỒNG: DanhSachCongViecGUI -> thẻ vàng "Chờ bắt đầu" (PhieuTiepNhan "Đã phân công") -> nút "Lập phiếu sửa chữa"
 * -> gọi {@link #napPhieuTiepNhan(String)} rồi hiển thị màn hình này (refresh() tải thông tin phiếu tiếp nhận).
 *
 * Gồm (giống ảnh mẫu):
 *  1. "Thông tin tiếp nhận & Phân công": chỉ xem (không sửa) - Phiếu tiếp nhận, Khách hàng, Kỹ thuật viên phụ trách,
 *     Phiếu sửa chữa (mã mới), Biển số / Dòng xe, Loại xe, Yêu cầu khách hàng
 *  2. "Dịch vụ / Công việc thực hiện": mặc định rỗng; "Thêm dịch vụ" mở popup chọn dịch vụ + số lượng
 *  3. "Phụ tùng / Vật tư dự kiến": mặc định rỗng; "Thêm phụ tùng" mở popup chọn phụ tùng + số lượng
 *     (đơn giá và thuế GTGT lấy theo dịch vụ / phụ tùng trong CSDL; thành tiền = đơn giá x số lượng;
 *      cột Thao tác có "Xóa"; bảng tự dãn dài khi thêm dòng)
 *  4. "Ghi chú sửa chữa": phải tích cả 2 ô thì nút "Lập phiếu sửa chữa" mới dùng được
 *  5. "Dự toán chi phí": tiền dịch vụ + phụ tùng (trước thuế), tổng thuế GTGT, tổng tiền dự kiến (sau thuế)
 *
 * Nhấn "Lập phiếu sửa chữa" sẽ tạo PhieuSuaChua mới trạng thái "Đang sửa chữa" (PhieuSuaChua).
 *
 * Dữ liệu được nạp và lưu qua BUS/DAO; không có dữ liệu mẫu.
 */
public class LapPhieuSuaChuaGUI extends JPanel {
	private static final long serialVersionUID = 1L;

	// =====================================================================
	// ICON CỦA MÀN HÌNH NÀY - TỰ NHẬP ĐƯỜNG DẪN VÀO GIỮA CẶP DẤU "".
	// Ví dụ: "/images/icon_xoa.png" hoặc chỉ "icon_xoa.png" (tự hiểu là nằm trong /images/).
	// Để rỗng thì hiện khung viền nét đứt. (Các icon dùng chung như IMG_THEM, IMG_DAT_LAI... nằm trong UITheme.)
	// =====================================================================
	private static final String ICON_XOA = "/images/icon_xoa.png"; // TODO: icon thùng rác (màu đỏ) ở cột Thao tác
	private static final String ICON_XAC_NHAN = "/images/icon_check.png"; // TODO: icon dấu tích ở nút "Lập phiếu sửa chữa"
	private static final String ICON_DONG = "/images/icon_dong.png"; // TODO: icon dấu X ở nút "Hủy" và "Đóng"

	private static final int CAO_DONG = 58;
	private static final int CAO_HEADER = 40;
	private static final int SO_DONG_TOI_THIEU = 2;
	private static final int PAD_TRAI = 16;
	private static final int NUT = 32;
	private static final int COL_XOA_DICH_VU = 6;
	private static final int COL_XOA_PHU_TUNG = 7;
	private static final Color DASH = new Color(150, 155, 165);

	private static final String GHI_CHU_1 = "Đã báo giá chi phí dự kiến cho khách hàng.";
	private static final String GHI_CHU_2 = "Khách hàng đồng ý với khoản báo giá trên.";

	private static final NumberFormat FMT_TIEN = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
	private static final NumberFormat FMT_PHAN_TRAM = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
	static {
		FMT_PHAN_TRAM.setMaximumFractionDigits(2);
	}
	private static final Border O_BANG = new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(236, 240, 245)),
			new EmptyBorder(0, PAD_TRAI, 0, 8));

	/** Thông tin phiếu tiếp nhận được nạp qua BUS và chỉ hiển thị. */
	private static class ThongTinRow {
		final String maPTN, tenKhach, sdtKhach, maNVKyThuat, tenNVKyThuat, bienSo, hangXe, loaiXe, yeuCau;

		ThongTinRow(String maPTN, String tenKhach, String sdtKhach, String maNVKyThuat, String tenNVKyThuat,
				String bienSo, String hangXe, String loaiXe, String yeuCau) {
			this.maPTN = maPTN;
			this.tenKhach = tenKhach == null ? "" : tenKhach;
			this.sdtKhach = sdtKhach == null ? "" : sdtKhach;
			this.maNVKyThuat = maNVKyThuat;
			this.tenNVKyThuat = tenNVKyThuat == null ? "" : tenNVKyThuat;
			this.bienSo = bienSo == null ? "" : bienSo;
			this.hangXe = hangXe == null ? "" : hangXe;
			this.loaiXe = loaiXe == null ? "" : loaiXe;
			this.yeuCau = yeuCau == null ? "" : yeuCau;
		}
	}

	/** Một dịch vụ có thể chọn (đơn giá, thuế lấy từ CSDL). */
	private static class DichVuChon {
		final String ma, ten;
		final double donGia, thueSuat;

		DichVuChon(String ma, String ten, double donGia, double thueSuat) {
			this.ma = ma;
			this.ten = ten;
			this.donGia = donGia;
			this.thueSuat = thueSuat;
		}

		@Override
		public String toString() {
			return ma + " - " + ten;
		}
	}

	/** Một phụ tùng có thể chọn (đơn giá, thuế lấy từ CSDL). */
	private static class PhuTungChon {
		final String ma, ten, donViTinh;
		final double donGia, thueSuat;

		PhuTungChon(String ma, String ten, String donViTinh, double donGia, double thueSuat) {
			this.ma = ma;
			this.ten = ten;
			this.donViTinh = donViTinh == null ? "" : donViTinh;
			this.donGia = donGia;
			this.thueSuat = thueSuat;
		}

		@Override
		public String toString() {
			return ma + " - " + ten;
		}
	}

	/** Một dòng dịch vụ đã thêm vào phiếu (một dòng ChiTietDichVu). */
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

	/** Một dòng phụ tùng đã thêm vào phiếu (một dòng ChiTietPhuTung, soLuong = số lượng dự kiến). */
	private static class PhuTungRow {
		final String ma, ten, donViTinh;
		final int soLuong;
		final double donGia, thueSuat;

		PhuTungRow(String ma, String ten, String donViTinh, int soLuong, double donGia, double thueSuat) {
			this.ma = ma;
			this.ten = ten;
			this.donViTinh = donViTinh;
			this.soLuong = soLuong;
			this.donGia = donGia;
			this.thueSuat = thueSuat;
		}

		double thanhTien() {
			return donGia * soLuong;
		}
	}

	private final Runnable quayVeDanhSach;
	private final LapPhieuSuaChuaBUS lapPhieuSuaChuaBUS = new LapPhieuSuaChuaBUS();
	private String maNVKyThuatDangNhap = "";
	private String maPTNHienTai = null;
	private ThongTinRow thongTin = null;
	private String maPSCMoi = "";
	private final List<DichVuRow> dsDichVu = new ArrayList<>();
	private final List<PhuTungRow> dsPhuTung = new ArrayList<>();

	// ---- Thông tin ----
	private Input txtPhieuTiepNhan, txtKhachHang, txtKyThuat, txtPhieuSuaChua, txtBienSo, txtLoaiXe;
	private JTextArea txtYeuCau;

	// ---- Dịch vụ ----
	private CardPanel cardDichVu;
	private BangCoThongBao tblDichVu;
	private DefaultTableModel modelDichVu;
	private JScrollPane spDichVu;
	private JLabel lblTongDichVu;

	// ---- Phụ tùng ----
	private CardPanel cardPhuTung;
	private BangCoThongBao tblPhuTung;
	private DefaultTableModel modelPhuTung;
	private JScrollPane spPhuTung;
	private JLabel lblTongPhuTung;

	// ---- Ghi chú + dự toán ----
	private OTich otich1, otich2;
	private JLabel lblTruocThue, lblThue, lblSauThue;
	private NutDialog btnLap;

	/**
	 * @param quayVeDanhSach hành động quay về DanhSachCongViecGUI (dùng cho nút "Hủy" và sau khi lập phiếu xong)
	 */
	public LapPhieuSuaChuaGUI(Runnable quayVeDanhSach) {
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
		themDong(cacThe, taoHangGhiChuVaDuToan(), 3, 16);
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
	 * Chọn phiếu tiếp nhận cần lập phiếu sửa chữa (chỉ ghi nhớ mã). Thông tin được tải khi màn hình hiển thị (refresh()).
	 * @param maPTN mã phiếu tiếp nhận (lấy từ thẻ vàng ở DanhSachCongViecGUI)
	 */
	public void napPhieuTiepNhan(String maPTN) {
		this.maPTNHienTai = maPTN;
	}

	public void setKyThuatVien(String maNV) {
		this.maNVKyThuatDangNhap = maNV == null ? "" : maNV.trim();
	}

	/**
	 * Gọi mỗi khi chuyển sang màn hình này: tải thông tin phiếu tiếp nhận đã chọn, sinh mã phiếu sửa chữa mới và
	 * đưa phần nhập (dịch vụ, phụ tùng, ghi chú) về trạng thái rỗng.
	 */
	public void refresh() {
		thongTin = null;
		maPSCMoi = "";
		if (maPTNHienTai != null && !maPTNHienTai.isEmpty()) {
			try {
				thongTin = layThongTinPhieuTiepNhan(maPTNHienTai);
				if (thongTin != null) {
					maPSCMoi = lapPhieuSuaChuaBUS.taoMaPhieuSuaChuaMoi(LocalDate.now());
				}
			} catch (SQLException e) {
				hienLoiCSDL("Không thể tải thông tin phiếu tiếp nhận", e);
			}
		}
		if (thongTin != null) {
			txtPhieuTiepNhan.setText(thongTin.maPTN);
			txtKhachHang.setText(thongTin.tenKhach + " • " + thongTin.sdtKhach);
			txtKyThuat.setText(thongTin.tenNVKyThuat + " • " + thongTin.maNVKyThuat);
			txtBienSo.setText(thongTin.bienSo + " • " + thongTin.hangXe);
			txtLoaiXe.setText(thongTin.loaiXe);
			txtYeuCau.setText(thongTin.yeuCau);
			txtPhieuSuaChua.setText(maPSCMoi);
		} else {
			txtPhieuTiepNhan.setText("");
			txtKhachHang.setText("");
			txtKyThuat.setText("");
			txtBienSo.setText("");
			txtLoaiXe.setText("");
			txtYeuCau.setText("");
			maPSCMoi = "";
			txtPhieuSuaChua.setText("");
		}
		datLaiNoiDung();
	}

	// =====================================================================
	// TRUY CẬP DỮ LIỆU QUA BUS
	// =====================================================================

	/**
	 * Thông tin phiếu tiếp nhận; null nếu không tìm thấy.
	 * Gợi ý: PhieuTiepNhan WHERE maPTN = ?  JOIN KhachHang (maKH) -> hoTenKH, sdt;
	 *        JOIN Xe (bienSoXe) -> bienSoXe, hangXe, loaiXe; JOIN NhanVien (maNVKyThuatPhuTrach) -> maNV, hoTenNV;
	 *        yeuCauKhachHang.
	 */
	private ThongTinRow layThongTinPhieuTiepNhan(String maPTN) throws SQLException {
		PhieuTiepNhan ptn = lapPhieuSuaChuaBUS.layThongTinPhieuTiepNhan(maPTN, maNVKyThuatDangNhap);
		if (ptn == null) {
			return null;
		}
		return new ThongTinRow(ptn.getMaPTN(), ptn.getKhachHang().getHoTenKH(), ptn.getKhachHang().getSdt(),
				ptn.getKyThuatVienPhuTrach().getMaNV(), ptn.getKyThuatVienPhuTrach().getHoTenNV(),
				ptn.getXe().getBienSoXe(), ptn.getXe().getHangXe(), ptn.getXe().getLoaiXe(),
				ptn.getYeuCauKhachHang());
	}

	/**
	 * Danh sách dịch vụ để chọn (đơn giá và thuế GTGT lấy theo giá hiện tại).
	 * Gợi ý: SELECT maDichVu, tenDichVu, donGiaHienTai, thueSuatVAT FROM DichVu ORDER BY tenDichVu.
	 */
	private List<DichVuChon> layDanhSachDichVu() throws SQLException {
		List<DichVuChon> ds = new ArrayList<>();
		for (DichVu dichVu : lapPhieuSuaChuaBUS.layDanhSachDichVu()) {
			ds.add(new DichVuChon(dichVu.getMaDichVu(), dichVu.getTenDichVu(),
					dichVu.getDonGiaHienTai(), dichVu.getThueSuatVAT()));
		}
		return ds;
	}

	/**
	 * Danh sách phụ tùng để chọn (đơn giá và thuế GTGT lấy theo giá hiện tại).
	 * Gợi ý: SELECT maPhuTung, tenPhuTung, donViTinh, donGiaHienTai, thueSuatVAT FROM PhuTung ORDER BY tenPhuTung.
	 */
	private List<PhuTungChon> layDanhSachPhuTung() throws SQLException {
		List<PhuTungChon> ds = new ArrayList<>();
		for (PhuTung phuTung : lapPhieuSuaChuaBUS.layDanhSachPhuTung()) {
			ds.add(new PhuTungChon(phuTung.getMaPhuTung(), phuTung.getTenPhuTung(),
					phuTung.getDonViTinh(), phuTung.getDonGiaHienTai(), phuTung.getThueSuatVAT()));
		}
		return ds;
	}

	/**
	 * Lập phiếu sửa chữa mới. PHẢI chạy trong MỘT transaction:
	 *  1) INSERT PhieuSuaChua (maPSC, ngayLapPhieu = GETDATE(), trangThai = N'Đang sửa chữa', maPTN, maNVPhuTrach)
	 *  2) INSERT ChiTietDichVu cho từng dịch vụ: (maPSC, maDichVu, soLuong, donGia, thueSuatVAT,
	 *     trangThai = N'Chưa thực hiện')
	 *  3) INSERT ChiTietPhuTung cho từng phụ tùng: (maPSC, maPhuTung, soLuongDuKien = soLuong, donGia,
	 *     thueSuatVAT, soLuongDaDung = 0, soLuongCapPhat = 0)
	 *  4) UPDATE PhieuTiepNhan SET trangThai = N'Đã lập phiếu sửa chữa' WHERE maPTN = ?
	 *     (tránh lập trùng: maPTN trong PhieuSuaChua là UNIQUE)
	 * donGia và thueSuatVAT lưu theo giá trị tại thời điểm lập phiếu (đã có trong từng dòng).
	 * @return true nếu lập thành công
	 */
	private boolean lapPhieuSuaChua(String maPSC, String maPTN, String maNVPhuTrach, List<DichVuRow> dichVu,
			List<PhuTungRow> phuTung) throws SQLException {
		List<ChiTietDichVu> chiTietDichVu = new ArrayList<>();
		for (DichVuRow row : dichVu) {
			chiTietDichVu.add(new ChiTietDichVu(null, new DichVu(row.ma), row.soLuong, row.donGia,
					row.thueSuat, null, null, "Chưa thực hiện"));
		}
		List<ChiTietPhuTung> chiTietPhuTung = new ArrayList<>();
		for (PhuTungRow row : phuTung) {
			chiTietPhuTung.add(new ChiTietPhuTung(null,
					new PhuTung(row.ma, row.ten, row.donViTinh, row.donGia, row.thueSuat, null, new ArrayList<>()),
					row.soLuong, row.donGia, row.thueSuat, 0, 0));
		}
		return lapPhieuSuaChuaBUS.lapPhieuSuaChua(maPSC, maPTN, maNVPhuTrach, chiTietDichVu, chiTietPhuTung);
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
		JLabel lblTitle = new JLabel("Lập phiếu sửa chữa");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		JLabel lblSub = new JLabel("Lập dự toán sửa chữa, dự tính chi phí và báo giá khách hàng.");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);
		header.add(tieuDe, BorderLayout.WEST);

		ActionButton btnQuayLai = new ActionButton("Danh sách công việc", ActionButton.KIEU_VIEN_XANH,
				IMG_QUAY_LAI);
		btnQuayLai.addActionListener(e -> {
			if (quayVeDanhSach != null) {
				quayVeDanhSach.run();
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
	// THẺ 1: THÔNG TIN TIẾP NHẬN & PHÂN CÔNG (chỉ xem)
	// =====================================================================
	private CardPanel taoTheThongTin() {
		CardPanel the = new CardPanel("Thông tin tiếp nhận & Phân công", "");
		the.getBody().setBorder(new EmptyBorder(16, 20, 20, 20));

		txtPhieuTiepNhan = new Input(null, true);
		txtKhachHang = new Input(null, true);
		txtKyThuat = new Input(null, true);
		txtPhieuSuaChua = new Input(null, true);
		txtBienSo = new Input(null, true);
		txtLoaiXe = new Input(null, true);

		txtYeuCau = new JTextArea(3, 20);
		txtYeuCau.setFont(FONT_BODY);
		txtYeuCau.setLineWrap(true);
		txtYeuCau.setWrapStyleWord(true);
		txtYeuCau.setEditable(false);
		txtYeuCau.setFocusable(false);
		txtYeuCau.setBackground(READONLY_BG);
		txtYeuCau.setBorder(new EmptyBorder(10, 12, 10, 12));
		JScrollPane spYeuCau = new JScrollPane(txtYeuCau);
		spYeuCau.setBorder(new LineBorder(BORDER, 1, true));

		JPanel hang1 = new JPanel(new GridLayout(1, 3, 16, 0));
		hang1.setOpaque(false);
		hang1.add(labeled("Phiếu tiếp nhận", txtPhieuTiepNhan));
		hang1.add(labeled("Khách hàng", txtKhachHang));
		hang1.add(labeled("Kỹ thuật viên phụ trách", txtKyThuat));

		JPanel hang2 = new JPanel(new GridLayout(1, 3, 16, 0));
		hang2.setOpaque(false);
		hang2.add(labeled("Phiếu sửa chữa", txtPhieuSuaChua));
		hang2.add(labeled("Biển số / Dòng xe", txtBienSo));
		hang2.add(labeled("Loại xe", txtLoaiXe));

		JPanel luoi = new JPanel(new GridBagLayout());
		luoi.setOpaque(false);
		themDong(luoi, hang1, 0, 12);
		themDong(luoi, hang2, 1, 12);
		themDong(luoi, labeled("Yêu cầu khách hàng", spYeuCau, 72), 2, 0);

		the.getBody().add(luoi, BorderLayout.CENTER);
		return the;
	}

	// =====================================================================
	// THẺ 2: DỊCH VỤ / CÔNG VIỆC THỰC HIỆN
	// =====================================================================
	private CardPanel taoTheDichVu() {
		cardDichVu = new CardPanel("Dịch vụ / Công việc thực hiện", "");
		cardDichVu.getBody().setBorder(new EmptyBorder(0, 0, 0, 0));

		modelDichVu = new DefaultTableModel(new String[] { "Mã dịch vụ", "Nội dung thực hiện", "Số lượng",
				"Đơn giá (đ)", "Thành tiền (đ)", "Thuế GTGT (%)", "Thao tác" }, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		tblDichVu = new BangCoThongBao(modelDichVu);
		tuyChinhBang(tblDichVu, new int[] { 110, 330, 100, 140, 160, 140, 110 },
				new TableCellRenderer[] { new CellRenderer(true), new CellRenderer(false), new CellRenderer(false),
						new CellRenderer(false), new CellRenderer(false), new CellRenderer(false),
						new XoaRenderer(new SlotIcon(ICON_XOA, 16, 16, DASH)) });
		themSuKienXoa(tblDichVu, COL_XOA_DICH_VU, true);

		spDichVu = new JScrollPane(tblDichVu);
		spDichVu.setBorder(null);
		spDichVu.getViewport().setBackground(Color.WHITE);
		cardDichVu.getBody().add(spDichVu, BorderLayout.CENTER);

		lblTongDichVu = new JLabel("Tổng tiền dịch vụ (trước thuế): 0 đ");
		cardDichVu.getBody().add(taoChanThe("Thêm dịch vụ", lblTongDichVu, e -> themDichVu()), BorderLayout.SOUTH);
		return cardDichVu;
	}

	// =====================================================================
	// THẺ 3: PHỤ TÙNG / VẬT TƯ DỰ KIẾN
	// =====================================================================
	private CardPanel taoThePhuTung() {
		cardPhuTung = new CardPanel("Phụ tùng / Vật tư dự kiến", "Giá bán theo danh mục hiện hành");
		cardPhuTung.getBody().setBorder(new EmptyBorder(0, 0, 0, 0));

		modelPhuTung = new DefaultTableModel(new String[] { "Mã phụ tùng", "Tên phụ tùng", "ĐVT", "Số lượng",
				"Đơn giá (đ)", "Thành tiền (đ)", "Thuế GTGT (%)", "Thao tác" }, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		tblPhuTung = new BangCoThongBao(modelPhuTung);
		tuyChinhBang(tblPhuTung, new int[] { 110, 300, 80, 100, 140, 160, 140, 110 },
				new TableCellRenderer[] { new CellRenderer(true), new CellRenderer(false), new CellRenderer(false),
						new CellRenderer(false), new CellRenderer(false), new CellRenderer(false),
						new CellRenderer(false), new XoaRenderer(new SlotIcon(ICON_XOA, 16, 16, DASH)) });
		themSuKienXoa(tblPhuTung, COL_XOA_PHU_TUNG, false);

		spPhuTung = new JScrollPane(tblPhuTung);
		spPhuTung.setBorder(null);
		spPhuTung.getViewport().setBackground(Color.WHITE);
		cardPhuTung.getBody().add(spPhuTung, BorderLayout.CENTER);

		lblTongPhuTung = new JLabel("Tổng tiền phụ tùng (trước thuế): 0 đ");
		cardPhuTung.getBody().add(taoChanThe("Thêm phụ tùng", lblTongPhuTung, e -> themPhuTung()),
				BorderLayout.SOUTH);
		return cardPhuTung;
	}

	/** Chân thẻ bảng: nút "+ Thêm ..." bên trái, dòng tổng tiền in đậm bên phải. */
	private JPanel taoChanThe(String nhanNut, JLabel lblTong, java.awt.event.ActionListener hanhDong) {
		ActionButton btn = new ActionButton(nhanNut, ActionButton.KIEU_VIEN_XANH, "/images/icon_plus_xanh.png");
		btn.addActionListener(hanhDong);
		lblTong.setFont(FONT_SECTION);
		lblTong.setForeground(TITLE);

		JPanel p = new JPanel(new BorderLayout());
		p.setOpaque(false);
		p.setBorder(new EmptyBorder(16, 16, 16, 16));
		JPanel trai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		trai.setOpaque(false);
		trai.add(btn);
		p.add(trai, BorderLayout.WEST);
		p.add(lblTong, BorderLayout.EAST);
		return p;
	}

	/** Bấm vào nút "Xóa" (thùng rác) ở cột Thao tác thì xóa dòng tương ứng. */
	private void themSuKienXoa(JTable t, int colXoa, boolean laDichVu) {
		t.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				int row = t.rowAtPoint(e.getPoint());
				if (row >= 0 && trungNutXoa(t, e, colXoa)) {
					if (laDichVu && row < dsDichVu.size()) {
						dsDichVu.remove(row);
						hienThiDichVu();
					} else if (!laDichVu && row < dsPhuTung.size()) {
						dsPhuTung.remove(row);
						hienThiPhuTung();
					}
					capNhatTong();
				}
			}
		});
		t.addMouseMotionListener(new MouseMotionAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				t.setCursor(Cursor.getPredefinedCursor(
						trungNutXoa(t, e, colXoa) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			}
		});
	}

	private static boolean trungNutXoa(JTable t, MouseEvent e, int colXoa) {
		int row = t.rowAtPoint(e.getPoint());
		int col = t.columnAtPoint(e.getPoint());
		if (row < 0 || col != colXoa) {
			return false;
		}
		Rectangle rc = t.getCellRect(row, col, false);
		int x = e.getX() - rc.x - PAD_TRAI;
		int y = e.getY() - rc.y - (CAO_DONG - NUT) / 2;
		return x >= 0 && x <= NUT && y >= 0 && y <= NUT;
	}

	// =====================================================================
	// GHI CHÚ SỬA CHỮA + DỰ TOÁN CHI PHÍ
	// =====================================================================
	private JPanel taoHangGhiChuVaDuToan() {
		JPanel hang = new JPanel(new GridBagLayout());
		hang.setOpaque(false);

		// --- Ghi chú sửa chữa: 2 ô tích bắt buộc ---
		CardPanel cardGhiChu = new CardPanel("Ghi chú sửa chữa", "");
		cardGhiChu.getBody().setBorder(new EmptyBorder(16, 20, 20, 20));
		otich1 = new OTich(GHI_CHU_1, this::capNhatNutLap);
		otich2 = new OTich(GHI_CHU_2, this::capNhatNutLap);
		JPanel dsTich = new JPanel();
		dsTich.setOpaque(false);
		dsTich.setLayout(new BoxLayout(dsTich, BoxLayout.Y_AXIS));
		otich1.setAlignmentX(Component.LEFT_ALIGNMENT);
		otich2.setAlignmentX(Component.LEFT_ALIGNMENT);
		dsTich.add(otich1);
		dsTich.add(Box.createVerticalStrut(18));
		dsTich.add(otich2);
		cardGhiChu.getBody().add(dsTich, BorderLayout.CENTER);

		// --- Dự toán chi phí ---
		CardPanel cardDuToan = new CardPanel("Dự toán chi phí", "");
		cardDuToan.getBody().setBorder(new EmptyBorder(18, 20, 20, 20));
		lblTruocThue = giaTriTien(FONT_BOLD, TITLE);
		lblThue = giaTriTien(FONT_BOLD, TITLE);
		lblSauThue = giaTriTien(FONT_TITLE.deriveFont(24f), TITLE);

		JPanel ds = new JPanel(new GridBagLayout());
		ds.setOpaque(false);
		themDongDuToan(ds, 0, "Tiền dịch vụ + Phụ tùng (trước thuế)", FONT_LABEL, TEXT_DARK, lblTruocThue);
		themDongDuToan(ds, 1, "Tổng thuế GTGT", FONT_LABEL, TEXT_DARK, lblThue);
		themDongDuToan(ds, 2, "Tổng tiền dự kiến (sau thuế)", FONT_SECTION, TEXT_DARK, lblSauThue);
		cardDuToan.getBody().add(ds, BorderLayout.CENTER);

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
		hang.add(cardDuToan, g2);
		return hang;
	}

	private static JLabel giaTriTien(Font font, Color mau) {
		JLabel l = new JLabel("0 đ");
		l.setFont(font);
		l.setForeground(mau);
		return l;
	}

	private static void themDongDuToan(JPanel p, int y, String nhan, Font fontNhan, Color mauNhan, JLabel giaTri) {
		JLabel l = new JLabel(nhan);
		l.setFont(fontNhan);
		l.setForeground(mauNhan);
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

	private JPanel taoHangNut() {
		JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
		p.setOpaque(false);

		btnLap = new NutDialog("Lập phiếu sửa chữa", NutDialog.CHINH, ICON_XAC_NHAN);
		NutDialog btnLamMoi = new NutDialog("Làm mới", NutDialog.VIEN_XANH, IMG_DAT_LAI);
		NutDialog btnHuy = new NutDialog("Hủy", NutDialog.VIEN_XAM, ICON_DONG);
		btnLap.addActionListener(e -> lap());
		btnLamMoi.addActionListener(e -> {
			if (coDuLieuDangNhap() && JOptionPane.showConfirmDialog(this, "Xóa toàn bộ dữ liệu đang nhập?", "Xác nhận",
					JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.YES_OPTION) {
				return;
			}
			datLaiNoiDung();
		});
		btnHuy.addActionListener(e -> huy());
		p.add(btnLap);
		p.add(btnLamMoi);
		p.add(btnHuy);
		return p;
	}

	// =====================================================================
	// HIỂN THỊ & TÍNH TIỀN
	// =====================================================================
	/** Đưa phần nhập về trạng thái rỗng: xóa dịch vụ, phụ tùng, bỏ tích hai ô ghi chú. */
	private void datLaiNoiDung() {
		dsDichVu.clear();
		dsPhuTung.clear();
		otich1.setChon(false);
		otich2.setChon(false);
		hienThiDichVu();
		hienThiPhuTung();
		capNhatTong();
		capNhatNutLap();
	}

	private boolean coDuLieuDangNhap() {
		return !dsDichVu.isEmpty() || !dsPhuTung.isEmpty() || otich1.isChon() || otich2.isChon();
	}

	private void hienThiDichVu() {
		modelDichVu.setRowCount(0);
		for (DichVuRow d : dsDichVu) {
			modelDichVu.addRow(new Object[] { d.ma, d.ten, d.soLuong, FMT_TIEN.format(d.donGia),
					FMT_TIEN.format(d.thanhTien()), phanTram(d.thueSuat), "" });
		}
		// Bảng tự dãn dài theo số dòng (trang cuộn chung, không có thanh cuộn riêng)
		int n = Math.max(SO_DONG_TOI_THIEU, dsDichVu.size());
		spDichVu.setPreferredSize(new Dimension(100, CAO_HEADER + n * CAO_DONG));
		cardDichVu.revalidate();
		cardDichVu.repaint();
	}

	private void hienThiPhuTung() {
		modelPhuTung.setRowCount(0);
		for (PhuTungRow p : dsPhuTung) {
			modelPhuTung.addRow(new Object[] { p.ma, p.ten, p.donViTinh, p.soLuong, FMT_TIEN.format(p.donGia),
					FMT_TIEN.format(p.thanhTien()), phanTram(p.thueSuat), "" });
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

	/**
	 * Tính lại các tổng:
	 *  - Tổng tiền dịch vụ / phụ tùng (trước thuế) = tổng cột "Thành tiền" (thành tiền = đơn giá x số lượng)
	 *  - Tiền dịch vụ + phụ tùng (trước thuế) = tổng dịch vụ + tổng phụ tùng
	 *  - Tổng thuế GTGT = tổng (thành tiền dòng i x thuế GTGT dòng i / 100) của tất cả các dòng
	 *  - Tổng tiền dự kiến (sau thuế) = tiền trước thuế + tổng thuế GTGT
	 */
	private void capNhatTong() {
		double tongDichVu = 0;
		double tongPhuTung = 0;
		double thue = 0;
		for (DichVuRow d : dsDichVu) {
			tongDichVu += d.thanhTien();
			thue += d.thanhTien() * d.thueSuat / 100.0;
		}
		for (PhuTungRow p : dsPhuTung) {
			tongPhuTung += p.thanhTien();
			thue += p.thanhTien() * p.thueSuat / 100.0;
		}
		double truocThue = tongDichVu + tongPhuTung;

		lblTongDichVu.setText("Tổng tiền dịch vụ (trước thuế): " + tien(tongDichVu));
		lblTongPhuTung.setText("Tổng tiền phụ tùng (trước thuế): " + tien(tongPhuTung));
		lblTruocThue.setText(tien(truocThue));
		lblThue.setText(tien(thue));
		lblSauThue.setText(tien(truocThue + thue));
	}

	/** Nút "Lập phiếu sửa chữa" chỉ dùng được khi đã tích cả hai ô ghi chú. */
	private void capNhatNutLap() {
		btnLap.setEnabled(thongTin != null && !maPSCMoi.isEmpty() && otich1.isChon() && otich2.isChon());
	}

	// =====================================================================
	// THÊM DỊCH VỤ / PHỤ TÙNG (POPUP)
	// =====================================================================
	private void themDichVu() {
		if (!coPhieuTiepNhan()) {
			return;
		}
		List<DichVuChon> ds;
		try {
			ds = layDanhSachDichVu();
		} catch (SQLException e) {
			hienLoiCSDL("Không thể tải danh sách dịch vụ", e);
			return;
		}
		List<DichVuChon> conLai = new ArrayList<>();
		if (ds != null) {
			for (DichVuChon c : ds) {
				boolean daCo = false;
				for (DichVuRow d : dsDichVu) {
					if (d.ma.equals(c.ma)) {
						daCo = true;
						break;
					}
				}
				if (!daCo) {
					conLai.add(c);
				}
			}
		}
		if (conLai.isEmpty()) {
			JOptionPane.showMessageDialog(this, "Không còn dịch vụ nào để thêm vào phiếu.", "Thông báo",
					JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		String[] hienThi = conLai.stream().map(DichVuChon::toString).toArray(String[]::new);
		int[] kq = hienHopThem("Thêm dịch vụ", "Dịch vụ", "Thêm dịch vụ", hienThi);
		if (kq == null) {
			return;
		}
		DichVuChon c = conLai.get(kq[0]);
		dsDichVu.add(new DichVuRow(c.ma, c.ten, kq[1], c.donGia, c.thueSuat));
		hienThiDichVu();
		capNhatTong();
	}

	private void themPhuTung() {
		if (!coPhieuTiepNhan()) {
			return;
		}
		List<PhuTungChon> ds;
		try {
			ds = layDanhSachPhuTung();
		} catch (SQLException e) {
			hienLoiCSDL("Không thể tải danh sách phụ tùng", e);
			return;
		}
		List<PhuTungChon> conLai = new ArrayList<>();
		if (ds != null) {
			for (PhuTungChon c : ds) {
				boolean daCo = false;
				for (PhuTungRow p : dsPhuTung) {
					if (p.ma.equals(c.ma)) {
						daCo = true;
						break;
					}
				}
				if (!daCo) {
					conLai.add(c);
				}
			}
		}
		if (conLai.isEmpty()) {
			JOptionPane.showMessageDialog(this, "Không còn phụ tùng nào để thêm vào phiếu.", "Thông báo",
					JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		String[] hienThi = conLai.stream().map(PhuTungChon::toString).toArray(String[]::new);
		int[] kq = hienHopThem("Thêm phụ tùng", "Phụ tùng", "Thêm phụ tùng", hienThi);
		if (kq == null) {
			return;
		}
		PhuTungChon c = conLai.get(kq[0]);
		dsPhuTung.add(new PhuTungRow(c.ma, c.ten, c.donViTinh, kq[1], c.donGia, c.thueSuat));
		hienThiPhuTung();
		capNhatTong();
	}

	/**
	 * Popup nhỏ "Thêm dịch vụ" / "Thêm phụ tùng": chọn một mục trong danh sách và nhập số lượng.
	 * @return {chỉ số mục đã chọn trong luaChon, số lượng} hoặc null nếu bấm "Đóng"
	 */
	private int[] hienHopThem(String tieuDe, String nhanMuc, String nhanNutThem, String[] luaChon) {
		Window cha = SwingUtilities.getWindowAncestor(this);
		JDialog dlg = new JDialog(cha, tieuDe, Dialog.ModalityType.APPLICATION_MODAL);

		JPanel root = new JPanel(new BorderLayout());
		root.setBackground(Color.WHITE);
		root.setPreferredSize(new Dimension(360, 390));

		JPanel band = new JPanel(new BorderLayout());
		band.setBackground(PRIMARY_LIGHT);
		band.setBorder(new EmptyBorder(15, 22, 15, 22));
		JLabel t = new JLabel(tieuDe);
		t.setFont(FONT_SECTION);
		t.setForeground(PRIMARY);
		band.add(t, BorderLayout.WEST);
		root.add(band, BorderLayout.NORTH);

		JComboBox<String> cbo = createComboBox(luaChon);
		Input txtSoLuong = new Input(null, false);
		txtSoLuong.setText("1");

		JPanel than = new JPanel();
		than.setOpaque(false);
		than.setLayout(new BoxLayout(than, BoxLayout.Y_AXIS));
		than.setBorder(new EmptyBorder(26, 24, 16, 24));
		JPanel pMuc = labeled(batBuoc(nhanMuc), cbo);
		JPanel pSl = labeled(batBuoc("Số lượng"), txtSoLuong);
		pMuc.setAlignmentX(Component.LEFT_ALIGNMENT);
		pSl.setAlignmentX(Component.LEFT_ALIGNMENT);
		than.add(pMuc);
		than.add(Box.createVerticalStrut(16));
		than.add(pSl);
		root.add(than, BorderLayout.CENTER);

		final int[][] ketQua = { null };
		NutDialog btnThem = new NutDialog(nhanNutThem, NutDialog.CHINH, IMG_THEM);
		NutDialog btnDong = new NutDialog("Đóng", NutDialog.VIEN_XAM, ICON_DONG);
		btnThem.addActionListener(e -> {
			String s = txtSoLuong.getText().trim();
			if (!s.matches("\\d{1,9}") || Integer.parseInt(s) <= 0) {
				JOptionPane.showMessageDialog(dlg, "Số lượng phải là số nguyên lớn hơn 0!", "Thông báo",
						JOptionPane.WARNING_MESSAGE);
				txtSoLuong.requestFocusInWindow();
				return;
			}
			ketQua[0] = new int[] { cbo.getSelectedIndex(), Integer.parseInt(s) };
			dlg.dispose();
		});
		btnDong.addActionListener(e -> dlg.dispose());
		JPanel hangNut = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
		hangNut.setOpaque(false);
		hangNut.setBorder(new EmptyBorder(8, 14, 22, 14));
		hangNut.add(btnThem);
		hangNut.add(btnDong);
		root.add(hangNut, BorderLayout.SOUTH);

		dlg.setContentPane(root);
		dlg.getRootPane().setDefaultButton(btnThem);
		dlg.pack();
		dlg.setResizable(false);
		dlg.setLocationRelativeTo(cha);
		dlg.setVisible(true); // chặn cho đến khi đóng
		return ketQua[0];
	}

	/** Nhãn có dấu * màu đỏ báo trường bắt buộc. */
	private static String batBuoc(String nhan) {
		return "<html>" + nhan + " <span style='color:#E53935'>*</span></html>";
	}

	// =====================================================================
	// LẬP PHIẾU / HỦY
	// =====================================================================
	private boolean coPhieuTiepNhan() {
		if (thongTin == null) {
			JOptionPane.showMessageDialog(this,
					"Chưa chọn phiếu tiếp nhận. Hãy bấm \"Lập phiếu sửa chữa\" ở thẻ vàng của Danh sách công việc.",
					"Thông báo", JOptionPane.WARNING_MESSAGE);
			return false;
		}
		return true;
	}

	private void lap() {
		if (!coPhieuTiepNhan()) {
			return;
		}
		if (!(otich1.isChon() && otich2.isChon())) {
			JOptionPane.showMessageDialog(this, "Vui lòng tích chọn đủ hai mục trong phần Ghi chú sửa chữa!",
					"Thông báo", JOptionPane.WARNING_MESSAGE);
			return;
		}
		int c = JOptionPane.showConfirmDialog(this,
				"Lập phiếu sửa chữa " + maPSCMoi + " cho phiếu tiếp nhận " + thongTin.maPTN + "?\nTổng tiền dự kiến (sau thuế): "
						+ lblSauThue.getText(),
				"Lập phiếu sửa chữa", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
		if (c != JOptionPane.YES_OPTION) {
			return;
		}
		try {
			if (!lapPhieuSuaChua(maPSCMoi, thongTin.maPTN, thongTin.maNVKyThuat,
					new ArrayList<>(dsDichVu), new ArrayList<>(dsPhuTung))) {
				JOptionPane.showMessageDialog(this,
						"Lập phiếu sửa chữa thất bại! Phiếu tiếp nhận có thể đã được lập phiếu trước đó.", "Lỗi",
						JOptionPane.ERROR_MESSAGE);
				return;
			}
			JOptionPane.showMessageDialog(this, "Đã lập phiếu sửa chữa " + maPSCMoi + ".", "Thông báo",
					JOptionPane.INFORMATION_MESSAGE);
			maPTNHienTai = null; // phiếu tiếp nhận này đã có phiếu sửa chữa
			if (quayVeDanhSach != null) {
				quayVeDanhSach.run();
			}
		} catch (IllegalArgumentException e) {
			JOptionPane.showMessageDialog(this, e.getMessage(), "Thông tin không hợp lệ",
					JOptionPane.WARNING_MESSAGE);
		} catch (SQLException e) {
			hienLoiCSDL("Không thể lập phiếu sửa chữa", e);
		}
	}

	private void hienLoiCSDL(String hanhDong, SQLException e) {
		e.printStackTrace();
		String chiTiet = e.getMessage() == null ? e.toString() : e.getMessage();
		JOptionPane.showMessageDialog(this, hanhDong + ": " + chiTiet, "Lỗi CSDL",
				JOptionPane.ERROR_MESSAGE);
	}

	private void huy() {
		if (coDuLieuDangNhap() && JOptionPane.showConfirmDialog(this,
				"Hủy lập phiếu sửa chữa? Dữ liệu đang nhập sẽ bị mất.", "Xác nhận hủy", JOptionPane.YES_NO_OPTION,
				JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
			return;
		}
		if (quayVeDanhSach != null) {
			quayVeDanhSach.run();
		}
	}

	// =====================================================================
	// Ô TÍCH (hộp kiểm tự vẽ)
	// =====================================================================
	private static class OTich extends JComponent {
		private static final long serialVersionUID = 1L;
		private final String nhan;
		private final Runnable khiDoi;
		private boolean chon = false;

		OTich(String nhan, Runnable khiDoi) {
			this.nhan = nhan;
			this.khiDoi = khiDoi;
			setFont(new Font(FONT_NAME, Font.PLAIN, 15));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			setOpaque(false);
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					setChon(!OTich.this.chon);
				}
			});
		}

		boolean isChon() {
			return chon;
		}

		void setChon(boolean c) {
			this.chon = c;
			repaint();
			if (khiDoi != null) {
				khiDoi.run();
			}
		}

		@Override
		public Dimension getPreferredSize() {
			FontMetrics fm = getFontMetrics(getFont());
			return new Dimension(fm.stringWidth(nhan) + 40, 30);
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(Integer.MAX_VALUE, 30);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			int d = 22;
			int y = (getHeight() - d) / 2;
			if (chon) {
				g2.setColor(new Color(100, 104, 112));
				g2.fillRoundRect(0, y, d, d, 6, 6);
				g2.setColor(Color.WHITE);
				g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g2.drawLine(5, y + 11, 9, y + 15);
				g2.drawLine(9, y + 15, 17, y + 6);
			} else {
				g2.setColor(Color.WHITE);
				g2.fillRoundRect(0, y, d, d, 6, 6);
				g2.setColor(new Color(150, 155, 165));
				g2.setStroke(new BasicStroke(1.6f));
				g2.drawRoundRect(0, y, d - 1, d - 1, 6, 6);
			}
			FontMetrics fm = g2.getFontMetrics(getFont());
			g2.setFont(getFont());
			g2.setColor(TEXT_DARK);
			g2.drawString(nhan, d + 12, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
			g2.dispose();
		}
	}

	/**
	 * Nút tự vẽ cả chữ và icon để hỗ trợ trạng thái vô hiệu hóa (xám).
	 * CHINH: nền xanh, chữ trắng; VIEN_XANH: nền trắng, chữ xanh; VIEN_XAM: nền xám nhạt, chữ xám đậm.
	 */
	private static class NutDialog extends javax.swing.JButton {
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

	/** Ô "Thao tác": nút vuông bo góc nền xanh nhạt có icon thùng rác (VÙNG CHÈN ẢNH). */
	private static class XoaRenderer extends JPanel implements TableCellRenderer {
		private static final long serialVersionUID = 1L;
		private final SlotIcon icon;

		XoaRenderer(SlotIcon icon) {
			this.icon = icon;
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
			g2.setColor(PRIMARY_LIGHT);
			g2.fillRoundRect(PAD_TRAI, y, NUT, NUT, 10, 10);
			icon.paintIcon(this, g2, PAD_TRAI + (NUT - 16) / 2, y + (NUT - 16) / 2);
			g2.setColor(new Color(236, 240, 245));
			g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
			g2.dispose();
		}
	}
}
