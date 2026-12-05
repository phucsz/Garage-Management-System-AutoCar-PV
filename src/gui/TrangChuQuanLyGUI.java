package gui;

import static gui.UITheme.*;
import javax.swing.SwingUtilities;

import entity.NhanVien;

/**
 * Trang chủ dành cho vai trò QUẢN LÝ.
 * Menu chính: Trang chủ, Quản lý phụ tùng, Quản lý dịch vụ, Nhân viên, Khuyến mãi, Báo cáo thống kê.
 */
public class TrangChuQuanLyGUI extends TrangChuBaseGUI {
	private static final long serialVersionUID = 1L;

	// =====================================================================
	// ĐƯỜNG DẪN ICON CỦA TỪNG NÚT MENU - TỰ NHẬP VÀO GIỮA CẶP DẤU "".
	// Ví dụ: "/images/icon_trangChu.png" hoặc chỉ cần "icon_trangChu.png" (tự hiểu là nằm trong /images/).
	// Để rỗng thì sẽ hiện khung viền nét đứt.
	// =====================================================================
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
			new MucMenu(KEY_BAO_CAO, "Báo Cáo Thống Kê", ICON_BAO_CAO) };
	
	public static final String KEY_NHAP_KHO = "nhapkho";
	public static final String KEY_TRA_CUU_PHIEU_NHAP_KHO = "tracuuphieunhapkho";
	
	private final NhanVienGUI nhanVienGUI;
	private final QuanLyPhuTungGUI phuTungGUI;
	private final QuanLyDichVuGUI dichVuGUI;
	private final NhapKhoGUI nhapKhoGUI;
	private final PhanCongCongViecGUI phanCongGUI;
	private final TraCuuPhieuNhapKhoGUI traCuuPhieuNhapGUI;
	private final KhuyenMaiGUI khuyenMaiGUI;
	private final DuyetYeuCauXuatKhoGUI yeuCauXuatKhoGUI;
	private final BaoCaoQuanLyGUI baoCaoThongKeGUI;
	

	
	public TrangChuQuanLyGUI(NhanVien nv) {
		super(nv.getHoTenNV(), "Quản lý", MENU);

		nhanVienGUI = new NhanVienGUI(() -> hienThi(KEY_TRANG_CHU));
		themCard(KEY_NHAN_VIEN, nhanVienGUI);
		
		phuTungGUI = new QuanLyPhuTungGUI(
		        () -> hienThi(KEY_TRANG_CHU),                         // Trang chủ quản lý
		        () -> hienThi(KEY_NHAP_KHO, KEY_PHU_TUNG),            // Nhập kho
		        () -> hienThi(KEY_TRA_CUU_PHIEU_NHAP_KHO, KEY_PHU_TUNG)); // Tra cứu phiếu nhập kho
		themCard(KEY_PHU_TUNG, phuTungGUI);
		
		nhapKhoGUI = new NhapKhoGUI(() -> hienThi(KEY_PHU_TUNG));       // nút "Quản lý kho"
		traCuuPhieuNhapGUI = new TraCuuPhieuNhapKhoGUI(() -> hienThi(KEY_PHU_TUNG));
		nhapKhoGUI.setNguoiLap(nv.getMaNV(), nv.getHoTenNV()); // người lập phiếu (xem lưu ý bên dưới)
		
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
		
		hoanTat();
	}

	@Override
	protected void onHienThi(String key) {
		if (KEY_NHAN_VIEN.equals(key)) {
			nhanVienGUI.refresh();
		}
		if (KEY_PHU_TUNG.equals(key)) {
			phuTungGUI.refresh();
		}
		if (KEY_DICH_VU.equals(key)) {
			dichVuGUI.refresh();
		}
		if (KEY_KHUYEN_MAI.equals(key)) {
			khuyenMaiGUI.refresh();
		} 
		if (KEY_PHAN_CONG.equals(key)) {
		    phanCongGUI.refresh();
		}
		if (KEY_YEU_CAU.equals(key)) {
			yeuCauXuatKhoGUI.refresh();
		}
	}

//	public static void main(String[] args) {
//		SwingUtilities.invokeLater(() -> new TrangChuQuanLyGUI("Nguyễn Văn A").setVisible(true));
//	}
}
