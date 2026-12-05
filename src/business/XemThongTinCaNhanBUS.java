package business;

import java.sql.SQLException;

import dao.TaiKhoanDAO;
import dao.XemThongTinCaNhanDAO;
import entity.ThongTinCaNhan;

public class XemThongTinCaNhanBUS {
	private static final int MIN_DO_DAI_MAT_KHAU = 6;
	private static final int MAX_DO_DAI_MAT_KHAU = 100;

	private final XemThongTinCaNhanDAO thongTinDAO = new XemThongTinCaNhanDAO();
	private final TaiKhoanDAO taiKhoanDAO = new TaiKhoanDAO();

	public ThongTinCaNhan layThongTinNhanVien(String maNV) throws SQLException {
		if (maNV == null || maNV.trim().isEmpty()) {
			throw new IllegalArgumentException("Không xác định được nhân viên đang đăng nhập.");
		}
		return thongTinDAO.layThongTinNhanVien(maNV.trim());
	}

	public boolean capNhatThongTinLienHe(String maNV, String sdt, String email, String diaChi)
			throws SQLException {
		if (maNV == null || maNV.trim().isEmpty()) {
			throw new IllegalArgumentException("Không xác định được nhân viên đang đăng nhập.");
		}
		String soDienThoai = sdt == null ? "" : sdt.trim();
		String emailMoi = email == null ? "" : email.trim();
		String diaChiMoi = diaChi == null ? "" : diaChi.trim();
		if (!soDienThoai.matches("0\\d{9}")) {
			throw new IllegalArgumentException("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0.");
		}
		if (!emailMoi.isEmpty() && !emailMoi.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
			throw new IllegalArgumentException("Email không hợp lệ.");
		}
		if (emailMoi.length() > 100) {
			throw new IllegalArgumentException("Email tối đa 100 ký tự.");
		}
		if (diaChiMoi.length() > 255) {
			throw new IllegalArgumentException("Địa chỉ liên lạc tối đa 255 ký tự.");
		}
		return thongTinDAO.capNhatThongTinLienHe(
				maNV.trim(), soDienThoai, emailMoi, diaChiMoi);
	}

	public String doiMatKhau(String maNV, String matKhauHienTai, String matKhauMoi)
			throws SQLException {
		if (maNV == null || maNV.trim().isEmpty()) {
			return "Không xác định được nhân viên đang đăng nhập.";
		}
		if (matKhauHienTai == null || matKhauHienTai.isEmpty()) {
			return "Vui lòng nhập mật khẩu hiện tại.";
		}
		if (matKhauMoi == null || matKhauMoi.length() < MIN_DO_DAI_MAT_KHAU) {
			return "Mật khẩu mới phải có ít nhất " + MIN_DO_DAI_MAT_KHAU + " ký tự.";
		}
		if (matKhauMoi.length() > MAX_DO_DAI_MAT_KHAU) {
			return "Mật khẩu mới không được vượt quá " + MAX_DO_DAI_MAT_KHAU + " ký tự.";
		}
		if (matKhauMoi.equals(matKhauHienTai)) {
			return "Mật khẩu mới phải khác mật khẩu hiện tại.";
		}
		return taiKhoanDAO.doiMatKhau(maNV.trim(), matKhauHienTai, matKhauMoi)
				? null
				: "Mật khẩu hiện tại không đúng hoặc tài khoản không tồn tại.";
	}
}
