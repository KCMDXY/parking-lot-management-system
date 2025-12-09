package frame;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

public class UserRegisterWindow extends JFrame {
    // 维护当前最大user_id（初始值设为7，后续从数据库同步）
    private static int user_id = 7;
    // 数据库连接参数（与LoginWindow完全一致）
    private static final String DB_URL = "jdbc:mysql://localhost:3306/parking_system";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";
    // 界面组件（完全保留原有样式）
    private JLabel usernameLabel, PASSWORDLabel, chepaiLabel, phoneLabel;
    private JTextField usernameField, chepaiField, phoneField;
    private JPasswordField PASSWORDField; // 密码用JPasswordField，原样式保留
    private JButton addButton, cancelButton;
    // 手机号正则表达式（保留原验证逻辑）
    private static final String PHONE_PATTERN = "^1[3-9]\\d{9}$";

    public UserRegisterWindow() {
        initCurrentUserId(); // 初始化最大user_id
        // 窗口基础配置（保留原样式：标题、尺寸、居中、不可调整大小）
        setTitle("注册新用户");
        setSize(400, 300);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); // 修复：关闭注册窗口不退出整个程序
        setResizable(false);

        // 面板布局（保留5行2列网格，边距、组件间距不变）
        JPanel panel = new JPanel(new GridLayout(5, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // 初始化组件（保留原标签文本、输入框长度、按钮颜色）
        usernameLabel = new JLabel("用户名：");
        PASSWORDLabel = new JLabel("密码：");
        chepaiLabel = new JLabel("车牌号：");
        phoneLabel = new JLabel("手机号：");

        usernameField = new JTextField(15);
        PASSWORDField = new JPasswordField(15); // 密码框样式不变
        chepaiField = new JTextField(15);
        phoneField = new JTextField(15);

        addButton = new JButton("添加");
        cancelButton = new JButton("取消");
        addButton.setBackground(Color.GREEN); // 保留绿色按钮
        cancelButton.setBackground(Color.ORANGE); // 保留橙色按钮

        // 按钮事件（绑定处理方法）
        addButton.addActionListener(this::handleAdd);
        cancelButton.addActionListener(this::handleCancel);

        // 组件添加（顺序、位置与原界面完全一致）
        panel.add(usernameLabel);
        panel.add(usernameField);
        panel.add(PASSWORDLabel);
        panel.add(PASSWORDField);
        panel.add(chepaiLabel);
        panel.add(chepaiField);
        panel.add(phoneLabel);
        panel.add(phoneField);
        panel.add(addButton);
        panel.add(cancelButton);

        add(panel);
        setVisible(true);
    }

    // 从数据库同步最大user_id（修复：处理无数据时的初始值）
    private void initCurrentUserId() {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            String sql = "SELECT MAX(user_id) FROM users";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    int maxId = rs.getInt(1);
                    // 若数据库有数据，更新为最大ID；无数据则保留初始值7
                    user_id = maxId > 0 ? maxId : user_id;
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "同步用户ID失败：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    // 生成下一个自增user_id（修复：确保ID连续）
    private int getNextUserId() {
        return ++user_id;
    }

    // "添加"按钮事件（核心修复：密码加密对齐、SQL字段补全、入库反馈）
    private void handleAdd(ActionEvent e) {
        // 1. 获取输入（修复：密码从JPasswordField正确获取）
        String username = usernameField.getText().trim();
        String password = new String(PASSWORDField.getPassword()).trim(); // 密码用getPassword()安全获取
        String chepai = chepaiField.getText().trim();
        String phone = phoneField.getText().trim();
        int nextUserId = getNextUserId(); // 获取自增ID
        String createTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        // 2. 输入验证（保留原逻辑：非空、手机号格式）
        if (username.isEmpty()) {
            showErrorMessage("用户名不能为空！");
            usernameField.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            showErrorMessage("密码不能为空！");
            PASSWORDField.requestFocus();
            return;
        }
        if (chepai.isEmpty()) {
            showErrorMessage("车牌号不能为空！");
            chepaiField.requestFocus();
            return;
        }
        if (phone.isEmpty()) {
            showErrorMessage("手机号不能为空！");
            phoneField.requestFocus();
            return;
        }
        if (!Pattern.matches(PHONE_PATTERN, phone)) {
            showErrorMessage("请输入有效的手机号！");
            phoneField.requestFocus();
            return;
        }

        // 3. 数据库入库（核心修复：与LoginWindow加密一致、补全字段）
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            // SQL修复：1. 补全role/is_active（登录必需字段）；2. 用MD5(?)对齐登录加密
            String sql = "INSERT INTO users (user_id, username, password, phone, chepai, role, is_active, created_at) " +
                    "VALUES (?, ?, MD5(?), ?, ?, '用户', TRUE, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                // 按SQL顺序设置参数（修复：user_id用int类型，密码传原始值由SQL加密）
                pstmt.setInt(1, nextUserId);
                pstmt.setString(2, username);
                pstmt.setString(3, password); // 传原始密码，SQL层面做MD5
                pstmt.setString(4, phone);
                pstmt.setString(5, chepai);
                pstmt.setString(6, createTime);

                // 执行并判断结果（修复：增加入库成功/失败反馈）
                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this,
                            "注册成功！\n" +
                                    "用户名：" + username + "\n" +
                                    "密码：" + "*".repeat(password.length()) + "\n" +
                                    "车牌号：" + chepai + "\n" +
                                    "手机号：" + phone,
                            "注册成功", JOptionPane.INFORMATION_MESSAGE);
                    clearFields(); // 入库成功后清空表单
                } else {
                    JOptionPane.showMessageDialog(this, "注册失败！请重试", "错误", JOptionPane.ERROR_MESSAGE);
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "数据库错误：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    // "取消"按钮事件（保留原逻辑：确认后清空表单）
    private void handleCancel(ActionEvent e) {
        int result = JOptionPane.showConfirmDialog(this,
                "确定要清空所有内容吗？",
                "确认",
                JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            clearFields();
        }
    }

    // 清空表单（保留原逻辑）
    private void clearFields() {
        usernameField.setText("");
        PASSWORDField.setText("");
        chepaiField.setText("");
        phoneField.setText("");
        usernameField.requestFocus();
    }

    // 错误提示（保留原逻辑）
    private void showErrorMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "输入错误", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(UserRegisterWindow::new);
    }
}