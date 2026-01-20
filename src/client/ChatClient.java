package client;

import utils.Message;
import java.io.*;
import java.net.*;

// Client Chat - Kết nối server qua socket, gửi/nhận tin nhắn trên thread riêng, gọi callback khi có sự kiện
public class ChatClient {
    
    // socket: Socket TCP kết nối đến server (localhost:5000), dùng để gửi/nhận dữ liệu
    private Socket socket;
    
    // output: ObjectOutputStream gửi Message objects đến server, tự động serialize
    private ObjectOutputStream output;
    
    // input: ObjectInputStream nhận Message objects từ server, tự động deserialize
    private ObjectInputStream input;
    
    // username: Tên người dùng của client này, được gửi đến server khi kết nối
    private String username;
    
    // listener: Callback interface để GUI xử lý sự kiện (nhận tin nhắn hoặc lỗi kết nối)
    private MessageListener listener;
    
    // Interface MessageListener - Định nghĩa callback để GUI xử lý sự kiện (nhận tin nhắn hoặc lỗi kết nối)
    public interface MessageListener {
        // onMessageReceived: Gọi khi nhận tin nhắn từ server, GUI sẽ hiển thị tin nhắn
        void onMessageReceived(Message message);
        
        // onConnectionError: Gọi khi có lỗi kết nối (server từ chối, mất kết nối, v.v.), GUI sẽ hiển thị thông báo lỗi
        void onConnectionError(String error);
    }
    
    // Hàm Constructor - Kết nối server (localhost:5000), gửi tên người dùng, bắt đầu lắng nghe tin nhắn trên thread riêng
    public ChatClient(String host, int port, String username, MessageListener listener) {
        this.username = username;
        this.listener = listener;
        
        try {
            // socket: Tạo kết nối TCP đến server tại host:port
            socket = new Socket(host, port);
            // output: Tạo stream gửi dữ liệu (Message objects) đến server
            output = new ObjectOutputStream(socket.getOutputStream());
            output.flush();
            // input: Tạo stream nhận dữ liệu (Message objects) từ server
            input = new ObjectInputStream(socket.getInputStream());
            
            // Gửi tên người dùng đến server để xác thực
            Message joinMsg = new Message(username, username, "join");
            output.writeObject(joinMsg);
            output.flush();
            
            // Bắt đầu lắng nghe tin nhắn từ server trên thread riêng (không chặn thread chính)
            new Thread(this::listenForMessages).start();
            
        } catch (IOException e) {
            listener.onConnectionError("❌ Không thể kết nối đến server: " + e.getMessage());
        }
    }
    
    // Hàm sendMessage - Tạo Message object, gửi đến server qua ObjectOutputStream
    public void sendMessage(String content) {
        try {
            // message: Message object chứa username, content, và type "chat"
            Message message = new Message(username, content, "chat");
            output.writeObject(message);
            output.flush();
        } catch (IOException e) {
            listener.onConnectionError("❌ Lỗi gửi tin nhắn: " + e.getMessage());
        }
    }
    
    // Hàm listenForMessages - Lắng nghe tin nhắn từ server trên thread riêng, gọi callback khi nhận được
    private void listenForMessages() {
        try {
            Message message;
            // Vòng lặp vô hạn: Đọc Message từ input stream, gọi callback onMessageReceived
            while ((message = (Message) input.readObject()) != null) {
                listener.onMessageReceived(message);
            }
        } catch (EOFException e) {
            // Server đóng kết nối bình thường
            listener.onConnectionError("⚠️ Mất kết nối với server");
        } catch (IOException | ClassNotFoundException e) {
            listener.onConnectionError("❌ Lỗi nhận tin nhắn: " + e.getMessage());
        }
    }
    
    // Hàm disconnect - Đóng socket kết nối với server
    public void disconnect() {
        try {
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("❌ Lỗi đóng kết nối: " + e.getMessage());
        }
    }
}
