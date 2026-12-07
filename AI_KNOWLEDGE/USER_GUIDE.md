# Hướng dẫn sử dụng theo vai trò

<!-- chatbot-role:TIEPNHANVIEN topics:reception -->
## Lập phiếu tiếp nhận xe

Mở mục **Tiếp Nhận Xe**, chọn **Lập Phiếu Tiếp Nhận**. Nhập số điện thoại và họ tên khách hàng; nhập biển số, hãng/dòng xe, loại xe, số kilomet và yêu cầu của khách. Ghi nhận tình trạng xe bằng các hạng mục kiểm tra trong màn hình. Kiểm tra lại thông tin rồi chọn **Lập phiếu tiếp nhận**. Màn hình có mục **Tra cứu phiếu tiếp nhận**. Mã phiếu và ngày được ứng dụng tạo/hiển thị; không tự đoán trạng thái hiện tại của một phiếu cụ thể.
<!-- chatbot-role:TIEPNHANVIEN topics:customer-vehicle -->
## Khách hàng và xe

Mở mục **Khách Hàng & Xe** để quản lý thông tin khách hàng và xe theo các chức năng có trên màn hình. Khi lập phiếu tiếp nhận, ứng dụng tìm khách theo số điện thoại và xe theo biển số; nếu chưa có thì luồng lập phiếu có thể tạo mới khách hàng/xe, còn xe đã tồn tại được cập nhật loại xe theo thông tin nhập.
<!-- chatbot-role:KYTHUATVIEN topics:assigned-work -->
## Xem công việc được phân công

Mở **Danh Sách Công Việc** để xem các phiếu tiếp nhận đã phân công và các phiếu sửa chữa đang thực hiện/đã hoàn thành thuộc phạm vi màn hình. Có thể tra cứu theo mã phiếu hoặc biển số, chọn ngày để xem tuần tương ứng và lọc theo trạng thái. Chọn công việc để mở phần theo dõi hoặc lập phiếu sửa chữa khi thao tác tương ứng được cung cấp.
<!-- chatbot-role:KYTHUATVIEN topics:repair -->
## Lập và theo dõi phiếu sửa chữa

Từ công việc được giao, mở **Lập phiếu sửa chữa**. Chọn dịch vụ và phụ tùng dự kiến, xem phần tổng tiền dịch vụ/phụ tùng trước thuế, rồi lập phiếu. Phiếu mới có trạng thái **Đang sửa chữa**. Trong **Theo dõi công việc phụ trách**, cập nhật trạng thái checklist dịch vụ, ghi chú/tiến độ và số phụ tùng đã dùng; chỉ hoàn thành công việc khi các dịch vụ trong checklist đã hoàn thành.
<!-- chatbot-role:KYTHUATVIEN topics:parts-request -->
## Yêu cầu cấp phát phụ tùng

Trong màn hình theo dõi công việc, thêm phụ tùng phát sinh nếu cần. Nếu số lượng dự kiến lớn hơn số đã cấp phát, dùng **Lập yêu cầu xuất kho** để gửi yêu cầu cho quản lý. Chatbot không thể cho biết yêu cầu cụ thể đã được duyệt hay phụ tùng hiện còn bao nhiêu.
<!-- chatbot-role:QUANLY topics:assignment -->
## Phân công công việc

Mở **Phân công công việc** để thao tác với danh sách công việc và kỹ thuật viên theo bộ lọc trên màn hình. Chọn phiếu và kỹ thuật viên phù hợp rồi thực hiện thao tác phân công được giao diện cung cấp. Chatbot không tra cứu hay xác nhận phân công thực tế.
<!-- chatbot-role:QUANLY topics:warehouse-approval -->
## Duyệt yêu cầu xuất kho

Mở **Yêu cầu xuất kho**. Màn hình **Duyệt yêu cầu xuất kho** cho phép tìm theo thông tin yêu cầu/kỹ thuật viên/ngày và trạng thái, mặc định có trạng thái **Chờ duyệt**. Chọn một yêu cầu để xem chi tiết và đối chiếu vật tư trước khi duyệt. Nếu không duyệt được, tải lại yêu cầu và kiểm tra trạng thái, chi tiết hợp lệ, số lượng tồn khả dụng/hạn sử dụng; chatbot không biết dữ liệu tồn kho hiện tại.
<!-- chatbot-role:QUANLY topics:inventory -->
## Quản lý phụ tùng

Mở **Quản Lý Phụ Tùng** để tìm kiếm, thêm, cập nhật hoặc xóa danh mục phụ tùng theo màn hình. Tồn kho được gắn với từng lô phụ tùng thay vì lưu thành một số lượng trực tiếp trên đối tượng phụ tùng. Nhập kho và xem/tra cứu phiếu nhập là các màn hình riêng trong nhóm chức năng quản lý phụ tùng. Chatbot chỉ giải thích cấu trúc/quy trình, không cung cấp số lượng hiện có.
<!-- chatbot-role:QUANLY topics:services-admin -->
## Quản lý dịch vụ

Mở **Quản Lý Dịch Vụ** để tra cứu và thao tác với danh mục dịch vụ theo các nút trên màn hình. Hạng mục kiểm tra được dùng khi ghi nhận tình trạng xe lúc tiếp nhận; không nên nhầm danh mục hạng mục kiểm tra với dịch vụ sửa chữa.
<!-- chatbot-role:QUANLY topics:employee-admin -->
## Quản lý nhân viên

Mở **Nhân Viên** để sử dụng các thao tác quản lý nhân viên đang có trên màn hình. Vai trò được cấp cho tài khoản khi đăng nhập; nhân viên không thể đổi quyền của phiên chatbot bằng cách yêu cầu AI giả lập vai trò khác.
<!-- chatbot-role:QUANLY topics:promotions-admin -->
## Quản lý khuyến mãi

Mở **Khuyến Mãi** để quản lý chương trình khuyến mãi theo giao diện hiện có. Điều kiện áp dụng và giá trị của chương trình được kiểm tra bởi nghiệp vụ thanh toán; chatbot không xác nhận chương trình cụ thể còn hiệu lực.
<!-- chatbot-role:THUNGAN topics:invoice-list -->
## Tra cứu hóa đơn

Mở **Thanh Toán Hóa Đơn** để xem danh sách hóa đơn. Chọn hóa đơn để mở chi tiết; hóa đơn đã thanh toán được mở ở chế độ chỉ xem. Dùng bộ lọc/tìm kiếm có sẵn trên danh sách. Chatbot không truy vấn hóa đơn thực tế hoặc tiết lộ dữ liệu khách hàng.
<!-- chatbot-role:THUNGAN topics:payment -->
## Thanh toán hóa đơn

Mở hóa đơn đang chờ thanh toán. Kiểm tra thông tin và các dòng dịch vụ/phụ tùng hiển thị, chọn khuyến mãi nếu có, chọn phương thức **Tiền mặt** hoặc **Chuyển khoản**, rồi chọn **Thanh toán hóa đơn**. Với tiền mặt, nhập số tiền khách trả; nút xác nhận chỉ khả dụng khi số tiền đủ. Với chuyển khoản, màn hình hiển thị QR. Chọn **Xác nhận thanh toán** và chờ thông báo **Thanh toán thành công**. Hóa đơn đã thanh toán không thể thanh toán lại từ chế độ chỉ xem.
