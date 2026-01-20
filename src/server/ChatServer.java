package server;

import utils.Message;
import java.io.*;
import java.net.*;
import java.util.*;

// Server Chat - Quản lý nhóm, tin nhắn riêng, danh sách user/nhóm
public class ChatServer {
    
    // Biến PORT - Cổng lắng nghe
    private static final int PORT = 5000;
    
    // Biến connectedUsers - Danh sách user online (tên -> handler)
    private static Map<String, ClientHandler> connectedUsers = 
        Collections.synchronizedMap(new HashMap<>());
    
    // Biến groups - Danh sách nhóm (tên nhóm -> danh sách handler)
    private static Map<String, Set<ClientHandler>> groups = 
        Collections.synchronizedMap(new HashMap<>());
    
    // Hàm main - Khởi động server
    public static void main(String[] args) {
        System.out.println("🚀 Server Chat đang khởi động trên port " + PORT);
        
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(clientSocket);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.err.println("❌ Lỗi server: " + e.getMessage());
        }
    }
    
    // Inner class ClientHandler - Xử lý từng client
    static class ClientHandler implements Runnable {
        
        // Biến socket - Socket kết nối với client
        private Socket socket;
        
        // Biến input - Stream nhận dữ liệu từ client
        private ObjectInputStream input;
        
        // Biến output - Stream gửi dữ liệu đến client
        private ObjectOutputStream output;
        
        // Biến username - Tên người dùng
        private String username;
        
        // Biến userGroups - Danh sách nhóm của user này
        private Set<String> userGroups = Collections.synchronizedSet(new HashSet<>());
        
        // Hàm Constructor - Khởi tạo handler
        public ClientHandler(Socket socket) {
            this.socket = socket;
        }
        
        // Hàm run - Xử lý client
        @Override
        public void run() {
            try {
                output = new ObjectOutputStream(socket.getOutputStream());
                output.flush();
                input = new ObjectInputStream(socket.getInputStream());
                
                // Nhận tên người dùng từ client
                Message firstMsg = (Message) input.readObject();
                username = firstMsg.getContent();
                
                // Kiểm tra trùng tên
                if (connectedUsers.containsKey(username)) {
                    Message errorMsg = new Message("SERVER", "Tên người dùng đã tồn tại!", "error");
                    output.writeObject(errorMsg);
                    output.flush();
                    socket.close();
                    return;
                }
                
                // Thêm vào danh sách online
                connectedUsers.put(username, this);
                System.out.println("✅ " + username + " đã tham gia. Online: " + connectedUsers.size());
                
                // Thông báo cho tất cả
                broadcastAll(new Message("SERVER", username + " đã tham gia phòng chat", "join"));
                
                // Lắng nghe tin nhắn từ client
                Message message;
                while ((message = (Message) input.readObject()) != null) {
                    processMessage(message);
                }
            } catch (EOFException e) {
                // Client ngắt kết nối bình thường
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("❌ Lỗi: " + e.getMessage());
            } finally {
                cleanup();
            }
        }
        
        // Hàm processMessage - Xử lý tin nhắn
        private void processMessage(Message message) {
            String content = message.getContent();
            
            if (content.startsWith("/create ") || content.startsWith("/c ")) {
                // Tạo nhóm
                String groupName = content.substring(content.indexOf(" ") + 1).trim();
                if (!groups.containsKey(groupName)) {
                    groups.put(groupName, Collections.synchronizedSet(new HashSet<>()));
                    broadcastAll(new Message("SERVER", "✅ Nhóm '" + groupName + "' đã được tạo", "info"));
                } else {
                    sendMessage(new Message("SERVER", "❌ Nhóm '" + groupName + "' đã tồn tại", "error"));
                }
                
            } else if (content.startsWith("/join ") || content.startsWith("/j ")) {
                // Tham gia nhóm
                String groupName = content.substring(content.indexOf(" ") + 1).trim();
                if (groups.containsKey(groupName)) {
                    groups.get(groupName).add(this);
                    userGroups.add(groupName);
                    broadcastToGroup(groupName, new Message("SERVER", username + " đã tham gia nhóm", "join"));
                } else {
                    sendMessage(new Message("SERVER", "❌ Nhóm '" + groupName + "' không tồn tại", "error"));
                }
                
            } else if (content.startsWith("/leave ") || content.startsWith("/l ")) {
                // Rời khỏi nhóm
                String groupName = content.substring(content.indexOf(" ") + 1).trim();
                if (groups.containsKey(groupName)) {
                    groups.get(groupName).remove(this);
                    userGroups.remove(groupName);
                    broadcastToGroup(groupName, new Message("SERVER", username + " đã rời khỏi nhóm", "leave"));
                } else {
                    sendMessage(new Message("SERVER", "❌ Nhóm '" + groupName + "' không tồn tại", "error"));
                }
                
            } else if (content.startsWith("/g ")) {
                // Gửi tin nhắn nhóm
                String[] parts = content.substring(3).split(" ", 2);
                if (parts.length >= 2) {
                    String groupName = parts[0];
                    String msg = parts[1];
                    if (groups.containsKey(groupName)) {
                        broadcastToGroup(groupName, new Message(username + " [" + groupName + "]", msg, "chat"));
                    } else {
                        sendMessage(new Message("SERVER", "❌ Nhóm '" + groupName + "' không tồn tại", "error"));
                    }
                }
                
            } else if (content.startsWith("/p ")) {
                // Tin nhắn riêng
                String[] parts = content.substring(3).split(" ", 2);
                if (parts.length >= 2) {
                    String targetUser = parts[0];
                    String msg = parts[1];
                    if (connectedUsers.containsKey(targetUser)) {
                        ClientHandler target = connectedUsers.get(targetUser);
                        target.sendMessage(new Message(username + " (riêng)", msg, "private"));
                    } else {
                        sendMessage(new Message("SERVER", "❌ User '" + targetUser + "' không online", "error"));
                    }
                }
                
            } else if (content.startsWith("/all ")) {
                // Gửi đến tất cả
                String msg = content.substring(5);
                broadcastAll(new Message(username, msg, "chat"));
                
            } else if (content.startsWith("/list-users") || content.startsWith("/u")) {
                // Danh sách user online
                StringBuilder users = new StringBuilder("👥 User online:\n");
                for (String user : connectedUsers.keySet()) {
                    users.append("  • ").append(user).append("\n");
                }
                sendMessage(new Message("SERVER", users.toString(), "info"));
                
            } else if (content.startsWith("/list-groups") || content.startsWith("/g-list")) {
                // Danh sách nhóm
                StringBuilder groupList = new StringBuilder("📁 Danh sách nhóm:\n");
                for (String group : groups.keySet()) {
                    groupList.append("  • ").append(group).append(" (").append(groups.get(group).size()).append(" thành viên)\n");
                }
                sendMessage(new Message("SERVER", groupList.toString(), "info"));
                
            } else {
                // Tin nhắn broadcast mặc định
                broadcastAll(new Message(username, content, "chat"));
            }
        }
        
        // Hàm sendMessage - Gửi tin nhắn đến client này
        private void sendMessage(Message message) {
            try {
                output.writeObject(message);
                output.flush();
            } catch (IOException e) {
                System.err.println("❌ Lỗi gửi tin nhắn: " + e.getMessage());
            }
        }
        
        // Hàm broadcastAll - Phát sóng đến tất cả client
        private void broadcastAll(Message message) {
            for (ClientHandler handler : connectedUsers.values()) {
                handler.sendMessage(message);
            }
        }
        
        // Hàm broadcastToGroup - Phát sóng đến nhóm
        private void broadcastToGroup(String groupName, Message message) {
            if (groups.containsKey(groupName)) {
                for (ClientHandler handler : groups.get(groupName)) {
                    handler.sendMessage(message);
                }
            }
        }
        
        // Hàm cleanup - Dọn dẹp khi client ngắt
        private void cleanup() {
            try {
                if (username != null) {
                    connectedUsers.remove(username);
                    
                    // Rời khỏi tất cả nhóm
                    for (String groupName : userGroups) {
                        if (groups.containsKey(groupName)) {
                            groups.get(groupName).remove(this);
                            broadcastToGroup(groupName, new Message("SERVER", username + " đã rời khỏi nhóm", "leave"));
                        }
                    }
                    
                    System.out.println("❌ " + username + " đã rời khỏi. Online: " + connectedUsers.size());
                    broadcastAll(new Message("SERVER", username + " đã rời khỏi phòng chat", "leave"));
                }
                socket.close();
            } catch (IOException e) {
                System.err.println("❌ Lỗi đóng kết nối: " + e.getMessage());
            }
        }
    }
}