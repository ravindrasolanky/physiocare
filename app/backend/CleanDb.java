import java.sql.*;

public class CleanDb {
    public static void main(String[] args) {
        String url = "jdbc:postgresql://localhost:5432/physiocare";
        String user = "postgres";
        String password = "admin";
        
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            Statement stmt = conn.createStatement();
            
            stmt.execute("DROP TABLE IF EXISTS refresh_tokens CASCADE");
            stmt.execute("DROP TABLE IF EXISTS user_permissions CASCADE");
            stmt.execute("DROP TABLE IF EXISTS role_permissions CASCADE");
            stmt.execute("DROP TABLE IF EXISTS roles CASCADE");
            stmt.execute("DROP TABLE IF EXISTS permissions CASCADE");
            stmt.execute("DROP TABLE IF EXISTS users CASCADE");
            stmt.execute("DROP TABLE IF EXISTS clinics CASCADE");
            stmt.execute("DROP TABLE IF EXISTS flyway_schema_history CASCADE");
            
            System.out.println("Tables dropped successfully!");
            
        } catch (SQLException e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
