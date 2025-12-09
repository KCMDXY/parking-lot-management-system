package frame;

import javax.swing.*;
import java.awt.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * 管理员登录对话框
 * 用于验证管理员身份，只有验证通过才能进入车位状态管理界面
 */
public class AdminLoginDialog extends JDialog {
    // 用户名输入框
    private JTextField usernameField;
    // 密码输入框（密码会显示为圆点）
    private JPasswordField passwordField;
    // 登录状态标记：true表示登录成功，false表示失败
    private boolean loginSuccess = false;

    // 数据库连接信息（固定值）
    private static final String DB_URL = "jdbc:mysql://localhost:3306/parking_system?useUnicode=true&characterEncoding=utf8&serverTimezone=GMT%2B8";
    private static final String DB_USER = "root";       // 数据库用户名
    private static final String DB_PASSWORD = "123456"; // 数据库密码

    /**
     * 构造方法：创建管理员登录窗口
     * @param parent 父窗口（这里指登录主窗口）
     */
    public AdminLoginDialog(JFrame parent) {
        // 调用父类构造方法：设置标题为"管理员登录验证"，并且设置为模态窗口（打开时不能操作其他窗口）
        super(parent, "管理员登录验证", true);
        initUI(); // 初始化界面组件
        setSize(300, 200); // 设置窗口大小
        setLocationRelativeTo(parent); // 窗口位置：相对于父窗口居中
    }

    /**
     * 初始化界面组件
     * 创建输入框、按钮等并添加到窗口
     */
    private void initUI() {
        // 创建面板，使用网格布局：3行2列，组件之间的水平和垂直间距为10像素
        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        // 面板边缘留白：上下左右各20像素
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // 添加"管理员账号:"标签和输入框
        panel.add(new JLabel("管理员账号:"));
        usernameField = new JTextField(); // 创建文本输入框
        panel.add(usernameField);

        // 添加"管理员密码:"标签和密码输入框
        panel.add(new JLabel("管理员密码:"));
        passwordField = new JPasswordField(); // 创建密码输入框（输入内容会隐藏）
        panel.add(passwordField);

        // 添加"登录"按钮
        JButton loginBtn = new JButton("登录");
        // 给按钮添加点击事件：点击后验证管理员身份
        loginBtn.addActionListener(e -> verifyAdmin());
        panel.add(loginBtn);

        // 添加"取消"按钮
        JButton cancelBtn = new JButton("取消");
        // 给按钮添加点击事件：点击后关闭窗口
        cancelBtn.addActionListener(e -> dispose());
        panel.add(cancelBtn);

        // 将面板添加到当前窗口
        add(panel);
    }

    /**
     * 验证管理员身份
     * 从输入框获取账号密码，与数据库中的管理员信息比对
     */
    private void verifyAdmin() {
        // 获取输入的用户名（去除前后空格）
        String username = usernameField.getText().trim();
        // 获取输入的密码（将密码字符数组转为字符串）
        String password = new String(passwordField.getPassword());

        // 检查账号或密码是否为空
        if (username.isEmpty() || password.isEmpty()) {
            // 弹出提示框：账号和密码不能为空
            JOptionPane.showMessageDialog(this, "账号和密码不能为空", "提示", JOptionPane.WARNING_MESSAGE);
            return; // 终止方法执行
        }

        // 连接数据库验证身份
        try (
                // 建立数据库连接（try-with-resources语法：自动关闭连接）
                Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)
        ) {
            // SQL查询：查询用户表中账号匹配、密码加密后匹配、角色为"管理员"且状态为激活的用户
            String sql = "SELECT * FROM users WHERE username = ? AND password = MD5(?) AND role = '管理员' AND is_active = TRUE";
            // 创建预编译语句（防止SQL注入）
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, username); // 第一个问号填入用户名
            pstmt.setString(2, password); // 第二个问号填入密码（数据库中存的是MD5加密后的密码）

            // 执行查询，获取结果集
            ResultSet rs = pstmt.executeQuery();
            // 如果查询到结果（有此管理员）
            if (rs.next()) {
                loginSuccess = true; // 标记登录成功
                dispose(); // 关闭当前登录窗口

                // 在主线程中打开车位状态管理窗口（Swing组件操作需在事件调度线程中执行）
                SwingUtilities.invokeLater(() -> {
                    ParkingSpaceStatusManager statusManager = new ParkingSpaceStatusManager(username);
                    statusManager.setVisible(true); // 显示管理窗口
                });
            } else {
                // 没有查询到结果：弹出错误提示
                JOptionPane.showMessageDialog(this, "管理员账号或密码不正确", "验证失败", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception e) {
            // 发生异常（如数据库连接失败）：弹出错误信息
            JOptionPane.showMessageDialog(this, "验证失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace(); // 在控制台打印错误详情（调试用）
        }
    }

    /**
     * 获取登录状态
     * @return true=登录成功，false=登录失败
     * 目前没用，这是方便在项目完成前测试登录功能是否可运行正确的部分函数
     */
    public boolean isLoginSuccess() {
        return loginSuccess;
    }
}