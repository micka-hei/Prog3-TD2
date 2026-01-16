import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;


public class DBConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/restaurant_db";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    @org.jetbrains.annotations.Nullable
    public static Connection connection() {
        try {
            Class.forName("org.postgresql.Driver");
            String url = System.getenv("JDBC_URL");
            String user = System.getenv("USERNAME");
            String password = System.getenv("PASSWORD");

            if (url == null || user == null || password == null) {
                throw new RuntimeException("Variables d'environnement manquantes !");
            }

            Connection conn = DriverManager.getConnection(url, user, password);
            System.out.println("Connexion réussie à PostgreSQL !");
            return conn;

        } catch (ClassNotFoundException e) {
            System.out.println("Erreur : Driver PostgreSQL non trouvé");
            e.printStackTrace();
            return null;
        } catch (SQLException e) {
            System.out.println("Erreur de connexion à la base de données");
            e.printStackTrace();
            return null;
        }
    }

    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
                System.out.println("Connexion fermée");
            } catch (SQLException e) {
                System.out.println("Erreur lors de la fermeture");
                e.printStackTrace();
            }
        }
    }

    public Connection getConnection() throws SQLException {
        try {
            // Charger le driver JDBC
            Class.forName("com.mysql.cj.jdbc.Driver");

            // Établir et retourner la connexion
            return DriverManager.getConnection(URL, USER, PASSWORD);

        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver JDBC non trouvé", e);
        }
    }
}