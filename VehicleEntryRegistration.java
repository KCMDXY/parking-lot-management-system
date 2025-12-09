package frame;
import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class VehicleEntryRegistration extends JFrame {
    // 数据库连接信息（使用统一的parking_system数据库）
    private static final String DB_URL = "jdbc:mysql://localhost:3306/parking_system";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";

    private Connection conn;

    // 界面组件
    private JTextField plateNumberField;
    private JComboBox<String> vehicleTypeCombo;
    private JComboBox<String> parkingZoneCombo;
    private JComboBox<String> parkingSpaceCombo;
    private JLabel statusLabel;
    private JButton registerButton;
    private JButton clearButton;

    public VehicleEntryRegistration() {
        // 初始化数据库连接
        initializeDatabase();

        setTitle("车辆入场登记");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(450, 350);
        setLocationRelativeTo(null);
        setResizable(false);

        // 创建主面板
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // 标题
        JLabel titleLabel = new JLabel("车辆入场登记", JLabel.CENTER);
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 20));
        titleLabel.setForeground(new Color(0, 78, 152));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // 表单面板
        JPanel formPanel = createFormPanel();
        mainPanel.add(formPanel, BorderLayout.CENTER);

        // 按钮面板
        JPanel buttonPanel = createButtonPanel();
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // 加载停车区域
        loadParkingZones();

        setVisible(true);
    }

    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createTitledBorder("入场登记信息"));

        // 车牌号码
        formPanel.add(new JLabel("车牌号码:"));
        plateNumberField = new JTextField();
        formPanel.add(plateNumberField);

        // 车辆类型
        formPanel.add(new JLabel("车辆类型:"));
        vehicleTypeCombo = new JComboBox<>(new String[]{"小型车", "中型车", "大型车"});
        vehicleTypeCombo.addActionListener(e -> updateAvailableSpaces());
        formPanel.add(vehicleTypeCombo);

        // 停车区域
        formPanel.add(new JLabel("停车区域:"));
        parkingZoneCombo = new JComboBox<>();
        parkingZoneCombo.addActionListener(e -> updateAvailableSpaces());
        formPanel.add(parkingZoneCombo);

        // 停车位选择
        formPanel.add(new JLabel("分配停车位:"));
        parkingSpaceCombo = new JComboBox<>();
        formPanel.add(parkingSpaceCombo);

        return formPanel;
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));

        // 状态标签
        statusLabel = new JLabel("请填写车辆信息");
        buttonPanel.add(statusLabel);

        // 登记按钮
        registerButton = new JButton("登记入场");
        registerButton.addActionListener(e -> registerEntry());
        buttonPanel.add(registerButton);

        // 清空按钮
        clearButton = new JButton("清空");
        clearButton.addActionListener(e -> clearForm());
        buttonPanel.add(clearButton);

        return buttonPanel;
    }

    private void initializeDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            System.out.println("数据库连接成功");
        } catch (ClassNotFoundException | SQLException e) {
            JOptionPane.showMessageDialog(this, "数据库连接失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private void loadParkingZones() {
        try {
            String sql = "SELECT zone_name FROM parking_zones";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql);

            // 清空现有选项
            parkingZoneCombo.removeAllItems();

            // 添加停车区域
            while (rs.next()) {
                parkingZoneCombo.addItem(rs.getString("zone_name"));
            }

            // 默认选择第一个区域
            if (parkingZoneCombo.getItemCount() > 0) {
                updateAvailableSpaces();
            }

            rs.close();
            stmt.close();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "加载停车区域失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private void updateAvailableSpaces() {
        String selectedZone = (String) parkingZoneCombo.getSelectedItem();
        String selectedType = (String) vehicleTypeCombo.getSelectedItem();

        if (selectedZone == null) return;

        try {
            // 获取可用停车位
            String sql = "SELECT space_number FROM parking_spaces ps " +
                    "JOIN parking_zones pz ON ps.zone_id = pz.zone_id " +
                    "WHERE pz.zone_name = ? AND ps.space_type = ? AND ps.status = '空闲'";

            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, selectedZone);
            pstmt.setString(2, selectedType);
            ResultSet rs = pstmt.executeQuery();

            // 清空现有选项
            parkingSpaceCombo.removeAllItems();

            // 添加可用停车位
            while (rs.next()) {
                parkingSpaceCombo.addItem(rs.getString("space_number"));
            }

            // 如果没有可用停车位，显示提示
            if (parkingSpaceCombo.getItemCount() == 0) {
                parkingSpaceCombo.addItem("无可用停车位");
                registerButton.setEnabled(false);
                statusLabel.setText("当前无可用停车位");
            } else {
                registerButton.setEnabled(true);
                statusLabel.setText("请填写车辆信息");
            }

            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "加载停车位失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private void registerEntry() {
        String plateNumber = plateNumberField.getText().trim();
        String vehicleType = (String) vehicleTypeCombo.getSelectedItem();
        String parkingZone = (String) parkingZoneCombo.getSelectedItem();
        String parkingSpace = (String) parkingSpaceCombo.getSelectedItem();

        // 验证输入
        if (plateNumber.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入车牌号码", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (parkingSpace.equals("无可用停车位")) {
            JOptionPane.showMessageDialog(this, "当前无可用停车位", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // 开始事务
            conn.setAutoCommit(false);

            // 1. 获取区域ID和停车位ID
            int[] ids = getZoneAndSpaceId(parkingZone, parkingSpace);
            int zoneId = ids[0];
            int spaceId = ids[1];

            // 2. 创建入场记录
            createEntryRecord(plateNumber, vehicleType, zoneId, spaceId);

            // 3. 更新停车位状态
            updateParkingSpaceStatus(spaceId, "占用");

            // 4. 更新区域可用车位计数
            updateZoneAvailableSpaces(zoneId, -1);

            // 提交事务
            conn.commit();
            conn.setAutoCommit(true);

            // 显示成功消息
            String message = String.format("车辆入场登记成功!\n\n" +
                            "车牌号码: %s\n" +
                            "停车区域: %s\n" +
                            "停车位: %s\n" +
                            "入场时间: %s",
                    plateNumber, parkingZone, parkingSpace,
                    new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));

            JOptionPane.showMessageDialog(this, message, "登记成功", JOptionPane.INFORMATION_MESSAGE);

            // 清空表单
            clearForm();

            // 重新加载可用停车位
            updateAvailableSpaces();

        } catch (SQLException e) {
            try {
                conn.rollback();
                conn.setAutoCommit(true);
            } catch (SQLException ex) {
                ex.printStackTrace();
            }

            JOptionPane.showMessageDialog(this, "登记失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private int[] getZoneAndSpaceId(String zoneName, String spaceNumber) throws SQLException {
        String sql = "SELECT pz.zone_id, ps.space_id " +
                "FROM parking_spaces ps " +
                "JOIN parking_zones pz ON ps.zone_id = pz.zone_id " +
                "WHERE pz.zone_name = ? AND ps.space_number = ?";

        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, zoneName);
        pstmt.setString(2, spaceNumber);
        ResultSet rs = pstmt.executeQuery();

        if (rs.next()) {
            int[] ids = {rs.getInt("zone_id"), rs.getInt("space_id")};
            rs.close();
            pstmt.close();
            return ids;
        }

        rs.close();
        pstmt.close();
        throw new SQLException("找不到指定的区域或停车位");
    }

    private void createEntryRecord(String plateNumber, String vehicleType, int zoneId, int spaceId) throws SQLException {
        String sql = "INSERT INTO vehicle_entries (plate_number, vehicle_type, zone_id, space_id, entry_time) " +
                "VALUES (?, ?, ?, ?, NOW())";

        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, plateNumber);
        pstmt.setString(2, vehicleType);
        pstmt.setInt(3, zoneId);
        pstmt.setInt(4, spaceId);

        pstmt.executeUpdate();
        pstmt.close();
    }

    private void updateParkingSpaceStatus(int spaceId, String status) throws SQLException {
        String sql = "UPDATE parking_spaces SET status = ? WHERE space_id = ?";
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, status);
        pstmt.setInt(2, spaceId);
        pstmt.executeUpdate();
        pstmt.close();
    }

    private void updateZoneAvailableSpaces(int zoneId, int change) throws SQLException {
        String sql = "UPDATE parking_zones SET available_spaces = available_spaces + ? WHERE zone_id = ?";
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, change);
        pstmt.setInt(2, zoneId);
        pstmt.executeUpdate();
        pstmt.close();
    }

    private void clearForm() {
        plateNumberField.setText("");
        vehicleTypeCombo.setSelectedIndex(0);
        statusLabel.setText("请填写车辆信息");
    }

    public static void main(String[] args) {
        // 设置UI风格为系统默认
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 启动应用
        SwingUtilities.invokeLater(() -> new VehicleEntryRegistration());
    }
}

