import java.sql.*;

public class CheckDb {
    public static void main(String[] args) {
        String url = "jdbc:postgresql://localhost:5432/physiocare";
        String user = "postgres";
        String password = "admin";

        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("PostgreSQL JDBC driver not found: " + e.getMessage());
            return;
        }

        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            System.out.println("Connected to database successfully!");
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM flyway_schema_history ORDER BY installed_rank")) {
                System.out.println("\n=== flyway_schema_history ===");
                while (rs.next()) {
                    System.out.printf("Version: %s, Description: %s, Type: %s, Script: %s, Checksum: %s, Installed: %s, Success: %s%n",
                        rs.getString("version"), rs.getString("description"), rs.getString("type"),
                        rs.getString("script"), rs.getString("checksum"), rs.getTimestamp("installed_on"), rs.getBoolean("success"));
                }
            } catch (SQLException e) {
                System.out.println("flyway_schema_history table does not exist: " + e.getMessage());
            }
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT id, username, email, password_hash, role_id, clinic_id, active FROM users")) {
                System.out.println("\n=== users ===");
                boolean hasRows = false;
                while (rs.next()) {
                    hasRows = true;
                    System.out.printf("ID: %d, Username: %s, Email: %s, Hash: %s, Role: %s, Clinic: %s, Active: %s%n",
                        rs.getLong("id"), rs.getString("username"), rs.getString("email"),
                        rs.getString("password_hash"), rs.getString("role_id"), rs.getString("clinic_id"), rs.getBoolean("active"));
                }
                if (!hasRows) {
                    System.out.println("(empty)");
                }
            } catch (SQLException e) {
                System.out.println("users table error: " + e.getMessage());
            }
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM clinics")) {
                System.out.println("\n=== clinics ===");
                boolean hasRows = false;
                while (rs.next()) {
                    hasRows = true;
                    System.out.printf("ID: %d, Name: %s, Code: %s%n",
                        rs.getLong("id"), rs.getString("name"), rs.getString("code"));
                }
                if (!hasRows) {
                    System.out.println("(empty)");
                }
            } catch (SQLException e) {
                System.out.println("clinics table error: " + e.getMessage());
            }
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM roles")) {
                System.out.println("\n=== roles ===");
                boolean hasRows = false;
                while (rs.next()) {
                    hasRows = true;
                    System.out.printf("ID: %d, Code: %s, Name: %s%n",
                        rs.getLong("id"), rs.getString("code"), rs.getString("name"));
                }
                if (!hasRows) {
                    System.out.println("(empty)");
                }
            } catch (SQLException e) {
                System.out.println("roles table error: " + e.getMessage());
            }
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM permissions")) {
                System.out.println("\n=== permissions ===");
                boolean hasRows = false;
                while (rs.next()) {
                    hasRows = true;
                    System.out.printf("ID: %d, Code: %s, Module: %s%n",
                        rs.getLong("id"), rs.getString("code"), rs.getString("module"));
                }
                if (!hasRows) {
                    System.out.println("(empty)");
                }
            } catch (SQLException e) {
                System.out.println("permissions table error: " + e.getMessage());
            }
            
        } catch (SQLException e) {
            System.err.println("Connection failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
