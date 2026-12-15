# Flight booking database menu

The Java console menu reads, edits, and deletes records in the `Route`, `Flight`,
`Customer`, and `Booking` tables shown in the assessment ERD. It uses each
table's primary key to select a record. Primary keys cannot be edited, and
deletes require typing `DELETE` to confirm.

## Run on Windows

1. Make sure MariaDB is running and the `flight_booking` database and tables
   exist with the ERD's column names.
2. Download the MariaDB JDBC driver and place its JAR in the project folder.
3. In PowerShell, set the connection settings (change the username, password,
   or URL for your local setup):

   ```powershell
   $env:DB_URL = "jdbc:mariadb://localhost:3306/flight_booking"
   $env:DB_USER = "your_username"
   $env:DB_PASSWORD = "your_password"
   ```

4. Compile and run, replacing the JAR filename with the one you downloaded:

   ```powershell
   javac -cp ".;mariadb-java-client-<version>.jar" -d . assessment_mock\main.java
   java -cp ".;mariadb-java-client-<version>.jar" Main
   ```

`DB_URL` defaults to `jdbc:mariadb://localhost:3306/flight_booking` if it is
not set. `DB_USER` is required; `DB_PASSWORD` may be empty. MariaDB will reject
deletes that would leave related records behind, and the menu displays that
database error.
