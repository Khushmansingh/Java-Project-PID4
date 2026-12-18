package dao;

import database.DBConnection;
import model.Match;
import model.MatchStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MatchDAO {
    public void save(Match match) throws SQLException {
        String sql = "INSERT INTO matches (match_id, home_team_id, away_team_id, venue_id, "
                + "match_date, match_time, status) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, match.getMatchId());
            statement.setString(2, match.getHomeTeamId());
            statement.setString(3, match.getAwayTeamId());
            statement.setString(4, match.getVenueId());
            statement.setDate(5, java.sql.Date.valueOf(match.getDate()));
            statement.setTime(6, java.sql.Time.valueOf(match.getTime()));
            statement.setString(7, match.getStatus().name());
            statement.executeUpdate();
        }
    }

    public Optional<Match> findById(String id) throws SQLException {
        String sql = "SELECT * FROM matches WHERE match_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                return Optional.of(makeMatch(result));
            }
        }
    }

    public List<Match> findAll() throws SQLException {
        List<Match> matches = new ArrayList<>();
        String sql = "SELECT * FROM matches ORDER BY match_date, match_time";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                matches.add(makeMatch(result));
            }
        }
        return matches;
    }

    public List<String> historyByTeam(String teamId) throws SQLException {
        List<String> rows = new ArrayList<>();
        String sql = "SELECT m.match_id, m.match_date, m.status, h.name AS home_name, "
                + "a.name AS away_name, m.home_score, m.away_score "
                + "FROM matches m JOIN teams h ON m.home_team_id = h.team_id "
                + "JOIN teams a ON m.away_team_id = a.team_id "
                + "WHERE m.home_team_id = ? OR m.away_team_id = ? "
                + "ORDER BY m.match_date";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, teamId);
            statement.setString(2, teamId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String row = result.getString("match_id") + " "
                            + result.getDate("match_date") + " "
                            + result.getString("home_name") + " "
                            + result.getObject("home_score") + "-"
                            + result.getObject("away_score") + " "
                            + result.getString("away_name") + " ["
                            + result.getString("status") + "]";
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    public List<String> scheduledByTeam(String teamId) throws SQLException {
        return queryScheduledMatches("(m.home_team_id = ? OR m.away_team_id = ?)", teamId, teamId);
    }

    public List<String> scheduledByVenue(String venueId) throws SQLException {
        return queryScheduledMatches("m.venue_id = ?", venueId);
    }

    private List<String> queryScheduledMatches(String filterClause, String... params) throws SQLException {
        List<String> rows = new ArrayList<>();
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        String sql = "SELECT m.match_id, m.match_date, m.match_time, h.name AS home_name, "
                + "a.name AS away_name, v.venue_id, v.name AS venue_name "
                + "FROM matches m "
                + "JOIN teams h ON m.home_team_id = h.team_id "
                + "JOIN teams a ON m.away_team_id = a.team_id "
                + "JOIN venues v ON m.venue_id = v.venue_id "
                + "WHERE m.status = 'SCHEDULED' "
                + "AND (m.match_date > ? OR (m.match_date = ? AND m.match_time >= ?)) "
                + "AND " + filterClause + " "
                + "ORDER BY m.match_date, m.match_time";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            java.sql.Date sqlToday = java.sql.Date.valueOf(today);
            statement.setDate(1, sqlToday);
            statement.setDate(2, sqlToday);
            statement.setTime(3, java.sql.Time.valueOf(now));
            for (int i = 0; i < params.length; i++) {
                statement.setString(4 + i, params[i]);
            }

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String row = result.getString("match_id") + " | "
                            + result.getDate("match_date") + " "
                            + result.getTime("match_time") + " | "
                            + result.getString("home_name") + " vs "
                            + result.getString("away_name") + " | Venue: "
                            + result.getString("venue_name") + " ("
                            + result.getString("venue_id") + ")";
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    public boolean deleteById(String id) throws SQLException {
        String sql = "DELETE FROM matches WHERE match_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean updateSchedule(String matchId, String venueId, LocalDate date, LocalTime time)
            throws SQLException {
        String sql = "UPDATE matches SET venue_id = ?, match_date = ?, match_time = ? "
                + "WHERE match_id = ? AND status = 'SCHEDULED'";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, venueId);
            statement.setDate(2, java.sql.Date.valueOf(date));
            statement.setTime(3, java.sql.Time.valueOf(time));
            statement.setString(4, matchId);
            return statement.executeUpdate() == 1;
        }
    }

    private Match makeMatch(ResultSet result) throws SQLException {
        String matchId = result.getString("match_id");
        String homeTeamId = result.getString("home_team_id");
        String awayTeamId = result.getString("away_team_id");
        String venueId = result.getString("venue_id");
        LocalDate date = result.getDate("match_date").toLocalDate();
        LocalTime time = result.getTime("match_time").toLocalTime();

        Match match = new Match(matchId, homeTeamId, awayTeamId, venueId, date, time);
        String status = result.getString("status");
        if (MatchStatus.COMPLETED.name().equals(status)) {
            match.complete(result.getInt("home_score"), result.getInt("away_score"));
        } else if (MatchStatus.CANCELLED.name().equals(status)) {
            match.cancel();
        }
        return match;
    }
}
