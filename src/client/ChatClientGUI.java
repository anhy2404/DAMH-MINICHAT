package client;

import utils.Message;
import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.Date;

// Giao diện GUI cho ứng dụng chat client - Quản lý cửa sổ chính, dialog đăng nhập, hiển thị tin nhắn
public class ChatClientGUI extends JFrame {
    // chatClient: Đối tượng kết nối logic đến server, xử lý gửi/nhận tin nhắn qua socket
    private ChatClient chatClient;
    
    // chatArea: Khu vực hiển thị tin nhắn dạng JTextPane, cho phép định dạng text phong phú
    private JTextPane chatArea;
    
    // inputField: Ô nhập tin nhắn từ người dùng, cho phép gõ lệnh hoặc tin nhắn bình thường
    private JTextField inputField;
    
    // sendButton: Nút gửi tin nhắn, kích hoạt khi click hoặc nhấn Enter
    private JButton sendButton;
    
    // statusLabel: Hiển thị trạng thái kết nối (✅ Đã kết nối, ❌ Mất kết nối, v.v.)
    private JLabel statusLabel;
    
    // username: Tên người dùng hiện tại, được nhập trong dialog đăng nhập
    private String username;
    
    // currentGroup: Nhóm chat hiện tại mà người dùng đang tham gia (mặc định là "Tất cả" - broadcast)
    private String currentGroup = "Tất cả";
    
    // messageCount: Biến đếm số tin nhắn đã gửi/nhận, hiển thị ở status bar
    private int messageCount = 0;
    
    // groupChatTabs: Map lưu trữ các tab chat nhóm (tên nhóm -> JTextPane), cho phép chat với nhiều nhóm
    private java.util.Map<String, JTextPane> groupChatTabs = new java.util.HashMap<>();
    
    // joinedGroups: Danh sách nhóm đã tham gia, dùng để quản lý tab
    private java.util.Set<String> joinedGroups = new java.util.HashSet<>();
    
    // tabbedPane: JTabbedPane chứa tab chat chung và các tab chat nhóm
    private JTabbedPane tabbedPane;
    
    // userListPanel: Panel hiển thị danh sách user online với trạng thái hoạt động
    private JPanel userListPanel;
    
    // groupListPanel: Panel hiển thị danh sách nhóm
    private JPanel groupListPanel;
    
    // onlineUsers: Map lưu user online (tên -> trạng thái), cập nhật từ server
    private java.util.Map<String, String> onlineUsers = new java.util.HashMap<>();
    
    // groupMembers: Map lưu thành viên nhóm (tên nhóm -> danh sách user)
    private java.util.Map<String, java.util.Set<String>> groupMembers = new java.util.HashMap<>();
    
    // groupCreators: Map lưu người tạo nhóm (tên nhóm -> tên creator)
    private java.util.Map<String, String> groupCreators = new java.util.HashMap<>();
    
    // Hàm khởi tạo - Cấu hình cửa sổ chính (kích thước 900x700, không thay đổi kích thước) và hiển thị dialog đăng nhập
    public ChatClientGUI() {
        setTitle("💬 Mini Chat");
        setSize(900, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        showLoginDialog();
    }
    
    // Hàm hiển thị dialog đăng nhập - Cho phép người dùng nhập tên trước khi vào chat, kiểm tra tên trùng
    private void showLoginDialog() {
        // dialog: Cửa sổ modal (chặn cửa sổ chính) để người dùng nhập tên, kích thước 600x350
        JDialog dialog = new JDialog(this, "Đăng nhập", true);
        dialog.setSize(600, 350);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);
        
        // bgPanel: Panel nền xanh dương, dùng để tạo khung ngoài cho dialog
        JPanel bgPanel = new JPanel();
        bgPanel.setBackground(new Color(100, 150, 255));
        bgPanel.setLayout(new BorderLayout());
        
        // panel: Panel trắng chứa các thành phần (tiêu đề, input, nút), sử dụng BoxLayout Y_AXIS để xếp dọc
        JPanel panel = new JPanel();
        panel.setBackground(Color.WHITE);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));
        
        panel.add(Box.createVerticalStrut(12));
        
        // title: Label hiển thị "MINI CHAT", font 26px bold, màu xanh dương
        JLabel title = new JLabel("MINI CHAT");
        title.setFont(new Font("Arial", Font.BOLD, 26));
        title.setForeground(new Color(100, 150, 255));
        title.setAlignmentX(CENTER_ALIGNMENT);
        panel.add(title);
        
        panel.add(Box.createVerticalStrut(6));
        
        // subtitle: Label hiển thị "Chào mừng bạn", font 12px italic, màu xám
        JLabel subtitle = new JLabel("Chào mừng bạn");
        subtitle.setFont(new Font("Arial", Font.ITALIC, 12));
        subtitle.setForeground(new Color(100, 100, 100));
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        panel.add(subtitle);
        
        panel.add(Box.createVerticalStrut(20));
        
        // row1: Panel chứa label "Tên của bạn:", sử dụng BoxLayout X_AXIS để xếp ngang
        JPanel row1 = new JPanel();
        row1.setOpaque(false);
        row1.setLayout(new BoxLayout(row1, BoxLayout.X_AXIS));
        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        
        // nameLabel: Label hiển thị "Tên của bạn:", font 12px bold
        JLabel nameLabel = new JLabel("Tên của bạn:");
        nameLabel.setFont(new Font("Arial", Font.BOLD, 12));
        nameLabel.setForeground(new Color(50, 50, 50));
        row1.add(nameLabel);
        row1.add(Box.createHorizontalGlue());
        
        panel.add(row1);
        panel.add(Box.createVerticalStrut(1));
        
        // sep1: Đường kẻ ngang phân cách giữa label và input field
        JSeparator sep1 = new JSeparator(JSeparator.HORIZONTAL);
        sep1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        panel.add(sep1);
        panel.add(Box.createVerticalStrut(8));
        
        // row2: Panel chứa input field, sử dụng BoxLayout X_AXIS để xếp ngang
        JPanel row2 = new JPanel();
        row2.setOpaque(false);
        row2.setLayout(new BoxLayout(row2, BoxLayout.X_AXIS));
        row2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        
        // nameField: Ô nhập tên người dùng, font 12px, padding 5px
        JTextField nameField = new JTextField();
        nameField.setFont(new Font("Arial", Font.PLAIN, 12));
        nameField.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        row2.add(nameField);
        
        panel.add(row2);
        panel.add(Box.createVerticalStrut(1));
        
        // sep2: Đường kẻ ngang phân cách dưới input field
        JSeparator sep2 = new JSeparator(JSeparator.HORIZONTAL);
        sep2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        panel.add(sep2);
        
        panel.add(Box.createVerticalStrut(18));
        
        // btnPanel: Panel chứa nút "Tham gia" và "Thoát", sử dụng BoxLayout X_AXIS để xếp ngang
        JPanel btnPanel = new JPanel();
        btnPanel.setOpaque(false);
        btnPanel.setLayout(new BoxLayout(btnPanel, BoxLayout.X_AXIS));
        
        // joinBtn: Nút "Tham gia", màu xanh lá (50, 200, 100), kích thước 100x32
        JButton joinBtn = new JButton("Tham gia");
        joinBtn.setFont(new Font("Arial", Font.BOLD, 12));
        joinBtn.setBackground(new Color(50, 200, 100));
        joinBtn.setForeground(Color.WHITE);
        joinBtn.setFocusPainted(false);
        joinBtn.setPreferredSize(new Dimension(100, 32));
        
        // exitBtn: Nút "Thoát", màu đỏ (255, 100, 100), kích thước 100x32
        JButton exitBtn = new JButton("Thoát");
        exitBtn.setFont(new Font("Arial", Font.BOLD, 12));
        exitBtn.setBackground(new Color(255, 100, 100));
        exitBtn.setForeground(Color.WHITE);
        exitBtn.setFocusPainted(false);
        exitBtn.setPreferredSize(new Dimension(100, 32));
        
        btnPanel.add(Box.createHorizontalGlue());
        btnPanel.add(joinBtn);
        btnPanel.add(Box.createHorizontalStrut(10));
        btnPanel.add(exitBtn);
        btnPanel.add(Box.createHorizontalGlue());
        
        panel.add(btnPanel);
        
        bgPanel.add(panel, BorderLayout.CENTER);
        dialog.add(bgPanel);
        
        // Xử lý sự kiện nút "Tham gia": Kiểm tra tên không rỗng, ít nhất 2 ký tự, rồi kết nối server
        joinBtn.addActionListener(e -> {
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "⚠️ Vui lòng nhập tên!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            } else if (name.length() < 2) {
                JOptionPane.showMessageDialog(dialog, "⚠️ Tên phải có ít nhất 2 ký tự!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            } else {
                username = name;
                dialog.dispose();
                connectToServer();
                initializeGUI();
                setVisible(true);
            }
        });
        
        // Xử lý sự kiện nút "Thoát": Thoát chương trình
        exitBtn.addActionListener(e -> System.exit(0));
        
        // Xử lý sự kiện phím Enter trong nameField: Kích hoạt nút "Tham gia"
        nameField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    joinBtn.doClick();
                }
            }
        });
        
        dialog.setVisible(true);
    }
    
    // Hàm kết nối server - Thiết lập kết nối TCP đến server (localhost:5000), gửi tên người dùng, lắng nghe tin nhắn từ server trên thread riêng, xử lý danh sách user và nhóm
    private void connectToServer() {
        chatClient = new ChatClient("localhost", 5000, username, new ChatClient.MessageListener() {
            @Override
            public void onMessageReceived(Message message) {
                SwingUtilities.invokeLater(() -> {
                    String content = message.getContent();
                    
                    // Xử lý danh sách user online từ server
                    if (content.contains("👥 User online:") || content.contains("User online:")) {
                        String[] lines = content.split("\n");
                        onlineUsers.clear();
                        for (int i = 1; i < lines.length; i++) {
                            String line = lines[i].trim();
                            if (line.startsWith("•")) {
                                String userName = line.substring(1).trim();
                                onlineUsers.put(userName, "online");
                            }
                        }
                        updateUserList();
                        return;
                    }
                    
                    // Xử lý danh sách nhóm từ server
                    if (content.contains("📁 Danh sách nhóm:") || content.contains("Danh sách nhóm:")) {
                        String[] lines = content.split("\n");
                        groupMembers.clear();
                        for (int i = 1; i < lines.length; i++) {
                            String line = lines[i].trim();
                            if (line.startsWith("•")) {
                                // Tách tên nhóm và số thành viên
                                String groupInfo = line.substring(1).trim();
                                int memberCount = 0;
                                String groupName = groupInfo;
                                
                                int parenIdx = groupInfo.indexOf("(");
                                if (parenIdx != -1) {
                                    groupName = groupInfo.substring(0, parenIdx).trim();
                                    String countStr = groupInfo.substring(parenIdx + 1, groupInfo.indexOf(")"));
                                    try {
                                        memberCount = Integer.parseInt(countStr.split(" ")[0]);
                                    } catch (Exception e) {
                                        memberCount = 0;
                                    }
                                }
                                
                                Set<String> members = new HashSet<>();
                                for (int j = 0; j < memberCount; j++) {
                                    members.add("Member" + j);
                                }
                                groupMembers.put(groupName, members);
                            }
                        }
                        updateGroupList();
                        return;
                    }
                    
                    // Nếu là thông báo tham gia nhóm, tạo tab nhóm mới
                    if (content.contains("đã tham gia nhóm")) {
                        String groupName = extractGroupName(content);
                        if (groupName != null && !joinedGroups.contains(groupName)) {
                            createGroupTab(groupName);
                            joinedGroups.add(groupName);
                        }
                    }
                    
                    displayMessage(message);
                });
            }
            
            @Override
            public void onConnectionError(String error) {
                SwingUtilities.invokeLater(() -> {
                    if (error.contains("Tên người dùng đã tồn tại")) {
                        JOptionPane.showMessageDialog(ChatClientGUI.this, 
                            "⚠️ Tên '" + username + "' đã được sử dụng!\nVui lòng chọn tên khác.", 
                            "Cảnh báo - Tên trùng", JOptionPane.WARNING_MESSAGE);
                        System.exit(0);
                    }
                });
            }
        });
    }
    
    // Hàm khởi tạo giao diện chính - Tạo header (tiêu đề + tên user), khung lệnh bên trái (150px), vách ngăn user/nhóm giữa (180px), khung chat bên phải, input field dưới cùng
    private void initializeGUI() {
        setLayout(new BorderLayout());
        setBackground(new Color(250, 250, 250));
        
        // ===== HEADER (Phía trên) =====
        // header: Panel xanh dương (100, 150, 255), cao 60px, chứa tiêu đề và tên user
        JPanel header = new JPanel();
        header.setBackground(new Color(100, 150, 255));
        header.setLayout(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        header.setPreferredSize(new Dimension(0, 60));
        
        // titleLabel: Label "💬 MINI CHAT", font 20px bold, màu trắng, hiển thị bên trái header
        JLabel titleLabel = new JLabel("💬 MINI CHAT");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        titleLabel.setForeground(Color.WHITE);
        
        // userLabel: Label "👤 [tên user]", font 12px, màu trắng, hiển thị bên phải header
        JLabel userLabel = new JLabel("👤 " + username);
        userLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        userLabel.setForeground(Color.WHITE);
        
        header.add(titleLabel, BorderLayout.WEST);
        header.add(userLabel, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        
        // ===== PANEL GIỮA (Chat + Lệnh + User/Group) =====
        // centerPanel: Panel chứa khung lệnh (trái), vách ngăn user/nhóm (giữa), và khung chat (phải), sử dụng BorderLayout
        JPanel centerPanel = new JPanel(new BorderLayout(10, 0));
        centerPanel.setBackground(new Color(250, 250, 250));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // ===== KHUNG LỆNH BÊN TRÁI (150px) =====
        // commandPanel: Panel trắng, rộng 150px, chứa danh sách 8 lệnh, sử dụng BoxLayout Y_AXIS để xếp dọc
        JPanel commandPanel = new JPanel();
        commandPanel.setBackground(Color.WHITE);
        commandPanel.setLayout(new BoxLayout(commandPanel, BoxLayout.Y_AXIS));
        commandPanel.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220), 1));
        commandPanel.setPreferredSize(new Dimension(150, 0));
        
        // cmdTitle: Label "📖 Lệnh", font 12px bold, màu xanh dương, hiển thị ở đầu khung lệnh
        JLabel cmdTitle = new JLabel("📖 Lệnh");
        cmdTitle.setFont(new Font("Arial", Font.BOLD, 12));
        cmdTitle.setForeground(new Color(100, 150, 255));
        cmdTitle.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        commandPanel.add(cmdTitle);
        
        commandPanel.add(new JSeparator(JSeparator.HORIZONTAL));
        
        // commands: Mảng chứa 8 lệnh với mô tả: /c, /j, /l, /g, /p, /u, /h, /quit
        String[] commands = {
            "/c <tên> - Tạo nhóm",
            "/j <tên> - Tham gia nhóm",
            "/l <tên> - Rời nhóm",
            "/g <tên> <tin nhắn> - Gửi tin nhắn nhóm",
            "/p <user> <tin nhắn> - Gửi tin nhắn riêng",
            "/u - Xem danh sách user",
            "/h - Xem hướng dẫn",
            "/quit - Thoát"
        };
        
        // Vòng lặp: Tạo label cho mỗi lệnh, font 11px, màu xám, padding 6px
        for (String cmd : commands) {
            JLabel cmdLabel = new JLabel(cmd);
            cmdLabel.setFont(new Font("Arial", Font.PLAIN, 11));
            cmdLabel.setForeground(new Color(50, 50, 50));
            cmdLabel.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            commandPanel.add(cmdLabel);
        }
        
        commandPanel.add(Box.createVerticalGlue());
        
        // ===== VÁCH NGĂN USER/NHÓM GIỮA (180px) =====
        // middlePanel: Panel chứa danh sách user online và danh sách nhóm, rộng 180px
        JPanel middlePanel = new JPanel();
        middlePanel.setBackground(Color.WHITE);
        middlePanel.setLayout(new BoxLayout(middlePanel, BoxLayout.Y_AXIS));
        middlePanel.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220), 1));
        middlePanel.setPreferredSize(new Dimension(180, 0));
        
        // ===== DANH SÁCH USER ONLINE =====
        // userTitle: Label "👥 User Online (0)", font 11px bold, màu xanh dương, hiển thị số user online
        JLabel userTitle = new JLabel("👥 User Online (0)");
        userTitle.setFont(new Font("Arial", Font.BOLD, 11));
        userTitle.setForeground(new Color(100, 150, 255));
        userTitle.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        userTitle.setName("userTitle");
        middlePanel.add(userTitle);
        
        middlePanel.add(new JSeparator(JSeparator.HORIZONTAL));
        
        // userListPanel: Panel chứa danh sách user online, sử dụng BoxLayout Y_AXIS
        userListPanel = new JPanel();
        userListPanel.setBackground(Color.WHITE);
        userListPanel.setLayout(new BoxLayout(userListPanel, BoxLayout.Y_AXIS));
        
        // userScrollPane: Thanh cuộn cho userListPanel
        JScrollPane userScrollPane = new JScrollPane(userListPanel);
        userScrollPane.setBorder(null);
        userScrollPane.setPreferredSize(new Dimension(180, 150));
        middlePanel.add(userScrollPane);
        
        middlePanel.add(new JSeparator(JSeparator.HORIZONTAL));
        
        // ===== DANH SÁCH NHÓM =====
        // groupTitle: Label "📁 Nhóm", font 11px bold, màu xanh dương
        JLabel groupTitle = new JLabel("📁 Nhóm");
        groupTitle.setFont(new Font("Arial", Font.BOLD, 11));
        groupTitle.setForeground(new Color(100, 150, 255));
        groupTitle.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        middlePanel.add(groupTitle);
        
        middlePanel.add(new JSeparator(JSeparator.HORIZONTAL));
        
        // groupListPanel: Panel chứa danh sách nhóm, sử dụng BoxLayout Y_AXIS
        groupListPanel = new JPanel();
        groupListPanel.setBackground(Color.WHITE);
        groupListPanel.setLayout(new BoxLayout(groupListPanel, BoxLayout.Y_AXIS));
        
        // groupScrollPane: Thanh cuộn cho groupListPanel
        JScrollPane groupScrollPane = new JScrollPane(groupListPanel);
        groupScrollPane.setBorder(null);
        groupScrollPane.setPreferredSize(new Dimension(180, 150));
        middlePanel.add(groupScrollPane);
        
        middlePanel.add(Box.createVerticalGlue());
        
        // ===== KHUNG CHAT BÊN PHẢI (SỬ DỤNG TABBED PANE) =====
        // tabbedPane: JTabbedPane chứa tab "Chung" (chat chung) và các tab chat riêng với user
        tabbedPane = new JTabbedPane();
        tabbedPane.setBackground(Color.WHITE);
        
        // chatPanel: Panel chứa chatArea (JTextPane) cho tab chat chung
        JPanel chatPanel = new JPanel(new BorderLayout());
        chatPanel.setBackground(Color.WHITE);
        chatPanel.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220), 1));
        
        // chatArea: JTextPane không thể chỉnh sửa, nền trắng, hiển thị tin nhắn với timestamp
        chatArea = new JTextPane();
        chatArea.setEditable(false);
        chatArea.setBackground(Color.WHITE);
        chatArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // scrollPane: Thanh cuộn cho chatArea, cho phép cuộn khi tin nhắn vượt quá chiều cao
        JScrollPane scrollPane = new JScrollPane(chatArea);
        scrollPane.setBorder(null);
        chatPanel.add(scrollPane, BorderLayout.CENTER);
        
        // Thêm tab "Chung" vào tabbedPane
        tabbedPane.addTab("Chung", chatPanel);
        
        centerPanel.add(commandPanel, BorderLayout.WEST);
        centerPanel.add(middlePanel, BorderLayout.CENTER);
        centerPanel.add(tabbedPane, BorderLayout.EAST);
        add(centerPanel, BorderLayout.CENTER);
        
        // ===== PANEL INPUT DƯỚI CÙNG =====
        // bottomPanel: Panel chứa input field, nút gửi, và status label, sử dụng BorderLayout
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(new Color(250, 250, 250));
        bottomPanel.setLayout(new BorderLayout(10, 10));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        
        // inputField: Ô nhập tin nhắn, font 13px, border xám nhạt
        inputField = new JTextField();
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        inputField.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1));
        
        // sendButton: Nút "Gửi", màu xanh lá (50, 200, 100), kích thước 100x40
        sendButton = new JButton("Gửi");
        sendButton.setFont(new Font("Arial", Font.BOLD, 12));
        sendButton.setBackground(new Color(50, 200, 100));
        sendButton.setForeground(Color.WHITE);
        sendButton.setFocusPainted(false);
        sendButton.setPreferredSize(new Dimension(100, 40));
        
        // inputAreaPanel: Panel chứa inputField (trái) và sendButton (phải), sử dụng BorderLayout
        JPanel inputAreaPanel = new JPanel(new BorderLayout(8, 0));
        inputAreaPanel.setOpaque(false);
        inputAreaPanel.add(inputField, BorderLayout.CENTER);
        inputAreaPanel.add(sendButton, BorderLayout.EAST);
        
        bottomPanel.add(inputAreaPanel, BorderLayout.CENTER);
        
        // statusLabel: Label hiển thị "✅ Đã kết nối | Tin nhắn: 0", font 11px, màu xám, ở dưới input field
        statusLabel = new JLabel("✅ Đã kết nối | Tin nhắn: " + messageCount);
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        statusLabel.setForeground(new Color(100, 100, 100));
        bottomPanel.add(statusLabel, BorderLayout.SOUTH);
        
        add(bottomPanel, BorderLayout.SOUTH);
        
        // ===== XỬ LÝ SỰ KIỆN =====
        // Xử lý sự kiện nút "Gửi": Gọi hàm sendMessage()
        sendButton.addActionListener(e -> sendMessage());
        
        // Xử lý sự kiện phím Enter trong inputField: Gọi hàm sendMessage()
        inputField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    sendMessage();
                }
            }
        });
        
        // Xử lý sự kiện đóng cửa sổ: Ngắt kết nối server và thoát chương trình
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (chatClient != null) {
                    chatClient.disconnect();
                }
                System.exit(0);
            }
        });
        
        displayMessage(new Message("SYSTEM", "Chào mừng bạn!", "info"));
    }
    
    // Hàm gửi tin nhắn - Lấy text từ inputField, nếu là lệnh (bắt đầu bằng /) thì xử lý lệnh, nếu không thì gửi đến server, sau đó xóa input field
    private void sendMessage() {
        String input = inputField.getText().trim();
        if (!input.isEmpty()) {
            if (input.startsWith("/")) {
                handleCommand(input);
            } else {
                // Chỉ gửi đến server, server sẽ broadcast lại
                chatClient.sendMessage(input);
            }
            inputField.setText("");
            inputField.requestFocus();
        }
    }
    
    // Hàm xử lý lệnh - Phân tích lệnh (tách bằng space), thực hiện các lệnh: /c (tạo nhóm), /j (tham gia), /l (rời), /g (gửi nhóm), /p (gửi riêng), /u (danh sách user), /h (hướng dẫn), /quit (thoát)
    private void handleCommand(String command) {
        // parts: Mảng tách lệnh bằng space, tối đa 3 phần (lệnh, tham số 1, tham số 2)
        String[] parts = command.split(" ", 3);
        // cmd: Lệnh chính (phần tử đầu tiên), chuyển thành chữ thường để so sánh
        String cmd = parts[0].toLowerCase();
        
        switch (cmd) {
            case "/c":
                // /c <tên>: Tạo nhóm mới
                if (parts.length < 2) {
                    displayMessage(new Message("SYSTEM", "❌ Lệnh: /c <tên>", "error"));
                } else {
                    chatClient.sendMessage("/c " + parts[1]);
                }
                break;
            case "/j":
                // /j <tên>: Tham gia nhóm
                if (parts.length < 2) {
                    displayMessage(new Message("SYSTEM", "❌ Lệnh: /j <tên>", "error"));
                } else {
                    currentGroup = parts[1];
                    chatClient.sendMessage("/j " + parts[1]);
                }
                break;
            case "/l":
                // /l <tên>: Rời khỏi nhóm
                if (parts.length < 2) {
                    displayMessage(new Message("SYSTEM", "❌ Lệnh: /l <tên>", "error"));
                } else {
                    chatClient.sendMessage("/l " + parts[1]);
                    currentGroup = "Tất cả";
                }
                break;
            case "/g":
                // /g <tên> <tin nhắn>: Gửi tin nhắn đến nhóm
                if (parts.length < 3) {
                    displayMessage(new Message("SYSTEM", "❌ Lệnh: /g <tên> <tin nhắn>", "error"));
                } else {
                    chatClient.sendMessage("/g " + parts[1] + " " + parts[2]);
                }
                break;
            case "/p":
                // /p <user> <tin nhắn>: Gửi tin nhắn riêng
                if (parts.length < 3) {
                    displayMessage(new Message("SYSTEM", "❌ Lệnh: /p <user> <tin nhắn>", "error"));
                } else {
                    chatClient.sendMessage("/p " + parts[1] + " " + parts[2]);
                }
                break;
            case "/u":
                // /u: Xem danh sách user online
                chatClient.sendMessage("/u");
                break;
            case "/h":
                // /h: Xem hướng dẫn lệnh
                displayHelp();
                break;
            case "/quit":
                // /quit: Thoát ứng dụng
                chatClient.disconnect();
                System.exit(0);
                break;
            default:
                // Lệnh không tồn tại
                displayMessage(new Message("SYSTEM", "❌ Lệnh không tồn tại! Gõ /h để xem hướng dẫn", "error"));
        }
    }
    
    // Hàm cập nhật danh sách user online - Xóa user cũ, thêm user mới từ onlineUsers map, cập nhật số đếm
    private void updateUserList() {
        // Xóa tất cả component cũ (trừ title và separator)
        userListPanel.removeAll();
        
        // Cập nhật số đếm trên userTitle
        for (Component comp : userListPanel.getParent().getComponents()) {
            if (comp instanceof JLabel) {
                JLabel label = (JLabel) comp;
                if (label.getName() != null && label.getName().equals("userTitle")) {
                    label.setText("👥 User Online (" + onlineUsers.size() + ")");
                    break;
                }
            }
        }
        
        // Thêm từng user vào userListPanel
        for (String userName : onlineUsers.keySet()) {
            JPanel userPanel = new JPanel(new BorderLayout());
            userPanel.setOpaque(false);
            userPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
            
            JLabel userLabel = new JLabel("🟢 " + userName);
            userLabel.setFont(new Font("Arial", Font.PLAIN, 11));
            userLabel.setForeground(new Color(50, 50, 50));
            userLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            
            userPanel.add(userLabel, BorderLayout.CENTER);
            userListPanel.add(userPanel);
        }
        
        userListPanel.add(Box.createVerticalGlue());
        userListPanel.revalidate();
        userListPanel.repaint();
    }
    
    // Hàm hiển thị hướng dẫn - Hiển thị danh sách tất cả lệnh có sẵn (/c, /j, /l, /g, /p, /u, /h, /quit) với mô tả chi tiết
    private void displayHelp() {
        String help = "📖 HƯỚNG DẪN LỆNH:\n\n" +
                "/c <tên>                  - Tạo nhóm mới\n" +
                "/j <tên>                  - Tham gia nhóm\n" +
                "/l <tên>                  - Rời khỏi nhóm\n" +
                "/g <tên> <tin nhắn>       - Gửi tin nhắn đến nhóm\n" +
                "/p <user> <tin nhắn>      - Gửi tin nhắn riêng cho user\n" +
                "/u                        - Xem danh sách user online\n" +
                "/h                        - Xem hướng dẫn lệnh\n" +
                "/quit                     - Thoát ứng dụng";
        displayMessage(new Message("SYSTEM", help, "help"));
    }
    
    // Hàm hiển thị tin nhắn - Lấy timestamp từ message, định dạng [HH:mm:ss] sender: content, thêm vào chatArea bằng StyledDocument.insertString(), tự động scroll xuống cuối
    private void displayMessage(Message message) {
        try {
            String time = new SimpleDateFormat("HH:mm:ss").format(new Date(message.getTimestamp()));
            String text = String.format("[%s] %s: %s\n", time, message.getSender(), message.getContent());
            
            StyledDocument doc = chatArea.getStyledDocument();
            doc.insertString(doc.getLength(), text, null);
            
            chatArea.setCaretPosition(doc.getLength());
            
            // Tăng biến đếm tin nhắn
            messageCount++;
            statusLabel.setText("✅ Đã kết nối | Tin nhắn: " + messageCount);
            
            // Nếu tin nhắn từ nhóm, cập nhật số tin nhắn trên tab nhóm
            if (message.getSender().contains("[")) {
                String groupName = extractGroupNameFromSender(message.getSender());
                if (groupName != null && groupChatTabs.containsKey(groupName)) {
                    updateGroupTabCount(groupName);
                }
            }
        } catch (BadLocationException e) {
            System.err.println("❌ Lỗi hiển thị tin nhắn: " + e.getMessage());
        }
    }
    
    // Hàm trích xuất tên nhóm từ sender - Tìm tên nhóm trong format "user [nhóm]"
    private String extractGroupNameFromSender(String sender) {
        int startIdx = sender.indexOf("[");
        int endIdx = sender.indexOf("]");
        if (startIdx != -1 && endIdx != -1) {
            return sender.substring(startIdx + 1, endIdx);
        }
        return null;
    }
    
    // Hàm cập nhật số tin nhắn trên tab nhóm - Tăng số tin nhắn hiển thị trên tab
    private void updateGroupTabCount(String groupName) {
        for (Component comp : tabbedPane.getComponents()) {
            if (comp instanceof JPanel) {
                JPanel panel = (JPanel) comp;
                for (Component child : panel.getComponents()) {
                    if (child instanceof JLabel) {
                        JLabel label = (JLabel) child;
                        if (label.getName() != null && label.getName().equals("label_" + groupName)) {
                            String currentText = label.getText();
                            int count = Integer.parseInt(currentText.replaceAll("[^0-9]", "")) + 1;
                            label.setText(groupName + " (" + count + ")");
                            return;
                        }
                    }
                }
            }
        }
    }
    
    // Hàm trích xuất tên nhóm từ tin nhắn - Tìm tên nhóm trong thông báo "đã tham gia nhóm"
    private String extractGroupName(String message) {
        // Tìm chuỗi "nhóm '" và lấy tên nhóm
        int startIdx = message.indexOf("nhóm '");
        if (startIdx != -1) {
            startIdx += 6;
            int endIdx = message.indexOf("'", startIdx);
            if (endIdx != -1) {
                return message.substring(startIdx, endIdx);
            }
        }
        return null;
    }
    
    // Hàm tạo tab nhóm mới - Tạo tab chat cho nhóm, hiển thị tên nhóm phía trên, có nút rời khỏi nhóm
    private void createGroupTab(String groupName) {
        // Tạo panel chứa tên nhóm và nút rời khỏi
        JPanel tabHeader = new JPanel(new BorderLayout());
        tabHeader.setOpaque(false);
        
        JLabel groupLabel = new JLabel(groupName + " (0)");
        groupLabel.setFont(new Font("Arial", Font.BOLD, 12));
        groupLabel.setName("label_" + groupName);
        
        JButton leaveBtn = new JButton("✕ Rời");
        leaveBtn.setFont(new Font("Arial", Font.PLAIN, 10));
        leaveBtn.setPreferredSize(new Dimension(60, 20));
        leaveBtn.setFocusPainted(false);
        leaveBtn.addActionListener(e -> {
            chatClient.sendMessage("/l " + groupName);
            int index = tabbedPane.indexOfTab(groupName);
            if (index >= 0) {
                tabbedPane.removeTabAt(index);
                groupChatTabs.remove(groupName);
                joinedGroups.remove(groupName);
            }
        });
        
        tabHeader.add(groupLabel, BorderLayout.CENTER);
        tabHeader.add(leaveBtn, BorderLayout.EAST);
        
        // Tạo panel chat cho nhóm
        JPanel chatPanel = new JPanel(new BorderLayout());
        chatPanel.setBackground(Color.WHITE);
        chatPanel.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220), 1));
        
        JTextPane groupChatArea = new JTextPane();
        groupChatArea.setEditable(false);
        groupChatArea.setBackground(Color.WHITE);
        groupChatArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        groupChatArea.setName("chat_" + groupName);
        
        JScrollPane scrollPane = new JScrollPane(groupChatArea);
        scrollPane.setBorder(null);
        chatPanel.add(scrollPane, BorderLayout.CENTER);
        
        // Lưu trữ tab chat nhóm
        groupChatTabs.put(groupName, groupChatArea);
        
        // Thêm tab vào tabbedPane
        tabbedPane.addTab(groupName, chatPanel);
        tabbedPane.setTabComponentAt(tabbedPane.getTabCount() - 1, tabHeader);
        tabbedPane.setSelectedIndex(tabbedPane.getTabCount() - 1);
    }
    
    // Hàm updateGroupList - Cập nhật danh sách nhóm trên vách ngăn giữa, hiển thị tên nhóm + số thành viên
    public void updateGroupList() {
        SwingUtilities.invokeLater(() -> {
            groupListPanel.removeAll();
            
            for (Map.Entry<String, Set<String>> entry : groupMembers.entrySet()) {
                String groupName = entry.getKey();
                Set<String> members = entry.getValue();
                String creator = groupCreators.getOrDefault(groupName, "Unknown");
                
                // groupItemPanel: Panel chứa tên nhóm, số thành viên, và nút tham gia/rời
                JPanel groupItemPanel = new JPanel();
                groupItemPanel.setOpaque(false);
                groupItemPanel.setLayout(new BoxLayout(groupItemPanel, BoxLayout.X_AXIS));
                groupItemPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
                groupItemPanel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                
                // groupLabel: Label hiển thị tên nhóm + số thành viên, font 11px
                JLabel groupLabel = new JLabel(groupName + " (" + members.size() + ")");
                groupLabel.setFont(new Font("Arial", Font.PLAIN, 11));
                groupLabel.setForeground(new Color(50, 50, 50));
                
                // joinBtn: Nút tham gia/rời nhóm
                JButton actionBtn = new JButton(joinedGroups.contains(groupName) ? "✕" : "✓");
                actionBtn.setFont(new Font("Arial", Font.PLAIN, 10));
                actionBtn.setPreferredSize(new Dimension(25, 20));
                actionBtn.setFocusPainted(false);
                
                final String gName = groupName;
                actionBtn.addActionListener(e -> {
                    if (joinedGroups.contains(gName)) {
                        chatClient.sendMessage("/l " + gName);
                    } else {
                        chatClient.sendMessage("/j " + gName);
                    }
                });
                
                groupItemPanel.add(groupLabel);
                groupItemPanel.add(Box.createHorizontalGlue());
                groupItemPanel.add(actionBtn);
                
                groupListPanel.add(groupItemPanel);
            }
            
            groupListPanel.add(Box.createVerticalGlue());
            groupListPanel.revalidate();
            groupListPanel.repaint();
        });
    }
    
    // Hàm addGroupMember - Thêm thành viên vào nhóm (chỉ creator có quyền)
    public void addGroupMember(String groupName, String memberName) {
        if (groupMembers.containsKey(groupName)) {
            String creator = groupCreators.get(groupName);
            if (creator != null && creator.equals(username)) {
                groupMembers.get(groupName).add(memberName);
                updateGroupList();
                displayMessage(new Message("SYSTEM", "✅ Đã thêm " + memberName + " vào nhóm '" + groupName + "'", "info"));
            } else {
                displayMessage(new Message("SYSTEM", "❌ Chỉ creator mới có quyền thêm thành viên!", "error"));
            }
        }
    }
    
    // Hàm removeGroupMember - Xoá thành viên khỏi nhóm (chỉ creator có quyền)
    public void removeGroupMember(String groupName, String memberName) {
        if (groupMembers.containsKey(groupName)) {
            String creator = groupCreators.get(groupName);
            if (creator != null && creator.equals(username)) {
                groupMembers.get(groupName).remove(memberName);
                updateGroupList();
                displayMessage(new Message("SYSTEM", "✅ Đã xoá " + memberName + " khỏi nhóm '" + groupName + "'", "info"));
            } else {
                displayMessage(new Message("SYSTEM", "❌ Chỉ creator mới có quyền xoá thành viên!", "error"));
            }
        }
    }
    
    // Hàm main - Điểm vào chương trình, khởi tạo GUI trên Event Dispatch Thread (EDT) để đảm bảo thread-safe với Swing
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatClientGUI());
    }
}
