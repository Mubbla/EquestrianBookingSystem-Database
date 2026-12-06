package database;

import java.sql.Connection;

public class BookingDatabaseService {
    private final Connection conn;

    public BookingDatabaseService(Connection conn) {
        this.conn = conn;
    }
}