package dao;

import database.DBConnection;
import model.Venue;
import repository.Repository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VenueDAO implements Repository<Venue, String> {
    public void save(Venue venue) throws SQLException {
        String sql = "INSERT INTO venues (venue_id, name, city, capacity) VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE name = ?, city = ?, capacity = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, venue.getVenueId());
            statement.setString(2, venue.getName());
            statement.setString(3, venue.getCity());
            statement.setInt(4, venue.getCapacity());
            statement.setString(5, venue.getName());
            statement.setString(6, venue.getCity());
            statement.setInt(7, venue.getCapacity());
            statement.executeUpdate();
        }
    }

    public Optional<Venue> findById(String id) throws SQLException {
        String sql = "SELECT venue_id, name, city, capacity FROM venues WHERE venue_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                return Optional.of(makeVenue(result));
            }
        }
    }

    public List<Venue> findAll() throws SQLException {
        List<Venue> venues = new ArrayList<>();
        String sql = "SELECT venue_id, name, city, capacity FROM venues ORDER BY name";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                venues.add(makeVenue(result));
            }
        }
        return venues;
    }

    public List<String> bookedVenueRows() throws SQLException {
        List<String> rows = new ArrayList<>();
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        String sql = "SELECT v.venue_id, v.name, v.city, COUNT(m.match_id) AS bookings, "
                + "MAX(m.match_date) AS booked_till "
                + "FROM venues v JOIN matches m ON v.venue_id = m.venue_id "
                + "WHERE m.status = 'SCHEDULED' "
                + "AND (m.match_date > ? OR (m.match_date = ? AND m.match_time >= ?)) "
                + "GROUP BY v.venue_id, v.name, v.city "
                + "ORDER BY booked_till, v.name";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            java.sql.Date sqlToday = java.sql.Date.valueOf(today);
            statement.setDate(1, sqlToday);
            statement.setDate(2, sqlToday);
            statement.setTime(3, java.sql.Time.valueOf(now));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String row = result.getString("venue_id") + " | "
                            + result.getString("name") + " | "
                            + result.getString("city") + " | bookings: "
                            + result.getInt("bookings") + " | booked till: "
                            + result.getDate("booked_till");
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    public boolean deleteById(String id) throws SQLException {
        String sql = "DELETE FROM venues WHERE venue_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private Venue makeVenue(ResultSet result) throws SQLException {
        String venueId = result.getString("venue_id");
        String name = result.getString("name");
        String city = result.getString("city");
        int capacity = result.getInt("capacity");
        return new Venue(venueId, name, city, capacity);
    }
}
