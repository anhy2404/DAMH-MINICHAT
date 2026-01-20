# ChatClientGUI.java - Sửa đổi Chi tiết

## 📋 Tóm tắt Thay đổi
Đã sửa đổi `ChatClientGUI.java` để thêm vách ngăn user/nhóm ở giữa màn hình với bố cục 3 cột:
- **Trái (150px)**: Khung lệnh
- **Giữa (180px)**: Vách ngăn user/nhóm (danh sách user online + danh sách nhóm)
- **Phải**: Khung chat (tabbedPane)

---

## 🔧 Các Biến Được Thêm

### 1. **userListPanel** (JPanel)
- Panel hiển thị danh sách user online
- Sử dụng BoxLayout Y_AXIS để xếp dọc
- Có thanh cuộn (JScrollPane)

### 2. **groupListPanel** (JPanel)
- Panel hiển thị danh sách nhóm
- Sử dụng BoxLayout Y_AXIS để xếp dọc
- Có thanh cuộn (JScrollPane)

### 3. **onlineUsers** (Map<String, String>)
- Lưu trữ danh sách user online
- Key: Tên user, Value: Trạng thái (ví dụ: "online")
- Được cập nhật từ server

### 4. **groupMembers** (Map<String, Set<String>>)
- Lưu trữ thành viên của mỗi nhóm
- Key: Tên nhóm, Value: Set tên user trong nhóm
- Được cập nhật từ server

### 5. **groupCreators** (Map<String, String>)
- Lưu trữ người tạo nhóm
- Key: Tên nhóm, Value: Tên creator
- Dùng để kiểm tra quyền thêm/xoá thành viên

---

## 📝 Các Hàm Được Thêm

### 1. **updateUserList()**
```java
public void updateUserList()
```
- **Mục đích**: Cập nhật danh sách user online trên vách ngăn giữa
- **Chức năng**:
  - Xóa tất cả item cũ trong userListPanel
  - Duyệt qua onlineUsers map
  - Tạo panel cho mỗi user với:
    - Icon trạng thái 🟢 (online)
    - Tên user (font 11px)
  - Thêm vertical glue ở cuối
  - Gọi revalidate() và repaint() để cập nhật giao diện

### 2. **updateGroupList()**
```java
public void updateGroupList()
```
- **Mục đích**: Cập nhật danh sách nhóm trên vách ngăn giữa
- **Chức năng**:
  - Xóa tất cả item cũ trong groupListPanel
  - Duyệt qua groupMembers map
  - Tạo panel cho mỗi nhóm với:
    - Tên nhóm + số thành viên (font 11px)
    - Nút tham gia/rời (✓ hoặc ✕)
  - Nút tham gia/rời gửi lệnh /j hoặc /l đến server
  - Thêm vertical glue ở cuối
  - Gọi revalidate() và repaint() để cập nhật giao diện

### 3. **addGroupMember(String groupName, String memberName)**
```java
public void addGroupMember(String groupName, String memberName)
```
- **Mục đích**: Thêm thành viên vào nhóm
- **Chức năng**:
  - Kiểm tra nhóm có tồn tại không
  - Kiểm tra user hiện tại có phải creator không
  - Nếu có quyền: Thêm memberName vào groupMembers[groupName]
  - Cập nhật giao diện bằng updateGroupList()
  - Hiển thị thông báo thành công
  - Nếu không có quyền: Hiển thị lỗi

### 4. **removeGroupMember(String groupName, String memberName)**
```java
public void removeGroupMember(String groupName, String memberName)
```
- **Mục đích**: Xoá thành viên khỏi nhóm
- **Chức năng**:
  - Kiểm tra nhóm có tồn tại không
  - Kiểm tra user hiện tại có phải creator không
  - Nếu có quyền: Xoá memberName khỏi groupMembers[groupName]
  - Cập nhật giao diện bằng updateGroupList()
  - Hiển thị thông báo thành công
  - Nếu không có quyền: Hiển thị lỗi

---

## 🔄 Hàm Được Sửa Đổi

### **initializeGUI()**
**Thay đổi chính**:
- Thay đổi kích thước khung lệnh từ 200px → 150px
- Thêm middlePanel (180px) ở giữa chứa:
  - **Phần 1**: Danh sách user online
    - Tiêu đề "👥 User Online" (font 11px bold, màu xanh dương)
    - Separator
    - userScrollPane (chứa userListPanel)
  - **Phần 2**: Danh sách nhóm
    - Tiêu đề "📁 Nhóm" (font 11px bold, màu xanh dương)
    - Separator
    - groupScrollPane (chứa groupListPanel)
- Cập nhật layout: `centerPanel.add(commandPanel, BorderLayout.WEST)` → thêm middlePanel ở CENTER
- Bố cục cuối cùng:
  ```
  centerPanel:
    - WEST: commandPanel (150px)
    - CENTER: middlePanel (180px)
    - EAST: tabbedPane (phần còn lại)
  ```

### **connectToServer()**
**Thay đổi chính**:
- Thêm xử lý danh sách user online từ server:
  - Kiểm tra nếu content chứa "👥 User online:" hoặc "User online:"
  - Parse danh sách user từ response
  - Cập nhật onlineUsers map
  - Gọi updateUserList()
  - Return để không hiển thị tin nhắn này

- Thêm xử lý danh sách nhóm từ server:
  - Kiểm tra nếu content chứa "📁 Danh sách nhóm:" hoặc "Danh sách nhóm:"
  - Parse danh sách nhóm từ response
  - Tách tên nhóm và số thành viên
  - Cập nhật groupMembers map
  - Gọi updateGroupList()
  - Return để không hiển thị tin nhắn này

---

## 🎨 Giao Diện Mới

### Bố cục 3 cột:
```
┌─────────────────────────────────────────────────────────┐
│  💬 MINI CHAT                              👤 [username] │
├──────────┬──────────────┬──────────────────────────────┤
│          │              │                              │
│ 📖 Lệnh  │ 👥 User      │                              │
│          │ Online       │                              │
│ /c <tên> │ 🟢 User1     │                              │
│ /j <tên> │ 🟢 User2     │      Khung Chat             │
│ /l <tên> │ 🟢 User3     │      (tabbedPane)           │
│ /g ...   │              │                              │
│ /p ...   │ 📁 Nhóm      │                              │
│ /u       │ Group1 (2) ✓ │                              │
│ /h       │ Group2 (3) ✕ │                              │
│ /quit    │              │                              │
│          │              │                              │
│ (150px)  │  (180px)     │      (phần còn lại)         │
├──────────┴──────────────┴──────────────────────────────┤
│ [Input field]                              [Gửi]       │
│ ✅ Đã kết nối | Tin nhắn: 0                            │
└─────────────────────────────────────────────────────────┘
```

---

## 🔌 Tích hợp với Server

### Lệnh từ Server:
1. **Danh sách user online** (`/u`):
   - Server gửi: `"👥 User online:\n  • User1\n  • User2\n  • User3"`
   - Client parse và cập nhật onlineUsers
   - Gọi updateUserList()

2. **Danh sách nhóm** (`/list-groups`):
   - Server gửi: `"📁 Danh sách nhóm:\n  • Group1 (2 thành viên)\n  • Group2 (3 thành viên)"`
   - Client parse và cập nhật groupMembers
   - Gọi updateGroupList()

---

## ✅ Kiểm Tra Lỗi
- ✅ Không có lỗi compile
- ✅ Tất cả biến được khai báo đúng
- ✅ Tất cả hàm được implement đầy đủ
- ✅ Thread-safe với SwingUtilities.invokeLater()
- ✅ Bố cục giao diện cân đối

---

## 📌 Ghi Chú
- Kích thước cửa sổ vẫn là 900x700 (không thay đổi)
- Khung lệnh giảm từ 200px → 150px để chứa vách ngăn user/nhóm
- Vách ngăn user/nhóm rộng 180px, có thanh cuộn cho cả 2 phần
- Danh sách user hiển thị tên + icon trạng thái 🟢
- Danh sách nhóm hiển thị tên + số thành viên + nút tham gia/rời
- Chỉ creator mới có quyền thêm/xoá thành viên (kiểm tra qua groupCreators map)
