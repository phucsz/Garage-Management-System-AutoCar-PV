package gui;

import static gui.UITheme.*;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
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
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;

import business.DanhSachCongViecBUS;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;

/**
 * Màn hình DANH SÁCH CÔNG VIỆC của kỹ thuật viên (JPanel) - nhúng vào CardLayout của TrangChuKyThuatVienGUI.
 *
 * Gồm (giống ảnh mẫu):
 *  1. Thẻ "Tra cứu công việc": Mã phiếu / Biển số, Ngày phân công, Trạng thái; nút Tra cứu, Lọc phiếu, Đặt lại
 *  2. Bốn thẻ thống kê: Tất cả công việc, Đang thực hiện, Chờ bắt đầu, Đã hoàn thành
 *  3. Thẻ "Công việc được phân công": lịch theo tuần (Thứ hai -> Chủ nhật), mỗi công việc là một thẻ màu theo trạng thái
 *
 * NGUỒN DỮ LIỆU: danh sách công việc chứa HAI loại entity (theo CSDL QuanLyGaraOto_v3):
 *  - PhieuSuaChua  trạng thái "Hoàn thành"              -> thẻ xanh lá  "Đã hoàn thành"
 *  - PhieuSuaChua  trạng thái "Đang sửa chữa"           -> thẻ xanh dương "Đang thực hiện"
 *  - PhieuTiepNhan trạng thái "Đã phân công" (chưa lập phiếu sửa chữa) -> thẻ vàng "Chờ bắt đầu"
 * Mỗi entity được đổi thành một {@code CongViecRow} bằng tuPhieuSuaChua(...) / tuPhieuTiepNhan(...).
 *
 * Nút trên mỗi thẻ công việc:
 *  - Đang thực hiện -> "Theo dõi công việc"   : gọi {@code moTheoDoi} với mã PSC (chuyển sang TheoDoiCongViecGUI)
 *  - Chờ bắt đầu    -> "Lập phiếu sửa chữa"   : gọi {@code moLapPhieuSuaChua} với mã PTN; nếu null thì tự lập
 *                                               phiếu sửa chữa qua lapPhieuSuaChua(...)
 *  - Đã hoàn thành  -> "Xem chi tiết"
 *
 * Dữ liệu lịch được tải từ PhieuSuaChua và PhieuTiepNhan qua DanhSachCongViecBUS.
 */
public class DanhSachCongViecGUI extends JPanel {
	private static final long serialVersionUID = 1L;

	// =====================================================================
	// ICON CỦA MÀN HÌNH NÀY - TỰ NHẬP ĐƯỜNG DẪN VÀO GIỮA CẶP DẤU "".
	// Ví dụ: "/images/icon_thongKe.png" hoặc chỉ "icon_thongKe.png" (tự hiểu là nằm trong /images/).
	// Để rỗng thì hiện khung viền nét đứt. (Các icon dùng chung như IMG_TIM_KIEM... nằm trong UITheme.)
	// =====================================================================
	private static final String ICON_TAT_CA = "/images/icon_theCongViec.png";
	private static final String ICON_DANG_THUC_HIEN = "/images/icon_theCongViec.png";
	private static final String ICON_CHO_BAT_DAU = "/images/icon_theCongViec.png";
	private static final String ICON_DA_HOAN_THANH = "/images/icon_theCongViec.png";
	private static final String ICON_LOC = "/images/icon_loc.png"; 

	// ====== Các trạng thái công việc ======
	public static final String TT_CHO_BAT_DAU = "Chờ bắt đầu";
	public static final String TT_DANG_THUC_HIEN = "Đang thực hiện";
	public static final String TT_DA_HOAN_THANH = "Đã hoàn thành";
	private static final String TAT_CA_TRANG_THAI = "Tất cả trạng thái";

	// ====== Giá trị cột trangThai trong CSDL (QuanLyGaraOto_v3) ======
	private static final String DB_PSC_HOAN_THANH = "Hoàn thành"; // PhieuSuaChua.trangThai

	private static final String[] TEN_THU = { "Thứ hai", "Thứ ba", "Thứ tư", "Thứ năm", "Thứ sáu", "Thứ bảy",
			"Chủ nhật" };
	private static final int MIN_CAO_COT = 560;

	private static final Color NEN_HEADER = new Color(244, 246, 250);
	private static final Color NEN_COT = new Color(235, 243, 255);
	private static final Color VIEN_COT = new Color(226, 230, 236);

	private static final DateTimeFormatter FMT_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);
	private static final DateTimeFormatter FMT_NGAY_THANG = DateTimeFormatter.ofPattern("dd/MM");

	/**
	 * Một công việc hiển thị trên lịch. Danh sách công việc chứa HAI loại entity:
	 *  - entity.PhieuSuaChua  (Đang sửa chữa / Hoàn thành)
	 *  - entity.PhieuTiepNhan (Đã phân công, đang chờ lập phiếu sửa chữa)
	 * Dùng tuPhieuSuaChua(...) hoặc tuPhieuTiepNhan(...) để đổi entity thành dòng hiển thị.
	 */
	private static class CongViecRow {
		static final int NGUON_PHIEU_SUA_CHUA = 0;
		static final int NGUON_PHIEU_TIEP_NHAN = 1;

		final int nguon; // NGUON_PHIEU_SUA_CHUA hoặc NGUON_PHIEU_TIEP_NHAN
		final Object entity; // entity.PhieuSuaChua hoặc entity.PhieuTiepNhan gốc (có thể null)
		final String maPhieu; // maPSC hoặc maPTN
		final String bienSo, hangXe, loaiXe, yeuCau;
		final String trangThai; // TT_CHO_BAT_DAU / TT_DANG_THUC_HIEN / TT_DA_HOAN_THANH
		final LocalDate ngay; // ngày đặt thẻ trên lịch: ngayLapPhieu (PSC) hoặc ngayPhanCong (PTN)

		private CongViecRow(int nguon, Object entity, String maPhieu, String trangThai, LocalDate ngay,
				String bienSo, String hangXe, String loaiXe, String yeuCau) {
			this.nguon = nguon;
			this.entity = entity;
			this.maPhieu = maPhieu;
			this.trangThai = trangThai;
			this.ngay = ngay;
			this.bienSo = bienSo == null ? "" : bienSo;
			this.hangXe = hangXe == null ? "" : hangXe;
			this.loaiXe = loaiXe == null ? "" : loaiXe;
			this.yeuCau = yeuCau == null ? "" : yeuCau;
		}

		/**
		 * Từ entity PhieuSuaChua. trangThaiDB: "Hoàn thành" -> thẻ xanh lá; các trạng thái còn lại
		 * (thực tế là "Đang sửa chữa") -> thẻ xanh dương.
		 * Ví dụ: tuPhieuSuaChua(psc, psc.getMaPSC(), psc.getTrangThai(), psc.getNgayLapPhieu(), xe.getBienSoXe(),
		 * xe.getHangXe(), xe.getLoaiXe(), ptn.getYeuCauKhachHang())
		 */
		static CongViecRow tuPhieuSuaChua(Object entity, String maPSC, String trangThaiDB, LocalDateTime ngayLapPhieu,
				String bienSoXe, String hangXe, String loaiXe, String yeuCauKhachHang) {
			String tt = DB_PSC_HOAN_THANH.equalsIgnoreCase(trangThaiDB) ? TT_DA_HOAN_THANH : TT_DANG_THUC_HIEN;
			return new CongViecRow(NGUON_PHIEU_SUA_CHUA, entity, maPSC, tt,
					ngayLapPhieu == null ? null : ngayLapPhieu.toLocalDate(), bienSoXe, hangXe, loaiXe,
					yeuCauKhachHang);
		}

		/**
		 * Từ entity PhieuTiepNhan (trạng thái "Đã phân công", chưa có phiếu sửa chữa) -> thẻ vàng.
		 * Ví dụ: tuPhieuTiepNhan(ptn, ptn.getMaPTN(), ptn.getNgayPhanCong(), xe.getBienSoXe(), xe.getHangXe(),
		 * xe.getLoaiXe(), ptn.getYeuCauKhachHang())
		 */
		static CongViecRow tuPhieuTiepNhan(Object entity, String maPTN, LocalDateTime ngayPhanCong, String bienSoXe,
				String hangXe, String loaiXe, String yeuCauKhachHang) {
			return new CongViecRow(NGUON_PHIEU_TIEP_NHAN, entity, maPTN, TT_CHO_BAT_DAU,
					ngayPhanCong == null ? null : ngayPhanCong.toLocalDate(), bienSoXe, hangXe, loaiXe,
					yeuCauKhachHang);
		}
	}

	private final Runnable quayVeTrangChu;
	private final Consumer<String> moTheoDoi;
	private final Consumer<String> moLapPhieuSuaChua;

	private String maNV = "";
	private String hoTenKTV = "";
	private LocalDate ngayThamChieu = LocalDate.now();
	private int rongDaDung = 0;

	private final ArrayList<CongViecRow> dsTuan = new ArrayList<>(); // toàn bộ công việc trong tuần (từ DAO)
	private final ArrayList<CongViecRow> dsHienThi = new ArrayList<>(); // sau khi lọc theo trạng thái

	// ---- Tra cứu ----
	private Input txtTuKhoa;
	private NgayChonField dtNgay;
	private JComboBox<String> cboTrangThai;
	private JLabel lblSub;

	// ---- Thống kê ----
	private final JLabel[] lblSoLieu = new JLabel[4];

	// ---- Lịch tuần ----
	private JLabel lblKhoangTuan, lblSoCongViec;
	private JPanel luoiTuan, khungLuoi;

	private DanhSachCongViecBUS dscv_bus;
	/**
	 * @param quayVeTrangChu    nút "Trang chủ kỹ thuật viên"
	 * @param moTheoDoi         nút "Theo dõi công việc" - nhận mã phiếu của công việc, chuyển sang TheoDoiCongViecGUI
	 * @param moLapPhieuSuaChua nút "Lập phiếu sửa chữa" (có thể null) - nhận mã phiếu của công việc
	 */
	public DanhSachCongViecGUI(Runnable quayVeTrangChu, Consumer<String> moTheoDoi,
			Consumer<String> moLapPhieuSuaChua) {
		this.quayVeTrangChu = quayVeTrangChu;
		this.moTheoDoi = moTheoDoi;
		this.moLapPhieuSuaChua = moLapPhieuSuaChua;

		dscv_bus = new DanhSachCongViecBUS();

		setLayout(new BorderLayout());
		setBackground(BG);

		ScrollablePanel trangND = new ScrollablePanel(new BorderLayout(0, 16));
		trangND.setBackground(BG);
		trangND.setBorder(new EmptyBorder(22, 28, 28, 28));
		trangND.add(taoTieuDeTrang(), BorderLayout.NORTH);

		JPanel cacThe = new JPanel(new GridBagLayout());
		cacThe.setOpaque(false);
		themDong(cacThe, taoTheTraCuu(), 0, 16);
		themDong(cacThe, taoHangThongKe(), 1, 16);
		themDong(cacThe, taoTheLich(), 2, 0);
		GridBagConstraints phanCach = new GridBagConstraints();
		phanCach.gridx = 0;
		phanCach.gridy = 3;
		phanCach.weighty = 1;
		phanCach.fill = GridBagConstraints.VERTICAL;
		cacThe.add(Box.createVerticalGlue(), phanCach);
		trangND.add(cacThe, BorderLayout.CENTER);

		JScrollPane sp = new JScrollPane(trangND, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sp.setBorder(null);
		sp.getVerticalScrollBar().setUnitIncrement(16);
		add(sp, BorderLayout.CENTER);

		datLai();
	}

	/**
	 * Gán kỹ thuật viên đang đăng nhập (dùng để tải đúng công việc được phân công). Gọi sau khi tạo màn hình.
	 * @param maNV  mã nhân viên
	 * @param hoTen họ tên hiển thị ở dòng mô tả
	 */
	public void setKyThuatVien(String maNV, String hoTen) {
		this.maNV = maNV == null ? "" : maNV;
		this.hoTenKTV = hoTen == null ? "" : hoTen;
		capNhatTieuDe();
	}

	/** Gọi mỗi khi chuyển sang màn hình này: tải lại công việc của tuần đang xem (giữ nguyên bộ lọc). */
	public void refresh() {
		taiLaiTuan();
	}

	// =====================================================================
	// TẢI DỮ LIỆU CÔNG VIỆC
	// =====================================================================

	/**
	 * Lấy các PhieuSuaChua do kỹ thuật viên phụ trách trong khoảng ngày (một tuần: thứ hai -> chủ nhật).
	 * Điều kiện gợi ý:
	 *   PhieuSuaChua.maNVPhuTrach = maNV
	 *   AND PhieuSuaChua.trangThai IN (N'Đang sửa chữa', N'Hoàn thành')
	 *   AND ngayLapPhieu nằm trong [tuNgay, denNgay] (tính hết ngày denNgay)
	 *   AND (tuKhoa rỗng OR maPSC LIKE %tuKhoa% OR bienSoXe LIKE %tuKhoa%)
	 * JOIN PhieuTiepNhan (qua maPTN) rồi Xe (qua bienSoXe) để lấy bienSoXe, hangXe, loaiXe, yeuCauKhachHang.
	 */
	private ArrayList<CongViecRow> layPhieuSuaChuaTrongTuan(String maNV, String tuKhoa, LocalDate tuNgay,
			LocalDate denNgay) throws SQLException {
		ArrayList<CongViecRow> ds = new ArrayList<>();
		for (PhieuSuaChua psc : dscv_bus.getPSCTrongTuan(maNV, tuKhoa, tuNgay, denNgay)) {
			PhieuTiepNhan ptn = psc.getPhieuTiepNhan();
			ds.add(CongViecRow.tuPhieuSuaChua(psc, psc.getMaPSC(), psc.getTrangThai(), psc.getNgayLapPhieu(),
					ptn.getXe().getBienSoXe(), ptn.getXe().getHangXe(), ptn.getXe().getLoaiXe(),
					ptn.getYeuCauKhachHang()));
		}
		return ds;
	}

	/**
	 * Lấy các PhieuTiepNhan đang chờ kỹ thuật viên lập phiếu sửa chữa trong khoảng ngày.
	 * Điều kiện gợi ý:
	 *   PhieuTiepNhan.maNVKyThuatPhuTrach = maNV
	 *   AND PhieuTiepNhan.trangThai = N'Đã phân công'   (chưa có PhieuSuaChua nào cho phiếu này)
	 *   AND ngayPhanCong nằm trong [tuNgay, denNgay] (tính hết ngày denNgay)
	 *   AND (tuKhoa rỗng OR maPTN LIKE %tuKhoa% OR bienSoXe LIKE %tuKhoa%)
	 * JOIN Xe (qua bienSoXe) để lấy hangXe, loaiXe.
	 */
	private ArrayList<CongViecRow> layPhieuTiepNhanChoLapPhieu(String maNV, String tuKhoa, LocalDate tuNgay,
			LocalDate denNgay) throws SQLException {
		ArrayList<CongViecRow> ds = new ArrayList<>();
		for (PhieuTiepNhan ptn : dscv_bus.getPTNChoLapPhieuTrongTuan(maNV, tuKhoa, tuNgay, denNgay)) {
			ds.add(CongViecRow.tuPhieuTiepNhan(ptn, ptn.getMaPTN(), ptn.getNgayPhanCong(),
					ptn.getXe().getBienSoXe(), ptn.getXe().getHangXe(), ptn.getXe().getLoaiXe(),
					ptn.getYeuCauKhachHang()));
		}
		return ds;
	}

	/**
	 * Lập phiếu sửa chữa cho một PhieuTiepNhan đã phân công cho kỹ thuật viên. NÊN chạy trong MỘT transaction:
	 *  1) INSERT PhieuSuaChua (trangThai = N'Đang sửa chữa', maPTN, maNVPhuTrach = maNV, mã dạng PSC + ddMMyyyy + stt)
	 *  2) UPDATE PhieuTiepNhan SET trangThai = N'Đã lập phiếu sửa chữa' WHERE maPTN = ?
	 * @return mã phiếu sửa chữa mới, hoặc null nếu thất bại
	 */
	private String lapPhieuSuaChua(String maPTN, String maNV) {
		// TODO: return phieuSuaChuaDAO.lapTuPhieuTiepNhan(maPTN, maNV);
		return null;
	}

	/** Gộp hai nguồn dữ liệu (PhieuSuaChua + PhieuTiepNhan) thành danh sách công việc của tuần. */
	private ArrayList<CongViecRow> layCongViecTrongTuan(String maNV, String tuKhoa, LocalDate tuNgay,
			LocalDate denNgay) throws SQLException {
		ArrayList<CongViecRow> ds = new ArrayList<>();
		ArrayList<CongViecRow> psc = layPhieuSuaChuaTrongTuan(maNV, tuKhoa, tuNgay, denNgay);
		ArrayList<CongViecRow> ptn = layPhieuTiepNhanChoLapPhieu(maNV, tuKhoa, tuNgay, denNgay);
		ds.addAll(psc);
		ds.addAll(ptn);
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
		JLabel lblTitle = new JLabel("Danh sách công việc");
		lblTitle.setFont(FONT_TITLE);
		lblTitle.setForeground(TITLE);
		lblSub = new JLabel(" ");
		lblSub.setFont(FONT_LABEL);
		lblSub.setForeground(TEXT_MUTED);
		tieuDe.add(lblTitle);
		tieuDe.add(lblSub);
		header.add(tieuDe, BorderLayout.WEST);

		ActionButton btnTrangChu = new ActionButton("Trang chủ kỹ thuật viên", ActionButton.KIEU_VIEN_XANH,
				IMG_QUAY_LAI);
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

	private void capNhatTieuDe() {
		StringBuilder sb = new StringBuilder("Các công việc được phân công cho ");
		sb.append(hoTenKTV.isEmpty() ? "kỹ thuật viên" : hoTenKTV);
		if (!maNV.isEmpty()) {
			sb.append(" • ").append(maNV);
		}
		sb.append(" • ").append(ngayThamChieu.format(FMT_NGAY)).append(".");
		lblSub.setText(sb.toString());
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
	// THẺ 1: TRA CỨU CÔNG VIỆC
	// =====================================================================
	private CardPanel taoTheTraCuu() {
		CardPanel the = new CardPanel("Tra cứu công việc", "");
		the.getBody().setBorder(new EmptyBorder(16, 20, 20, 20));

		txtTuKhoa = new Input("Nhập mã phiếu hoặc biển số", false);
		dtNgay = new NgayChonField();
		dtNgay.setNgay(LocalDate.now());
		cboTrangThai = createComboBox(TAT_CA_TRANG_THAI, TT_CHO_BAT_DAU, TT_DANG_THUC_HIEN, TT_DA_HOAN_THANH);

		ActionButton btnTraCuu = new ActionButton("Tra cứu", ActionButton.KIEU_CHINH, IMG_TIM_KIEM);
		ActionButton btnLoc = new ActionButton("Lọc phiếu", ActionButton.KIEU_CHINH, ICON_LOC);
		ActionButton btnDatLai = new ActionButton("Đặt lại", ActionButton.KIEU_VIEN_XANH, IMG_DAT_LAI);
		btnTraCuu.setPreferredSize(new Dimension(112, 36));
		btnLoc.setPreferredSize(new Dimension(112, 36));
		btnDatLai.setPreferredSize(new Dimension(96, 36));
		btnTraCuu.addActionListener(e -> traCuu());
		btnLoc.addActionListener(e -> locPhieu());
		btnDatLai.addActionListener(e -> datLai());
		txtTuKhoa.addActionListener(e -> traCuu());

		JPanel cumNut = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
		cumNut.setOpaque(false);
		cumNut.setBorder(new EmptyBorder(20, 0, 0, 0));
		cumNut.add(btnTraCuu);
		cumNut.add(btnLoc);
		cumNut.add(btnDatLai);

		JPanel hang = new JPanel(new GridBagLayout());
		hang.setOpaque(false);
		themCot(hang, labeled("Mã phiếu / Biển số", txtTuKhoa), 0, 1.0, 16);
		themCot(hang, labeled("Ngày phân công", dtNgay), 1, 0.8, 16);
		themCot(hang, labeled("Trạng thái", cboTrangThai), 2, 0.8, 16);
		themCot(hang, cumNut, 3, 0, 0);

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
	// THẺ 2: THỐNG KÊ
	// =====================================================================
	private JPanel taoHangThongKe() {
		JPanel hang = new JPanel(new GridLayout(1, 4, 16, 0));
		hang.setOpaque(false);
		hang.add(taoTheThongKe(0, "Tất cả công việc", ICON_TAT_CA));
		hang.add(taoTheThongKe(1, "Đang thực hiện", ICON_DANG_THUC_HIEN));
		hang.add(taoTheThongKe(2, "Chờ bắt đầu", ICON_CHO_BAT_DAU));
		hang.add(taoTheThongKe(3, "Đã hoàn thành", ICON_DA_HOAN_THANH));
		return hang;
	}

	private JPanel taoTheThongKe(int viTri, String nhan, String iconPath) {
		TheTrang the = new TheTrang();
		the.setLayout(new BorderLayout(0, 6));
		the.setBorder(new EmptyBorder(16, 16, 14, 16));

		JPanel dau = new JPanel(new BorderLayout(10, 0));
		dau.setOpaque(false);
		JPanel tron = new JPanel(new GridBagLayout()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(PRIMARY_LIGHT);
				g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
				g2.dispose();
				super.paintComponent(g);
			}
		};
		tron.setOpaque(false);
		tron.setPreferredSize(new Dimension(36, 36));
		tron.add(new ImageSlot(iconPath, 18, 18, false));
		JLabel lblNhan = new JLabel(nhan);
		lblNhan.setFont(FONT_SECTION);
		lblNhan.setForeground(TEXT_DARK);
		dau.add(tron, BorderLayout.WEST);
		dau.add(lblNhan, BorderLayout.CENTER);

		lblSoLieu[viTri] = new JLabel("0");
		lblSoLieu[viTri].setFont(FONT_TITLE.deriveFont(30f));
		lblSoLieu[viTri].setForeground(TITLE);

		the.add(dau, BorderLayout.NORTH);
		the.add(lblSoLieu[viTri], BorderLayout.CENTER);
		return the;
	}

	/** Thẻ trắng bo góc có viền mảnh. */
	private static class TheTrang extends JPanel {
		private static final long serialVersionUID = 1L;

		TheTrang() {
			setOpaque(false);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(Color.WHITE);
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
			g2.setColor(CARD_BORDER);
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
			g2.dispose();
			super.paintComponent(g);
		}
	}

	// =====================================================================
	// THẺ 3: LỊCH TUẦN
	// =====================================================================
	private CardPanel taoTheLich() {
		CardPanel the = new CardPanel("Công việc được phân công", "");
		the.getBody().setBorder(new EmptyBorder(20, 20, 28, 20));

		// --- Thanh công cụ: nhãn chế độ xem + khoảng tuần + nút chuyển tuần ---
		JPanel thanhCu = new JPanel(new BorderLayout());
		thanhCu.setOpaque(false);

		JPanel trai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		trai.setOpaque(false);
		JLabel lblCheDo = new JLabel("Lịch theo tuần", SwingConstants.CENTER) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(PRIMARY_LIGHT);
				g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
				g2.setColor(new Color(190, 215, 245));
				g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
				g2.dispose();
				super.paintComponent(g);
			}
		};
		lblCheDo.setFont(FONT_SMALL_BOLD);
		lblCheDo.setForeground(PRIMARY);
		lblCheDo.setPreferredSize(new Dimension(130, 32));
		lblKhoangTuan = new JLabel(" ");
		lblKhoangTuan.setFont(FONT_SECTION.deriveFont(17f));
		lblKhoangTuan.setForeground(TEXT_DARK);
		lblKhoangTuan.setBorder(new EmptyBorder(0, 60, 0, 0));
		trai.add(lblCheDo);
		trai.add(lblKhoangTuan);

		JPanel phai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		phai.setOpaque(false);
		NutVien btnHienTai = new NutVien("Tuần hiện tại", PRIMARY, new Color(190, 215, 245));
		NutVien btnTruoc = new NutVien("‹  Tuần trước", TEXT_DARK, new Color(205, 211, 220));
		NutVien btnSau = new NutVien("Tuần sau  ›", TEXT_DARK, new Color(205, 211, 220));
		btnHienTai.addActionListener(e -> chuyenTuan(0));
		btnTruoc.addActionListener(e -> chuyenTuan(-1));
		btnSau.addActionListener(e -> chuyenTuan(1));
		phai.add(btnHienTai);
		phai.add(btnTruoc);
		phai.add(btnSau);

		thanhCu.add(trai, BorderLayout.WEST);
		thanhCu.add(phai, BorderLayout.EAST);

		// --- Thanh chú thích ---
		RoundedPanel chuThich = new RoundedPanel(8, new Color(245, 247, 250));
		chuThich.setLayout(new FlowLayout(FlowLayout.LEFT, 18, 11));
		lblSoCongViec = new JLabel("0 công việc trong tuần");
		lblSoCongViec.setFont(FONT_BOLD);
		lblSoCongViec.setForeground(TEXT_DARK);
		chuThich.add(lblSoCongViec);
		chuThich.add(muc("●  " + TT_CHO_BAT_DAU, mauChu(TT_CHO_BAT_DAU)));
		chuThich.add(muc("●  " + TT_DANG_THUC_HIEN, mauChu(TT_DANG_THUC_HIEN)));
		chuThich.add(muc("●  " + TT_DA_HOAN_THANH, mauChu(TT_DA_HOAN_THANH)));

		JPanel dau = new JPanel(new GridBagLayout());
		dau.setOpaque(false);
		themDong(dau, thanhCu, 0, 16);
		themDong(dau, chuThich, 1, 18);

		// --- Lưới 7 ngày ---
		luoiTuan = new JPanel(new GridLayout(1, 7));
		luoiTuan.setBackground(NEN_COT);
		luoiTuan.addComponentListener(new ComponentAdapter() {
			@Override
			public void componentResized(ComponentEvent e) {
				// Chiều rộng đổi -> dựng lại thẻ để chữ "Yêu cầu" xuống dòng đúng bề rộng cột
				if (Math.abs(luoiTuan.getWidth() - rongDaDung) > 8) {
					dungLich();
				}
			}
		});
		khungLuoi = new JPanel(new BorderLayout());
		khungLuoi.setBorder(new LineBorder(VIEN_COT));
		khungLuoi.setMinimumSize(new Dimension(0, MIN_CAO_COT));
		khungLuoi.setPreferredSize(new Dimension(0, MIN_CAO_COT));
		khungLuoi.add(luoiTuan, BorderLayout.CENTER);

		the.getBody().add(dau, BorderLayout.NORTH);
		the.getBody().add(khungLuoi, BorderLayout.CENTER);
		return the;
	}

	private static JLabel muc(String text, Color mau) {
		JLabel l = new JLabel(text);
		l.setFont(FONT_SMALL);
		l.setForeground(mau);
		return l;
	}

	// =====================================================================
	// NGHIỆP VỤ: TRA CỨU / LỌC / CHUYỂN TUẦN
	// =====================================================================

	/** Tra cứu theo mã phiếu / biển số và ngày phân công (tuần chứa ngày đó), rồi lọc theo trạng thái. */
	private void traCuu() {
		LocalDate ngay = dtNgay.getNgay();
		ngayThamChieu = (ngay == null) ? LocalDate.now() : ngay;
		taiLaiTuan();
	}

	/** Chỉ lọc theo trạng thái trên dữ liệu đã tải (không gọi lại DAO). */
	private void locPhieu() {
		apDungLocTrangThai();
		dungLich();
	}

	/** Đưa bộ lọc về mặc định (ngày hôm nay, tất cả trạng thái) và tải lại. */
	private void datLai() {
		txtTuKhoa.setText("");
		cboTrangThai.setSelectedIndex(0);
		ngayThamChieu = LocalDate.now();
		dtNgay.setNgay(ngayThamChieu);
		taiLaiTuan();
	}

	/** delta = 0: tuần hiện tại; -1: tuần trước; +1: tuần sau. */
	private void chuyenTuan(int delta) {
		ngayThamChieu = (delta == 0) ? LocalDate.now() : ngayThamChieu.plusWeeks(delta);
		dtNgay.setNgay(ngayThamChieu);
		taiLaiTuan();
	}

	private LocalDate dauTuan() {
		return ngayThamChieu.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
	}

	/** Lấy công việc của tuần đang xem (qua DAO), cập nhật thống kê và vẽ lại lịch. */
	private void taiLaiTuan() {
		LocalDate dau = dauTuan();
		dsTuan.clear();
		try {
			dsTuan.addAll(layCongViecTrongTuan(maNV, txtTuKhoa.getText().trim(), dau, dau.plusDays(6)));
		} catch (SQLException e) {
			JOptionPane.showMessageDialog(this, "Không thể tải danh sách công việc: " + e.getMessage(),
					"Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
			e.printStackTrace();
		}
		capNhatSoLieu();
		apDungLocTrangThai();
		capNhatTieuDe();
		dungLich();
	}

	private void apDungLocTrangThai() {
		String tt = cboTrangThai.getSelectedIndex() > 0 ? (String) cboTrangThai.getSelectedItem() : null;
		dsHienThi.clear();
		for (CongViecRow cv : dsTuan) {
			if (tt == null || tt.equals(cv.trangThai)) {
				dsHienThi.add(cv);
			}
		}
	}

	private void capNhatSoLieu() {
		int cho = 0, dang = 0, xong = 0;
		for (CongViecRow cv : dsTuan) {
			if (TT_CHO_BAT_DAU.equals(cv.trangThai)) {
				cho++;
			} else if (TT_DANG_THUC_HIEN.equals(cv.trangThai)) {
				dang++;
			} else if (TT_DA_HOAN_THANH.equals(cv.trangThai)) {
				xong++;
			}
		}
		lblSoLieu[0].setText(String.valueOf(dsTuan.size()));
		lblSoLieu[1].setText(String.valueOf(dang));
		lblSoLieu[2].setText(String.valueOf(cho));
		lblSoLieu[3].setText(String.valueOf(xong));
	}

	// =====================================================================
	// VẼ LỊCH TUẦN
	// =====================================================================
	private void dungLich() {
		rongDaDung = luoiTuan.getWidth();
		LocalDate dau = dauTuan();
		int rongChu = Math.max(100, (rongDaDung > 0 ? rongDaDung / 7 : 160) - 40);

		luoiTuan.removeAll();
		for (int i = 0; i < 7; i++) {
			LocalDate ngay = dau.plusDays(i);
			List<CongViecRow> viec = new ArrayList<>();
			for (CongViecRow cv : dsHienThi) {
				if (ngay.equals(cv.ngay)) {
					viec.add(cv);
				}
			}
			luoiTuan.add(taoCotNgay(i, ngay, viec, rongChu));
		}
		Dimension kichThuocLuoi = luoiTuan.getPreferredSize();
		int chieuCaoLuoi = Math.max(kichThuocLuoi.height, MIN_CAO_COT);
		luoiTuan.setPreferredSize(new Dimension(0, chieuCaoLuoi));
		khungLuoi.setPreferredSize(new Dimension(0, chieuCaoLuoi));
		lblKhoangTuan.setText(dinhDangKhoangTuan(dau, dau.plusDays(6)));
		lblSoCongViec.setText(dsHienThi.size() + " công việc trong tuần");
		khungLuoi.revalidate();
		luoiTuan.revalidate();
		luoiTuan.repaint();
	}

	private JPanel taoCotNgay(int viTri, LocalDate ngay, List<CongViecRow> viec, int rongChu) {
		JPanel cot = new JPanel(new BorderLayout()) {
			private static final long serialVersionUID = 1L;

			@Override
			public Dimension getPreferredSize() {
				Dimension d = super.getPreferredSize();
				return new Dimension(d.width, Math.max(d.height, MIN_CAO_COT));
			}
		};
		cot.setBackground(NEN_COT);
		if (viTri > 0) {
			cot.setBorder(new MatteBorder(0, 1, 0, 0, VIEN_COT));
		}

		// --- Tiêu đề cột: Thứ + ngày/tháng (+ huy hiệu "0" nếu không có công việc) ---
		JPanel header = new JPanel(new BorderLayout());
		header.setBackground(NEN_HEADER);
		header.setBorder(new EmptyBorder(14, 12, 12, 10));
		JPanel chu = new JPanel();
		chu.setOpaque(false);
		chu.setLayout(new BoxLayout(chu, BoxLayout.Y_AXIS));
		JLabel lblThu = new JLabel(TEN_THU[viTri]);
		lblThu.setFont(FONT_BOLD);
		lblThu.setForeground(TEXT_DARK);
		JLabel lblNgay = new JLabel(ngay.format(FMT_NGAY_THANG));
		lblNgay.setFont(FONT_LABEL);
		lblNgay.setForeground(TEXT_MUTED);
		lblNgay.setBorder(new EmptyBorder(4, 0, 0, 0));
		chu.add(lblThu);
		chu.add(lblNgay);
		header.add(chu, BorderLayout.WEST);
		
		cot.add(header, BorderLayout.NORTH);

		// --- Thân cột: các thẻ công việc ---
		JPanel xep = new JPanel();
		xep.setOpaque(false);
		xep.setLayout(new BoxLayout(xep, BoxLayout.Y_AXIS));
		xep.setBorder(new EmptyBorder(2, 4, 8, 4));
		for (CongViecRow cv : viec) {
			xep.add(new TheCongViec(cv, rongChu, e -> xuLyHanhDong(cv)));
			xep.add(Box.createVerticalStrut(8));
		}
		JPanel than = new JPanel(new BorderLayout());
		than.setOpaque(false);
		than.add(xep, BorderLayout.NORTH);
		cot.add(than, BorderLayout.CENTER);
		return cot;
	}

	

	/** Khoảng tuần: "12 – 18 Tháng 10, 2026" (xử lý cả trường hợp tuần nằm giữa hai tháng / hai năm). */
	private static String dinhDangKhoangTuan(LocalDate dau, LocalDate cuoi) {
		if (dau.getYear() == cuoi.getYear() && dau.getMonth() == cuoi.getMonth()) {
			return dau.getDayOfMonth() + " – " + cuoi.getDayOfMonth() + " Tháng " + dau.getMonthValue() + ", "
					+ dau.getYear();
		}
		if (dau.getYear() == cuoi.getYear()) {
			return dau.getDayOfMonth() + " Tháng " + dau.getMonthValue() + " – " + cuoi.getDayOfMonth() + " Tháng "
					+ cuoi.getMonthValue() + ", " + cuoi.getYear();
		}
		return dau.getDayOfMonth() + " Tháng " + dau.getMonthValue() + ", " + dau.getYear() + " – "
				+ cuoi.getDayOfMonth() + " Tháng " + cuoi.getMonthValue() + ", " + cuoi.getYear();
	}

	// =====================================================================
	// HÀNH ĐỘNG TRÊN THẺ CÔNG VIỆC
	// =====================================================================
	private void xuLyHanhDong(CongViecRow cv) {
		if (TT_DANG_THUC_HIEN.equals(cv.trangThai)) {
			// Thẻ xanh dương (PhieuSuaChua đang sửa chữa) -> màn hình theo dõi, truyền mã PSC
			if (moTheoDoi != null) {
				moTheoDoi.accept(cv.maPhieu);
			}
		} else if (TT_CHO_BAT_DAU.equals(cv.trangThai)) {
			// Thẻ vàng (PhieuTiepNhan đã phân công) -> lập phiếu sửa chữa, truyền mã PTN
			if (moLapPhieuSuaChua != null) {
				moLapPhieuSuaChua.accept(cv.maPhieu);
			} else {
				lapPhieuSuaChuaTuThe(cv);
			}
		} else {
			xemChiTiet(cv);
		}
	}

	/** Lập phiếu sửa chữa ngay trên màn hình này (khi không truyền callback moLapPhieuSuaChua). */
	private void lapPhieuSuaChuaTuThe(CongViecRow cv) {
		int c = JOptionPane.showConfirmDialog(this,
				"Lập phiếu sửa chữa cho phiếu tiếp nhận " + cv.maPhieu + " (xe " + cv.bienSo + ")?",
				"Lập phiếu sửa chữa", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
		if (c != JOptionPane.YES_OPTION) {
			return;
		}
		String maPSC = lapPhieuSuaChua(cv.maPhieu, maNV);
		if (maPSC != null) {
			JOptionPane.showMessageDialog(this, "Đã lập phiếu sửa chữa " + maPSC + ".", "Thông báo",
					JOptionPane.INFORMATION_MESSAGE);
			taiLaiTuan(); // thẻ vàng sẽ chuyển thành thẻ xanh dương
		} else {
			JOptionPane.showMessageDialog(this, "Lập phiếu sửa chữa thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void xemChiTiet(CongViecRow cv) {
		// TODO: có thể tải thêm chi tiết (dịch vụ đã thực hiện, phụ tùng đã dùng...) từ DAO để hiển thị
		String nhanNgay = cv.nguon == CongViecRow.NGUON_PHIEU_SUA_CHUA ? "Ngày lập phiếu: " : "Ngày phân công: ";
		JOptionPane.showMessageDialog(this,
				"Mã phiếu: " + cv.maPhieu + "\nBiển số: " + cv.bienSo + "\nHãng xe: " + cv.hangXe + "\nLoại xe: "
						+ cv.loaiXe + "\n" + nhanNgay + (cv.ngay == null ? "" : cv.ngay.format(FMT_NGAY))
						+ "\nTrạng thái: " + cv.trangThai + "\nYêu cầu: " + cv.yeuCau,
				"Chi tiết công việc", JOptionPane.INFORMATION_MESSAGE);
	}

	// =====================================================================
	// MÀU THEO TRẠNG THÁI
	// =====================================================================
	private static Color mauChu(String tt) {
		if (TT_CHO_BAT_DAU.equals(tt)) {
			return new Color(176, 112, 0);
		}
		if (TT_DANG_THUC_HIEN.equals(tt)) {
			return PRIMARY;
		}
		return OK_FG;
	}

	private static Color mauNenThe(String tt) {
		if (TT_CHO_BAT_DAU.equals(tt)) {
			return new Color(255, 251, 235);
		}
		if (TT_DANG_THUC_HIEN.equals(tt)) {
			return new Color(238, 245, 255);
		}
		return new Color(240, 250, 243);
	}

	private static Color mauVienThe(String tt) {
		if (TT_CHO_BAT_DAU.equals(tt)) {
			return new Color(240, 200, 90);
		}
		if (TT_DANG_THUC_HIEN.equals(tt)) {
			return new Color(150, 190, 240);
		}
		return new Color(150, 205, 170);
	}

	private static String tenNut(String tt) {
		if (TT_CHO_BAT_DAU.equals(tt)) {
			return "Lập phiếu SC";
		}
		if (TT_DANG_THUC_HIEN.equals(tt)) {
			return "Theo dõi công việc";
		}
		return "Xem chi tiết";
	}

	// =====================================================================
	// THẺ CÔNG VIỆC TRONG LỊCH
	// =====================================================================
	private static class TheCongViec extends JPanel {
		private static final long serialVersionUID = 1L;
		private final Color nen, vien;

		TheCongViec(CongViecRow cv, int rongChu, java.awt.event.ActionListener hanhDong) {
			this.nen = mauNenThe(cv.trangThai);
			this.vien = mauVienThe(cv.trangThai);
			setOpaque(false);
			setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
			setBorder(new EmptyBorder(10, 12, 12, 12));
			setAlignmentX(Component.LEFT_ALIGNMENT);

			add(dong("●  " + cv.trangThai, FONT_SMALL_BOLD, mauChu(cv.trangThai), 0));
			add(dong(cv.bienSo, FONT_SECTION.deriveFont(15f), TEXT_DARK, 6));
			add(dong(cv.maPhieu, FONT_SMALL, TEXT_MUTED, 4));
			add(dong("Hãng xe: " + cv.hangXe, FONT_SMALL, TEXT_DARK, 10));
			add(dong("Loại xe: " + cv.loaiXe, FONT_SMALL, TEXT_DARK, 2));
			add(dong("Yêu cầu", FONT_SMALL, TEXT_MUTED, 10));
			add(dongNhieu(cv.yeuCau, rongChu));

			add(Box.createVerticalStrut(8));
			NutVien nut = new NutVien(tenNut(cv.trangThai), mauChu(cv.trangThai), vien);
			nut.setAlignmentX(Component.LEFT_ALIGNMENT);
			nut.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
			nut.addActionListener(hanhDong);
			add(nut);
		}

		private static JLabel dong(String text, java.awt.Font font, Color mau, int tren) {
			JLabel l = new JLabel(text);
			l.setFont(font);
			l.setForeground(mau);
			l.setBorder(new EmptyBorder(tren, 0, 0, 0));
			l.setAlignmentX(Component.LEFT_ALIGNMENT);
			return l;
		}

		/** Đoạn chữ tự xuống dòng theo bề rộng cho trước. */
		private static JLabel dongNhieu(String text, int rong) {
			String s = text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
			JLabel l = new JLabel("<html><body style='width:" + rong + "px'>" + s + "</body></html>");
			l.setFont(FONT_SMALL);
			l.setForeground(TEXT_DARK);
			l.setBorder(new EmptyBorder(2, 0, 0, 0));
			l.setAlignmentX(Component.LEFT_ALIGNMENT);
			return l;
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(nen);
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
			g2.setColor(vien);
			g2.setStroke(new BasicStroke(1.4f));
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/** Nút nhỏ nền trắng, viền và chữ cùng tông màu. */
	private static class NutVien extends JButton {
		private static final long serialVersionUID = 1L;
		private final Color mauVien;
		private boolean hover = false;

		NutVien(String text, Color mauChu, Color mauVien) {
			super(text);
			this.mauVien = mauVien;
			setFont(FONT_SMALL_BOLD);
			setForeground(mauChu);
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
			return new Dimension(d.width, Math.max(d.height, 30));
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(hover ? new Color(246, 249, 253) : Color.WHITE);
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
			g2.setColor(mauVien);
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
			g2.dispose();
			super.paintComponent(g);
		}
	}

	// =====================================================================
	// Ô CHỌN NGÀY DẠNG DROPDOWN (bấm vào hiện lịch tháng)
	// =====================================================================
	private static class NgayChonField extends Input {
		private static final long serialVersionUID = 1L;
		private LocalDate ngay;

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
			popup.add(new LichPanel(ngay == null ? LocalDate.now() : ngay, d -> {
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

	/** Bảng lịch tháng: chọn ngày, chuyển tháng trước / sau. */
	private static class LichPanel extends JPanel {
		private static final long serialVersionUID = 1L;
		private YearMonth thang;
		private final LocalDate dangChon;
		private final Consumer<LocalDate> khiChon;
		private final JLabel lblThang = new JLabel("", SwingConstants.CENTER);
		private final JPanel luoi = new JPanel(new GridLayout(0, 7, 2, 2));

		LichPanel(LocalDate dangChon, Consumer<LocalDate> khiChon) {
			super(new BorderLayout(0, 8));
			this.dangChon = dangChon;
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
