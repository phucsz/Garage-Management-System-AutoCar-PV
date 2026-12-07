# Quy tắc nghiệp vụ đã xác minh

<!-- chatbot-role:TIEPNHANVIEN topics:reception,customer-vehicle -->
## Tiếp nhận, khách hàng và xe

- Phiếu tiếp nhận cần có loại xe; BUS báo lỗi nếu thiếu.
- Khách hàng được tìm bằng số điện thoại. Nếu chưa tìm thấy, luồng lập phiếu tạo khách hàng mới từ thông tin đã nhập.
- Xe được tìm bằng biển số. Nếu chưa có thì tạo mới; nếu đã có thì loại xe được cập nhật theo dữ liệu lập phiếu.
- Lưu phiếu và các hạng mục kiểm tra nằm trong giao dịch; lỗi SQL làm rollback.
<!-- chatbot-role:KYTHUATVIEN topics:repair -->
## Phiếu sửa chữa

- Mã phiếu sửa chữa phải theo ngày hiện tại và dữ liệu dịch vụ/phụ tùng phải hợp lệ, không trùng mã chi tiết và có số lượng dương.
- Phiếu được tạo với trạng thái **Đang sửa chữa**.
- Hoàn thành công việc đòi hỏi checklist dịch vụ không rỗng và mọi dịch vụ ở trạng thái **Hoàn thành**.
- Phụ tùng phát sinh chỉ được thêm khi phiếu đang sửa chữa và nhân viên thao tác là người phụ trách.
<!-- chatbot-role:KYTHUATVIEN topics:parts-request -->
## Yêu cầu xuất kho do kỹ thuật viên lập

- Chỉ tạo yêu cầu cho phần số lượng dự kiến chưa được cấp phát; nếu không có phần thiếu thì BUS từ chối yêu cầu.
- Số lượng yêu cầu phải dương; số cấp phát không vượt số dự kiến.
- Phiếu sửa chữa phải đang sửa và do kỹ thuật viên hiện tại phụ trách.
<!-- chatbot-role:QUANLY topics:warehouse-approval -->
## Duyệt và cấp phát phụ tùng

- Yêu cầu được tìm với trạng thái **Chờ duyệt** hoặc **Đã duyệt**.
- Khi duyệt, hệ thống kiểm tra chi tiết yêu cầu, lượng tồn các lô còn hạn và lượng cần cấp; thiếu tồn thì thao tác thất bại trong giao dịch.
- Việc duyệt chọn lô chưa hết hạn, còn tồn; sắp xếp theo hạn dùng gần nhất trước, sau đó trừ số lượng ở lô và cập nhật số đã cấp trong chi tiết sửa chữa.
<!-- chatbot-role:QUANLY topics:inventory -->
## Quản lý tồn kho

- Số lượng tồn lưu ở **LoPhuTung.soLuongTon**, không lưu trực tiếp trên **PhuTung**.
- Tổng tồn của một phụ tùng được tính bằng tổng số tồn của các lô.
- **PhuTungDAO** truy vấn phụ tùng và `LEFT JOIN` danh mục/lô; nhiều dòng kết quả cùng một mã phụ tùng được gom vào một entity có danh sách lô.
- Chatbot không truy vấn cơ sở dữ liệu nên không thể cho số lượng tồn hay tình trạng một mã phụ tùng ở thời điểm hiện tại.
<!-- chatbot-role:QUANLY topics:services-admin -->
## Dịch vụ

Danh mục dịch vụ và hạng mục kiểm tra là đối tượng riêng. Tài liệu này không khẳng định quy tắc giá, thời hạn hoặc quy trình nghiệp vụ nào khác ngoài phần được thể hiện trong giao diện và lớp nghiệp vụ.
<!-- chatbot-role:QUANLY topics:assignment -->
## Phân công

Việc phân công nằm trong phạm vi quản lý. Chatbot chỉ hướng dẫn thao tác ở màn hình được triển khai; không đưa ra thông tin phân công thực tế hoặc quy tắc chưa có căn cứ.
<!-- chatbot-role:QUANLY topics:employee-admin -->
## Nhân viên và vai trò

Quyền chatbot lấy từ vai trò đã chọn trong luồng đăng nhập, không lấy từ câu hỏi. Các vai trò ứng dụng nhận được từ tài khoản đăng nhập là Quản lý, Tiếp nhận viên, Kỹ thuật viên và Thu ngân.
<!-- chatbot-role:QUANLY topics:promotions-admin -->
## Khuyến mãi

Chương trình khuyến mãi được kiểm tra ngày bắt đầu/kết thúc trong nghiệp vụ thanh toán. Không suy diễn thêm điều kiện áp dụng hoặc trạng thái của một chương trình cụ thể.
<!-- chatbot-role:THUNGAN topics:invoice-list,payment -->
## Hóa đơn và thanh toán

- Hóa đơn gồm dịch vụ, phụ tùng đã dùng, thuế và có thể áp dụng khuyến mãi hợp lệ.
- Hình thức được chấp nhận: **Tiền mặt** và **Chuyển khoản**.
- Thanh toán chỉ cập nhật khi hóa đơn còn chờ thanh toán; thao tác xác nhận gắn với mã thu ngân.
- Chatbot không đọc số tiền, trạng thái hoặc thông tin cá nhân của hóa đơn đang lưu.
