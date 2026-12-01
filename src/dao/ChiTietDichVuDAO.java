package dao;

import connectDB.ConnectDB;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import entity.ChiTietDichVu;
import entity.DichVu;
import entity.PhieuSuaChua;

/**
 * Lấy danh sách dịch vụ (tiền công) của một phiếu sửa chữa.
 *
 * Bảng dùng: ChiTietDichVu(maPSC, maDichVu, soLuong, donGia, thueSuatVAT, ghiChu,
 *                          thoiGianCapNhat, trangThai)
 *            DichVu(maDichVu, tenDichVu, loaiDichVu, donGiaHienTai, thueSuatVAT)
 * donGia lấy từ ChiTietDichVu (đơn giá tại thời điểm sửa chữa), không lấy donGiaHienTai.
 */
public class ChiTietDichVuDAO {

    /** Một dòng dịch vụ để hiển thị lên bảng thanh toán. */
    public static class DongDichVu {
        public final String maDichVu;
        public final String tenDichVu;
        public final int soLuong;
        public final double donGia;
        public final String ghiChu;
        public final double thueSuatVAT;
        public final String trangThai;

        public DongDichVu(String maDichVu, String tenDichVu, int soLuong, double donGia, String ghiChu,
                          double thueSuatVAT, String trangThai) {
            this.maDichVu = maDichVu;
            this.tenDichVu = tenDichVu;
            this.soLuong = soLuong;
            this.donGia = donGia;
            this.ghiChu = ghiChu;
            this.thueSuatVAT = thueSuatVAT;
            this.trangThai = trangThai;
        }

        public double thanhTien() {
            return soLuong * donGia;
        }
    }

    private static final String SQL =
            "SELECT ct.maDichVu, dv.tenDichVu, ct.soLuong, ct.donGia, ct.thueSuatVAT, ct.ghiChu, ct.trangThai " +
            "FROM ChiTietDichVu ct " +
            "JOIN DichVu dv ON ct.maDichVu = dv.maDichVu " +
            "WHERE ct.maPSC = ? " +
            "ORDER BY ct.maDichVu";

    public List<DongDichVu> getByMaPSC(String maPSC) {
        List<DongDichVu> ds = new ArrayList<>();
        Connection con = ConnectDB.getConnection();

        try (PreparedStatement stmt = con.prepareStatement(SQL)) {
            stmt.setString(1, maPSC);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ds.add(new DongDichVu(
                            rs.getString("maDichVu"),
                            rs.getString("tenDichVu"),
                            rs.getInt("soLuong"),
                            rs.getDouble("donGia"),
                            rs.getString("ghiChu"),
                            rs.getDouble("thueSuatVAT"),
                            rs.getString("trangThai")));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ds;
    }

    public List<ChiTietDichVu> getChiTietByMaPSC(String maPSC) throws SQLException {
        List<ChiTietDichVu> ds = new ArrayList<>();
        String sql = "SELECT ct.maDichVu, dv.tenDichVu, ct.soLuong, ct.donGia, ct.thueSuatVAT, "
                + "ct.ghiChu, ct.thoiGianCapNhat, ct.trangThai "
                + "FROM ChiTietDichVu ct "
                + "INNER JOIN DichVu dv ON dv.maDichVu = ct.maDichVu "
                + "WHERE ct.maPSC = ? ORDER BY ct.maDichVu";
        try (PreparedStatement stmt = connection().prepareStatement(sql)) {
            stmt.setString(1, maPSC);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Timestamp capNhat = rs.getTimestamp("thoiGianCapNhat");
                    DichVu dichVu = new DichVu(rs.getString("maDichVu"), rs.getString("tenDichVu"),
                            null, 0, 0);
                    ds.add(new ChiTietDichVu(new PhieuSuaChua(maPSC), dichVu,
                            rs.getInt("soLuong"), rs.getDouble("donGia"), rs.getDouble("thueSuatVAT"),
                            rs.getString("ghiChu"),
                            capNhat == null ? null : capNhat.toLocalDateTime(),
                            rs.getString("trangThai")));
                }
            }
        }
        return ds;
    }

    public void capNhatTienDo(Connection con, String maPSC, List<ChiTietDichVu> dichVu)
            throws SQLException {
        String sql = "UPDATE ChiTietDichVu SET trangThai = ?, ghiChu = ?, thoiGianCapNhat = ? "
                + "WHERE maPSC = ? AND maDichVu = ?";
        try (PreparedStatement stmt = con.prepareStatement(sql)) {
            for (ChiTietDichVu ct : dichVu) {
                String maDichVu = ct.getDichVu() == null ? null : ct.getDichVu().getMaDichVu();
                String trangThai = ct.getTrangThai();
                if (maDichVu == null || maDichVu.trim().isEmpty()
                        || !("Chưa thực hiện".equals(trangThai)
                                || "Đang thực hiện".equals(trangThai)
                                || "Hoàn thành".equals(trangThai))) {
                    throw new SQLException("Dữ liệu dịch vụ không hợp lệ.");
                }
                stmt.setNString(1, trangThai);
                stmt.setNString(2, ct.getGhiChu());
                if (ct.getThoiGianCapNhat() == null) {
                    stmt.setNull(3, java.sql.Types.TIMESTAMP);
                } else {
                    stmt.setTimestamp(3, Timestamp.valueOf(ct.getThoiGianCapNhat()));
                }
                stmt.setString(4, maPSC);
                stmt.setString(5, maDichVu);
                if (stmt.executeUpdate() != 1) {
                    throw new SQLException("Không tìm thấy dịch vụ " + maDichVu + " trong phiếu sửa chữa.");
                }
            }
        }
    }

    private Connection connection() throws SQLException {
        Connection con = ConnectDB.getConnection();
        if (con == null || con.isClosed()) {
            ConnectDB.getInstance().connect();
            con = ConnectDB.getConnection();
        }
        return con;
    }
}