package frame;
import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class VehiclePaymentSystem extends JFrame {
    // 数据库连接信息
    private static final String DB_URL = "jdbc:mysql://localhost:3306/parking_system";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";
    private Connection conn;

    // 界面组件
    private JTextField plateNumberField;//车牌
    private JLabel infoLabel;//信息标签
    private JLabel amountLabel;//金额标签
    private JButton queryButton;//查询按钮
    private JButton payButton;//支付按钮
    private JLabel titleLabel; // 标题标签

    // 当前停车记录信息
    private int currentEntryId = -1;
    private int currentSpaceId = -1;
    private double parkingFee = 0.0;

    public VehiclePaymentSystem() {
        initializeDatabase();
        setTitle("车辆出场缴费系统");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 300);
        setLocationRelativeTo(null);
        getContentPane().setLayout(null);
        getContentPane().setBackground(Color.WHITE);

        initComponents();
        setVisible(true);
    }

    private void initComponents() {
        titleLabel = new JLabel("车辆出场缴费");
        titleLabel.setBounds(0, 20, 400, 30);
        titleLabel.setHorizontalAlignment(JLabel.CENTER);
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 20));
        titleLabel.setForeground(new Color(0, 78, 152));
        getContentPane().add(titleLabel);

        JLabel plateLabel = new JLabel("车牌号码:");
        plateLabel.setBounds(30, 70, 80, 25);
        getContentPane().add(plateLabel);

        plateNumberField = new JTextField();
        plateNumberField.setBounds(110, 70, 150, 25);
        getContentPane().add(plateNumberField);

        // 使用Lambda表达式替换匿名内部类
        queryButton = new JButton("查询");
        queryButton.setBounds(270, 70, 80, 25);
        queryButton.addActionListener(e -> queryVehicle());
        getContentPane().add(queryButton);

        infoLabel = new JLabel("请输入车牌号码并点击查询");
        infoLabel.setBounds(30, 110, 340, 25);
        getContentPane().add(infoLabel);

        JLabel amountTextLabel = new JLabel("应缴金额:");
        amountTextLabel.setBounds(30, 150, 80, 25);
        getContentPane().add(amountTextLabel);

        amountLabel = new JLabel("¥0.00");
        amountLabel.setBounds(110, 150, 150, 25);
        amountLabel.setForeground(Color.RED);
        amountLabel.setFont(new Font("微软雅黑", Font.BOLD, 16));
        getContentPane().add(amountLabel);

        // 使用Lambda表达式替换匿名内部类
        payButton = new JButton("确认支付");
        payButton.setBounds(150, 200, 100, 30);
        payButton.setEnabled(false);
        payButton.addActionListener(e -> processPayment());
        getContentPane().add(payButton);
    }

    private void initializeDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            System.out.println("数据库连接成功");
        } catch (ClassNotFoundException | SQLException e) {
            JOptionPane.showMessageDialog(this, "数据库连接失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            // 替换printStackTrace为日志输出
            System.err.println("数据库连接错误: " + e.getMessage());
        }
    }

    private void queryVehicle() {
        String plateNumber = plateNumberField.getText().trim();
        if (plateNumber.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入车牌号码", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // 修改表名和字段名以匹配数据库结构，移除payment_status字段检查
            String sql = "SELECT entry_id, entry_time, vehicle_type, space_id, " +
                    "TIMESTAMPDIFF(MINUTE, entry_time, NOW()) as duration_minutes " +
                    "FROM vehicle_entries " +
                    "WHERE plate_number = ? AND entry_id NOT IN " +
                    "(SELECT record_id FROM payment_records) " +
                    "ORDER BY entry_time DESC LIMIT 1";

            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, plateNumber);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                currentEntryId = rs.getInt("entry_id");
                currentSpaceId = rs.getInt("space_id");
                Timestamp entryTime = rs.getTimestamp("entry_time");
                int durationMinutes = rs.getInt("duration_minutes");
                String vehicleType = rs.getString("vehicle_type");

                parkingFee = calculateParkingFee(vehicleType, durationMinutes);

                infoLabel.setText(String.format("入场时间: %s, 停车时长: %d分钟",
                        new SimpleDateFormat("yyyy-MM-dd HH:mm").format(entryTime), durationMinutes));
                amountLabel.setText(String.format("¥%.2f", parkingFee));
                payButton.setEnabled(true);
            } else {
                infoLabel.setText("未找到该车辆的停车记录或已支付");
                amountLabel.setText("¥0.00");
                payButton.setEnabled(false);
                currentEntryId = -1;
                currentSpaceId = -1;
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "查询失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            System.err.println("查询错误: " + e.getMessage());
        }
    }

    private double calculateParkingFee(String vehicleType, int durationMinutes) {
        double fee = 0.0;
        try {
            String sql = "SELECT base_fee, hourly_rate FROM fee_settings " +
                    "WHERE vehicle_type = ? AND is_active = TRUE " +
                    "ORDER BY effective_date DESC LIMIT 1";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, vehicleType);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                double baseFee = rs.getDouble("base_fee");
                double hourlyRate = rs.getDouble("hourly_rate");

                if (durationMinutes <= 30) {
                    fee = 0;
                } else {
                    int hours = (int) Math.ceil((durationMinutes - 30) / 60.0);
                    fee = baseFee + (hours * hourlyRate);
                }
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "计算费用失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            System.err.println("费用计算错误: " + e.getMessage());
        }
        return fee;
    }

    private void processPayment() {
        if (currentEntryId == -1) {
            JOptionPane.showMessageDialog(this, "请先查询车辆信息", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // 修改支付记录表插入语句，移除不存在的payment_status字段
            String insertPaymentSql = "INSERT INTO payment_records (record_id, payment_method, " +
                    "payment_amount, payment_time) VALUES (?, '现金', ?, NOW())";
            PreparedStatement insertStmt = conn.prepareStatement(insertPaymentSql);
            insertStmt.setInt(1, currentEntryId);
            insertStmt.setDouble(2, parkingFee);
            insertStmt.executeUpdate();
            insertStmt.close();

            if (currentSpaceId != -1) {
                String updateSpaceSql = "UPDATE parking_spaces SET status = '空闲', current_vehicle_plate = NULL WHERE space_id = ?";
                PreparedStatement updateStmt = conn.prepareStatement(updateSpaceSql);
                updateStmt.setInt(1, currentSpaceId);
                updateStmt.executeUpdate();
                updateStmt.close();
            }

            JOptionPane.showMessageDialog(this,
                    String.format("支付成功!%n车牌号码: %s%n支付金额: ¥%.2f%n支付时间: %s",
                            plateNumberField.getText(), parkingFee,
                            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date())),
                    "支付成功", JOptionPane.INFORMATION_MESSAGE);

            plateNumberField.setText("");
            infoLabel.setText("请输入车牌号码并点击查询");
            amountLabel.setText("¥0.00");
            payButton.setEnabled(false);
            currentEntryId = -1;
            currentSpaceId = -1;
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "支付处理失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            System.err.println("支付处理错误: " + e.getMessage());
        }
    }


    public static void main(String[] args) {
        new VehiclePaymentSystem();
    }
}