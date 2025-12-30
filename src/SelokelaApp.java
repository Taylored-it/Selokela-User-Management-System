import org.apache.poi.xwpf.usermodel.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.FileOutputStream;
import java.sql.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.regex.Pattern;

public class SelokelaApp {
    static final String DB_URL = "jdbc:mysql://localhost:3306/selokela"; 
    static final String USER = "root"; 
    static final String PASS = "mistery072@M";

    static JFrame loginFrame, homeFrame, addUserFrame, manageUserFrame, editUserFrame, deleteUserFrame;
    static JTextField loginSurnameField;
    static JPasswordField loginPasswordField;
    static JTable userTable;
    static DefaultTableModel tableModel;
    static int selectedUserId = -1;

    public static void main(String[] args) {
        createDatabaseAndTables();
        showLoginPage();
    }

    public static void createDatabaseAndTables() {
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/", "root", PASS);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS selokela");
        } catch (Exception e) { e.printStackTrace(); }

        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS Users (UserID INT AUTO_INCREMENT PRIMARY KEY, Password VARCHAR(20) NOT NULL)");
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS UserDetails (UserDetailsID INT AUTO_INCREMENT PRIMARY KEY, UserID INT, FirstName VARCHAR(50) NOT NULL, LastName VARCHAR(50) NOT NULL, DateOfBirth DATE NOT NULL, Province VARCHAR(20) NOT NULL, Gender VARCHAR(6) NOT NULL, Facilitator BIT NOT NULL, FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE)");
            
            
            insertSuperUser(stmt);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static void insertSuperUser(Statement stmt) throws SQLException {
        // Check if super-user already exists
        ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM Users WHERE Password = 'admin123'");
        if (rs.next() && rs.getInt(1) == 0) {
            stmt.executeUpdate("INSERT INTO Users(Password) VALUES ('admin123')");
            stmt.executeUpdate("INSERT INTO UserDetails(UserID, FirstName, LastName, DateOfBirth, Province, Gender, Facilitator) VALUES (1, 'Super', 'Admin', '1990-01-01', 'Gauteng', 'Male', 1)");
        }
    }

    public static void showLoginPage() {
        loginFrame = new JFrame("Log In 🔐");
        loginFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        loginFrame.setSize(300, 200);
        loginFrame.setLayout(new GridLayout(4, 2));

        loginFrame.add(new JLabel("Surname:"));
        loginSurnameField = new JTextField();
        loginFrame.add(loginSurnameField);

        loginFrame.add(new JLabel("Password:"));
        loginPasswordField = new JPasswordField();
        loginFrame.add(loginPasswordField);

        JButton loginBtn = new JButton("Login");
        loginBtn.addActionListener(e -> {
            String surname = loginSurnameField.getText();
            String password = new String(loginPasswordField.getPassword());

            if (surname.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(loginFrame, "Uh-oh! You forgot your surname or password", "Error", JOptionPane.ERROR_MESSAGE);
            } else {
                if (authenticate(surname, password)) {
                    loginFrame.dispose();
                    showHomePage();
                } else {
                    JOptionPane.showMessageDialog(loginFrame, "Nope. Try again! Wrong credentials", "Login Failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        loginFrame.add(loginBtn);
        loginFrame.setVisible(true);
    }

    public static boolean authenticate(String surname, String password) {
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS);
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM UserDetails ud JOIN Users u ON ud.UserID = u.UserID WHERE ud.LastName = ? AND u.Password = ?")) {
            ps.setString(1, surname);
            ps.setString(2, password);
            return ps.executeQuery().next();
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public static void showHomePage() {
        homeFrame = new JFrame("Home 🏠");
        homeFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        homeFrame.setSize(600, 400);
        homeFrame.setLayout(new BorderLayout());

        // Create menu bar as specified
        JMenuBar menuBar = new JMenuBar();
        
        JMenuItem homeItem = new JMenuItem("Home");
        homeItem.addActionListener(e -> showHomePage());
        menuBar.add(homeItem);

        JMenuItem addItem = new JMenuItem("Add");
        addItem.addActionListener(e -> showAddUserPage());
        menuBar.add(addItem);

        JMenuItem manageItem = new JMenuItem("Manage");
        manageItem.addActionListener(e -> showManageUsersPage());
        menuBar.add(manageItem);

        JMenuItem logout = new JMenuItem("Logout");
        logout.addActionListener(e -> {
            homeFrame.dispose();
            showLoginPage();
        });
        menuBar.add(logout);

        homeFrame.setJMenuBar(menuBar);

        // Add welcome message and image as required
        JPanel contentPanel = new JPanel(new BorderLayout());
        
        JLabel welcomeLabel = new JLabel("<html><center><h1>Welcome to Selokela User Management System!</h1><br>Manage your users efficiently with our comprehensive system.</center></html>");
        welcomeLabel.setHorizontalAlignment(JLabel.CENTER);
        contentPanel.add(welcomeLabel, BorderLayout.CENTER);

        // Add a placeholder for an image (you would replace this with actual image)
        JLabel imageLabel = new JLabel("📊 User Management System 📊");
        imageLabel.setHorizontalAlignment(JLabel.CENTER);
        imageLabel.setFont(new Font("Arial", Font.BOLD, 24));
        contentPanel.add(imageLabel, BorderLayout.SOUTH);

        homeFrame.add(contentPanel, BorderLayout.CENTER);
        homeFrame.setVisible(true);
    }

    public static void showAddUserPage() {
        addUserFrame = new JFrame("Add User ➕");
        addUserFrame.setSize(400, 500);
        addUserFrame.setLayout(new BorderLayout());

        // Add menu bar
        addUserFrame.setJMenuBar(createMenuBar());

        JPanel formPanel = new JPanel(new GridLayout(9, 2));

        JTextField fname = new JTextField();
        JTextField lname = new JTextField();
        
        // Date picker implementation 
        JTextField dob = new JTextField();
        dob.setToolTipText("dd/MM/yyyy format");
        
        JComboBox<String> province = new JComboBox<>(new String[]{
            "Mpumalanga", "Gauteng", "Limpopo", "KwaZulu-Natal", 
            "Free State", "Eastern Cape", "Western Cape", "North West", "Northern Cape"
        });
        
        JComboBox<String> gender = new JComboBox<>(new String[]{"Male", "Female"});
        
        JRadioButton yes = new JRadioButton("Yes");
        JRadioButton no = new JRadioButton("No");
        ButtonGroup group = new ButtonGroup();
        group.add(yes);
        group.add(no);
        no.setSelected(true);
        
        JTextField password = new JTextField();

        formPanel.add(new JLabel("First Name:")); formPanel.add(fname);
        formPanel.add(new JLabel("Last Name:")); formPanel.add(lname);
        formPanel.add(new JLabel("DOB (dd/MM/yyyy):")); formPanel.add(dob);
        formPanel.add(new JLabel("Province:")); formPanel.add(province);
        formPanel.add(new JLabel("Gender:")); formPanel.add(gender);
        formPanel.add(new JLabel("Facilitator:")); 
        JPanel radioPanel = new JPanel(new FlowLayout());
        radioPanel.add(yes); radioPanel.add(no);
        formPanel.add(radioPanel);
        formPanel.add(new JLabel("Password:")); formPanel.add(password);

        JButton save = new JButton("Save");
        save.addActionListener(e -> {
            // Input validation
            if (fname.getText().trim().isEmpty() || lname.getText().trim().isEmpty() || 
                dob.getText().trim().isEmpty() || password.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(addUserFrame, "Please fill in all fields.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            if (!DateValidator.isValidDate(dob.getText())) {
                JOptionPane.showMessageDialog(addUserFrame, "Invalid date! Use dd/MM/yyyy format only.", "Date Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
                conn.setAutoCommit(false);
                
                PreparedStatement ps1 = conn.prepareStatement("INSERT INTO Users(Password) VALUES (?)", Statement.RETURN_GENERATED_KEYS);
                ps1.setString(1, password.getText());
                ps1.executeUpdate();
                ResultSet rs = ps1.getGeneratedKeys();
                int userID = 0; 
                if (rs.next()) userID = rs.getInt(1);

                PreparedStatement ps2 = conn.prepareStatement("INSERT INTO UserDetails(UserID, FirstName, LastName, DateOfBirth, Province, Gender, Facilitator) VALUES (?, ?, ?, ?, ?, ?, ?)");
                ps2.setInt(1, userID);
                ps2.setString(2, fname.getText().trim());
                ps2.setString(3, lname.getText().trim());
                ps2.setDate(4, convertToSqlDate(dob.getText()));
                ps2.setString(5, (String) province.getSelectedItem());
                ps2.setString(6, (String) gender.getSelectedItem());
                ps2.setBoolean(7, yes.isSelected());
                ps2.executeUpdate();

                conn.commit();
                JOptionPane.showMessageDialog(addUserFrame, "User added successfully.");
                
                // Clear form fields
                fname.setText("");
                lname.setText("");
                dob.setText("");
                password.setText("");
                no.setSelected(true);
                
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(addUserFrame, "Something went wrong\nError: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        formPanel.add(save);
        addUserFrame.add(formPanel, BorderLayout.CENTER);
        addUserFrame.setVisible(true);
    }

    // Create reusable menu bar
    private static JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        
        JMenuItem homeItem = new JMenuItem("Home");
        homeItem.addActionListener(e -> showHomePage());
        menuBar.add(homeItem);

        JMenuItem addItem = new JMenuItem("Add");
        addItem.addActionListener(e -> showAddUserPage());
        menuBar.add(addItem);

        JMenuItem manageItem = new JMenuItem("Manage");
        manageItem.addActionListener(e -> showManageUsersPage());
        menuBar.add(manageItem);

        return menuBar;
    }

    public static void showManageUsersPage() {
        if (manageUserFrame != null) {
            manageUserFrame.dispose();
        }
        
        manageUserFrame = new JFrame("Manage Users 🛠️");
        manageUserFrame.setSize(900, 500);
        manageUserFrame.setLayout(new BorderLayout());

        // Add menu bar
        manageUserFrame.setJMenuBar(createMenuBar());

        // Create table with Edit and Delete buttons as specified
        tableModel = new DefaultTableModel(new String[]{"Edit", "Delete", "Name", "Date of Birth", "Province", "Gender", "Facilitator"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0 || column == 1; // Only Edit and Delete buttons are editable
            }
        };
        
        userTable = new JTable(tableModel);
        
        // Add button columns
        userTable.getColumn("Edit").setCellRenderer(new ButtonRenderer());
        userTable.getColumn("Edit").setCellEditor(new ButtonEditor(new JTextField(), "Edit"));
        userTable.getColumn("Delete").setCellRenderer(new ButtonRenderer());
        userTable.getColumn("Delete").setCellEditor(new ButtonEditor(new JTextField(), "Delete"));
        
        refreshUserTable();

        JTextField searchField = new JTextField(15);
        JButton searchBtn = new JButton("Search by Last Name");
        searchBtn.addActionListener(e -> searchUser(searchField.getText()));

        JButton exportBtn = new JButton("MS Word");
        exportBtn.addActionListener(e -> exportToWord());

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> refreshUserTable());

        JPanel bottomPanel = new JPanel(new FlowLayout());
        bottomPanel.add(new JLabel("Search:")); 
        bottomPanel.add(searchField); 
        bottomPanel.add(searchBtn);
        bottomPanel.add(exportBtn);
        bottomPanel.add(refreshBtn);

        manageUserFrame.add(new JScrollPane(userTable), BorderLayout.CENTER);
        manageUserFrame.add(bottomPanel, BorderLayout.SOUTH);
        manageUserFrame.setVisible(true);
    }

    // Store user IDs to map table rows to actual database IDs
    static java.util.List<Integer> userDetailIds = new java.util.ArrayList<>();

    public static void refreshUserTable() {
        tableModel.setRowCount(0);
        userDetailIds.clear();
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM UserDetails ORDER BY UserDetailsID")) {
            while (rs.next()) {
                userDetailIds.add(rs.getInt("UserDetailsID")); // Store actual ID
                tableModel.addRow(new Object[]{
                    "Edit",   // Button text
                    "Delete", // Button text
                    rs.getString("FirstName") + " " + rs.getString("LastName"),
                    rs.getDate("DateOfBirth"),
                    rs.getString("Province"),
                    rs.getString("Gender"),
                    rs.getBoolean("Facilitator") ? "Yes" : "No"
                });
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // Separate EditUser window as specified
    public static void showEditUserPage(int row) {
        if (editUserFrame != null) {
            editUserFrame.dispose();
        }
        
        editUserFrame = new JFrame("Edit User ✏️");
        editUserFrame.setSize(400, 300);
        editUserFrame.setLayout(new BorderLayout());

        // Add menu bar
        editUserFrame.setJMenuBar(createMenuBar());

        // Get the actual UserDetailsID from our stored list
        int userDetailsId = userDetailIds.get(row);
        
        // Get current user details from database
        String firstName = "";
        String lastName = "";
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS);
             PreparedStatement ps = conn.prepareStatement("SELECT FirstName, LastName FROM UserDetails WHERE UserDetailsID = ?")) {
            ps.setInt(1, userDetailsId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                firstName = rs.getString("FirstName");
                lastName = rs.getString("LastName");
            }
        } catch (Exception e) { e.printStackTrace(); }

        JPanel formPanel = new JPanel(new GridLayout(3, 2));
        
        JTextField fnField = new JTextField(firstName);
        JTextField lnField = new JTextField(lastName);

        formPanel.add(new JLabel("First Name:")); 
        formPanel.add(fnField);
        formPanel.add(new JLabel("Last Name:")); 
        formPanel.add(lnField);

        JButton saveBtn = new JButton("Save");
        saveBtn.addActionListener(e -> {
            String updatedFirstName = fnField.getText().trim();
            String updatedLastName = lnField.getText().trim();

            if (updatedFirstName.isEmpty() || updatedLastName.isEmpty()) {
                JOptionPane.showMessageDialog(editUserFrame, "Please fill in all fields!", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
                PreparedStatement ps = conn.prepareStatement("UPDATE UserDetails SET FirstName = ?, LastName = ? WHERE UserDetailsID = ?");
                ps.setString(1, updatedFirstName);
                ps.setString(2, updatedLastName);
                ps.setInt(3, userDetailsId); // Use the actual UserDetailsID
                
                int rowsAffected = ps.executeUpdate();
                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(editUserFrame, "User updated successfully! 🎉", "Success", JOptionPane.INFORMATION_MESSAGE);
                    refreshUserTable();
                    editUserFrame.dispose();
                } else {
                    JOptionPane.showMessageDialog(editUserFrame, "Update failed. Try again.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(editUserFrame, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        formPanel.add(saveBtn);
        editUserFrame.add(formPanel, BorderLayout.CENTER);
        editUserFrame.setVisible(true);
    }

    // Separate DeleteUser window as specified
    public static void showDeleteUserPage(int row) {
        if (deleteUserFrame != null) {
            deleteUserFrame.dispose();
        }
        
        deleteUserFrame = new JFrame("Delete User 🗑️");
        deleteUserFrame.setSize(400, 200);
        deleteUserFrame.setLayout(new BorderLayout());

        // Add menu bar
        deleteUserFrame.setJMenuBar(createMenuBar());

        // Get the actual UserDetailsID from our stored list
        int userDetailsId = userDetailIds.get(row);
        
        // Get current user details from database
        String firstName = "";
        String lastName = "";
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS);
             PreparedStatement ps = conn.prepareStatement("SELECT FirstName, LastName FROM UserDetails WHERE UserDetailsID = ?")) {
            ps.setInt(1, userDetailsId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                firstName = rs.getString("FirstName");
                lastName = rs.getString("LastName");
            }
        } catch (Exception e) { e.printStackTrace(); }

        JPanel contentPanel = new JPanel(new GridLayout(3, 1));
        contentPanel.add(new JLabel("First Name: " + firstName));
        contentPanel.add(new JLabel("Last Name: " + lastName));
        contentPanel.add(new JLabel("Are you sure you want to delete this user?"));

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton yesBtn = new JButton("Yes");
        JButton noBtn = new JButton("No");

        yesBtn.addActionListener(e -> {
            try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
                conn.setAutoCommit(false);
                
                // Get UserID first
                PreparedStatement getUser = conn.prepareStatement("SELECT UserID FROM UserDetails WHERE UserDetailsID = ?");
                getUser.setInt(1, userDetailsId);
                ResultSet rs = getUser.executeQuery();
                int userIdFromUsers = 0;
                if (rs.next()) {
                    userIdFromUsers = rs.getInt("UserID");
                } else {
                    JOptionPane.showMessageDialog(deleteUserFrame, "User not found in database!", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                try {
                    // First, disable foreign key checks temporarily
                    Statement stmt = conn.createStatement();
                    stmt.execute("SET FOREIGN_KEY_CHECKS = 0");
                    
                    // Delete from UserDetails first
                    PreparedStatement ps1 = conn.prepareStatement("DELETE FROM UserDetails WHERE UserDetailsID = ?");
                    ps1.setInt(1, userDetailsId);
                    int deletedDetails = ps1.executeUpdate();
                    
                    // Delete from Users table
                    PreparedStatement ps2 = conn.prepareStatement("DELETE FROM Users WHERE UserID = ?");
                    ps2.setInt(1, userIdFromUsers);
                    int deletedUsers = ps2.executeUpdate();
                    
                    // Re-enable foreign key checks
                    stmt.execute("SET FOREIGN_KEY_CHECKS = 1");
                    
                    if (deletedDetails > 0 && deletedUsers > 0) {
                        conn.commit();
                        JOptionPane.showMessageDialog(deleteUserFrame, "User deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                        refreshUserTable();
                        deleteUserFrame.dispose();
                    } else {
                        conn.rollback();
                        JOptionPane.showMessageDialog(deleteUserFrame, "Failed to delete user. Records affected: Details=" + deletedDetails + ", Users=" + deletedUsers, "Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (SQLException sqlEx) {
                    conn.rollback();
                    try {
                        PreparedStatement cascadeDelete = conn.prepareStatement("DELETE FROM Users WHERE UserID = ?");
                        cascadeDelete.setInt(1, userIdFromUsers);
                        int deleted = cascadeDelete.executeUpdate();
                        
                        if (deleted > 0) {
                            conn.commit();
                            JOptionPane.showMessageDialog(deleteUserFrame, "User deleted successfully! 👻", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                            refreshUserTable();
                            deleteUserFrame.dispose();
                        } else {
                            conn.rollback();
                            throw sqlEx; // Re-throw original exception
                        }
                    } catch (SQLException cascadeEx) {
                        conn.rollback();
                        throw sqlEx; // Re-throw original exception
                    }
                }
            } catch (Exception ex) { 
                ex.printStackTrace(); 
                JOptionPane.showMessageDialog(deleteUserFrame, "Error deleting user: " + ex.getMessage() + "\n\nTip: Check if this user is referenced by other records.", "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        noBtn.addActionListener(e -> {
            deleteUserFrame.dispose();
            // Navigate back to ManageUser as specified
        });

        buttonPanel.add(yesBtn);
        buttonPanel.add(noBtn);

        deleteUserFrame.add(contentPanel, BorderLayout.CENTER);
        deleteUserFrame.add(buttonPanel, BorderLayout.SOUTH);
        deleteUserFrame.setVisible(true);
    }

    public static void searchUser(String lastName) {
        if (lastName.trim().isEmpty()) {
            refreshUserTable();
            return;
        }
        
        tableModel.setRowCount(0);
        userDetailIds.clear();
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS);
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM UserDetails WHERE LastName LIKE ? ORDER BY UserDetailsID")) {
            ps.setString(1, "%" + lastName + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                userDetailIds.add(rs.getInt("UserDetailsID")); // Store actual ID
                tableModel.addRow(new Object[]{
                    "Edit",
                    "Delete",
                    rs.getString("FirstName") + " " + rs.getString("LastName"),
                    rs.getDate("DateOfBirth"),
                    rs.getString("Province"),
                    rs.getString("Gender"),
                    rs.getBoolean("Facilitator") ? "Yes" : "No"
                });
            }
            if (tableModel.getRowCount() == 0) {
                JOptionPane.showMessageDialog(manageUserFrame, "No users found with that last name. Try again:", "Search Results", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void exportToWord() {
        try {
            XWPFDocument doc = new XWPFDocument();
            XWPFParagraph title = doc.createParagraph();
            title.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun run = title.createRun();
            run.setText("User Details Report");
            run.setBold(true);
            run.setFontSize(20);

            doc.createParagraph();

            XWPFTable table = doc.createTable();
            XWPFTableRow header = table.getRow(0);
            
            // Skip Edit and Delete columns as specified
            String[] headers = {"Name", "Date of Birth", "Province", "Gender", "Facilitator"};
            for (int i = 0; i < headers.length; i++) {
                if (i > 0) header.addNewTableCell();
                XWPFTableCell cell = header.getCell(i);
                cell.setText(headers[i]);
                XWPFParagraph cellPara = cell.getParagraphs().get(0);
                XWPFRun cellRun = cellPara.getRuns().get(0);
                cellRun.setBold(true);
            }

            // Add data rows, skip Edit and Delete columns
            for (int row = 0; row < tableModel.getRowCount(); row++) {
                XWPFTableRow tableRow = table.createRow();
                for (int col = 2; col < tableModel.getColumnCount(); col++) { // Start from column 2 to skip Edit and Delete
                    Object value = tableModel.getValueAt(row, col);
                    tableRow.getCell(col - 2).setText(value != null ? value.toString() : "");
                }
            }

            // Generate unique filename with timestamp to avoid conflicts
            String timestamp = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date());
            String filePath = "UserDetailsReport_" + timestamp + ".docx";
            
            // Check if file exists and create alternative name if needed
            File file = new File(filePath);
            int counter = 1;
            while (file.exists()) {
                filePath = "UserDetailsReport_" + timestamp + "_(" + counter + ").docx";
                file = new File(filePath);
                counter++;
            }
            
            FileOutputStream out = new FileOutputStream(filePath);
            doc.write(out);
            out.close();
            doc.close();

            // Ask user if they want to open the file
            int choice = JOptionPane.showConfirmDialog(manageUserFrame, 
                "Export successful!\n\nFile saved as: " + filePath + "\n\nDo you want to open it now?", 
                "Export Complete", 
                JOptionPane.YES_NO_OPTION,
                JOptionPane.INFORMATION_MESSAGE);
                
            if (choice == JOptionPane.YES_OPTION) {
                try {
                    Desktop.getDesktop().open(new File(filePath));
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(manageUserFrame, 
                        "File exported successfully but couldn't open automatically.\n" +
                        "Please manually open: " + filePath, 
                        "Export Complete", 
                        JOptionPane.INFORMATION_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(manageUserFrame, 
                    "File exported successfully to: " + filePath, 
                    "Export Complete", 
                    JOptionPane.INFORMATION_MESSAGE);
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            String errorMsg = "Failed to export to Word 😢\n\nError: " + e.getMessage();
            
            // Provide specific guidance for common errors
            if (e.getMessage().contains("being used by another process")) {
                errorMsg += "\n\nTip: Close any open Word documents and try again.";
            } else if (e.getMessage().contains("Access is denied")) {
                errorMsg += "\n\nTip: Make sure you have write permissions to the current directory.";
            }
            
            JOptionPane.showMessageDialog(manageUserFrame, errorMsg, "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static java.sql.Date convertToSqlDate(String dateStr) {
        try {
            SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");
            java.util.Date utilDate = formatter.parse(dateStr);
            return new java.sql.Date(utilDate.getTime());
        } catch (ParseException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Button renderer for table buttons
    static class ButtonRenderer extends JButton implements javax.swing.table.TableCellRenderer {
        public ButtonRenderer() {
            setOpaque(true);
        }

        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            setText((value == null) ? "" : value.toString());
            return this;
        }
    }

    // Button editor for table buttons
    static class ButtonEditor extends DefaultCellEditor {
        protected JButton button;
        private String label;
        private boolean isPushed;
        private String buttonType;
        private int currentRow;

        public ButtonEditor(JTextField textField, String buttonType) {
            super(textField);
            this.buttonType = buttonType;
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    fireEditingStopped();
                }
            });
        }

        public Component getTableCellEditorComponent(JTable table, Object value,
                boolean isSelected, int row, int column) {
            label = (value == null) ? "" : value.toString();
            button.setText(label);
            isPushed = true;
            currentRow = row;
            return button;
        }

        public Object getCellEditorValue() {
            if (isPushed) {
                if ("Edit".equals(buttonType)) {
                    showEditUserPage(currentRow);
                } else if ("Delete".equals