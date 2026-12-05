package gui;

import static gui.UITheme.*;

import entity.NhanVien;

/**
 * Trang chủ dành cho vai trò THU NGÂN.
 * Menu chính: Trang chủ, Thanh toán hóa đơn, Báo cáo thống kê.
 */
public class TrangChuThuNganGUI extends TrangChuBaseGUI {
	private static final long serialVersionUID = 1L;

	// =====================================================================
	// ĐƯỜNG DẪN ICON CỦA TỪNG NÚT MENU - TỰ NHẬP VÀO GIỮA CẶP DẤU "".
	// Ví dụ: "/images/icon_trangChu.png" hoặc chỉ cần "icon_trangChu.png" (tự hiểu là nằm trong /images/).
	// Để rỗng thì sẽ hiện khung viền nét đứt.
	// =====================================================================
	private static final String ICON_TRANG_CHU = IMG_TRANG_CHU; 
	private static final String ICON_THANH_TOAN = "/images/icon_thanhToan.png"; 
	private static final String ICON_BAO_CAO = IMG_BAO_CAO; 
	
	public static final String KEY_CHI_TIET_THANH_TOAN = "chitietthanhtoan";
	private final DanhSachHoaDonGUI danhSachGUI;
	private final ThanhToanHoaDonGUI thanhToanGUI;
	private final BaoCaoThuNganGUI baoCaoGUI;

	private static final MucMenu[] MENU = {
			new MucMenu(KEY_TRANG_CHU, "Trang Chủ", ICON_TRANG_CHU),
			new MucMenu(KEY_THANH_TOAN, "Thanh Toán Hóa Đơn", ICON_THANH_TOAN),
			new MucMenu(KEY_BAO_CAO, "Báo Cáo Thống Kê", ICON_BAO_CAO) };

	public TrangChuThuNganGUI(NhanVien nv) {
		super(nv.getHoTenNV(), "Thu ngân", MENU);

		thanhToanGUI = new ThanhToanHoaDonGUI(() -> hienThi(KEY_THANH_TOAN));
		thanhToanGUI.setThuNgan(nv.getMaNV()); // thu ngân đang đăng nhập
		baoCaoGUI = new BaoCaoThuNganGUI(nv);
		danhSachGUI = new DanhSachHoaDonGUI(
		        () -> hienThi(KEY_TRANG_CHU),
		        maHD -> { // nút "Thanh toán"
		            thanhToanGUI.napHoaDon(maHD, false);
		            hienThi(KEY_CHI_TIET_THANH_TOAN, KEY_THANH_TOAN);
		        },
		        maHD -> { // nút "Xem hóa đơn" (chỉ xem)
		            thanhToanGUI.napHoaDon(maHD, true);
		            hienThi(KEY_CHI_TIET_THANH_TOAN, KEY_THANH_TOAN);
		        });
		themCard(KEY_THANH_TOAN, danhSachGUI);
		themCard(KEY_CHI_TIET_THANH_TOAN, thanhToanGUI);
		themCard(KEY_BAO_CAO, baoCaoGUI);

		hoanTat();
	}
	@Override
	protected void onHienThi(String key) {
	    if (KEY_THANH_TOAN.equals(key)) {
	        danhSachGUI.refresh();
	    } else if (KEY_CHI_TIET_THANH_TOAN.equals(key)) {
	        thanhToanGUI.refresh();
	    } else if (KEY_BAO_CAO.equals(key)) {
	        baoCaoGUI.datLai();
	    }
	}
}
