package dao;

import connectDB.ConnectDB;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import entity.ChiTietPhuTung;
import entity.PhuTung;
import entity.PhieuSuaChua;

/**
 * Lấy danh sách phụ tùng / vật tư đã dùng của một phiếu sửa chữa.
 *
 * Bảng dùng: ChiTietPhuTung(maPSC, maPhuTung, soLuongDuKien, donGia, thueSuatVAT,
 *                          soLuongDaDung, soLuongCapPhat)
 *            PhuTung(maPhuTung, tenPhuTung, maDanhMuc, donViTinh, donGiaHienTai, thueSuatVAT)
 * donGia lấy từ ChiTietPhuTung (đơn giá tại thời điểm sửa chữa), không lấy donGiaHienTai.
 */
public class ChiTietPhuTungDAO {

    /** Một dòng phụ tùng để hiển thị lên bảng thanh toán. */
    public static class DongPhuTung {
        public final String maPhuTung;
        public final String tenPhuTung;
        public final String donViTinh;
        public final int soLuong;
        public final double donGia;
        public final String ghiChu;
        public final int soLuongDuKien;
        public final int soLuongDaDung;
        public final int soLuongCapPhat;

        public DongPhuTung(String maPhuTung, String tenPhuTung, String donViTinh,
                           int soLuong, double donGia, String ghiChu,
                           int soLuongDuKien, int soLuongDaDung, int soLuongCapPhat) {
            this.maPhuTung = maPhuTung;
            this.tenPhuTung = tenPhuTung;
            this.donViTinh = donViTinh;
            this.soLuong = soLuong;
            this.donGia = donGia;
            this.ghiChu = ghiChu;
            this.soLuongDuKien = soLuongDuKien;
            this.soLuongDaDung = soLuongDaDung;
            this.soLuongCapPhat = soLuongCapPhat;
        }

        public double thanhTien() {
            return soLuong * donGia;
        }
    }

    private static final String SQL =
            "SELECT ct.maPhuTung, pt.tenPhuTung, pt.donViTinh, ct.soLuongDuKien, ct.soLuongDaDung, "
            + "ct.soLuongCapPhat, ct.donGia, ct.thueSuatVAT " +
            "FROM ChiTietPhuTung ct " +
            "JOIN PhuTung pt ON ct.maPhuTung = pt.maPhuTung " +
            "WHERE ct.maPSC = ? " +
            "ORDER BY ct.maPhuTung";

    public List<DongPhuTung> getByMaPSC(String maPSC) {
        List<DongPhuTung> ds = new ArrayList<>();
        Connection con = ConnectDB.getConnection();

        try (PreparedStatement stmt = con.prepareStatement(SQL)) {
            stmt.setString(1, maPSC);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ds.add(new DongPhuTung(
                            rs.getString("maPhuTung"),
                            rs.getString("tenPhuTung"),
                            rs.getString("donViTinh"),
                            rs.getInt("soLuongDaDung"),
                            rs.getDouble("donGia"),
                            null,
                            rs.getInt("soLuongDuKien"),
                            rs.getInt("soLuongDaDung"),
                            rs.getInt("soLuongCapPhat")));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ds;
    }

    public List<ChiTietPhuTung> getChiTietByMaPSC(String maPSC) throws SQLException {
        List<ChiTietPhuTung> ds = new ArrayList<>();
        String sql = "SELECT ct.maPhuTung, pt.tenPhuTung, pt.donViTinh, ct.soLuongDuKien, "
                + "ct.donGia, ct.thueSuatVAT, ct.soLuongDaDung, ct.soLuongCapPhat "
                + "FROM ChiTietPhuTung ct "
                + "INNER JOIN PhuTung pt ON pt.maPhuTung = ct.maPhuTung "
                + "WHERE ct.maPSC = ? ORDER BY ct.maPhuTung";
        try (PreparedStatement stmt = connection().prepareStatement(sql)) {
            stmt.setString(1, maPSC);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    PhuTung phuTung = new PhuTung(rs.getString("maPhuTung"),
                            rs.getString("tenPhuTung"), rs.getString("donViTinh"),
                            rs.getDouble("donGia"), rs.getDouble("thueSuatVAT"),
                            null, new ArrayList<>());
                    ds.add(new ChiTietPhuTung(new PhieuSuaChua(maPSC), phuTung,
                            rs.getInt("soLuongDuKien"), rs.getDouble("donGia"),
                            rs.getDouble("thueSuatVAT"), rs.getInt("soLuongDaDung"),
                            rs.getInt("soLuongCapPhat")));
                }
            }
        }
        return ds;
    }

    public int themPhuTungPhatSinh(Connection con, String maPSC, String maPhuTung, int soLuong)
            throws SQLException {
        if (con == null || maPSC == null || maPhuTung == null || soLuong <= 0) {
            throw new SQLException("Thông tin phụ tùng phát sinh không hợp lệ.");
        }

        Integer soLuongDuKienHienTai = null;
        try (PreparedStatement stmt = con.prepareStatement(
                "SELECT soLuongDuKien FROM ChiTietPhuTung WITH (UPDLOCK, HOLDLOCK) "
                        + "WHERE maPSC = ? AND maPhuTung = ?")) {
            stmt.setString(1, maPSC);
            stmt.setString(2, maPhuTung);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    soLuongDuKienHienTai = rs.getInt("soLuongDuKien");
                }
            }
        }

        if (soLuongDuKienHienTai != null) {
            if (soLuongDuKienHienTai > Integer.MAX_VALUE - soLuong) {
                throw new SQLException("Tổng số lượng dự kiến vượt quá giới hạn cho phép.");
            }
            int soLuongDuKienMoi = soLuongDuKienHienTai + soLuong;
            try (PreparedStatement stmt = con.prepareStatement(
                    "UPDATE ChiTietPhuTung SET soLuongDuKien = ? "
                            + "WHERE maPSC = ? AND maPhuTung = ?")) {
                stmt.setInt(1, soLuongDuKienMoi);
                stmt.setString(2, maPSC);
                stmt.setString(3, maPhuTung);
                if (stmt.executeUpdate() != 1) {
                    throw new SQLException("Không thể cập nhật số lượng phụ tùng " + maPhuTung + ".");
                }
            }
            return soLuongDuKienMoi;
        }

        String sqlThem = "INSERT INTO ChiTietPhuTung "
                + "(maPSC, maPhuTung, soLuongDuKien, donGia, thueSuatVAT, soLuongDaDung, soLuongCapPhat) "
                + "SELECT ?, maPhuTung, ?, donGiaHienTai, thueSuatVAT, 0, 0 "
                + "FROM PhuTung WHERE maPhuTung = ?";
        try (PreparedStatement stmt = con.prepareStatement(sqlThem)) {
            stmt.setString(1, maPSC);
            stmt.setInt(2, soLuong);
            stmt.setString(3, maPhuTung);
            if (stmt.executeUpdate() != 1) {
                throw new SQLException("Không tìm thấy phụ tùng " + maPhuTung + ".");
            }
        }
        return soLuong;
    }

    public void capNhatTienDo(Connection con, String maPSC, List<ChiTietPhuTung> phuTung)
            throws SQLException {
        for (ChiTietPhuTung ct : phuTung) {
            String maPhuTung = ct.getPhuTung() == null ? null : ct.getPhuTung().getMaPhuTung();
            if (maPhuTung == null || maPhuTung.trim().isEmpty() || ct.getSoLuongDuKien() <= 0
                    || ct.getSoLuongDaDung() < 0 || ct.getSoLuongCapPhat() < 0
                    || ct.getSoLuongDaDung() > ct.getSoLuongCapPhat()) {
                throw new SQLException("Dữ liệu phụ tùng không hợp lệ.");
            }

            Integer duKienTrongCSDL = null;
            Integer capPhatTrongCSDL = null;
            try (PreparedStatement stmt = con.prepareStatement(
                    "SELECT soLuongDuKien, soLuongCapPhat FROM ChiTietPhuTung "
                            + "WHERE maPSC = ? AND maPhuTung = ?")) {
                stmt.setString(1, maPSC);
                stmt.setString(2, maPhuTung);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        duKienTrongCSDL = rs.getInt("soLuongDuKien");
                        capPhatTrongCSDL = rs.getInt("soLuongCapPhat");
                    }
                }
            }

            if (capPhatTrongCSDL != null) {
                if (ct.getSoLuongDuKien() != duKienTrongCSDL || ct.getSoLuongCapPhat() != capPhatTrongCSDL) {
                    throw new SQLException("Dữ liệu phụ tùng " + maPhuTung
                            + " đã thay đổi. Hãy tải lại phiếu trước khi lưu.");
                }
                try (PreparedStatement stmt = con.prepareStatement(
                        "UPDATE ChiTietPhuTung SET soLuongDaDung = ? "
                                + "WHERE maPSC = ? AND maPhuTung = ? AND soLuongDaDung <= soLuongCapPhat")) {
                    stmt.setInt(1, ct.getSoLuongDaDung());
                    stmt.setString(2, maPSC);
                    stmt.setString(3, maPhuTung);
                    if (stmt.executeUpdate() != 1) {
                        throw new SQLException("Không thể cập nhật phụ tùng " + maPhuTung + ".");
                    }
                }
            } else {
                if (ct.getSoLuongCapPhat() != 0 || ct.getSoLuongDaDung() != 0) {
                    throw new SQLException("Phụ tùng mới chưa được cấp phát.");
                }
                String sqlThem = "INSERT INTO ChiTietPhuTung "
                        + "(maPSC, maPhuTung, soLuongDuKien, donGia, thueSuatVAT, soLuongDaDung, soLuongCapPhat) "
                        + "SELECT ?, maPhuTung, ?, donGiaHienTai, thueSuatVAT, 0, 0 "
                        + "FROM PhuTung WHERE maPhuTung = ?";
                try (PreparedStatement stmt = con.prepareStatement(sqlThem)) {
                    stmt.setString(1, maPSC);
                    stmt.setInt(2, ct.getSoLuongDuKien());
                    stmt.setString(3, maPhuTung);
                    if (stmt.executeUpdate() != 1) {
                        throw new SQLException("Không tìm thấy phụ tùng " + maPhuTung + ".");
                    }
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