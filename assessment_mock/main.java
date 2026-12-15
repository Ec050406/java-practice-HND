import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

class Main {
    private static final String DEFAULT_DB_URL = "jdbc:mariadb://localhost:3306/flight_booking";
    private static final Table[] TABLES = {
        new Table("Route", "routeID",
            "departFrom", "arriveAt", "midStopOne", "midStopTwo"),
        new Table("Flight", "flightID",
            "departureDate", "departureTime", "arrivalDate", "arrivalTime",
            "capacity", "routeID"),
        new Table("Customer", "customerID",
            "forename", "surname", "street", "town", "postcode"),
        new Table("Booking", "bookingNo",
            "adultTicket", "childTicket", "concessionTicket", "customerID", "flightID")
    };

    public static void main(String[] args) {
        String user = System.getenv("DB_USER");
        if (user == null || user.trim().isEmpty()) {
            System.err.println("Set the DB_USER environment variable before starting the menu.");
            return;
        }

        String url = System.getenv("DB_URL");
        if (url == null || url.trim().isEmpty()) {
            url = DEFAULT_DB_URL;
        }

        String password = System.getenv("DB_PASSWORD");
        if (password == null) {
            password = "";
        }

        try (Connection connection = DriverManager.getConnection(url, user, password);
             Scanner input = new Scanner(System.in)) {
            System.out.println("Connected to the flight booking database.");
            runMenu(connection, input);
        } catch (SQLException e) {
            System.err.println("Could not connect to MariaDB: " + e.getMessage());
        }
    }

    private static void runMenu(Connection connection, Scanner input) {
        boolean running = true;
        while (running) {
            System.out.println("\nFlight Booking Database");
            System.out.println("1. Read records");
            System.out.println("2. Edit a field");
            System.out.println("3. Delete a record");
            System.out.println("0. Exit");

            int choice = readInt(input, "Choose an option: ");
            try {
                switch (choice) {
                    case 1:
                        readRecords(connection, input);
                        break;
                    case 2:
                        editRecord(connection, input);
                        break;
                    case 3:
                        deleteRecord(connection, input);
                        break;
                    case 0:
                        running = false;
                        break;
                    default:
                        System.out.println("Choose 0, 1, 2, or 3.");
                }
            } catch (SQLException e) {
                System.err.println("Database operation failed: " + e.getMessage());
            }
        }
        System.out.println("Goodbye.");
    }

    private static void readRecords(Connection connection, Scanner input) throws SQLException {
        Table table = chooseTable(input);
        if (table == null) {
            return;
        }

        String sql = "SELECT * FROM " + quote(table.name);
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            boolean found = false;
            while (results.next()) {
                found = true;
                printRecord(results, table);
            }
            if (!found) {
                System.out.println("No records found in " + table.name + ".");
            }
        }
    }

    private static void editRecord(Connection connection, Scanner input) throws SQLException {
        Table table = chooseTable(input);
        if (table == null) {
            return;
        }

        System.out.print("Enter " + table.primaryKey + " of the record to edit: ");
        String key = input.nextLine().trim();
        if (!showRecord(connection, table, key)) {
            System.out.println("No matching record found.");
            return;
        }

        System.out.println("Choose a field to edit:");
        for (int i = 1; i < table.columns.length; i++) {
            System.out.println(i + ". " + table.columns[i]);
        }
        int fieldChoice = readInt(input, "Field number: ");
        if (fieldChoice < 1 || fieldChoice >= table.columns.length) {
            System.out.println("Invalid field number.");
            return;
        }

        String column = table.columns[fieldChoice];
        System.out.print("New value for " + column + ": ");
        String value = input.nextLine();

        String sql = "UPDATE " + quote(table.name) + " SET " + quote(column)
            + " = ? WHERE " + quote(table.primaryKey) + " = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            statement.setString(2, key);
            int updated = statement.executeUpdate();
            if (updated == 0) {
                System.out.println("No record was updated. It may have been removed.");
            } else {
                System.out.println("Record updated.");
            }
        }

    }

    private static void deleteRecord(Connection connection, Scanner input) throws SQLException {
        Table table = chooseTable(input);
        if (table == null) {
            return;
        }

        System.out.print("Enter " + table.primaryKey + " of the record to delete: ");
        String key = input.nextLine().trim();
        if (!showRecord(connection, table, key)) {
            System.out.println("No matching record found.");
            return;
        }

        System.out.print("Type DELETE to confirm: ");
        if (!"DELETE".equals(input.nextLine().trim())) {
            System.out.println("Delete cancelled.");
            return;
        }

        String sql = "DELETE FROM " + quote(table.name)
            + " WHERE " + quote(table.primaryKey) + " = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, key);
            int deleted = statement.executeUpdate();
            if (deleted == 0) {
                System.out.println("No record was deleted. It may have been removed.");
            } else {
                System.out.println("Record deleted.");
            }
        }
    }

    private static boolean showRecord(Connection connection, Table table, String key)
            throws SQLException {
        String sql = "SELECT * FROM " + quote(table.name)
            + " WHERE " + quote(table.primaryKey) + " = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, key);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    return false;
                }
                printRecord(results, table);
                return true;
            }
        }
    }

    private static void printRecord(ResultSet results, Table table) throws SQLException {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < table.columns.length; i++) {
            if (i > 0) {
                row.append(" | ");
            }
            String column = table.columns[i];
            row.append(column).append(": ").append(results.getString(column));
        }
        System.out.println(row);
    }

    private static Table chooseTable(Scanner input) {
        System.out.println("\nChoose a table (0 to go back):");
        for (int i = 0; i < TABLES.length; i++) {
            System.out.println((i + 1) + ". " + TABLES[i].name);
        }

        int choice = readInt(input, "Table number: ");
        if (choice == 0) {
            return null;
        }
        if (choice < 1 || choice > TABLES.length) {
            System.out.println("Invalid table number.");
            return null;
        }
        return TABLES[choice - 1];
    }

    private static int readInt(Scanner input, String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = input.nextLine().trim();
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                System.out.println("Enter a number.");
            }
        }
    }

    private static String quote(String identifier) {
        return "`" + identifier + "`";
    }

    private static class Table {
        private final String name;
        private final String primaryKey;
        private final String[] columns;

        private Table(String name, String primaryKey, String... otherColumns) {
            this.name = name;
            this.primaryKey = primaryKey;
            this.columns = new String[otherColumns.length + 1];
            this.columns[0] = primaryKey;
            System.arraycopy(otherColumns, 0, this.columns, 1, otherColumns.length);
        }
    }
}