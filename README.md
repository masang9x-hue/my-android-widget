# Lịch Vạn Niên (Android) - v3.0
Ý tưởng thiết kế by Mã Sáng - SĐT: 0868667203 - FB: MÃ SÁNG

Build APK:
- Android Studio: Open thư mục này, Build > Build APK(s). APK: app/build/outputs/apk/debug/app-debug.apk
- GitHub: đẩy mã lên, tab Actions > "Build APK", tải artifact VnWidget-apk.

v3.1: tự lấy vị trí GPS để cập nhật thời tiết; deep link tự nhận ứng dụng Đồng hồ/Thời tiết/Lịch mặc định của mọi hãng
(Samsung, Xiaomi, Oppo, Realme, Vivo, Google...), có chọn ứng dụng thủ công trong Tiện ích.

v3.3: Studio có chọn 2x1/4x1/4x2/4x3 xem mô phỏng, chọn màu bằng bảng màu, viền kính mờ/đổ bóng tùy chỉnh,
hàng chân widget 4x3 (dự báo / chất lượng không khí + lời khuyên / cả hai / ẩn) có màu nền riêng,
thư viện widget kèm ảnh demo và nút thêm vào màn hình.

v3.4: thêm tab Phong thủy (chọn ngày theo mục đích, cung phi & hướng nhà, tuổi làm nhà, mệnh & màu hợp, hợp tuổi,
24 tiết khí, lịch ngày giỗ, nhắc Mùng 1/Rằm/ngày lễ/ngày giỗ, văn khấn); hàng chân widget có chế độ Giờ Hoàng đạo & hướng xuất hành;
widget kéo giãn tự do (tự đổi giao diện 2x1/4x1/4x2/4x3 theo kích thước, ẩn dải tuần thì co nhỏ hơn).

v3.5: sửa chữ trong các ô chọn (Spinner) bị trống, hàng nhập liệu không còn bị cắt;
thêm hiệu ứng thời tiết trên nền widget (mưa nhỏ/vừa/to, tuyết rơi, mây trôi, sương mù) kèm xem thử trong Studio.

v3.6: hiệu ứng thời tiết có mép mờ (feather), hòa vào nền và không lộ góc vuông; hiệu ứng phủ kín khung widget.

v4.0: Thư viện widget mở rộng (15 kiểu mới: 2x2, 4x2, 4x3, 4x4) với ảnh xem trước là widget thật;
giao diện chung Sáng/Tối/Trong suốt/Kính lỏng; tâm trạng thời tiết (nền tự đổi); phông chữ số riêng cho giờ và nhiệt độ
(LCD 7 đoạn, Tektur, Jura, Pixel, Rỗng ruột, Khung 3D, Neon, Cao hẹp), chọn riêng theo từng kiểu widget.
Phông và giấy phép: app/src/main/assets/licenses.

v4.1: sửa lỗi app không mở được ở v4.0 (khởi tạo danh sách giao diện sai thứ tự gây NullPointerException khi mở);
bỏ thẻ View không hợp lệ trong layout widget; thư viện widget chỉ dựng khi mở tab Tiện ích.
