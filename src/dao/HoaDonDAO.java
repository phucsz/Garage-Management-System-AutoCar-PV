package dao;

import connectDB.ConnectDB;
import entity.*;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HoaDonDAO {
    private static final DateTimeFormatter FMT_MA_HOA_DON = DateTimeFormatter.ofPattern("ddMMyyyy");
    private final ChiTietDichVuDAO chiTietDichVuDAO = new ChiTietDichVuDAO();
    private final ChiTietPhuTungDAO chiTietPhuTungDAO = new ChiTietPhuTungDAO();

    public List<HoaDon> timKiem(String maHoaDon, String khachHang, String bienSo, LocalDate ngayLap,
            LocalDate ngayThanhToan, String trangThai) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT h.maHoaDon, h.ngayLap, h.hinhThucThanhToan, h.trangThai, "
                + "h.maPSC, h.maNVThuNgan, h.maKH, h.maChuongTrinh, h.ngayThanhToan, "
                + "k.hoTenKH, k.noiSinh, k.ngaySinh, k.cccd, k.sdt, k.diaChi, k.email, "
                + "psc.ngayLapPhieu, psc.trangThai AS trangThaiPSC, psc.maNVPhuTrach, "
                + "nvPhuTrach.hoTenNV AS tenNVPhuTrach, nvThuNgan.hoTenNV AS tenNVThuNgan, "
                + "ptn.maPTN, ptn.bienSoXe, "
                + "x.hangXe, x.loaiXe, x.congSuat, x.mauXe, x.soThangDaDi, "
                + "km.tenChuongTrinh, km.ngayBatDau, km.ngayKetThuc, km.loaiKhuyenMai, km.giaTriKhuyenMai "
                + "FROM HoaDon h "
                + "LEFT JOIN KhachHang k ON k.maKH = h.maKH "
                + "LEFT JOIN PhieuSuaChua psc ON psc.maPSC = h.maPSC "
                + "LEFT JOIN NhanVien nvPhuTrach ON nvPhuTrach.maNV = psc.maNVPhuTrach "
                + "LEFT JOIN NhanVien nvThuNgan ON nvThuNgan.maNV = h.maNVThuNgan "
                + "LEFT JOIN PhieuTiepNhan ptn ON ptn.maPTN = psc.maPTN "
                + "LEFT JOIN Xe x ON x.bienSoXe = ptn.bienSoXe "
                + "LEFT JOIN ChuongTrinhKhuyenMai km ON km.maChuongTrinh = h.maChuongTrinh "
                + "WHERE 1 = 1");
        List<Object> parameters = new ArrayList<>();
        if (maHoaDon != null && !maHoaDon.trim().isEmpty()) {
            sql.append(" AND h.maHoaDon LIKE ?");
            parameters.add("%" + maHoaDon.trim() + "%");
        }
        if (khachHang != null && !khachHang.trim().isEmpty()) {
            sql.append(" AND (k.hoTenKH LIKE ? OR k.sdt LIKE ?)");
            parameters.add("%" + khachHang.trim() + "%");
            parameters.add("%" + khachHang.trim() + "%");
        }
        if (bienSo != null && !bienSo.trim().isEmpty()) {
            sql.append(" AND ptn.bienSoXe LIKE ?");
            parameters.add("%" + bienSo.trim() + "%");
        }
        if (ngayLap != null) {
            sql.append(" AND CAST(h.ngayLap AS DATE) = ?");
            parameters.add(Date.valueOf(ngayLap));
        }
        if (ngayThanhToan != null) {
            sql.append(" AND CAST(h.ngayThanhToan AS DATE) = ?");
            parameters.add(Date.valueOf(ngayThanhToan));
        }
        if (trangThai != null) {
            sql.append(" AND h.trangThai = ?");
            parameters.add(trangThai);
        }
        sql.append(" ORDER BY h.ngayLap DESC, h.maHoaDon DESC");
        return truyVan(sql.toString(), parameters);
    }

    public HoaDon timTheoMa(String maHoaDon) throws SQLException {
        List<Object> parameters = new ArrayList<>();
        parameters.add(maHoaDon);
        List<HoaDon> ketQua = truyVan("SELECT h.maHoaDon, h.ngayLap, h.hinhThucThanhToan, h.trangThai, "
                + "h.maPSC, h.maNVThuNgan, h.maKH, h.maChuongTrinh, h.ngayThanhToan, "
                + "k.hoTenKH, k.noiSinh, k.ngaySinh, k.cccd, k.sdt, k.diaChi, k.email, "
                + "psc.ngayLapPhieu, psc.trangThai AS trangThaiPSC, psc.maNVPhuTrach, "
                + "nvPhuTrach.hoTenNV AS tenNVPhuTrach, nvThuNgan.hoTenNV AS tenNVThuNgan, "
                + "ptn.maPTN, ptn.bienSoXe, "
                + "x.hangXe, x.loaiXe, x.congSuat, x.mauXe, x.soThangDaDi, "
                + "km.tenChuongTrinh, km.ngayBatDau, km.ngayKetThuc, km.loaiKhuyenMai, km.giaTriKhuyenMai "
                + "FROM HoaDon h "
                + "LEFT JOIN KhachHang k ON k.maKH = h.maKH "
                + "LEFT JOIN PhieuSuaChua psc ON psc.maPSC = h.maPSC "
                + "LEFT JOIN NhanVien nvPhuTrach ON nvPhuTrach.maNV = psc.maNVPhuTrach "
                + "LEFT JOIN NhanVien nvThuNgan ON nvThuNgan.maNV = h.maNVThuNgan "
                + "LEFT JOIN PhieuTiepNhan ptn ON ptn.maPTN = psc.maPTN "
                + "LEFT JOIN Xe x ON x.bienSoXe = ptn.bienSoXe "
                + "LEFT JOIN ChuongTrinhKhuyenMai km ON km.maChuongTrinh = h.maChuongTrinh "
                + "WHERE h.maHoaDon = ?", parameters);
        return ketQua.isEmpty() ? null : ketQua.get(0);
    }

    private List<HoaDon> truyVan(String sql, List<Object> parameters) throws SQLException {
        List<HoaDon> ketQua = new ArrayList<>();
        try (PreparedStatement stmt = connection().prepareStatement(sql)) {
            for (int i = 0; i < parameters.size(); i++) {
                stmt.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ketQua.add(docHoaDon(rs));
                }
            }
        }
        for (HoaDon hoaDon : ketQua) {
            PhieuSuaChua phieu = hoaDon.getPhieuSuaChua();
            if (phieu != null && phieu.getMaPSC() != null) {
                phieu.setChiTietDichVu(new ArrayList<>(chiTietDichVuDAO.getChiTietByMaPSC(phieu.getMaPSC())));
                phieu.setChiTietPhuTung(new ArrayList<>(chiTietPhuTungDAO.getChiTietByMaPSC(phieu.getMaPSC())));
            }
        }
        return ketQua;
    }

    private HoaDon docHoaDon(ResultSet rs) throws SQLException {
        String maKH = rs.getString("maKH");
        Date ngaySinh = rs.getDate("ngaySinh");
        KhachHang khachHang = maKH == null ? null : new KhachHang(maKH, rs.getString("hoTenKH"),
                rs.getString("noiSinh"), ngaySinh == null ? null : ngaySinh.toLocalDate(), rs.getString("cccd"),
                rs.getString("sdt"), rs.getString("diaChi"), rs.getString("email"));

        String bienSoXe = rs.getString("bienSoXe");
        Xe xe = bienSoXe == null ? null : new Xe(bienSoXe, rs.getString("loaiXe"), rs.getInt("congSuat"),
                rs.getString("hangXe"), rs.getString("mauXe"), rs.getInt("soThangDaDi"));
        PhieuTiepNhan phieuTiepNhan = null;
        String maPTN = rs.getString("maPTN");
        if (maPTN != null) {
            phieuTiepNhan = new PhieuTiepNhan(maPTN);
            phieuTiepNhan.setXe(xe);
            phieuTiepNhan.setKhachHang(khachHang);
        }

        String maPSC = rs.getString("maPSC");
        PhieuSuaChua phieuSuaChua = null;
        if (maPSC != null) {
            phieuSuaChua = new PhieuSuaChua(maPSC);
            phieuSuaChua.setPhieuTiepNhan(phieuTiepNhan);
            phieuSuaChua.setTrangThai(rs.getString("trangThaiPSC"));
            String maNVPhuTrach = rs.getString("maNVPhuTrach");
            if (maNVPhuTrach != null) {
                NhanVien nhanVienPhuTrach = new NhanVien(maNVPhuTrach);
                nhanVienPhuTrach.setHoTenNV(rs.getString("tenNVPhuTrach"));
                phieuSuaChua.setNhanVienPhuTrach(nhanVienPhuTrach);
            }
            Timestamp ngayLapPhieu = rs.getTimestamp("ngayLapPhieu");
            phieuSuaChua.setNgayLapPhieu(ngayLapPhieu == null ? null : ngayLapPhieu.toLocalDateTime());
        }

        String maChuongTrinh = rs.getString("maChuongTrinh");
        ChuongTrinhKhuyenMai khuyenMai = null;
        if (maChuongTrinh != null) {
            Date ngayBatDau = rs.getDate("ngayBatDau");
            Date ngayKetThuc = rs.getDate("ngayKetThuc");
            khuyenMai = new ChuongTrinhKhuyenMai(maChuongTrinh, rs.getString("tenChuongTrinh"),
                    ngayBatDau == null ? null : ngayBatDau.toLocalDate(),
                    ngayKetThuc == null ? null : ngayKetThuc.toLocalDate(),
                    rs.getString("loaiKhuyenMai"), rs.getDouble("giaTriKhuyenMai"));
        }

        String maNVThuNgan = rs.getString("maNVThuNgan");
        NhanVien nhanVienThuNgan = maNVThuNgan == null ? null : new NhanVien(maNVThuNgan);
        if (nhanVienThuNgan != null) {
            nhanVienThuNgan.setHoTenNV(rs.getString("tenNVThuNgan"));
        }
        Timestamp ngayLap = rs.getTimestamp("ngayLap");
        Timestamp ngayThanhToan = rs.getTimestamp("ngayThanhToan");
        return new HoaDon(rs.getString("maHoaDon"), ngayLap == null ? null : ngayLap.toLocalDateTime(),
                rs.getString("hinhThucThanhToan"), rs.getString("trangThai"), phieuSuaChua,
                nhanVienThuNgan, khachHang, khuyenMai,
                ngayThanhToan == null ? null : ngayThanhToan.toLocalDateTime());
    }

    public boolean capNhatThanhToan(Connection con, String maHoaDon, String hinhThucThanhToan,
            String maChuongTrinh, String maNVThuNgan) throws SQLException {
        String sql = "UPDATE HoaDon SET hinhThucThanhToan = ?, trangThai = N'Đã thanh toán', "
                + "maNVThuNgan = ?, maChuongTrinh = ?, ngayThanhToan = GETDATE() "
                + "WHERE maHoaDon = ? AND trangThai = N'Chưa thanh toán'";
        try (PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setNString(1, hinhThucThanhToan);
            stmt.setString(2, maNVThuNgan);
            if (maChuongTrinh == null) {
                stmt.setNull(3, Types.NVARCHAR);
            } else {
                stmt.setString(3, maChuongTrinh);
            }
            stmt.setString(4, maHoaDon);
            return stmt.executeUpdate() == 1;
        }
    }

    private Connection connection() throws SQLException {
        Connection con = ConnectDB.getConnection();
        if (con == null || con.isClosed()) {
            ConnectDB.getInstance().connect();
            con = ConnectDB.getConnection();
        }
        if (con == null) {
            throw new SQLException("Không thể kết nối cơ sở dữ liệu.");
        }
        return con;
    }

    public String taoHoaDonChoPhieuSuaChua(Connection con, String maPSC) throws SQLException {
        if (con == null || maPSC == null || maPSC.trim().isEmpty()) {
            throw new SQLException("Thiếu kết nối hoặc mã phiếu sửa chữa để tạo hóa đơn.");
        }

        String maHoaDon = taoMaHoaDonMoi(con);
        String sql = "INSERT INTO HoaDon "
                + "(maHoaDon, ngayLap, hinhThucThanhToan, trangThai, maPSC, maNVThuNgan, "
                + "maKH, maChuongTrinh, ngayThanhToan) "
                + "SELECT ?, GETDATE(), NULL, N'Chưa thanh toán', psc.maPSC, NULL, "
                + "ptn.maKH, NULL, NULL "
                + "FROM PhieuSuaChua psc "
                + "INNER JOIN PhieuTiepNhan ptn ON ptn.maPTN = psc.maPTN "
                + "WHERE psc.maPSC = ? AND psc.trangThai = N'Hoàn thành' "
                + "AND NOT EXISTS (SELECT 1 FROM HoaDon hd WHERE hd.maPSC = psc.maPSC)";
        try (PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, maHoaDon);
            stmt.setString(2, maPSC);
            if (stmt.executeUpdate() != 1) {
                throw new SQLException("Không thể tạo hóa đơn cho phiếu sửa chữa " + maPSC
                        + ". Phiếu không tồn tại, chưa hoàn thành hoặc đã có hóa đơn.");
            }
        }
        return maHoaDon;
    }

    private String taoMaHoaDonMoi(Connection con) throws SQLException {
        String prefix = "HD" + LocalDate.now().format(FMT_MA_HOA_DON);
        int soThuTuLonNhat = 0;
        try (PreparedStatement stmt = con.prepareStatement(
                "SELECT maHoaDon FROM HoaDon WITH (UPDLOCK, HOLDLOCK) WHERE maHoaDon LIKE ?")) {
            stmt.setString(1, prefix + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String maHoaDon = rs.getString("maHoaDon");
                    if (maHoaDon == null || maHoaDon.length() != prefix.length() + 3
                            || !maHoaDon.startsWith(prefix)) {
                        continue;
                    }
                    String soThuTu = maHoaDon.substring(prefix.length());
                    if (soThuTu.matches("\\d{3}")) {
                        soThuTuLonNhat = Math.max(soThuTuLonNhat, Integer.parseInt(soThuTu));
                    }
                }
            }
        }
        if (soThuTuLonNhat >= 999) {
            throw new SQLException("Đã hết số thứ tự hóa đơn trong ngày.");
        }
        return prefix + String.format(Locale.ROOT, "%03d", soThuTuLonNhat + 1);
    }

    private void napChiTietPhieuSuaChua(PhieuSuaChua phieu) {
        if (phieu == null || phieu.getMaPSC() == null) {
            return;
        }
        Connection con = ConnectDB.getConnection();
        ArrayList<ChiTietDichVu> dichVu = new ArrayList<>();
        ArrayList<ChiTietPhuTung> phuTung = new ArrayList<>();

        String sqlDichVu = "SELECT ctdv.maDichVu, ctdv.soLuong, ctdv.donGia, ctdv.thueSuatVAT, "
                + "ctdv.ghiChu, ctdv.thoiGianCapNhat, ctdv.trangThai, dv.tenDichVu, dv.loaiDichVu, "
                + "dv.donGiaHienTai, dv.thueSuatVAT AS vatDichVu "
                + "FROM ChiTietDichVu ctdv "
                + "JOIN DichVu dv ON dv.maDichVu = ctdv.maDichVu "
                + "WHERE ctdv.maPSC = ?";
        try (PreparedStatement stmt = con.prepareStatement(sqlDichVu)) {
            stmt.setString(1, phieu.getMaPSC());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    DichVu dv = new DichVu(rs.getString("maDichVu"), rs.getString("tenDichVu"),
                            rs.getString("loaiDichVu"), rs.getDouble("donGiaHienTai"),
                            rs.getDouble("vatDichVu"));
                    Timestamp capNhat = rs.getTimestamp("thoiGianCapNhat");
                    dichVu.add(new ChiTietDichVu(phieu, dv, rs.getInt("soLuong"), rs.getDouble("donGia"),
                            rs.getDouble("thueSuatVAT"), rs.getString("ghiChu"),
                            capNhat == null ? null : capNhat.toLocalDateTime(), rs.getString("trangThai")));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        String sqlPhuTung = "SELECT ctpt.maPhuTung, ctpt.soLuongDuKien, ctpt.donGia, ctpt.thueSuatVAT, "
                + "ctpt.soLuongDaDung, ctpt.soLuongCapPhat, pt.tenPhuTung, pt.donViTinh, "
                + "pt.donGiaHienTai, pt.thueSuatVAT AS vatPhuTung "
                + "FROM ChiTietPhuTung ctpt "
                + "JOIN PhuTung pt ON pt.maPhuTung = ctpt.maPhuTung "
                + "WHERE ctpt.maPSC = ?";
        try (PreparedStatement stmt = con.prepareStatement(sqlPhuTung)) {
            stmt.setString(1, phieu.getMaPSC());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    PhuTung pt = new PhuTung(rs.getString("maPhuTung"), rs.getString("tenPhuTung"),
                            rs.getString("donViTinh"), rs.getDouble("donGiaHienTai"),
                            rs.getDouble("vatPhuTung"), null, null);
                    phuTung.add(new ChiTietPhuTung(phieu, pt, rs.getInt("soLuongDaDung"),
                            rs.getDouble("donGia"), rs.getDouble("thueSuatVAT"),
                            rs.getInt("soLuongDaDung"), rs.getInt("soLuongCapPhat")));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        phieu.setChiTietDichVu(dichVu);
        phieu.setChiTietPhuTung(phuTung);
    }

    public List<HoaDon> getAllHoaDon() {
        List<HoaDon> dsHoaDon = new ArrayList<>();
        Connection con = ConnectDB.getConnection();
        String sql = "SELECT h.*, " +
                 "k.hoTenKH, k.noiSinh AS noiSinhKH, k.ngaySinh AS ngaySinhKH, k.cccd AS cccdKH, k.sdt AS sdtKH, k.diaChi AS diaChiKH, k.email AS emailKH, " +
                 "COALESCE((SELECT SUM(ctdv.soLuong * ctdv.donGia) FROM ChiTietDichVu ctdv WHERE ctdv.maPSC = h.maPSC), 0) AS tongTienDichVu, " +
                 "COALESCE((SELECT SUM(ctpt.soLuongDaDung * ctpt.donGia) FROM ChiTietPhuTung ctpt WHERE ctpt.maPSC = h.maPSC), 0) AS tongTienPhuTung, " +
                 "km.tenChuongTrinh, km.ngayBatDau, km.ngayKetThuc, km.loaiKhuyenMai, km.giaTriKhuyenMai " +
                     "FROM HoaDon h " +
                     "LEFT JOIN KhachHang k ON h.maKH = k.maKH " +
                     "LEFT JOIN ChuongTrinhKhuyenMai km ON h.maChuongTrinh = km.maChuongTrinh";
        
        try {
            PreparedStatement stmt = con.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                String maHoaDon = rs.getString("maHoaDon");
                LocalDateTime ngayLap = rs.getTimestamp("ngayLap") != null ? rs.getTimestamp("ngayLap").toLocalDateTime() : null;
                String hinhThucThanhToan = rs.getString("hinhThucThanhToan");
                String trangThai = rs.getString("trangThai");
                Timestamp ngayThanhToan = rs.getTimestamp("ngayThanhToan");
                String maPSC = rs.getString("maPSC");
                String maNVThuNgan = rs.getString("maNVThuNgan");
                String maKH = rs.getString("maKH");
                String maChuongTrinh = rs.getString("maChuongTrinh");

                // Khởi tạo Khách hàng đầy đủ thông tin
                KhachHang kh = new KhachHang(maKH, 
                    rs.getString("hoTenKH"), 
                    rs.getString("noiSinhKH"), 
                    rs.getDate("ngaySinhKH") != null ? rs.getDate("ngaySinhKH").toLocalDate() : null, 
                    rs.getString("cccdKH"), 
                    rs.getString("sdtKH"), 
                    rs.getString("diaChiKH"), 
                    rs.getString("emailKH")
                );

                PhieuSuaChua psc = new PhieuSuaChua(maPSC);
                napChiTietPhieuSuaChua(psc);
                NhanVien nv = new NhanVien(maNVThuNgan);
                ChuongTrinhKhuyenMai km = maChuongTrinh != null ? new ChuongTrinhKhuyenMai(
                    maChuongTrinh, rs.getString("tenChuongTrinh"),
                    rs.getDate("ngayBatDau") != null ? rs.getDate("ngayBatDau").toLocalDate() : null,
                    rs.getDate("ngayKetThuc") != null ? rs.getDate("ngayKetThuc").toLocalDate() : null,
                    rs.getString("loaiKhuyenMai"), rs.getDouble("giaTriKhuyenMai")) : null;

                HoaDon hd = new HoaDon(maHoaDon, ngayLap, hinhThucThanhToan, trangThai, psc, nv, kh, km,
                        ngayThanhToan == null ? null : ngayThanhToan.toLocalDateTime());
                dsHoaDon.add(hd);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return dsHoaDon;
    }

    public String getBienSoXeByPSC(String maPSC) {
        String bienSo = "";
        Connection con = ConnectDB.getConnection();
        String sql = "SELECT ptn.bienSoXe FROM PhieuSuaChua psc JOIN PhieuTiepNhan ptn ON psc.maPTN = ptn.maPTN WHERE psc.maPSC = ?";
        
        try {
            PreparedStatement stmt = con.prepareStatement(sql);
            stmt.setString(1, maPSC);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                String bs = rs.getString("bienSoXe");
                if (bs != null && !bs.trim().isEmpty()) {
                    bienSo = bs;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return bienSo;
    }

    public HoaDon getHoaDonByMa(String maHD) {
        Connection con = ConnectDB.getConnection();
        String sql = "SELECT h.*, " +
                 "k.hoTenKH, k.noiSinh AS noiSinhKH, k.ngaySinh AS ngaySinhKH, k.cccd AS cccdKH, k.sdt AS sdtKH, k.diaChi AS diaChiKH, k.email AS emailKH, " +
                 "COALESCE((SELECT SUM(ctdv.soLuong * ctdv.donGia) FROM ChiTietDichVu ctdv WHERE ctdv.maPSC = h.maPSC), 0) AS tongTienDichVu, " +
                 "COALESCE((SELECT SUM(ctpt.soLuongDaDung * ctpt.donGia) FROM ChiTietPhuTung ctpt WHERE ctpt.maPSC = h.maPSC), 0) AS tongTienPhuTung, " +
                 "km.tenChuongTrinh, km.ngayBatDau, km.ngayKetThuc, km.loaiKhuyenMai, km.giaTriKhuyenMai " +
                     "FROM HoaDon h " +
                     "LEFT JOIN KhachHang k ON h.maKH = k.maKH " +
                     "LEFT JOIN ChuongTrinhKhuyenMai km ON h.maChuongTrinh = km.maChuongTrinh " +
                     "WHERE h.maHoaDon = ?";
        
        try {
            PreparedStatement stmt = con.prepareStatement(sql);
            stmt.setString(1, maHD);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                String maHoaDon = rs.getString("maHoaDon");
                LocalDateTime ngayLap = rs.getTimestamp("ngayLap") != null ? rs.getTimestamp("ngayLap").toLocalDateTime() : null;
                String hinhThucThanhToan = rs.getString("hinhThucThanhToan");
                String trangThai = rs.getString("trangThai");
                Timestamp ngayThanhToan = rs.getTimestamp("ngayThanhToan");
                String maPSC = rs.getString("maPSC");
                String maNVThuNgan = rs.getString("maNVThuNgan");
                String maKH = rs.getString("maKH");
                String maChuongTrinh = rs.getString("maChuongTrinh");

                KhachHang kh = new KhachHang(maKH, 
                    rs.getString("hoTenKH"), 
                    rs.getString("noiSinhKH"), 
                    rs.getDate("ngaySinhKH") != null ? rs.getDate("ngaySinhKH").toLocalDate() : null, 
                    rs.getString("cccdKH"), 
                    rs.getString("sdtKH"), 
                    rs.getString("diaChiKH"), 
                    rs.getString("emailKH")
                );

                PhieuSuaChua psc = new PhieuSuaChua(maPSC);
                napChiTietPhieuSuaChua(psc);
                NhanVien nv = new NhanVien(maNVThuNgan);
                ChuongTrinhKhuyenMai km = maChuongTrinh != null ? new ChuongTrinhKhuyenMai(
                    maChuongTrinh, rs.getString("tenChuongTrinh"),
                    rs.getDate("ngayBatDau") != null ? rs.getDate("ngayBatDau").toLocalDate() : null,
                    rs.getDate("ngayKetThuc") != null ? rs.getDate("ngayKetThuc").toLocalDate() : null,
                    rs.getString("loaiKhuyenMai"), rs.getDouble("giaTriKhuyenMai")) : null;

                return new HoaDon(maHoaDon, ngayLap, hinhThucThanhToan, trangThai, psc, nv, kh, km,
                        ngayThanhToan == null ? null : ngayThanhToan.toLocalDateTime());
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean capNhatThanhToan(String maHoaDon, String hinhThucThanhToan, String trangThai,
            String maNVThuNgan) {
        Connection con = ConnectDB.getConnection();
        String sql = "UPDATE HoaDon SET hinhThucThanhToan = ?, trangThai = ?, maNVThuNgan = ?, "
                + "ngayThanhToan = GETDATE() WHERE maHoaDon = ? AND trangThai <> N'Đã thanh toán'";
        
        try {
            PreparedStatement stmt = con.prepareStatement(sql);
            stmt.setString(1, hinhThucThanhToan);
            stmt.setString(2, trangThai);
            stmt.setString(3, maNVThuNgan);
            stmt.setString(4, maHoaDon);
            
            int n = stmt.executeUpdate();
            return n > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /** Thông tin xe của phiếu sửa chữa, dạng "51G-52451 • Toyota • Ô tô 4 chỗ • Trắng". Rỗng nếu không có. */
    public String getThongTinXeByPSC(String maPSC) {
        Connection con = ConnectDB.getConnection();
        String sql = "SELECT x.bienSoXe, x.hangXe, x.loaiXe, x.mauXe " +
                     "FROM PhieuSuaChua psc " +
                     "JOIN PhieuTiepNhan ptn ON psc.maPTN = ptn.maPTN " +
                     "JOIN Xe x ON ptn.bienSoXe = x.bienSoXe " +
                     "WHERE psc.maPSC = ?";

        try (PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, maPSC);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    StringBuilder sb = new StringBuilder(rs.getString("bienSoXe"));
                    for (String cot : new String[]{"hangXe", "loaiXe", "mauXe"}) {
                        String v = rs.getString(cot);
                        if (v != null && !v.trim().isEmpty()) {
                            sb.append(" • ").append(v.trim());
                        }
                    }
                    return sb.toString();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "";
    }
}