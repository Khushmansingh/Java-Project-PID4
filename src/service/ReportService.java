package service;

import dao.MatchDAO;
import dao.PlayerDAO;
import exception.InvalidInputException;
import model.Match;
import model.MatchStatus;
import model.Player;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReportService {
    private final MatchDAO matchDAO;
    private final PlayerDAO playerDAO;

    public ReportService(MatchDAO matchDAO, PlayerDAO playerDAO) {
        this.matchDAO = matchDAO;
        this.playerDAO = playerDAO;
    }

    public List<String> teamMatchHistory(String teamId) throws SQLException {
        return matchDAO.historyByTeam(teamId);
    }

    public List<Player> searchPlayers(String searchText) throws SQLException {
        return playerDAO.findByNameOrTeam(searchText);
    }

    public List<String> upcomingFixtures() throws SQLException {
        List<String> fixtures = new ArrayList<>();
        List<Match> matches = matchDAO.findAll();

        for (Match match : matches) {
            if (match.getStatus() == MatchStatus.SCHEDULED) {
                String fixture = match.getMatchId() + " " + match.getDate() + " "
                        + match.getHomeTeamId() + " vs " + match.getAwayTeamId();
                fixtures.add(fixture);
            }
        }
        return fixtures;
    }

    public List<String> scheduledMatchesForPlayer(String playerId) throws SQLException {
        Optional<Player> player = playerDAO.findById(playerId);
        if (player.isEmpty()) {
            throw new InvalidInputException("Player ID was not found: " + playerId);
        }
        return matchDAO.scheduledByTeam(player.get().getTeamId());
    }

    public List<String> scheduledMatchesForTeam(String teamId) throws SQLException {
        return matchDAO.scheduledByTeam(teamId);
    }

    public List<String> scheduledMatchesForVenue(String venueId) throws SQLException {
        return matchDAO.scheduledByVenue(venueId);
    }
}
