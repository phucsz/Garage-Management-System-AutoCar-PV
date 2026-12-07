# Tổng quan hệ thống AutoCar PV

<!-- chatbot-role:ALL topics:system-overview -->
## Kiến trúc ứng dụng

Ứng dụng được viết bằng Java Swing. Các màn hình GUI nhận thao tác và hiển thị thông tin; lớp BUS kiểm tra dữ liệu, điều phối quy trình và giao dịch; DAO thực hiện truy cập dữ liệu; Entity biểu diễn đối tượng nghiệp vụ. Một số màn hình gọi BUS để lấy dữ liệu, không nên suy ra rằng mọi thao tác đều có cùng một luồng chi tiết.

Chatbot chỉ dùng tài liệu tĩnh và một số tệp Java được chọn theo câu hỏi cùng quyền của tài khoản đã đăng nhập. Chatbot không kết nối cơ sở dữ liệu, không đọc dữ liệu nghiệp vụ đang chạy và không thể xác nhận trạng thái thực tế của xe, phụ tùng hay hóa đơn.
<!-- chatbot-role:QUANLY topics:assignment,warehouse-approval,inventory,services-admin,employee-admin,promotions-admin -->
## Phạm vi hỗ trợ quản lý

Chỉ cung cấp hướng dẫn các chức năng quản lý được giao diện quản lý hiện có cung cấp: phân công công việc, duyệt yêu cầu xuất kho, phụ tùng, dịch vụ, nhân viên và khuyến mãi.
<!-- chatbot-role:TIEPNHANVIEN topics:reception,customer-vehicle -->
## Phạm vi hỗ trợ tiếp nhận viên

Chỉ hướng dẫn lập phiếu tiếp nhận xe và quản lý khách hàng, xe.
<!-- chatbot-role:KYTHUATVIEN topics:assigned-work,repair,parts-request -->
## Phạm vi hỗ trợ kỹ thuật viên

Chỉ hướng dẫn xem công việc được phân công, theo dõi công việc phụ trách, lập phiếu sửa chữa và yêu cầu cấp phát phụ tùng trong công việc.
<!-- chatbot-role:THUNGAN topics:invoice-list,payment -->
## Phạm vi hỗ trợ thu ngân

Chỉ hướng dẫn tra cứu danh sách hóa đơn và thanh toán hóa đơn.
