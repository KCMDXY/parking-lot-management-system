package frame;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 车位状态管理窗口
 * 管理员用于管理停车位状态、设置停车价格、记录维修信息的核心功能界面
 */
public class ParkingSpaceStatusManager extends JFrame {
    // 数据库连接信息
    private static final String DB_URL = "jdbc:mysql://localhost:3306/parking_system?useUnicode=true&characterEncoding=utf8&serverTimezone=GMT%2B8";
    private static final String DB_USER = "root";       // 数据库用户名
    private static final String DB_PASSWORD = "123456"; // 数据库密码

    // 数据库连接对象
    private Connection conn;
    // 车位列表组件（显示所有车位）
    private JList<String> spaceList;
    // 车位列表数据模型（用于动态更新列表内容）
    private DefaultListModel<String> listModel;
    // 状态下拉框（用于选择车位目标状态）
    private JComboBox<String> statusCombo;
    // 备注输入框（用于填写状态变更说明）
    private JTextField remarkField;
    // 操作者输入框（显示当前登录管理员，不可修改）
    private JTextField operatorField;
    // 当前登录的操作员名称
    private String currentOperator;

    // 价格管理相关组件
    private JDialog priceDialog;          // 价格管理对话框
    private JTable priceTable;            // 价格表格（显示各类车辆价格）
    private DefaultTableModel priceModel; // 价格表格数据模型
    private JTextField baseFeeField;      // 基础费用输入框
    private JTextField hourlyRateField;   // 每小时费率输入框
    private JComboBox<String> vehicleTypeCombo; // 车辆类型下拉框

    // 维修记录相关组件
    private JDialog maintenanceDialog;       // 维修记录对话框
    private JTable maintenanceTable;         // 维修记录表格
    private DefaultTableModel maintenanceModel; // 维修记录表格模型
    private JComboBox<String> maintenanceTypeCombo; // 维修类型下拉框
    private JTextField startTimeField;       // 维修开始时间输入框
    private JTextField expectedEndTimeField; // 预计结束时间输入框
    private JTextField actualEndTimeField;   // 实际结束时间输入框
    private JTextField maintenanceStaffField;// 维修人员输入框
    private JTextArea descriptionArea;       // 维修描述文本域
    private JComboBox<String> maintenanceStatusCombo; // 维修状态下拉框
    private int currentSpaceId;  // 当前选中的车位ID（用于关联维修记录）

    /**
     * 构造方法：创建车位状态管理窗口
     * @param operator 当前登录的管理员名称
     */
    public ParkingSpaceStatusManager(String operator) {
        this.currentOperator = operator; // 保存当前操作员
        initializeDatabase(); // 初始化数据库连接
        initUI(); // 初始化界面
    }

    /**
     * 无参构造方法（仅用于测试）
     * 测试时默认使用"admin"作为操作员
     * 这个可以省略，主要是为了测试的时候看看功能是否正确
     */
    public ParkingSpaceStatusManager() {
        this("admin");
    }

    /**
     * 初始化界面组件
     * 创建窗口布局、添加各种按钮和输入框
     */
    private void initUI() {
        setTitle("车位状态管理"); // 设置窗口标题
        setSize(900, 600); // 设置窗口大小
        setLocationRelativeTo(null); // 窗口居中显示
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); // 关闭窗口时仅销毁当前窗口
        setLayout(new BorderLayout()); // 使用边界布局

        // 顶部面板：包含标题和功能按钮
        JPanel topPanel = new JPanel(new BorderLayout());

        // 标题面板
        JPanel titlePanel = new JPanel();
        JLabel titleLabel = new JLabel("车位状态管理");
        titleLabel.setFont(new Font("宋体", Font.BOLD, 20)); // 设置标题字体
        titlePanel.add(titleLabel);
        topPanel.add(titlePanel, BorderLayout.WEST); // 添加到顶部面板左侧

        // 功能按钮面板（右侧）；创建流式布局管理器，并指定组件对齐方式为右对齐
        JPanel functionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        // 价格管理按钮
        JButton priceManageBtn = new JButton("价格管理");
        priceManageBtn.addActionListener(e -> openPriceManagementDialog()); // 点击打开价格管理窗口
        functionPanel.add(priceManageBtn);

        // 维修记录按钮
        JButton maintenanceBtn = new JButton("维修记录");
        maintenanceBtn.addActionListener(e -> {
            // 获取选中的车位
            String selected = spaceList.getSelectedValue();//getSelectedValue（）是JList库中选中一行数据返回本行第一个数据的函数
            if (selected == null) {
                // 未选择车位时提示
                JOptionPane.showMessageDialog(this, "请先选择车位！", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            // 从选中的文本中提取车位ID（格式：ID:1 - A区-001 (当前状态: 空闲)）
            currentSpaceId = Integer.parseInt(selected.substring(3, selected.indexOf(" - ")));
            openMaintenanceDialog(); // 打开维修记录窗口
        });
        functionPanel.add(maintenanceBtn);

        topPanel.add(functionPanel, BorderLayout.EAST); // 添加到顶部面板右侧
        add(topPanel, BorderLayout.NORTH); // 顶部面板添加到窗口北部

        // 车位列表面板（中间区域）
        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.setBorder(BorderFactory.createTitledBorder("停车位列表")); // 添加标题边框
        listModel = new DefaultListModel<>(); // 初始化列表数据模型
        spaceList = new JList<>(listModel); // 创建列表组件并绑定模型
        spaceList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // 设置只能选择一项，single唯一
        JScrollPane scrollPane = new JScrollPane(spaceList); // 添加滚动条
        listPanel.add(scrollPane, BorderLayout.CENTER);
        add(listPanel, BorderLayout.CENTER); // 添加到窗口中部

        // 操作面板（底部区域：用于修改车位状态）
        JPanel operationPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        operationPanel.setBorder(BorderFactory.createTitledBorder("状态修改")); // 添加标题边框
        operationPanel.setPreferredSize(new Dimension(0, 200)); // 设置高度为200像素

        // 操作者信息（不可编辑）
        operationPanel.add(new JLabel("操作者："));
        operatorField = new JTextField(currentOperator);
        operatorField.setEditable(false); // 禁止手动修改
        operationPanel.add(operatorField);

        // 目标状态选择
        operationPanel.add(new JLabel("目标状态："));
        statusCombo = new JComboBox<>(new String[]{"空闲", "占用", "维修"}); // 状态选项
        operationPanel.add(statusCombo);

        // 备注信息
        operationPanel.add(new JLabel("备注："));
        remarkField = new JTextField(); // 用于输入状态变更原因等
        operationPanel.add(remarkField);

        // 刷新按钮
        JButton refreshBtn = new JButton("刷新列表");
        refreshBtn.addActionListener(e -> loadParkingSpaces()); // 点击刷新车位列表
        operationPanel.add(refreshBtn);

        // 保存按钮
        JButton saveBtn = new JButton("保存修改");
        saveBtn.addActionListener(e -> saveStatusChange()); // 点击保存状态修改
        operationPanel.add(saveBtn);

        add(operationPanel, BorderLayout.SOUTH); // 添加到窗口南部

        // 双击列表项自动加载车位当前信息，是在目标状态的文本框显示选中的车位的信息
        spaceList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent evt) {
                if (evt.getClickCount() == 2) { // 双击事件
                    loadSelectedSpaceInfo(); // 加载选中车位的信息
                }
            }
        });

        // 初始加载车位数据
        loadParkingSpaces();
    }

    /**
     * 初始化数据库连接
     * 加载驱动并建立连接，失败则提示
     */
    private void initializeDatabase() {
        try {
            // 加载MySQL驱动
            Class.forName("com.mysql.cj.jdbc.Driver");
            // 建立连接
            conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (ClassNotFoundException | SQLException e) {
            JOptionPane.showMessageDialog(this, "数据库连接失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 加载所有停车位信息到列表
     * 从数据库查询车位数据并显示在列表中
     */
    private void loadParkingSpaces() {
        if (conn == null) {
            JOptionPane.showMessageDialog(this, "数据库连接未初始化", "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }

        listModel.clear(); // 清空列表
        // SQL查询：关联车位表和区域表，查询车位ID、编号、状态、所属区域
        String sql = "SELECT ps.space_id, ps.space_number, ps.status, pz.zone_name " +
                "FROM parking_spaces ps " +
                "JOIN parking_zones pz ON ps.zone_id = pz.zone_id " +
                "ORDER BY ps.zone_id, ps.space_id"; // 按区域和ID排序

        try (
                PreparedStatement pstmt = conn.prepareStatement(sql);
                ResultSet rs = pstmt.executeQuery() // 执行查询
        ) {
            // 遍历查询结果
            while (rs.next()) {
                int id = rs.getInt("space_id"); // 车位ID
                String spaceNumber = rs.getString("space_number"); // 车位编号
                String zoneName = rs.getString("zone_name"); // 区域名称
                String status = rs.getString("status"); // 车位状态
                // 将车位信息添加到列表（格式：ID:1 - A区-001 (当前状态: 空闲)）
                listModel.addElement(String.format("ID:%d - %s-%s (当前状态: %s)",
                        id, zoneName, spaceNumber, status));
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "加载车位数据失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 加载选中车位的当前信息
     * 双击车位列表项时，自动将当前状态显示在下拉框中
     */
    private void loadSelectedSpaceInfo() {
        String selected = spaceList.getSelectedValue();
        if (selected == null) return; // 未选中项则返回

        try {
            //从选中的文本中提取车位ID：substring(3, selected.indexOf(" - "))从字符串的第三位开始截取一直到“-”结束就是车位的ID，在我们的数据库中
            int spaceId = Integer.parseInt(selected.substring(3, selected.indexOf(" - ")));

            // 查询该车位的当前状态
            String sql = "SELECT status FROM parking_spaces WHERE space_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, spaceId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        // 将查询到的状态设置为下拉框的选中项
                        statusCombo.setSelectedItem(rs.getString("status"));
                    }
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "加载车位信息失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 保存车位状态修改并记录历史
     * 1. 更新车位表中的状态
     * 2. 在状态历史表中添加一条记录
     */
    private void saveStatusChange() {
        String selected = spaceList.getSelectedValue();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "请先选择要修改的车位！", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // 提取车位ID
            int spaceId = Integer.parseInt(selected.substring(3, selected.indexOf(" - ")));
            String newStatus = (String) statusCombo.getSelectedItem(); // 目标状态
            String remark = remarkField.getText().trim(); // 备注信息
            String operator = operatorField.getText().trim(); // 操作者

            // 开启数据库事务（确保更新和记录历史要么同时成功，要么同时失败）
            conn.setAutoCommit(false);

            // 1. 更新车位表状态
            String updateSql = "UPDATE parking_spaces SET status = ?, last_status_change = NOW() WHERE space_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                pstmt.setString(1, newStatus);
                pstmt.setInt(2, spaceId);
                pstmt.executeUpdate();//SQL库里的更新函数
            }

            // 2. 记录状态变更到历史表
            String historySql = "INSERT INTO space_status_history " +
                    "(space_id, old_status, new_status, change_time, changed_by, notes) " +
                    "VALUES (?, ?, ?, NOW(), ?, ?)";

            // 查询修改前的旧状态
            String oldStatus = getCurrentStatus(spaceId);

            try (PreparedStatement pstmt = conn.prepareStatement(historySql)) {
                pstmt.setInt(1, spaceId);
                pstmt.setString(2, oldStatus);
                pstmt.setString(3, newStatus);
                pstmt.setString(4, operator);
                pstmt.setString(5, remark);
                pstmt.executeUpdate();
            }

            // 提交事务（所有操作成功后确认）
            conn.commit();

            JOptionPane.showMessageDialog(this, "状态修改成功！", "提示", JOptionPane.INFORMATION_MESSAGE);

            // 刷新列表和表单
            loadParkingSpaces(); // 刷新车位列表显示新状态
            remarkField.setText(""); // 清空备注框

        } catch (SQLException e) {
            // 发生错误时回滚事务（取消所有操作）
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "修改失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 获取车位当前状态（用于记录历史）
     * @param spaceId 车位ID
     * @return 车位当前状态
     */
    private String getCurrentStatus(int spaceId) throws SQLException {
        String sql = "SELECT status FROM parking_spaces WHERE space_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, spaceId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("status");
                }
                return "未知"; // 未查询到时返回"未知"
            }
        }
    }

    /**
     * 打开价格管理对话框
     * 如果对话框未创建则先初始化，然后加载数据并显示
     */
    private void openPriceManagementDialog() {
        if (priceDialog == null) {
            initializePriceDialog(); // 初始化价格对话框
        }
        loadPriceData(); // 加载价格数据
        priceDialog.setVisible(true); // 显示对话框
    }

    /**
     * 初始化价格管理对话框
     * 创建价格表格、输入框和按钮
     */
    private void initializePriceDialog() {
        priceDialog = new JDialog(this, "停车价格管理", true); // 创建模态对话框
        priceDialog.setSize(600, 400); // 设置大小
        priceDialog.setLocationRelativeTo(this); // 相对于当前窗口居中
        priceDialog.setLayout(new BorderLayout()); // 使用边界布局

        // 价格表格模型（设置表格不可编辑）
        priceModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // 表格内容不可编辑
            }
        };
        // 添加表格列
        priceModel.addColumn("车辆类型");
        priceModel.addColumn("基础费用");
        priceModel.addColumn("每小时费率");
        priceModel.addColumn("是否生效");
        priceModel.addColumn("生效日期");

        // 创建表格并绑定模型
        priceTable = new JTable(priceModel);
        JScrollPane scrollPane = new JScrollPane(priceTable); // 添加滚动条
        priceDialog.add(scrollPane, BorderLayout.CENTER); // 添加到对话框中部

        // 价格设置表单面板（北部）
        JPanel formPanel = new JPanel(new GridLayout(1, 3, 10, 10));
        formPanel.setBorder(BorderFactory.createTitledBorder("价格设置"));

        // 车辆类型选择
        formPanel.add(new JLabel("车辆类型:"));
        vehicleTypeCombo = new JComboBox<>(new String[]{"小型车", "中型车", "大型车"});
        formPanel.add(vehicleTypeCombo);

        // 基础费用输入
        formPanel.add(new JLabel("基础费用:"));
        baseFeeField = new JTextField();
        formPanel.add(baseFeeField);

        // 每小时费率输入
        formPanel.add(new JLabel("每小时费率:"));
        hourlyRateField = new JTextField();
        formPanel.add(hourlyRateField);

        priceDialog.add(formPanel, BorderLayout.NORTH); // 添加到对话框北部

        // 按钮面板（南部）
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        // 保存价格按钮
        JButton savePriceBtn = new JButton("保存价格");
        savePriceBtn.addActionListener(e -> savePriceSetting());
        buttonPanel.add(savePriceBtn);

        // 刷新按钮
        JButton refreshPriceBtn = new JButton("刷新");
        refreshPriceBtn.addActionListener(e -> loadPriceData());
        buttonPanel.add(refreshPriceBtn);

        priceDialog.add(buttonPanel, BorderLayout.SOUTH); // 添加到对话框南部
    }

    /**
     * 加载价格数据到表格
     * 从数据库查询所有车辆类型的价格设置
     */
    private void loadPriceData() {
        if (conn == null) return;

        priceModel.setRowCount(0); // 清空表格

        // SQL查询：查询所有价格设置，按车辆类型和生效日期倒序排列
        String sql = "SELECT vehicle_type, base_fee, hourly_rate, is_active, effective_date " +
                "FROM fee_settings ORDER BY vehicle_type, effective_date DESC";

        try (
                PreparedStatement pstmt = conn.prepareStatement(sql);
                ResultSet rs = pstmt.executeQuery()
        ) {
            // 遍历结果添加到表格
            while (rs.next()) {
                priceModel.addRow(new Object[]{
                        rs.getString("vehicle_type"),
                        rs.getDouble("base_fee"),
                        rs.getDouble("hourly_rate"),
                        rs.getBoolean("is_active") ? "是" : "否", // 转换布尔值为文字
                        rs.getDate("effective_date")
                });
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "加载价格数据失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 保存价格设置
     * 1. 删除该类型车辆的旧价格记录
     * 2. 插入新的价格设置
     */
    private void savePriceSetting() {
        try {
            String vehicleType = (String) vehicleTypeCombo.getSelectedItem(); // 选中的车辆类型

            // 验证输入（不能为空）
            if (baseFeeField.getText().trim().isEmpty() || hourlyRateField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "基础费用和每小时费率不能为空！", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // 转换输入为数字（如果输入非数字会抛出异常）
            double baseFee = Double.parseDouble(baseFeeField.getText().trim());
            double hourlyRate = Double.parseDouble(hourlyRateField.getText().trim());

            // 验证费用不能为负数
            if (baseFee < 0 || hourlyRate < 0) {
                JOptionPane.showMessageDialog(this, "费用不能为负数！", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // 开启事务
            conn.setAutoCommit(false);

            // 1. 删除该类型车辆的所有旧价格记录
            String deleteOldSql = "DELETE FROM fee_settings WHERE vehicle_type = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(deleteOldSql)) {
                pstmt.setString(1, vehicleType);
                pstmt.executeUpdate();
            }

            // 2. 插入新的价格设置
            String insertSql = "INSERT INTO fee_settings " +
                    "(vehicle_type, base_fee, hourly_rate, is_active, effective_date) " +
                    "VALUES (?, ?, ?, TRUE, CURDATE())"; // 生效日期为当前日期
            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                pstmt.setString(1, vehicleType);
                pstmt.setDouble(2, baseFee);
                pstmt.setDouble(3, hourlyRate);
                pstmt.executeUpdate();
            }

            // 提交事务
            conn.commit();

            JOptionPane.showMessageDialog(this, "价格设置保存成功！", "提示", JOptionPane.INFORMATION_MESSAGE);

            // 刷新数据并清空表单
            loadPriceData();
            baseFeeField.setText("");
            hourlyRateField.setText("");

        } catch (NumberFormatException e) {
            // 输入非数字时提示
            JOptionPane.showMessageDialog(this, "请输入有效的价格数值！", "错误", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException e) {
            // 发生错误时回滚
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "保存价格失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 打开维修记录对话框
     * 需先选择车位，否则无法打开
     */
    private void openMaintenanceDialog() {
        if (maintenanceDialog == null) {
            initializeMaintenanceDialog(); // 初始化维修对话框
        }
        loadMaintenanceData(); // 加载该车位的维修记录

        // 设置开始时间默认值为当前时间（格式：yyyy-MM-dd HH:mm）
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        startTimeField.setText(sdf.format(new Date()));

        maintenanceDialog.setVisible(true); // 显示对话框
    }

    /**
     * 初始化维修记录对话框
     * 创建维修记录表格、输入表单和操作按钮
     */
    private void initializeMaintenanceDialog() {
        maintenanceDialog = new JDialog(this, "维修记录管理", true); // 模态对话框
        maintenanceDialog.setSize(800, 500); // 大小
        maintenanceDialog.setLocationRelativeTo(this); // 居中
        maintenanceDialog.setLayout(new BorderLayout()); // 边界布局

        // 维修记录表格模型（不可编辑）
        maintenanceModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        // 添加表格列
        maintenanceModel.addColumn("维修ID");
        maintenanceModel.addColumn("维修类型");
        maintenanceModel.addColumn("开始时间");
        maintenanceModel.addColumn("预计结束时间");
        maintenanceModel.addColumn("实际结束时间");
        maintenanceModel.addColumn("维修人员");
        maintenanceModel.addColumn("状态");
        maintenanceModel.addColumn("描述");

        // 创建表格并绑定模型
        maintenanceTable = new JTable(maintenanceModel);
        JScrollPane scrollPane = new JScrollPane(maintenanceTable);
        maintenanceDialog.add(scrollPane, BorderLayout.CENTER); // 添加到中部

        // 双击表格行加载维修记录详情
        maintenanceTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) { // 双击事件
                    int selectedRow = maintenanceTable.getSelectedRow();
                    if (selectedRow != -1) {
                        loadSelectedMaintenanceInfo(selectedRow); // 加载选中记录
                    }
                }
            }
        });

        // 维修记录表单面板（北部）
        JPanel formPanel = new JPanel(new GridBagLayout()); // 网格包布局（更灵活的网格布局）
        formPanel.setBorder(BorderFactory.createTitledBorder("维修记录信息"));
        GridBagConstraints gbc = new GridBagConstraints(); // 布局约束
        gbc.insets = new Insets(5, 5, 5, 5); // 组件间距
        gbc.anchor = GridBagConstraints.WEST; // 组件左对齐

        // 维修类型
        gbc.gridx = 0; // 第0列
        gbc.gridy = 0; // 第0行
        formPanel.add(new JLabel("维修类型:"), gbc);
        gbc.gridx = 1; // 第1列
        maintenanceTypeCombo = new JComboBox<>(new String[]{"日常维护", "设备维修", "清洁", "其他"});
        formPanel.add(maintenanceTypeCombo, gbc);

        // 开始时间
        gbc.gridx = 2; // 第2列
        formPanel.add(new JLabel("开始时间 (yyyy-MM-dd HH:mm):"), gbc);
        gbc.gridx = 3; // 第3列
        startTimeField = new JTextField(15); // 长度15
        formPanel.add(startTimeField, gbc);

        // 预计结束时间
        gbc.gridx = 0;
        gbc.gridy = 1; // 第1行
        formPanel.add(new JLabel("预计结束时间:"), gbc);
        gbc.gridx = 1;
        expectedEndTimeField = new JTextField(15);
        formPanel.add(expectedEndTimeField, gbc);

        // 实际结束时间
        gbc.gridx = 2;
        formPanel.add(new JLabel("实际结束时间:"), gbc);
        gbc.gridx = 3;
        actualEndTimeField = new JTextField(15);
        formPanel.add(actualEndTimeField, gbc);

        // 维修人员
        gbc.gridx = 0;
        gbc.gridy = 2; // 第2行
        formPanel.add(new JLabel("维修人员:"), gbc);
        gbc.gridx = 1;
        maintenanceStaffField = new JTextField(15);
        formPanel.add(maintenanceStaffField, gbc);

        // 维修状态
        gbc.gridx = 2;
        formPanel.add(new JLabel("维修状态:"), gbc);
        gbc.gridx = 3;
        maintenanceStatusCombo = new JComboBox<>(new String[]{"进行中", "已完成", "已取消"});
        formPanel.add(maintenanceStatusCombo, gbc);

        // 维修描述（多行输入）
        gbc.gridx = 0;
        gbc.gridy = 3; // 第3行
        gbc.gridwidth = 1; // 跨1列
        formPanel.add(new JLabel("维修描述:"), gbc);
        gbc.gridx = 1;
        gbc.gridwidth = 3; // 跨3列
        gbc.fill = GridBagConstraints.HORIZONTAL; // 水平填充
        descriptionArea = new JTextArea(3, 40); // 3行40列
        descriptionArea.setLineWrap(true); // 自动换行
        JScrollPane descScroll = new JScrollPane(descriptionArea); // 添加滚动条
        formPanel.add(descScroll, gbc);

        maintenanceDialog.add(formPanel, BorderLayout.NORTH); // 添加到北部

        // 按钮面板（南部）
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        // 新增维修记录按钮
        JButton addBtn = new JButton("新增维修记录");
        addBtn.addActionListener(e -> addMaintenanceRecord());
        buttonPanel.add(addBtn);

        // 更新维修记录按钮
        JButton updateBtn = new JButton("更新维修记录");
        updateBtn.addActionListener(e -> updateMaintenanceRecord());
        buttonPanel.add(updateBtn);

        // 刷新按钮
        JButton refreshBtn = new JButton("刷新");
        refreshBtn.addActionListener(e -> loadMaintenanceData());
        buttonPanel.add(refreshBtn);

        // 清空表单按钮
        JButton clearBtn = new JButton("清空表单");
        clearBtn.addActionListener(e -> clearMaintenanceForm());
        buttonPanel.add(clearBtn);

        maintenanceDialog.add(buttonPanel, BorderLayout.SOUTH); // 添加到南部
    }

    /**
     * 加载选中的维修记录信息到表单
     * 双击表格行时调用
     * @param row 选中的行索引
     */
    private void loadSelectedMaintenanceInfo(int row) {
        // 获取选中行的维修ID
        String maintenanceId = maintenanceModel.getValueAt(row, 0).toString();
        // 查询该维修记录的详细信息
        String sql = "SELECT * FROM maintenance_records WHERE maintenance_id = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, Integer.parseInt(maintenanceId));
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    // 填充表单字段
                    maintenanceTypeCombo.setSelectedItem(rs.getString("maintenance_type"));
                    startTimeField.setText(rs.getString("start_time"));
                    expectedEndTimeField.setText(rs.getString("expected_end_time"));
                    actualEndTimeField.setText(rs.getString("actual_end_time"));
                    maintenanceStaffField.setText(rs.getString("maintenance_staff"));
                    maintenanceStatusCombo.setSelectedItem(rs.getString("status"));
                    descriptionArea.setText(rs.getString("description"));
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "加载维修记录失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 加载当前选中车位的维修记录
     */
    private void loadMaintenanceData() {
        if (conn == null || currentSpaceId <= 0) return;

        maintenanceModel.setRowCount(0); // 清空表格

        // 查询该车位的所有维修记录（按开始时间倒序）
        String sql = "SELECT * FROM maintenance_records WHERE space_id = ? ORDER BY start_time DESC";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, currentSpaceId);
            try (ResultSet rs = pstmt.executeQuery()) {
                // 遍历结果添加到表格
                while (rs.next()) {
                    maintenanceModel.addRow(new Object[]{
                            rs.getInt("maintenance_id"),
                            rs.getString("maintenance_type"),
                            rs.getString("start_time"),
                            rs.getString("expected_end_time"),
                            rs.getString("actual_end_time"),
                            rs.getString("maintenance_staff"),
                            rs.getString("status"),
                            rs.getString("description")
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "加载维修记录失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 新增维修记录
     * 同时更新车位状态（如果维修状态为"进行中"）
     */
    private void addMaintenanceRecord() {
        try {
            // 验证开始时间不能为空
            if (startTimeField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "开始时间不能为空！", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // 开启事务
            conn.setAutoCommit(false);

            // 1. 插入新的维修记录
            String insertSql = "INSERT INTO maintenance_records " +
                    "(space_id, maintenance_type, start_time, expected_end_time, actual_end_time, " +
                    "maintenance_staff, description, status) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                pstmt.setInt(1, currentSpaceId); // 车位ID
                pstmt.setString(2, (String) maintenanceTypeCombo.getSelectedItem()); // 维修类型
                pstmt.setString(3, startTimeField.getText().trim()); // 开始时间
                // 空字符串转为null（数据库允许为空）
                pstmt.setString(4, expectedEndTimeField.getText().trim().isEmpty() ? null : expectedEndTimeField.getText().trim());
                pstmt.setString(5, actualEndTimeField.getText().trim().isEmpty() ? null : actualEndTimeField.getText().trim());
                pstmt.setString(6, maintenanceStaffField.getText().trim()); // 维修人员
                pstmt.setString(7, descriptionArea.getText().trim()); // 描述
                pstmt.setString(8, (String) maintenanceStatusCombo.getSelectedItem()); // 状态
                pstmt.executeUpdate();
            }

            // 2. 如果维修状态是"进行中"，自动将车位状态改为"维修"
            if ("进行中".equals(maintenanceStatusCombo.getSelectedItem())) {
                // 更新车位状态
                String updateSpaceSql = "UPDATE parking_spaces SET status = '维修', last_status_change = NOW() WHERE space_id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(updateSpaceSql)) {
                    pstmt.setInt(1, currentSpaceId);
                    pstmt.executeUpdate();
                }

                // 记录状态变更历史
                String oldStatus = getCurrentStatus(currentSpaceId); // 获取旧状态
                String historySql = "INSERT INTO space_status_history " +
                        "(space_id, old_status, new_status, change_time, changed_by, notes) " +
                        "VALUES (?, ?, '维修', NOW(), ?, '因维修改变状态')";
                try (PreparedStatement pstmt = conn.prepareStatement(historySql)) {
                    pstmt.setInt(1, currentSpaceId);
                    pstmt.setString(2, oldStatus);
                    pstmt.setString(3, currentOperator); // 当前操作员
                    pstmt.executeUpdate();
                }
            }

            // 提交事务
            conn.commit();

            JOptionPane.showMessageDialog(this, "维修记录添加成功！", "提示", JOptionPane.INFORMATION_MESSAGE);

            // 刷新数据并清空表单
            loadMaintenanceData();
            loadParkingSpaces(); // 刷新车位列表状态
            clearMaintenanceForm();

        } catch (SQLException e) {
            // 发生错误时回滚
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "添加维修记录失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 更新维修记录
     * 如果状态改为"已完成"，自动将车位状态改为"空闲"
     */
    private void updateMaintenanceRecord() {
        int selectedRow = maintenanceTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "请先选择要更新的维修记录！", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // 获取选中记录的维修ID
            int maintenanceId = Integer.parseInt(maintenanceModel.getValueAt(selectedRow, 0).toString());
            String newStatus = (String) maintenanceStatusCombo.getSelectedItem(); // 新状态
            String oldStatus = maintenanceModel.getValueAt(selectedRow, 6).toString(); // 旧状态（表格中第6列是状态）

            // 开启事务
            conn.setAutoCommit(false);

            // 1. 更新维修记录
            String updateSql = "UPDATE maintenance_records SET " +
                    "maintenance_type = ?, start_time = ?, expected_end_time = ?, " +
                    "actual_end_time = ?, maintenance_staff = ?, description = ?, status = ? " +
                    "WHERE maintenance_id = ?";

            try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                pstmt.setString(1, (String) maintenanceTypeCombo.getSelectedItem());
                pstmt.setString(2, startTimeField.getText().trim());
                pstmt.setString(3, expectedEndTimeField.getText().trim().isEmpty() ? null : expectedEndTimeField.getText().trim());
                pstmt.setString(4, actualEndTimeField.getText().trim().isEmpty() ? null : actualEndTimeField.getText().trim());
                pstmt.setString(5, maintenanceStaffField.getText().trim());
                pstmt.setString(6, descriptionArea.getText().trim());
                pstmt.setString(7, newStatus);
                pstmt.setInt(8, maintenanceId);
                pstmt.executeUpdate();
            }

            // 2. 如果维修状态从非"已完成"变为"已完成"，自动将车位状态改为"空闲"
            if ("已完成".equals(newStatus) && !"已完成".equals(oldStatus)) {
                // 更新车位状态为空闲
                String updateSpaceSql = "UPDATE parking_spaces SET status = '空闲', last_status_change = NOW() WHERE space_id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(updateSpaceSql)) {
                    pstmt.setInt(1, currentSpaceId);
                    pstmt.executeUpdate();
                }

                // 记录状态变更历史
                String historySql = "INSERT INTO space_status_history " +
                        "(space_id, old_status, new_status, change_time, changed_by, notes) " +
                        "VALUES (?, '维修', '空闲', NOW(), ?, '维修完成恢复空闲')";
                try (PreparedStatement pstmt = conn.prepareStatement(historySql)) {
                    pstmt.setInt(1, currentSpaceId);
                    pstmt.setString(2, currentOperator);
                    pstmt.executeUpdate();
                }
            }

            // 提交事务
            conn.commit();

            JOptionPane.showMessageDialog(this, "维修记录更新成功！", "提示", JOptionPane.INFORMATION_MESSAGE);

            // 刷新数据
            loadMaintenanceData();
            loadParkingSpaces(); // 刷新车位列表状态

        } catch (SQLException e) {
            // 发生错误时回滚
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            JOptionPane.showMessageDialog(this, "更新维修记录失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * 清空维修记录表单
     * 将所有输入框重置为初始状态
     */
    private void clearMaintenanceForm() {
        maintenanceTypeCombo.setSelectedIndex(0); // 重置为第一个选项
        // 开始时间设为当前时间
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        startTimeField.setText(sdf.format(new Date()));
        expectedEndTimeField.setText(""); // 清空
        actualEndTimeField.setText("");
        maintenanceStaffField.setText("");
        descriptionArea.setText("");
        maintenanceStatusCombo.setSelectedIndex(0); // 重置为第一个选项
    }

    /**
     * 程序测试入口
     * @param args 命令行参数（可传入管理员名称）
     */
    public static void main(String[] args) {
        // 在事件调度线程中启动窗口
        SwingUtilities.invokeLater(() -> {
            if (args != null && args.length > 0) {
                // 从参数获取管理员名称（模拟登录）
                new ParkingSpaceStatusManager(args[0]).setVisible(true);
            } else {
                // 测试时使用默认管理员
                new ParkingSpaceStatusManager().setVisible(true);
            }
        });
    }
}