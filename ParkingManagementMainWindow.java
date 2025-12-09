package frame;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class ParkingManagementMainWindow extends JFrame {
    // 界面组件
    private JLabel titleLabel;    // 标题标签
    private JButton statusButton; // 停车位状态监控按钮
    private JButton entryButton;  // 车辆入场登记按钮
    private JButton paymentButton;// 车辆出场缴费按钮
    private JLabel statusLabel;   // 底部状态栏标签

    public ParkingManagementMainWindow() {
        setTitle("停车场管理系统");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 400);
        setLocationRelativeTo(null);
        // 用日志教学的「null绝对布局」，手动定位组件
        getContentPane().setLayout(null);
        getContentPane().setBackground(Color.WHITE);

        // 初始化所有界面组件
        initComponents();

        setVisible(true);
    }

    // 单独写组件初始化方法
    private void initComponents() {
        // 1. 顶部标题（参考日志AddUser的标题设置）
        titleLabel = new JLabel("停车场管理系统");
        titleLabel.setBounds(0, 30, 500, 40); // 左0、上30，宽500（占满窗口）、高40
        titleLabel.setHorizontalAlignment(JLabel.CENTER); // 文字居中
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 28));
        titleLabel.setForeground(new Color(0, 78, 152)); // 深蓝色字体
        getContentPane().add(titleLabel);

        // 2. 停车位状态监控按钮（模仿日志按钮创建）
        statusButton = new JButton("停车位状态监控");
        statusButton.setBounds(100, 100, 300, 50); // 左100、上100，宽300、高50（居中）
        statusButton.setFont(new Font("微软雅黑", Font.BOLD, 18));
        statusButton.setBackground(new Color(70, 130, 180)); // 蓝色背景
        statusButton.setForeground(Color.BLACK);
        // 按钮点击事件
        statusButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openParkingStatusMonitor();
            }
        });
        getContentPane().add(statusButton);

        // 3. 车辆入场登记按钮（和上面按钮对齐）
        entryButton = new JButton("车辆入场登记");
        entryButton.setBounds(100, 170, 300, 50); // 上移70（在状态按钮下面）
        entryButton.setFont(new Font("微软雅黑", Font.BOLD, 18));
        entryButton.setBackground(new Color(60, 179, 113)); // 绿色背景
        entryButton.setForeground(Color.BLACK);
        entryButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openVehicleEntryRegistration();
            }
        });
        getContentPane().add(entryButton);

        // 4. 车辆出场缴费按钮（和上面按钮对齐）
        paymentButton = new JButton("车辆出场缴费");
        paymentButton.setBounds(100, 240, 300, 50); // 上移70（在入场按钮下面）
        paymentButton.setFont(new Font("微软雅黑", Font.BOLD, 18));
        paymentButton.setBackground(new Color(205, 92, 92)); // 红色背景
        paymentButton.setForeground(Color.BLACK);
        paymentButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openVehiclePaymentSystem();
            }
        });
        getContentPane().add(paymentButton);

        // 5. 底部状态栏（参考日志标签用法）
        statusLabel = new JLabel("就绪");
        statusLabel.setBounds(0, 330, 500, 30); // 左0、下30，占满宽度
        statusLabel.setHorizontalAlignment(JLabel.CENTER);
        statusLabel.setBorder(BorderFactory.createEtchedBorder()); // 加边框
        getContentPane().add(statusLabel);
    }

    // 简化：打开停车位状态监控（日志未教该窗口，先创建基础窗口占位）
    private void openParkingStatusMonitor() {
        ParkingStatusMonitor statusMonitor = new ParkingStatusMonitor();
        statusMonitor.setLocationRelativeTo(this);
        statusMonitor.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
    }

    // 简化：打开车辆入场登记（同理，基础窗口占位）
    private void openVehicleEntryRegistration() {
        VehicleEntryRegistration entryRegistration = new VehicleEntryRegistration();
        entryRegistration.setLocationRelativeTo(this);
        entryRegistration.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
    }

    // 打开之前修改好的「车辆出场缴费窗口」（和已有代码联动）
    private void openVehiclePaymentSystem() {
        VehiclePaymentSystem paymentSystem = new VehiclePaymentSystem();
        paymentSystem.setLocationRelativeTo(this);
        paymentSystem.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
    }

    // 模仿日志main方法：直接创建对象启动，去掉复杂语法
    public static void main(String[] args) {
        // 去掉日志未教的UIManager、SwingUtilities，直接启动
        new ParkingManagementMainWindow();
    }
}