package service;

import dao.TeamDAO;
import exception.DuplicateRecordException;
import exception.InvalidInputException;
import model.Player;
import model.Team;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class TeamService {
    private final List<Team> teams = new ArrayList<>();
    private final Map<String, Team> teamsById = new HashMap<>();
    private final Set<String> normalizedNames = new HashSet<>();

    public void saveTeamToDatabase(Team team) throws SQLException {
        TeamDAO teamDAO = new TeamDAO();
        teamDAO.save(team);
    }

    public void assignCaptainToDatabase(String teamId, String playerId) throws SQLException {
        TeamDAO teamDAO = new TeamDAO();
        teamDAO.assignCaptain(teamId, playerId);
    }

    public List<Team> listTeamsFromDatabase() throws SQLException {
        TeamDAO teamDAO = new TeamDAO();
        return teamDAO.findAll();
    }

    public Team findTeamInDatabase(String teamId) throws SQLException {
        TeamDAO teamDAO = new TeamDAO();
        Optional<Team> team = teamDAO.findById(teamId);
        if (team.isEmpty()) {
            throw new InvalidInputException("Team ID was not found: " + teamId);
        }
        return team.get();
    }

    public void deleteTeamFromDatabase(String teamId) throws SQLException {
        TeamDAO teamDAO = new TeamDAO();
        try {
            boolean deleted = teamDAO.deleteById(teamId);
            if (!deleted) {
                throw new InvalidInputException("Team ID was not found: " + teamId);
            }
        } catch (SQLException exception) {
            String sqlState = exception.getSQLState();
            if (sqlState != null && sqlState.startsWith("23")) {
                throw new InvalidInputException("Team has players or matches and cannot be deleted.");
            }
            throw exception;
        }
    }

    public void addTeam(Team team) {
        if (team == null) {
            throw new InvalidInputException("Team is required.");
        }
        if (teamsById.containsKey(team.getTeamId())) {
            throw new DuplicateRecordException("Team ID already exists.");
        }

        String teamNameKey = team.getName().toLowerCase(Locale.ROOT);
        if (!normalizedNames.add(teamNameKey)) {
            throw new DuplicateRecordException("A team with that name already exists.");
        }

        teams.add(team);
        teamsById.put(team.getTeamId(), team);
    }

    public Team findById(String teamId) {
        Team team = teamsById.get(teamId);
        if (team == null) {
            throw new InvalidInputException("Team ID was not found: " + teamId);
        }
        return team;
    }

    public List<Team> findAll() {
        return new ArrayList<>(teams);
    }

    public void updateTeam(String teamId, String name, String city, String coach) {
        Team team = findById(teamId);
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidInputException("Team name cannot be blank.");
        }

        String cleanedName = name.trim().replaceAll("\\s+", " ");
        String newNameKey = cleanedName.toLowerCase(Locale.ROOT);
        String oldNameKey = team.getName().toLowerCase(Locale.ROOT);
        if (!oldNameKey.equals(newNameKey) && normalizedNames.contains(newNameKey)) {
            throw new DuplicateRecordException("A team with that name already exists.");
        }

        team.updateDetails(name, city, coach);
        normalizedNames.remove(oldNameKey);
        normalizedNames.add(team.getName().toLowerCase(Locale.ROOT));
    }

    public boolean removeTeam(String teamId, List<Player> players, Set<String> teamsWithMatches) {
        Team team = findById(teamId);
        if (teamsWithMatches.contains(teamId)) {
            throw new InvalidInputException("Team has matches and cannot be deleted.");
        }

        for (Player player : players) {
            if (player.getTeamId().equals(teamId)) {
                throw new InvalidInputException("Team has players and cannot be deleted.");
            }
        }

        Iterator<Team> teamIterator = teams.iterator();
        while (teamIterator.hasNext()) {
            Team currentTeam = teamIterator.next();
            if (currentTeam.getTeamId().equals(teamId)) {
                teamIterator.remove();
                teamsById.remove(teamId);
                normalizedNames.remove(team.getName().toLowerCase(Locale.ROOT));
                return true;
            }
        }
        return false;
    }
}
