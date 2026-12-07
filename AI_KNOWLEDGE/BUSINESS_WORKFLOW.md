# Quy trình nghiệp vụ được triển khai

<!-- chatbot-role:TIEPNHANVIEN topics:reception -->
## Tiếp nhận xe

Nhân viên tiếp nhận nhập thông tin khách hàng, xe, số kilomet, yêu cầu khách hàng và các hạng mục kiểm tra. BUS tìm khách theo số điện thoại, tìm xe theo biển số, tạo khách/xe nếu chưa có, rồi lưu phiếu tiếp nhận cùng các hạng mục trong một giao dịch. Đây là phiếu ghi nhận xe vào gara, không phải phiếu sửa chữa.
<!-- chatbot-role:QUANLY topics:assignment -->
## Phân công kỹ thuật viên

Giao diện quản lý có chức năng phân công công việc. Màn hình danh sách công việc kỹ thuật viên phân biệt phiếu tiếp nhận đã phân công nhưng chưa có phiếu sửa chữa với phiếu sửa chữa đang thực hiện/đã hoàn thành. Tài liệu này không suy diễn thêm quy tắc phân công không thể hiện trong mã nguồn.
<!-- chatbot-role:KYTHUATVIEN topics:assigned-work,repair -->
## Chẩn đoán và lập phiếu sửa chữa

BUS lập phiếu sửa chữa từ mã phiếu tiếp nhận và mã kỹ thuật viên phụ trách, kèm danh sách dịch vụ và phụ tùng dự kiến. Khi ghi nhận, phiếu có trạng thái **Đang sửa chữa**. Nội dung về các bước chẩn đoán ngoài việc ghi nhận hạng mục kiểm tra ban đầu không được mô tả thêm nếu mã nguồn không thể hiện.
<!-- chatbot-role:KYTHUATVIEN topics:repair -->
## Báo giá và theo dõi sửa chữa

Màn hình lập phiếu sửa chữa mô tả việc lập dự toán, hiển thị tổng tiền dịch vụ và phụ tùng trước thuế. Không có căn cứ trong luồng đã kiểm tra để khẳng định tồn tại một chứng từ báo giá riêng hoặc bước khách hàng duyệt báo giá. Khi theo dõi công việc, kỹ thuật viên cập nhật checklist dịch vụ và số phụ tùng đã dùng.
<!-- chatbot-role:KYTHUATVIEN topics:parts-request -->
## Yêu cầu phụ tùng và cấp phát

Kỹ thuật viên lập yêu cầu khi số lượng dự kiến vượt số lượng đã cấp phát. Quản lý kiểm tra chi tiết và duyệt yêu cầu. Khi duyệt, BUS chạy giao dịch; DAO chọn các lô còn tồn, chưa hết hạn, trừ lượng cấp phát khỏi tồn từng lô theo hạn sử dụng gần trước và cộng lượng cấp vào chi tiết phiếu sửa chữa. Thiếu tồn khả dụng hoặc chi tiết không hợp lệ làm giao dịch thất bại.
<!-- chatbot-role:QUANLY topics:inventory -->
## Tồn kho phụ tùng theo lô

Entity **PhuTung** không có trường số lượng tồn; nó có danh sách **LoPhuTung** và phép tính tổng tồn từ số lượng từng lô. **PhuTungDAO** kết hợp phụ tùng với các lô để dựng đối tượng. Khi duyệt yêu cầu xuất kho, số tồn bị trừ khỏi từng lô hợp lệ; đây không phải thao tác lập phiếu sửa chữa. Khi hoàn thành sửa chữa, phần đã cấp nhưng chưa dùng được hoàn trả vào các lô có sức chứa.
<!-- chatbot-role:KYTHUATVIEN topics:repair -->
## Hoàn thành sửa chữa

Kỹ thuật viên lưu tiến độ hoặc hoàn thành công việc. BUS kiểm tra công việc còn ở trạng thái sửa chữa và yêu cầu mọi dịch vụ trong checklist đã hoàn thành. Khi hoàn thành, hệ thống hoàn trả số phụ tùng đã cấp nhưng chưa sử dụng, cập nhật phiếu sửa chữa và tạo hóa đơn trong cùng luồng giao dịch.
<!-- chatbot-role:THUNGAN topics:invoice-list,payment -->
## Lập hóa đơn và thanh toán

Hóa đơn được tạo từ luồng hoàn thành phiếu sửa chữa. Thu ngân tra cứu danh sách, xem chi tiết và thanh toán hóa đơn chưa thanh toán. Nghiệp vụ chấp nhận **Tiền mặt** hoặc **Chuyển khoản**, kiểm tra khuyến mãi được chọn còn hiệu lực và chỉ cập nhật hóa đơn ở trạng thái chờ thanh toán. Không có hướng dẫn tra cứu doanh thu/tồn kho thời gian thực qua chatbot.
