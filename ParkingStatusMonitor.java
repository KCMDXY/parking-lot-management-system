package frame;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
/*这里是为了表示实际只用了给JTable设置表格数据（如从数据库查询到的结果，用DefaultTableModel封装 “列名 + 行数据”，再绑定到JTable）；
动态修改表格内容（如添加行、删除行、更新单元格数据）。*/

/**
 * 停车位状态监控窗口类
 * 用于展示和监控停车场内所有停车位的状态信息
 */
public class ParkingStatusMonitor extends JFrame {
    // 数据库连接信息常量
    private static final String DB_URL = "jdbc:mysql://localhost:3306/parking_system?useUnicode=true&characterEncoding=utf8&serverTimezone=GMT%2B8";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";

    // 数据库连接对象，用于连接数据库
    private Connection conn;
    // 显示停车位状态的表格
    private JTable statusTable;
    // 显示车位统计摘要的标签
    private JLabel summaryLabel;

    /**
     * 构造方法：初始化窗口和数据
     */
    public ParkingStatusMonitor() {
        // 初始化数据库连接
        initializeDatabase();

        // 设置窗口基本属性
        setTitle("停车位状态监控");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);  // 关闭时释放当前窗口资源
        setSize(800, 600);
        setLocationRelativeTo(null);  // 窗口居中显示

        // 创建主面板，使用边界布局，组件间间距为10
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));  // 面板内边距

        // 创建标题标签
        JLabel titleLabel = new JLabel("停车位状态监控", JLabel.CENTER);
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 20));  // 字体设置
        titleLabel.setForeground(new Color(255, 255, 255));  // 字体颜色
        mainPanel.add(titleLabel, BorderLayout.NORTH);  // 添加到主面板北部

        // 创建摘要信息标签（显示总车位、空闲等统计信息）
        summaryLabel = new JLabel("正在加载数据...", JLabel.CENTER);
        mainPanel.add(summaryLabel, BorderLayout.NORTH);  // 添加到主面板北部

        // 创建状态表格
        statusTable = new JTable();
        // 表格添加滚动面板（数据过多时可滚动）：JScrollPane（）函数
        mainPanel.add(new JScrollPane(statusTable), BorderLayout.CENTER);  // 添加到主面板中央

        // 创建按钮面板，使用流式布局（从左到右、从上到下依次排列）：FlowLayout
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        // 刷新按钮
        JButton refreshButton = new JButton("刷新");
        refreshButton.addActionListener(e -> refreshData());  // 点击时刷新数据
        buttonPanel.add(refreshButton);//流式布局依次排列refreshButton按钮

        // 查看详情按钮
        JButton detailsButton = new JButton("查看详情");
        detailsButton.addActionListener(e -> showDetails());  // 点击时显示选中车位详情
        buttonPanel.add(detailsButton);

        mainPanel.add(buttonPanel, BorderLayout.SOUTH);  // 按钮面板添加到主面板南部

        // 将主面板添加到窗口
        add(mainPanel);

        // 初始加载数据
        refreshData();

        // 显示窗口
        setVisible(true);
    }

    /**
     * 初始化数据库连接
     * 加载数据库驱动并建立连接
     */
    private void initializeDatabase() {
        try {
            // 加载MySQL JDBC驱动
            Class.forName("com.mysql.cj.jdbc.Driver");
            // 建立数据库连接
            conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (ClassNotFoundException | SQLException e) {
            // 连接失败时显示错误信息
            JOptionPane.showMessageDialog(this, "数据库连接失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 刷新表格数据
     * 从数据库查询最新的停车位状态并更新表格
     */
    private void refreshData() {
        try {
            // SQL查询：联合查询停车位和所属区域信息
            String sql = "SELECT pz.zone_name, ps.space_number, ps.space_type, ps.status, " +
                    "ps.current_vehicle_plate, ps.last_status_change " +
                    "FROM parking_spaces ps " +
                    "JOIN parking_zones pz ON ps.zone_id = pz.zone_id " +
                    "ORDER BY pz.zone_name, ps.space_number";  // 按区域和车位号排序

            // 通过 conn 创建 stmt → 调用 stmt.executeQuery(sql) 执行查询 → 把查询结果存入 rs。
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql);

            // 创建表格模型（用于存储表格数据）：窗口组件
            DefaultTableModel model = new DefaultTableModel();
            // 添加表格列名
            model.addColumn("区域");
            model.addColumn("车位号");
            model.addColumn("类型");
            model.addColumn("状态");
            model.addColumn("车牌号");
            model.addColumn("状态变更时间");

            // 遍历查询结果，添加到表格模型
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getString("zone_name"),         // 区域名称
                        rs.getString("space_number"),      // 车位号
                        rs.getString("space_type"),        // 车位类型
                        rs.getString("status"),            // 状态（空闲/占用等）
                        rs.getString("current_vehicle_plate"),  // 当前车辆牌照
                        rs.getTimestamp("last_status_change")   // 状态变更时间
                });
            }

            // 将数据模型设置到表格，更新显示
            statusTable.setModel(model);

            // 更新摘要统计信息
            updateSummary();

            // 关闭结果集和语句对象
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            // 加载失败时显示错误信息
            JOptionPane.showMessageDialog(this, "加载数据失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 更新摘要信息
     * 统计总车位、空闲、占用、维修状态的车位数量并显示
     */
    private void updateSummary() {
        try {
            // SQL查询：统计各类状态的车位数量
            String sql = "SELECT " +
                    "COUNT(*) as total, " +  // 总车位
                    "SUM(CASE WHEN status = '空闲' THEN 1 ELSE 0 END) as free, " +  // 空闲车位
                    "SUM(CASE WHEN status = '占用' THEN 1 ELSE 0 END) as occupied, " +  // 占用车位
                    "SUM(CASE WHEN status = '维修' THEN 1 ELSE 0 END) as maintenance " +  // 维修中车位
                    "FROM parking_spaces";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql);//使用预编译 SQL（PreparedStatement）可以防止 SQL 注入，更安全

            if (rs.next()) {
                // 从结果集中获取统计数据
                int total = rs.getInt("total");
                int free = rs.getInt("free");
                int occupied = rs.getInt("occupied");
                int maintenance = rs.getInt("maintenance");

                // 格式化摘要信息并显示
                String summary = String.format("总车位: %d, 空闲: %d, 占用: %d,  维修: %d",
                        total, free, occupied, maintenance);
                summaryLabel.setText(summary);
            }

            // 关闭资源
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            summaryLabel.setText("统计信息加载失败");
            e.printStackTrace();
        }
    }

    /**
     * 显示选中停车位的详细信息
     * 当用户选择表格中的一行并点击"查看详情"按钮时调用
     */
    private void showDetails() {
        // 获取选中的行索引（-1表示未选中任何行）
        int selectedRow = statusTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "请先选择一个停车位", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 从选中行获取区域名称和车位号（表格中的第0列和第1列）
        String zoneName = (String) statusTable.getValueAt(selectedRow, 0);
        String spaceNumber = (String) statusTable.getValueAt(selectedRow, 1);

        // 查询并显示详细信息
        try {
            // SQL查询：根据区域和车位号查询详细信息
            String sql = "SELECT ps.*, pz.zone_name " +
                    "FROM parking_spaces ps " +
                    "JOIN parking_zones pz ON ps.zone_id = pz.zone_id " +
                    "WHERE pz.zone_name = ? AND ps.space_number = ?";

            // 使用预编译语句防止SQL注入
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, zoneName);
            pstmt.setString(2, spaceNumber);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                // 格式化详细信息
                String details = String.format(
                        "停车位详细信息:\n\n" +
                                "区域: %s\n" +
                                "车位号: %s\n" +
                                "类型: %s\n" +
                                "状态: %s\n" +
                                "当前车辆: %s\n" +
                                "状态变更时间: %s",
                        rs.getString("zone_name"),
                        rs.getString("space_number"),
                        rs.getString("space_type"),
                        rs.getString("status"),
                        // 处理空值：如果没有车辆则显示"无"
                        rs.getString("current_vehicle_plate") != null ? rs.getString("current_vehicle_plate") : "无",
                        rs.getTimestamp("last_status_change")
                );

                // 显示详情对话框
                JOptionPane.showMessageDialog(this, details, "停车位详情", JOptionPane.INFORMATION_MESSAGE);
            }

            // 关闭资源
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "获取详情失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 主方法：程序入口
     */
    public static void main(String[] args) {
        try {
            // 设置界面风格为系统默认风格
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 在事件调度线程中创建并显示窗口（Swing线程安全要求）
        SwingUtilities.invokeLater(() -> new ParkingStatusMonitor());
    }
}