package transportmanagmentsystem;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.print.PrinterException;
import java.io.FileWriter;
import java.sql.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;

public class TransportManagmentSystem extends JFrame {

    private ArrayList<Vehicle> fleet;
    private ArrayList<Integer> selectedGroupSeats;
    private boolean isDarkMode = false;

    private JComboBox<String> vehicleCombo;
    private JTextField nameField;
    private JComboBox<String> categoryCombo;
    private JComboBox<String> paymentMethodCombo;
    private JTextField accountField;
    private JTextField companyAccountField;
    private JCheckBox groupModeCheck;
    private JComboBox<String> waterCombo;
    private JComboBox<String> foodCombo;
    private JButton confirmGroupBtn;
    private JButton themeToggleBtn;
    private JButton viewRecordsBtn;
    private JButton printReceiptBtn;
    private JButton urgentFoodWaterBtn;
    private JButton restroomAlertBtn;
    private JButton medicalAlertBtn;
    private JPanel headerPanel, controlPanel, leftMainPanel, rightPanel, seatMapPanel, seatWrapperPanel;
    private JTextArea receiptArea;
    private JLabel statusLabel;

    private final Color LIGHT_BG = new Color(241, 245, 249);
    private final Color LIGHT_PANEL = new Color(255, 255, 255);
    private final Color LIGHT_TEXT = new Color(30, 41, 59);
    private final Color LIGHT_RECEIPT = new Color(252, 250, 245);

    private final Color DARK_BG = new Color(15, 23, 42);
    private final Color DARK_PANEL = new Color(30, 41, 59);
    private final Color DARK_TEXT = new Color(226, 232, 240);
    private final Color DARK_RECEIPT = new Color(23, 32, 48);

    public TransportManagmentSystem() {
        selectedGroupSeats = new ArrayList<>();
        initFleetData();
        loadBookedSeatsFromDatabase();
        initUI();
    }

    private void initFleetData() {
        fleet = new ArrayList<>();
        fleet.add(new Abadula("ET-3-A1122", "Gondar -> Bahir Dar", 400.0, 14));
        fleet.add(new Coaster("ET-3-B5544", "Gondar -> Bahir Dar", 320.0, 24));
        fleet.add(new Bus("ET-3-C9988", "Gondar -> Addis Ababa", 1800.0, 45));
        fleet.add(new Airplane("ET-304", "Gondar -> Addis Ababa", 6500.0, 30, "Economy"));
        fleet.add(new Airplane("ET-305", "Gondar -> Addis Ababa", 6500.0, 12, "Business"));
    }

    private void loadBookedSeatsFromDatabase() {
        String sql = "SELECT vehicle_type, plate_number, seat_numbers FROM bookings";
        try (Connection conn = connectMySQL();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String vType = rs.getString("vehicle_type");
                String plate = rs.getString("plate_number");
                String seatStr = rs.getString("seat_numbers");
                for (Vehicle v : fleet) {
                    if (v.getVehicleType().equals(vType) && v.getPlateNumber().equals(plate)) {
                        Matcher m = Pattern.compile("\\d+").matcher(seatStr);
                        while (m.find()) {
                            v.setSeatBookedFromDB(Integer.parseInt(m.group()), true);
                        }
                    }
                }
            }
        } catch (Exception ex) {
            System.err.println("DB Seat Load: " + ex.getMessage());
        }
    }

    private void initUI() {
        setTitle("ITec3051 Project - Gondar Land & Air Transport System");
        setSize(1240, 770);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));

        Font labelFont = new Font("Segoe UI", Font.PLAIN, 13);
        Font boldFont = new Font("Segoe UI", Font.BOLD, 13);

        headerPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                Color c1 = isDarkMode ? new Color(15, 23, 42) : new Color(23, 37, 84);
                Color c2 = isDarkMode ? new Color(30, 58, 138) : new Color(37, 99, 235);
                g2d.setPaint(new GradientPaint(0, 0, c1, getWidth(), 0, c2));
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        headerPanel.setBorder(new EmptyBorder(14, 22, 14, 22));

        JLabel titleLabel = new JLabel("GONDAR LAND & AIR TRANSPORT BOOKING SYSTEM");
        titleLabel.setForeground(new Color(248, 250, 252));
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        headerPanel.add(titleLabel, BorderLayout.WEST);

        JPanel topRightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        topRightButtons.setOpaque(false);

        viewRecordsBtn = createRoundedButton("View Database Records (Admin)", new Color(16, 185, 129), new Font("Segoe UI", Font.BOLD, 12));
        viewRecordsBtn.addActionListener(e -> openDatabaseRecordsDialog());
        topRightButtons.add(viewRecordsBtn);

        themeToggleBtn = createRoundedButton("Dark Eye-Care Mode", new Color(51, 85, 135), new Font("Segoe UI", Font.BOLD, 12));
        themeToggleBtn.addActionListener(e -> toggleEyeCareTheme());
        topRightButtons.add(themeToggleBtn);

        headerPanel.add(topRightButtons, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        controlPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        vehicleCombo = new JComboBox<>();
        vehicleCombo.setFont(labelFont);
        for (Vehicle v : fleet) {
            String tag = v.getVehicleType().toLowerCase().contains("airplane") ? "[AIR] " : "[LAND] ";
            vehicleCombo.addItem(tag + v.getVehicleType() + " | " + v.getRoute() + " (" + v.calculateFare() + " ETB)");
        }
        vehicleCombo.addActionListener(e -> {
            selectedGroupSeats.clear();
            updateGroupButtonText();
            renderSeatMap();
        });

        nameField = new JTextField(15);
        nameField.setFont(labelFont);

        categoryCombo = new JComboBox<>(new String[]{"Regular", "Student (20% Off)", "Child (50% Off)"});
        categoryCombo.setFont(labelFont);

        statusLabel = new JLabel("Available Seats: 14 / 14");
        statusLabel.setForeground(new Color(22, 163, 74));
        statusLabel.setFont(boldFont);

        paymentMethodCombo = new JComboBox<>(new String[]{"Cash", "CBE Account", "Telebirr", "Bank of Abyssinia"});
        paymentMethodCombo.setFont(labelFont);

        accountField = new JTextField(15);
        accountField.setFont(labelFont);
        accountField.setEnabled(false);

        companyAccountField = new JTextField(15);
        companyAccountField.setFont(labelFont);
        companyAccountField.setEnabled(false);

        paymentMethodCombo.addActionListener(e -> {
            String method = (String) paymentMethodCombo.getSelectedItem();
            boolean isCash = "Cash".equals(method);
            accountField.setEnabled(!isCash);
            companyAccountField.setEnabled(!isCash);
            if (isCash) {
                accountField.setText("");
                companyAccountField.setText("");
            } else if ("CBE Account".equals(method)) {
                companyAccountField.setText("1000123456789");
            } else if ("Telebirr".equals(method)) {
                companyAccountField.setText("0918001122");
            } else if ("Bank of Abyssinia".equals(method)) {
                companyAccountField.setText("123456789");
            }
        });

        groupModeCheck = new JCheckBox("Family / Group Booking (Select Multiple Seats)");
        groupModeCheck.setFont(boldFont);
        groupModeCheck.setOpaque(false);

        waterCombo = new JComboBox<>(new String[]{
            "No Water (0 ETB)", "Cold Bottled Water (+25 ETB)",
            "Room Temperature Water (+25 ETB)", "Sparkling Mineral Water (+35 ETB)"
        });
        waterCombo.setFont(labelFont);

        foodCombo = new JComboBox<>(new String[]{
            "No Food (0 ETB)", "Beyaynetu Platter (+120 ETB)", "Beef Tibs (+220 ETB)",
            "Shiro Feses (+100 ETB)", "Pasta with Bread (+110 ETB)", "Macaroni (+110 ETB)", "Egg Sandwich (+90 ETB)"
        });
        foodCombo.setFont(labelFont);

        confirmGroupBtn = createRoundedButton("Confirm Group Booking (0 Seats)", new Color(217, 119, 6), boldFont);
        confirmGroupBtn.setEnabled(false);

        groupModeCheck.addActionListener(e -> {
            boolean isGroup = groupModeCheck.isSelected();
            categoryCombo.setEnabled(!isGroup);
            confirmGroupBtn.setEnabled(isGroup);
            selectedGroupSeats.clear();
            updateGroupButtonText();
            renderSeatMap();
        });

        confirmGroupBtn.addActionListener(e -> handleGroupBooking());

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        controlPanel.add(createStyledLabel("Select Transport:", labelFont), gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 0.6;
        controlPanel.add(vehicleCombo, gbc);
        gbc.gridx = 2; gbc.gridy = 0; gbc.weightx = 0;
        controlPanel.add(createStyledLabel("Passenger / Leader Name:", labelFont), gbc);
        gbc.gridx = 3; gbc.gridy = 0; gbc.weightx = 0.4;
        controlPanel.add(nameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        controlPanel.add(createStyledLabel("Ticket Category:", labelFont), gbc);
        gbc.gridx = 1; gbc.gridy = 1; gbc.weightx = 0.6;
        controlPanel.add(categoryCombo, gbc);
        gbc.gridx = 2; gbc.gridy = 1; gbc.weightx = 0;
        controlPanel.add(createStyledLabel("Seat Status:", labelFont), gbc);
        gbc.gridx = 3; gbc.gridy = 1; gbc.weightx = 0.4;
        controlPanel.add(statusLabel, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        controlPanel.add(createStyledLabel("Payment Method:", labelFont), gbc);
        gbc.gridx = 1; gbc.gridy = 2; gbc.weightx = 0.6;
        controlPanel.add(paymentMethodCombo, gbc);
        gbc.gridx = 2; gbc.gridy = 2; gbc.weightx = 0;
        controlPanel.add(createStyledLabel("Your Account / Phone:", labelFont), gbc);
        gbc.gridx = 3; gbc.gridy = 2; gbc.weightx = 0.4;
        controlPanel.add(accountField, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0;
        controlPanel.add(createStyledLabel("Select Water:", labelFont), gbc);
        gbc.gridx = 1; gbc.gridy = 3; gbc.weightx = 0.6;
        controlPanel.add(waterCombo, gbc);
        gbc.gridx = 2; gbc.gridy = 3; gbc.weightx = 0;
        controlPanel.add(createStyledLabel("Company Receiver Acc:", labelFont), gbc);
        gbc.gridx = 3; gbc.gridy = 3; gbc.weightx = 0.4;
        controlPanel.add(companyAccountField, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0;
        controlPanel.add(createStyledLabel("Select Food:", labelFont), gbc);
        gbc.gridx = 1; gbc.gridy = 4; gbc.weightx = 0.6;
        controlPanel.add(foodCombo, gbc);
        gbc.gridx = 2; gbc.gridy = 4; gbc.gridwidth = 2;
        controlPanel.add(groupModeCheck, gbc);

        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 4;
        controlPanel.add(confirmGroupBtn, gbc);

        seatMapPanel = new JPanel();
        seatWrapperPanel = new JPanel(new BorderLayout());
        seatWrapperPanel.add(seatMapPanel, BorderLayout.NORTH);

        leftMainPanel = new JPanel(new BorderLayout(10, 10));
        leftMainPanel.setBorder(new EmptyBorder(5, 12, 12, 6));
        leftMainPanel.add(controlPanel, BorderLayout.NORTH);
        JScrollPane seatScroll = new JScrollPane(seatWrapperPanel);
        seatScroll.setBorder(null);
        leftMainPanel.add(seatScroll, BorderLayout.CENTER);
        add(leftMainPanel, BorderLayout.CENTER);

        receiptArea = new JTextArea(20, 42);
        receiptArea.setEditable(false);
        receiptArea.setLineWrap(true);
        receiptArea.setWrapStyleWord(true);
        receiptArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        receiptArea.setBorder(new EmptyBorder(10, 10, 10, 10));
        receiptArea.setText("No tickets booked yet.\nClick Green seat to book | Click Red seat to cancel.");

        rightPanel = new JPanel(new BorderLayout(8, 8));
        rightPanel.setBorder(new EmptyBorder(5, 6, 12, 12));
        rightPanel.add(new JScrollPane(receiptArea), BorderLayout.CENTER);

        printReceiptBtn = createRoundedButton("Print / Export Receipt", new Color(79, 70, 229), boldFont);
        printReceiptBtn.addActionListener(e -> handlePrintOrExportReceipt());

        JButton clearBtn = createRoundedButton("Clear Receipt Log", new Color(100, 116, 139), boldFont);
        clearBtn.addActionListener(e -> receiptArea.setText(""));

        urgentFoodWaterBtn = createRoundedButton("Urgent Food & Water Request", new Color(234, 88, 12), boldFont);
        urgentFoodWaterBtn.addActionListener(e -> handlePassengerAssistance("FOOD_WATER"));

        restroomAlertBtn = createRoundedButton("Restroom Stop Request", new Color(2, 132, 199), boldFont);
        restroomAlertBtn.addActionListener(e -> handlePassengerAssistance("RESTROOM"));

        medicalAlertBtn = createRoundedButton("Medical Emergency Report", new Color(220, 38, 38), boldFont);
        medicalAlertBtn.addActionListener(e -> handlePassengerAssistance("MEDICAL"));

        JPanel bottomRightButtons = new JPanel(new GridLayout(5, 1, 6, 6));
        bottomRightButtons.setOpaque(false);
        bottomRightButtons.add(printReceiptBtn);
        bottomRightButtons.add(clearBtn);
        bottomRightButtons.add(urgentFoodWaterBtn);
        bottomRightButtons.add(restroomAlertBtn);
        bottomRightButtons.add(medicalAlertBtn);
        rightPanel.add(bottomRightButtons, BorderLayout.SOUTH);

        add(rightPanel, BorderLayout.EAST);
        applyEyeCareColors();
        renderSeatMap();
    }
     // --- ACCOUNT NUMBER VALIDATION (CBE=13, Telebirr=10, Abyssinia=9) ---
    private void validateAccountNumbers(String method, String senderAcc, String receiverAcc) throws SeatBookingException {
        if ("Cash".equals(method)) return;

        String sAcc = (senderAcc == null) ? "" : senderAcc.trim();
        String rAcc = (receiverAcc == null) ? "" : receiverAcc.trim();

        if (!sAcc.matches("\\d+") || !rAcc.matches("\\d+")) {
            throw new SeatBookingException("Account / Phone number must contain digits (numbers) only!");
        }

        if ("CBE Account".equals(method)) {
            if (sAcc.length() != 13 || rAcc.length() != 13) {
                throw new SeatBookingException("CBE Account must be exactly 13 digits! (e.g., 1000123456789)");
            }
        } else if ("Telebirr".equals(method)) {
            if (sAcc.length() != 10 || rAcc.length() != 10) {
                throw new SeatBookingException("Telebirr Phone Number must be exactly 10 digits! (e.g., 0911223344)");
            }
        } else if ("Bank of Abyssinia".equals(method)) {
            if (sAcc.length() != 9 || rAcc.length() != 9) {
                throw new SeatBookingException("Bank of Abyssinia Account must be exactly 9 digits! (e.g., 123456789)");
            }
        }
    }

    // --- MYSQL CONNECTION & PERSISTENCE ---
    private Connection connectMySQL() throws SQLException {
        try {
            Class.forName("com.mysql.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL Connector JAR is missing from Libraries!");
        }
        return DriverManager.getConnection(
            "jdbc:mysql://localhost:3307/gondar_transport_db?useSSL=false", "root", "");
    }

    private void saveBookingToDatabase(Vehicle vehicle, String seatNumbers, String passengerName,
                                       String category, String paymentMethod, String accountInfo,
                                       String foodWater, double totalPaid) {
        String sql = "INSERT INTO bookings (vehicle_type, plate_number, route, seat_numbers, "
                   + "passenger_name, category, payment_method, account_number, food_water, total_paid) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectMySQL();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, vehicle.getVehicleType());
            pstmt.setString(2, vehicle.getPlateNumber());
            pstmt.setString(3, vehicle.getRoute());
            pstmt.setString(4, seatNumbers);
            pstmt.setString(5, passengerName);
            pstmt.setString(6, category);
            pstmt.setString(7, paymentMethod);
            pstmt.setString(8, accountInfo);
            pstmt.setString(9, foodWater.isEmpty() ? "None" : foodWater);
            pstmt.setDouble(10, totalPaid);
            pstmt.executeUpdate();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "DB Error: " + ex.getMessage(),
                "Database Warning", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void saveAlertToDatabase(Vehicle vehicle, String seatNumber, String alertType, String details, double fee) {
        String sql = "INSERT INTO transit_alerts (vehicle_type, plate_number, seat_number, alert_type, details, fee) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectMySQL();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, vehicle.getVehicleType());
            pstmt.setString(2, vehicle.getPlateNumber());
            pstmt.setString(3, seatNumber);
            pstmt.setString(4, alertType);
            pstmt.setString(5, details);
            pstmt.setDouble(6, fee);
            pstmt.executeUpdate();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Alert DB Error: " + ex.getMessage(),
                "Database Warning", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleCancelSeatBooking(Vehicle vehicle, int seatNum) {
        String passengerInfo = "Unknown";
        int bookingId = -1;
        String seatStr = "";

        String findSql = "SELECT booking_id, passenger_name, seat_numbers, total_paid FROM bookings "
                       + "WHERE vehicle_type = ? AND plate_number = ?";
        try (Connection conn = connectMySQL();
             PreparedStatement pstmt = conn.prepareStatement(findSql)) {
            pstmt.setString(1, vehicle.getVehicleType());
            pstmt.setString(2, vehicle.getPlateNumber());
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                String s = rs.getString("seat_numbers");
                Matcher m = Pattern.compile("\\d+").matcher(s);
                while (m.find()) {
                    if (Integer.parseInt(m.group()) == seatNum) {
                        bookingId = rs.getInt("booking_id");
                        passengerInfo = rs.getString("passenger_name") + " (Paid: " + rs.getDouble("total_paid") + " ETB)";
                        seatStr = s;
                    }
                }
            }
        } catch (Exception ignored) {
        }

        int choice = JOptionPane.showConfirmDialog(this,
                "Seat #" + seatNum + " is currently BOOKED.\n"
                + "Passenger: " + passengerInfo + "\n"
                + "Recorded Seats: " + (seatStr.isEmpty() ? "Seat #" + seatNum : seatStr) + "\n\n"
                + "Do you want to CANCEL this booking and reopen Seat #" + seatNum + "?",
                "Cancel / Refund Ticket", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (choice == JOptionPane.YES_OPTION) {
            vehicle.setSeatBookedFromDB(seatNum, false);
            if (bookingId != -1) {
                try (Connection conn = connectMySQL();
                     PreparedStatement delStmt = conn.prepareStatement("DELETE FROM bookings WHERE booking_id = ?")) {
                    delStmt.setInt(1, bookingId);
                    delStmt.executeUpdate();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Could not delete from MySQL: " + ex.getMessage());
                }
            }
            renderSeatMap();
            receiptArea.append("\n>>> [TICKET CANCELLED] " + vehicle.getVehicleType() + " - Seat #" + seatNum + " reopened. <<<\n");
            JOptionPane.showMessageDialog(this, "Seat #" + seatNum + " has been cancelled and reopened!", "Booking Cancelled", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void openDatabaseRecordsDialog() {
        JDialog dialog = new JDialog(this, "Admin Dashboard - Database Records & Revenue", true);
        dialog.setSize(980, 560);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10, 10));

        JTabbedPane tabs = new JTabbedPane();
        DefaultTableModel bookingModel = new DefaultTableModel(
                new String[]{"ID", "Vehicle", "Plate", "Route", "Seats", "Passenger", "Category", "Payment", "Accounts", "Food/Water", "Total (ETB)", "Time"}, 0);
        JTable bookingTable = new JTable(bookingModel);
        bookingTable.setRowHeight(24);

        JLabel revenueLabel = new JLabel("Total Revenue: 0.00 ETB | Total Bookings: 0");
        revenueLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        revenueLabel.setForeground(new Color(22, 163, 74));

        JTextField searchField = new JTextField(20);
        JButton searchBtn = new JButton("Search Passenger / Plate");
        JButton refreshBtn = new JButton("Refresh All");

        Runnable loadBookings = () -> {
            bookingModel.setRowCount(0);
            String keyword = searchField.getText().trim();
            String query = keyword.isEmpty()
                    ? "SELECT * FROM bookings ORDER BY booking_id DESC"
                    : "SELECT * FROM bookings WHERE passenger_name LIKE ? OR plate_number LIKE ? ORDER BY booking_id DESC";
            double totalRev = 0.0;
            int count = 0;
            try (Connection conn = connectMySQL();
                 PreparedStatement pstmt = conn.prepareStatement(query)) {
                if (!keyword.isEmpty()) {
                    pstmt.setString(1, "%" + keyword + "%");
                    pstmt.setString(2, "%" + keyword + "%");
                }
                ResultSet rs = pstmt.executeQuery();
                while (rs.next()) {
                    double paid = rs.getDouble("total_paid");
                    totalRev += paid;
                    count++;
                    bookingModel.addRow(new Object[]{
                        rs.getInt("booking_id"), rs.getString("vehicle_type"), rs.getString("plate_number"),
                        rs.getString("route"), rs.getString("seat_numbers"), rs.getString("passenger_name"),
                        rs.getString("category"), rs.getString("payment_method"), rs.getString("account_number"),
                        rs.getString("food_water"), String.format("%.2f", paid), rs.getString("booking_time")
                    });
                }
                revenueLabel.setText(String.format("Total Revenue: %.2f ETB  |  Total Bookings: %d", totalRev, count));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error loading bookings: " + ex.getMessage());
            }
        };

        searchBtn.addActionListener(e -> loadBookings.run());
        refreshBtn.addActionListener(e -> { searchField.setText(""); loadBookings.run(); });

        JPanel topSearchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        topSearchPanel.add(new JLabel("Search Name or Plate:"));
        topSearchPanel.add(searchField);
        topSearchPanel.add(searchBtn);
        topSearchPanel.add(refreshBtn);

        JPanel bookingTabPanel = new JPanel(new BorderLayout(8, 8));
        bookingTabPanel.add(topSearchPanel, BorderLayout.NORTH);
        bookingTabPanel.add(new JScrollPane(bookingTable), BorderLayout.CENTER);
        bookingTabPanel.add(revenueLabel, BorderLayout.SOUTH);

        DefaultTableModel alertModel = new DefaultTableModel(
                new String[]{"Alert ID", "Vehicle", "Plate", "Seat #", "Alert Type", "Details", "Fee (ETB)", "Time"}, 0);
        JTable alertTable = new JTable(alertModel);
        alertTable.setRowHeight(24);

        try (Connection conn = connectMySQL();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM transit_alerts ORDER BY alert_id DESC")) {
            while (rs.next()) {
                alertModel.addRow(new Object[]{
                    rs.getInt("alert_id"), rs.getString("vehicle_type"), rs.getString("plate_number"),
                    rs.getString("seat_number"), rs.getString("alert_type"), rs.getString("details"),
                    String.format("%.2f", rs.getDouble("fee")), rs.getString("alert_time")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(dialog, "Error loading alerts: " + ex.getMessage());
        }

        tabs.addTab("Booked Tickets & Revenue", bookingTabPanel);
        tabs.addTab("In-Transit Emergency Alerts", new JScrollPane(alertTable));
        loadBookings.run();
        dialog.add(tabs, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void handlePrintOrExportReceipt() {
        String content = receiptArea.getText();
        if (content == null || content.trim().isEmpty() || content.contains("No tickets booked yet")) {
            JOptionPane.showMessageDialog(this, "There is no receipt to print or save yet!", "Empty Receipt", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String[] options = {"Print to Printer", "Save as Text File (.txt)", "Cancel"};
        int choice = JOptionPane.showOptionDialog(this, "Choose how you want to output the receipt:",
                "Print / Export Receipt", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);

        if (choice == 0) {
            try { receiptArea.print(); } catch (PrinterException ex) { JOptionPane.showMessageDialog(this, "Printer Error: " + ex.getMessage()); }
        } else if (choice == 1) {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new java.io.File("Gondar_Transport_Receipt.txt"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try (FileWriter fw = new FileWriter(chooser.getSelectedFile())) {
                    fw.write(content);
                    JOptionPane.showMessageDialog(this, "Receipt saved successfully!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Save Error: " + ex.getMessage());
                }
            }
        }
    }

    private double extractPrice(String itemText) {
        if (itemText == null || itemText.contains("(0 ETB)")) return 0.0;
        try {
            int start = itemText.indexOf("(+") + 2;
            int end = itemText.indexOf(" ETB)");
            return Double.parseDouble(itemText.substring(start, end).trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    private String extractCleanName(String itemText) {
        int parenIdx = itemText.indexOf("(");
        return (parenIdx != -1) ? itemText.substring(0, parenIdx).trim() : itemText.trim();
    }

    private double extractTicketTotalFromReceipt(String receiptText) {
        try {
            for (String line : receiptText.split("\n")) {
                if (line.contains("TOTAL PAID") || line.contains("Total Fare") || line.contains("Fare Paid")) {
                    String numOnly = line.replaceAll("[^0-9.]", "");
                    if (!numOnly.isEmpty()) return Double.parseDouble(numOnly);
                }
            }
        } catch (Exception ignored) {}
        return 0.0;
    }

    private JButton createRoundedButton(String text, Color baseColor, Font font) {
        JButton btn = new JButton(text) {
            private boolean isHovered = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { if (isEnabled()) { isHovered = true; repaint(); } }
                    @Override public void mouseExited(MouseEvent e) { isHovered = false; repaint(); }
                });
            }
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = !isEnabled() ? new Color(148, 163, 184) : (isHovered ? baseColor.brighter() : baseColor);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(font);
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setBorder(new EmptyBorder(9, 14, 9, 14));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JLabel createStyledLabel(String text, Font font) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(font);
        return lbl;
    }

    private void toggleEyeCareTheme() {
        isDarkMode = !isDarkMode;
        themeToggleBtn.setText(isDarkMode ? "Soft Light Mode" : "Dark Eye-Care Mode");
        applyEyeCareColors();
        renderSeatMap();
    }

    private void applyEyeCareColors() {
        Color bg = isDarkMode ? DARK_BG : LIGHT_BG;
        Color panelBg = isDarkMode ? DARK_PANEL : LIGHT_PANEL;
        Color textFg = isDarkMode ? DARK_TEXT : LIGHT_TEXT;
        Color receiptBg = isDarkMode ? DARK_RECEIPT : LIGHT_RECEIPT;
        Color borderCol = isDarkMode ? new Color(71, 85, 105) : new Color(203, 213, 225);

        getContentPane().setBackground(bg);
        leftMainPanel.setBackground(bg);
        rightPanel.setBackground(bg);
        controlPanel.setBackground(panelBg);
        seatMapPanel.setBackground(panelBg);
        seatWrapperPanel.setBackground(panelBg);

        controlPanel.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(borderCol, 1, true), " 1. Route, Passenger & Food/Water Menu ",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Segoe UI", Font.BOLD, 13), textFg));
        seatWrapperPanel.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(borderCol, 1, true), " 2. Visual Seat Map (Green = Open | Orange = Selected | Red = Booked/Cancel) ",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Segoe UI", Font.BOLD, 13), textFg));
        rightPanel.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(borderCol, 1, true), " 3. Official Ticket Receipt & In-Transit Alerts ",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Segoe UI", Font.BOLD, 13), textFg));

        for (Component c : controlPanel.getComponents()) {
            if (c instanceof JLabel && c != statusLabel) c.setForeground(textFg);
        }
        groupModeCheck.setForeground(isDarkMode ? new Color(125, 211, 252) : new Color(29, 78, 216));
        statusLabel.setForeground(isDarkMode ? new Color(74, 222, 128) : new Color(22, 163, 74));

        receiptArea.setBackground(receiptBg);
        receiptArea.setForeground(textFg);
        headerPanel.repaint();
    }

    private void updateGroupButtonText() {
        confirmGroupBtn.setText("Confirm Group Booking (" + selectedGroupSeats.size() + " Seats)");
    }
    private void renderSeatMap() {
        seatMapPanel.removeAll();
        Vehicle selectedVehicle = fleet.get(vehicleCombo.getSelectedIndex());
        int totalSeats = selectedVehicle.getTotalSeats();

        seatMapPanel.setLayout(new GridLayout(0, 5, 10, 12));
        seatMapPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel driverLbl = new JLabel("DRIVER", SwingConstants.CENTER);
        driverLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        driverLbl.setOpaque(true);
        driverLbl.setPreferredSize(new Dimension(88, 36));
        driverLbl.setBackground(new Color(51, 65, 85));
        driverLbl.setForeground(new Color(241, 245, 249));
        seatMapPanel.add(driverLbl);

        seatMapPanel.add(new JLabel(""));

        JLabel aisleTop = new JLabel("FRONT", SwingConstants.CENTER);
        aisleTop.setFont(new Font("Segoe UI", Font.BOLD, 11));
        aisleTop.setForeground(isDarkMode ? new Color(148, 163, 184) : new Color(100, 116, 139));
        seatMapPanel.add(aisleTop);

        seatMapPanel.add(new JLabel(""));

        JLabel doorLbl = new JLabel("DOOR", SwingConstants.CENTER);
        doorLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        doorLbl.setOpaque(true);
        doorLbl.setPreferredSize(new Dimension(88, 36));
        doorLbl.setBackground(new Color(71, 85, 105));
        doorLbl.setForeground(new Color(241, 245, 249));
        seatMapPanel.add(doorLbl);

        int seatNum = 1;
        while (seatNum <= totalSeats) {
            for (int col = 0; col < 5; col++) {
                if (col == 2) {
                    JLabel aisle = new JLabel("|", SwingConstants.CENTER);
                    aisle.setForeground(isDarkMode ? new Color(71, 85, 105) : new Color(180, 190, 200));
                    seatMapPanel.add(aisle);
                    continue;
                }
                if (seatNum <= totalSeats) {
                    final int currentSeat = seatNum;
                    Color baseSeatColor;
                    String stateText;

                    if (selectedVehicle.isSeatBooked(currentSeat)) {
                        baseSeatColor = new Color(220, 38, 38);
                        stateText = "BOOKED";
                    } else if (selectedGroupSeats.contains(currentSeat)) {
                        baseSeatColor = new Color(234, 88, 12);
                        stateText = "SELECTED";
                    } else {
                        baseSeatColor = new Color(22, 163, 74);
                        stateText = "OPEN";
                    }

                    JButton seatBtn = new JButton() {
                        private boolean hovered = false;
                        {
                            addMouseListener(new MouseAdapter() {
                                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
                            });
                        }

                        @Override
                        protected void paintComponent(Graphics g) {
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                            int w = getWidth();
                            int h = getHeight();
                            Color activeColor = hovered ? baseSeatColor.brighter() : baseSeatColor;

                            g2.setColor(activeColor.darker());
                            g2.fillRoundRect(14, 4, w - 28, h - 22, 12, 12);
                            g2.setColor(activeColor);
                            g2.fillRoundRect(10, 14, w - 20, h - 20, 12, 12);
                            g2.setColor(activeColor.darker().darker());
                            g2.fillRoundRect(5, 18, 6, h - 26, 5, 5);
                            g2.fillRoundRect(w - 11, 18, 6, h - 26, 5, 5);

                            if (hovered) {
                                g2.setColor(new Color(255, 255, 255, 140));
                                g2.setStroke(new BasicStroke(1.5f));
                                g2.drawRoundRect(10, 14, w - 20, h - 20, 12, 12);
                            }

                            g2.setColor(new Color(248, 250, 252));
                            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                            FontMetrics fm = g2.getFontMetrics();
                            String label1 = "Seat #" + currentSeat;
                            g2.drawString(label1, (w - fm.stringWidth(label1)) / 2, (h / 2) + 2);

                            g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                            fm = g2.getFontMetrics();
                            g2.drawString(stateText, (w - fm.stringWidth(stateText)) / 2, (h / 2) + 14);
                            g2.dispose();
                        }
                    };
                    seatBtn.setPreferredSize(new Dimension(88, 62));
                    seatBtn.setContentAreaFilled(false);
                    seatBtn.setBorderPainted(false);
                    seatBtn.setFocusPainted(false);
                    seatBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
                    seatBtn.setToolTipText(selectedVehicle.isSeatBooked(currentSeat)
                            ? "Booked - Click to view or cancel Seat #" + currentSeat
                            : "Open - Click to book Seat #" + currentSeat);
                    seatBtn.addActionListener(e -> handleSeatClick(selectedVehicle, currentSeat));
                    seatMapPanel.add(seatBtn);
                    seatNum++;
                } else {
                    seatMapPanel.add(new JLabel(""));
                }
            }
        }
        statusLabel.setText("Available Seats: " + selectedVehicle.getAvailableSeatsCount() + " / " + totalSeats);
        seatMapPanel.revalidate();
        seatMapPanel.repaint();
    }

    private void handleSeatClick(Vehicle vehicle, int seatNum) {
        if (vehicle.isSeatBooked(seatNum)) {
            handleCancelSeatBooking(vehicle, seatNum);
            return;
        }

        if (groupModeCheck.isSelected()) {
            if (selectedGroupSeats.contains(seatNum)) {
                selectedGroupSeats.remove(Integer.valueOf(seatNum));
            } else {
                selectedGroupSeats.add(seatNum);
            }
            updateGroupButtonText();
            renderSeatMap();
        } else {
            try {
                String passengerName = nameField.getText();
                String category = (String) categoryCombo.getSelectedItem();
                String payMethod = (String) paymentMethodCombo.getSelectedItem();
                String senderAcc = accountField.getText();
                String receiverAcc = companyAccountField.getText();

                // Validate 13 digits for CBE, 10 for Telebirr, 9 for Abyssinia
                validateAccountNumbers(payMethod, senderAcc, receiverAcc);

                String receipt = vehicle.bookSeat(seatNum, passengerName, category);

                String selectedWater = (String) waterCombo.getSelectedItem();
                String selectedFood = (String) foodCombo.getSelectedItem();
                double waterCost = extractPrice(selectedWater);
                double foodCost = extractPrice(selectedFood);
                double addOnCost = waterCost + foodCost;

                StringBuilder addOnDetails = new StringBuilder();
                if (waterCost > 0) {
                    addOnDetails.append(extractCleanName(selectedWater)).append(" (").append(waterCost).append(" ETB) ");
                }
                if (foodCost > 0) {
                    addOnDetails.append(extractCleanName(selectedFood)).append(" (").append(foodCost).append(" ETB) ");
                }

                double ticketPaid = extractTicketTotalFromReceipt(receipt);
                double grandTotal = (ticketPaid > 0 ? ticketPaid : vehicle.calculateFare()) + addOnCost;

                String txnRef = "TXN-" + (100000 + (int)(Math.random() * 900000));
                String accSummary = "Cash".equals(payMethod)
                        ? "Cash"
                        : "From: " + senderAcc.trim() + " -> To: " + receiverAcc.trim();

                if (receiptArea.getText().contains("No tickets booked yet")) {
                    receiptArea.setText("");
                }
                receiptArea.append(receipt);
                if (addOnCost > 0) {
                    receiptArea.append("  + Meal/Drink : " + addOnDetails.toString().trim() + "\n");
                    receiptArea.append(String.format("  + Refreshments : %.2f ETB\n", addOnCost));
                }
                receiptArea.append("  * Payment Via  : " + payMethod + "\n");
                if (!"Cash".equals(payMethod)) {
                    receiptArea.append("  * Sender Acc   : " + senderAcc.trim() + "\n");
                    receiptArea.append("  * Receiver Acc : " + receiverAcc.trim() + "\n");
                    receiptArea.append("  * Confirm Ref  : " + txnRef + " (VERIFIED)\n");
                }
                receiptArea.append(String.format("  = GRAND TOTAL  : %.2f ETB\n", grandTotal));
                receiptArea.append("------------------------------------------\n");

                saveBookingToDatabase(vehicle, "Seat #" + seatNum, passengerName.trim(),
                        category, payMethod, accSummary, addOnDetails.toString().trim(), grandTotal);

                String confirmMsg = "Cash".equals(payMethod)
                        ? "Ticket booked & paid in Cash!\nSeat: #" + seatNum + "\nTotal Paid: " + String.format("%.2f ETB", grandTotal)
                        : "PAYMENT CONFIRMATION NOTICE\n"
                          + "Method: " + payMethod + "\n"
                          + "From Account: " + senderAcc.trim() + "\n"
                          + "To Company Acc: " + receiverAcc.trim() + "\n"
                          + "Amount Transferred: " + String.format("%.2f ETB", grandTotal) + "\n"
                          + "Confirmation Ref: " + txnRef + "\n"
                          + "Status: CONFIRMED & SAVED TO DATABASE!";

                nameField.setText("");
                accountField.setText("");
                waterCombo.setSelectedIndex(0);
                foodCombo.setSelectedIndex(0);
                renderSeatMap();
                JOptionPane.showMessageDialog(this, confirmMsg, "Payment & Booking Confirmed", JOptionPane.INFORMATION_MESSAGE);
                checkAndInitiateDriver(vehicle);
            } catch (SeatBookingException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Booking / Validation Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleGroupBooking() {
        try {
            Vehicle vehicle = fleet.get(vehicleCombo.getSelectedIndex());
            String parentName = nameField.getText();
            String payMethod = (String) paymentMethodCombo.getSelectedItem();
            String senderAcc = accountField.getText();
            String receiverAcc = companyAccountField.getText();

            if (parentName == null || parentName.trim().isEmpty()) {
                throw new SeatBookingException("Please enter the parent/group leader's full name first!");
            }
            if (selectedGroupSeats.isEmpty()) {
                throw new SeatBookingException("Please click on the green seats to select them for the family!");
            }

            // Validate 13 digits for CBE, 10 for Telebirr, 9 for Abyssinia
            validateAccountNumbers(payMethod, senderAcc, receiverAcc);

            int totalSelected = selectedGroupSeats.size();
            String childInput = JOptionPane.showInputDialog(this,
                    "Total Seats Selected: " + totalSelected + "\nHow many CHILDREN (50% Off) are in this group?",
                    "Family / Group Breakdown", JOptionPane.QUESTION_MESSAGE);
            if (childInput == null) return;

            int childCount = Integer.parseInt(childInput.trim());
            if (childCount < 0 || childCount > totalSelected) {
                throw new SeatBookingException("Number of children must be between 0 and " + totalSelected + "!");
            }
            int adultCount = totalSelected - childCount;

            Collections.sort(selectedGroupSeats);
            String receipt = vehicle.bookSeat(selectedGroupSeats, parentName, adultCount, childCount, payMethod, senderAcc);

            String selectedWater = (String) waterCombo.getSelectedItem();
            String selectedFood = (String) foodCombo.getSelectedItem();
            double waterPrice = extractPrice(selectedWater);
            double foodPrice = extractPrice(selectedFood);
            double addOnPerPerson = waterPrice + foodPrice;

            StringBuilder addOnDetails = new StringBuilder();
            if (waterPrice > 0) addOnDetails.append(extractCleanName(selectedWater)).append(" ");
            if (foodPrice > 0) addOnDetails.append(extractCleanName(selectedFood)).append(" ");

            double totalAddOn = addOnPerPerson * totalSelected;
            double ticketTotal = extractTicketTotalFromReceipt(receipt);
            double grandTotal = ticketTotal + totalAddOn;

            String txnRef = "TXN-" + (100000 + (int)(Math.random() * 900000));
            String accSummary = "Cash".equals(payMethod)
                    ? "Cash"
                    : "From: " + senderAcc.trim() + " -> To: " + receiverAcc.trim();

            if (receiptArea.getText().contains("No tickets booked yet")) {
                receiptArea.setText("");
            }
            receiptArea.append(receipt);
            if (totalAddOn > 0) {
                receiptArea.append(String.format("  + Refreshments (%s x%d): %.2f ETB\n",
                        addOnDetails.toString().trim(), totalSelected, totalAddOn));
            }
            if (!"Cash".equals(payMethod)) {
                receiptArea.append("  * Sender Acc   : " + senderAcc.trim() + "\n");
                receiptArea.append("  * Receiver Acc : " + receiverAcc.trim() + "\n");
                receiptArea.append("  * Confirm Ref  : " + txnRef + " (VERIFIED)\n");
            }
            receiptArea.append(String.format("  = GRAND TOTAL PAID: %.2f ETB\n", grandTotal));
            receiptArea.append("------------------------------------------\n");

            String groupCategory = "Group (" + adultCount + " Adults, " + childCount + " Children)";
            saveBookingToDatabase(vehicle, selectedGroupSeats.toString(), parentName.trim(),
                    groupCategory, payMethod, accSummary, addOnDetails.toString().trim(), grandTotal);

            String confirmMsg = "Cash".equals(payMethod)
                    ? "Group booking confirmed & paid in Cash for " + totalSelected + " seats!"
                    : "GROUP PAYMENT CONFIRMATION NOTICE\n"
                      + "Method: " + payMethod + "\n"
                      + "From Account: " + senderAcc.trim() + "\n"
                      + "To Company Acc: " + receiverAcc.trim() + "\n"
                      + "Total Transferred: " + String.format("%.2f ETB", grandTotal) + "\n"
                      + "Confirmation Ref: " + txnRef + "\n"
                      + "Status: CONFIRMED & SAVED TO DATABASE!";

            selectedGroupSeats.clear();
            nameField.setText("");
            accountField.setText("");
            waterCombo.setSelectedIndex(0);
            foodCombo.setSelectedIndex(0);
            updateGroupButtonText();
            renderSeatMap();

            JOptionPane.showMessageDialog(this, confirmMsg, "Group Payment Confirmed", JOptionPane.INFORMATION_MESSAGE);
            checkAndInitiateDriver(vehicle);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid number for children!", "Input Error", JOptionPane.ERROR_MESSAGE);
        } catch (SeatBookingException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Group Validation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void checkAndInitiateDriver(Vehicle vehicle) {
        if (vehicle.getAvailableSeatsCount() == 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "ALL SEATS ARE FULL (" + vehicle.getTotalSeats() + "/" + vehicle.getTotalSeats() + ")!\n" +
                    "Vehicle: " + vehicle.getVehicleType() + "\n" +
                    "Route: " + vehicle.getRoute() + "\n\n" +
                    "System Status: DRIVER INITIATED FOR DEPARTURE.",
                    "Driver Initiated - Ready to Depart",
                    JOptionPane.WARNING_MESSAGE
            );
            receiptArea.append("\n>>> [SYSTEM ALERT]: " + vehicle.getVehicleType() + " IS FULL. DRIVER INITIATED! <<<\n\n");
        }
    }

    private void handlePassengerAssistance(String alertType) {
        Vehicle selectedVehicle = fleet.get(vehicleCombo.getSelectedIndex());
        boolean isAir = selectedVehicle.getVehicleType().toLowerCase().contains("airplane");
        String crewTarget = isAir ? "Cabin Crew & Airport Medical Team" : "Driver & Vehicle Assistant";

        String seatInput = JOptionPane.showInputDialog(
                this,
                "Enter Passenger Seat Number:",
                "In-Transit Passenger Assistance",
                JOptionPane.QUESTION_MESSAGE
        );
        if (seatInput == null || seatInput.trim().isEmpty()) return;

        if (receiptArea.getText().contains("No tickets booked yet")) {
            receiptArea.setText("");
        }

        if ("FOOD_WATER".equals(alertType)) {
            String[] urgentWaterOptions = {
                "Cold Bottled Water (+25 ETB)",
                "Room Temperature Water (+25 ETB)",
                "No Water (0 ETB)"
            };
            String chosenWater = (String) JOptionPane.showInputDialog(
                    this, "Select Water Type:", "URGENT DRINK REQUEST",
                    JOptionPane.WARNING_MESSAGE, null, urgentWaterOptions, urgentWaterOptions[0]);
            if (chosenWater == null) return;

            String[] urgentFoodOptions = {
                "Beyaynetu Platter (+120 ETB)", "Beef Tibs (+220 ETB)", "Shiro Feses (+100 ETB)",
                "Pasta with Bread (+110 ETB)", "Macaroni (+110 ETB)", "Egg Sandwich (+90 ETB)",
                "Water Only / No Food (0 ETB)"
            };
            String chosenFood = (String) JOptionPane.showInputDialog(
                    this, "Select Urgent Food Menu:", "URGENT FOOD REQUEST",
                    JOptionPane.WARNING_MESSAGE, null, urgentFoodOptions, urgentFoodOptions[0]);
            if (chosenFood == null) return;

            double totalOrderCost = extractPrice(chosenWater) + extractPrice(chosenFood);
            String msg = "URGENT IN-TRANSIT FOOD & WATER ORDER!\n" +
                    "Vehicle: " + selectedVehicle.getVehicleType() + " [" + selectedVehicle.getPlateNumber() + "]\n" +
                    "Seat No: #" + seatInput.trim() + "\n" +
                    "Drink Order: " + chosenWater + "\n" +
                    "Food Order: " + chosenFood + "\n" +
                    String.format("Total Order Cost: %.2f ETB\n", totalOrderCost) +
                    "Alert Sent To: " + crewTarget;

            JOptionPane.showMessageDialog(this, msg, "URGENT ORDER SENT TO CREW", JOptionPane.WARNING_MESSAGE);
            receiptArea.append("\n>>> [URGENT ORDER] Seat #" + seatInput.trim() + "\n"
                    + "    Item : " + chosenWater + " + " + chosenFood + "\n"
                    + String.format("    Total: %.2f ETB -> Sent to %s <<<\n", totalOrderCost, crewTarget));

            saveAlertToDatabase(selectedVehicle, seatInput.trim(), "FOOD_WATER", chosenWater + " + " + chosenFood, totalOrderCost);

        } else if ("RESTROOM".equals(alertType)) {
            String msg = "RESTROOM STOP REQUEST!\n" +
                    "Vehicle: " + selectedVehicle.getVehicleType() + " [" + selectedVehicle.getPlateNumber() + "]\n" +
                    "Seat No: #" + seatInput.trim() + "\n" +
                    "Alert Sent To: " + crewTarget;

            JOptionPane.showMessageDialog(this, msg, "Restroom Alert Sent", JOptionPane.INFORMATION_MESSAGE);
            receiptArea.append("\n>>> [RESTROOM ALERT] Seat #" + seatInput.trim() + " -> Sent to " + crewTarget + " <<<\n");

            saveAlertToDatabase(selectedVehicle, seatInput.trim(), "RESTROOM", "Restroom stop requested", 0.0);

        } else if ("MEDICAL".equals(alertType)) {
            String[] symptoms = {
                "Dizziness / Fainting (First Aid Only - FREE / 0 ETB)",
                "Nausea / Vomiting (Basic Medication - 150 ETB)",
                "Breathing Difficulty (Oxygen & Priority Care - 400 ETB)",
                "Severe Pain / Clinic Stop Referral (Emergency Fee - 500 ETB)"
            };
            String symptom = (String) JOptionPane.showInputDialog(
                    this, "Select Medical Condition & Service Fee:", "URGENT MEDICAL REPORT & FEE NOTICE",
                    JOptionPane.ERROR_MESSAGE, null, symptoms, symptoms[0]);
            if (symptom == null) return;

            String feeInfo = "0 ETB (Free First Aid)";
            double feeAmount = 0.0;
            if (symptom.contains("150 ETB")) { feeInfo = "150.0 ETB"; feeAmount = 150.0; }
            else if (symptom.contains("400 ETB")) { feeInfo = "400.0 ETB"; feeAmount = 400.0; }
            else if (symptom.contains("500 ETB")) { feeInfo = "500.0 ETB"; feeAmount = 500.0; }

            String msg = "URGENT MEDICAL EMERGENCY REPORTED!\n" +
                    "Vehicle: " + selectedVehicle.getVehicleType() + " [" + selectedVehicle.getPlateNumber() + "]\n" +
                    "Seat No: #" + seatInput.trim() + "\n" +
                    "Condition: " + symptom + "\n" +
                    "Estimated Medical Fee: " + feeInfo + "\n" +
                    "Alert Sent To: " + crewTarget;

            JOptionPane.showMessageDialog(this, msg, "URGENT MEDICAL ALERT & FEE SENT", JOptionPane.ERROR_MESSAGE);
            receiptArea.append("\n>>> [MEDICAL EMERGENCY] Seat #" + seatInput.trim() + "\n"
                    + "    Condition: " + symptom + "\n"
                    + "    Medical Fee: " + feeInfo + " -> " + crewTarget + " <<<\n");

            saveAlertToDatabase(selectedVehicle, seatInput.trim(), "MEDICAL", symptom, feeAmount);
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.put("Button.arc", 16);
            UIManager.put("Component.arc", 12);
            UIManager.put("TextComponent.arc", 12);
            Class<?> flatLafClass = Class.forName("com.formdev.flatlaf.FlatLightLaf");
            UIManager.setLookAndFeel((LookAndFeel) flatLafClass.getDeclaredConstructor().newInstance());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            new TransportManagmentSystem().setVisible(true);
        });
    }
}