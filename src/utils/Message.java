package utils;

import java.io.Serializable;

// Lớp Message - Lưu trữ thông tin tin nhắn (người gửi, nội dung, loại, thời gian)
// Implements Serializable để gửi object qua socket
public class Message implements Serializable {
    private static final long serialVersionUID = 1L;
    
    // Biến sender - Tên người gửi tin nhắn (ví dụ: "Alice", "Bob", "SERVER")
    private String sender;
    
    // Biến content - Nội dung tin nhắn (ví dụ: "Xin chào!", "Alice đã tham gia")
    private String content;
    
    // Biến type - Loại tin nhắn: "chat" (thường), "join" (tham gia), "leave" (rời), "error" (lỗi)
    private String type;
    
    // Biến timestamp - Thời gian gửi (milliseconds), dùng để hiển thị giờ:phút:giây
    private long timestamp;
    
    // Hàm Constructor - Khởi tạo tin nhắn với sender, content, type và gán thời gian hiện tại
    public Message(String sender, String content, String type) {
        this.sender = sender;
        this.content = content;
        this.type = type;
        this.timestamp = System.currentTimeMillis(); // Lấy thời gian hiện tại (ms)
    }
    
    // Hàm getSender - Trả về tên người gửi
    public String getSender() {
        return sender;
    }
    
    // Hàm getContent - Trả về nội dung tin nhắn
    public String getContent() {
        return content;
    }
    
    // Hàm getType - Trả về loại tin nhắn ("chat", "join", "leave", "error")
    public String getType() {
        return type;
    }
    
    // Hàm getTimestamp - Trả về thời gian gửi (milliseconds)
    public long getTimestamp() {
        return timestamp;
    }
    
    // Hàm toString - Chuyển tin nhắn thành chuỗi để in ra (debug)
    // Ví dụ: "[CHAT] Alice: Xin chào!"
    @Override
    public String toString() {
        return String.format("[%s] %s: %s", type.toUpperCase(), sender, content);
    }
}
