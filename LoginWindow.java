package frame;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.*;

public class LoginWindow extends JFrame {
    // 1. 数据库连接信息
    private static final String DB_URL = "jdbc:mysql://localhost:3306/parking_system";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";
    private Connection conn;

    // 2. 界面组件（全局定义）
    private JLabel titleLabel;       // 标题标签
    private JLabel usernameLabel;    // 用户名标签
    private JTextField usernameField;// 用户名输入框
    private JLabel passwordLabel;    // 密码标签
    private JPasswordField passwordField;// 密码输入框
    private JButton loginButton;     // 用户登录按钮
    private JButton adminLoginButton;// 管理员登录按钮
    private JButton registerButton;  // 注册按钮

    public LoginWindow() {
        // 基础窗口设置（）
        setTitle("停车场管理系统 - 登录");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 300);
        setLocationRelativeTo(null);
        setResizable(false); // 禁止放大窗口
        // 「null绝对布局」
        getContentPane().setLayout(null);
        getContentPane().setBackground(Color.WHITE);

        // 初始化数据库连接
        initializeDatabase();
        // 初始化界面组件
        initComponents();

        setVisible(true);
    }

    private void initComponents() {
        // 1. 顶部标题
        titleLabel = new JLabel("停车场管理系统");
        titleLabel.setBounds(0, 20, 400, 35); // 左0、上20，占满宽度
        titleLabel.setHorizontalAlignment(JLabel.CENTER);
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 24));
        titleLabel.setForeground(new Color(0, 78, 152));
        getContentPane().add(titleLabel);

        // 2. 用户名标签（左对齐，和输入框配套）
        usernameLabel = new JLabel("用户名:");
        usernameLabel.setBounds(50, 80, 80, 30); // 左50、上80
        usernameLabel.setFont(new Font("微软雅黑", Font.PLAIN, 16));
        getContentPane().add(usernameLabel);

        // 3. 用户名输入框（在标签右边）
        usernameField = new JTextField();
        usernameField.setBounds(130, 80, 200, 30); // 左130（接标签）
        usernameField.setFont(new Font("微软雅黑", Font.PLAIN, 16));
        getContentPane().add(usernameField);

        // 4. 密码标签（在用户名下面）
        passwordLabel = new JLabel("密码:");
        passwordLabel.setBounds(50, 130, 80, 30); // 上移50（在用户名下面）
        passwordLabel.setFont(new Font("微软雅黑", Font.PLAIN, 16));
        getContentPane().add(passwordLabel);

        // 5. 密码输入框（在密码标签右边）
        passwordField = new JPasswordField();
        passwordField.setBounds(130, 130, 200, 30); // 和用户名输入框对齐
        passwordField.setFont(new Font("微软雅黑", Font.PLAIN, 16));
        getContentPane().add(passwordField);

        // 6. 用户登录按钮（底部左侧）
        loginButton = new JButton("用户登录");
        loginButton.setBounds(10, 190, 100, 35); // 左50、上190
        loginButton.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        loginButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                userLogin(); // 点击执行登录逻辑
            }
        });
        getContentPane().add(loginButton);

        // 7. 管理员登录按钮（底部中间）
        adminLoginButton = new JButton("管理员登录");
        adminLoginButton.setBounds(140, 190, 100, 35); // 左160（接登录按钮）
        adminLoginButton.setFont(new Font("微软雅黑", Font.PLAIN, 14));

        adminLoginButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openAdminLoginDialog();

            }
        });
        getContentPane().add(adminLoginButton);

        // 8. 注册按钮（底部右侧）
        registerButton = new JButton("用户注册");
        registerButton.setBounds(260, 190, 100, 35); // 左270（接管理员按钮）
        registerButton.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        // 注册窗口
        registerButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
               openUserRegisterWindow();
            }
        });
        getContentPane().add(registerButton);
    }

    // 数据库连接
    private void initializeDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver"); // 加载驱动
            conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            System.out.println("数据库连接成功");
        } catch (ClassNotFoundException | SQLException e) {
            JOptionPane.showMessageDialog(this, "数据库连接失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    // 用户登录逻辑（SQL操作贴合日志教学）
    private void userLogin() {
        // 1. 获取用户输入（去空格）
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        // 2. 校验输入
        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "用户名和密码不能为空",
                    "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // 3. SQL查询
            String sql = "SELECT * FROM    users WHERE username = ? " +
                    "AND password = MD5(?) " +
                    "AND role = '用户' AND is_active = TRUE";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, username); // 填用户名
            pstmt.setString(2, password); // 填密码（MD5加密匹配数据库）
            ResultSet rs = pstmt.executeQuery();

            // 4. 处理结果（登录成功/失败）
            if (rs.next()) {
                JOptionPane.showMessageDialog(this, "欢迎回来, " + username + "!",
                        "登录成功", JOptionPane.INFORMATION_MESSAGE);
                openParkingManagementMainWindow(); // 打开主窗口
                this.dispose(); // 关闭登录窗口
            } else {
                JOptionPane.showMessageDialog(this, "用户名或密码不正确",
                        "登录失败", JOptionPane.ERROR_MESSAGE);
            }

            // 5. 关闭资源（避免内存占用）
            rs.close();
            pstmt.close();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "登录失败: " + ex.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }
    private void openParkingManagementMainWindow() {
        ParkingManagementMainWindow mainWindow = new ParkingManagementMainWindow();
        mainWindow.setLocationRelativeTo(null);
        mainWindow.setVisible(true);
    }
    private void openAdminLoginDialog() {
        AdminLoginDialog adminLoginDialog = new AdminLoginDialog(this);
        adminLoginDialog.setVisible(true);
    }
    private void openUserRegisterWindow () {
            UserRegisterWindow registerWindow = new UserRegisterWindow();
            registerWindow.setLocationRelativeTo(this);
            registerWindow.setVisible(true);
    }


        // 直接启动
        public static void main (String[]args){
            new LoginWindow();
        }
    }