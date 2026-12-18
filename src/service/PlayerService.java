package service;

import exception.DuplicateRecordException;
import exception.InvalidInputException;
import model.Player;
import model.PlayerRole;
import model.Team;
import dao.PlayerDAO;
import dao.TeamDAO;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.sql.SQLException;

public class PlayerService {
    private final List<Player> players = new ArrayList<>();
    private final Map<String, Player> playersById = new HashMap<>();
    private final Map<String, Set<Integer>> jerseyNumbersByTeam = new HashMap<>();

    public void savePlayerToDatabase(Player player) throws SQLException {
        TeamDAO teamDAO = new TeamDAO();
        if (teamDAO.findById(player.getTeamId()).isEmpty()) {
            throw new InvalidInputException("Team ID was not found: " + player.getTeamId());
        }

        PlayerDAO playerDAO = new PlayerDAO();
        int playerCount = playerDAO.countByTeam(player.getTeamId());
        boolean isNewPlayer = playerDAO.findById(player.getPlayerId()).isEmpty();
        if (playerCount >= 25 && isNewPlayer) {
            throw new InvalidInputException("A team cannot have more than 25 players.");
        }
        if (playerDAO.jerseyExists(player.getTeamId(), player.getJerseyNumber(), player.getPlayerId())) {
            throw new DuplicateRecordException("Jersey number already exists in this team.");
        }
        playerDAO.save(player);
    }

    public List<Player> listPlayersFromDatabase() throws SQLException {
        return new PlayerDAO().findAll();
    }

    public List<Player> listTeamPlayersFromDatabase(String teamId) throws SQLException {
        return new PlayerDAO().findByTeamId(teamId);
    }

    public List<Player> searchDatabase(String term) throws SQLException {
        return new PlayerDAO().findByNameOrTeam(term);
    }

    public void deletePlayerFromDatabase(String id) throws SQLException {
        boolean deleted = new PlayerDAO().deleteById(id);
        if (!deleted) {
            throw new InvalidInputException("Player ID was not found: " + id);
        }
    }

    public void addPlayer(Player player, Team team) {
        if (player == null || team == null) {
            throw new InvalidInputException("Player and team are required.");
        }
        if (!player.getTeamId().equals(team.getTeamId())) {
            throw new InvalidInputException("Player must be assigned to the selected team.");
        }
        if (playersById.containsKey(player.getPlayerId())) {
            throw new DuplicateRecordException("Player ID already exists.");
        }
        Set<Integer> jerseyNumbers = jerseyNumbersByTeam.get(team.getTeamId());
        if (jerseyNumbers == null) {
            jerseyNumbers = new HashSet<>();
            jerseyNumbersByTeam.put(team.getTeamId(), jerseyNumbers);
        }
        if (jerseyNumbers.contains(player.getJerseyNumber())) {
            throw new DuplicateRecordException("Jersey number already exists in this team.");
        }
        int teamCount = 0;
        for (Player existing : players) {
            if (existing.getTeamId().equals(team.getTeamId())) {
                teamCount++;
            }
        }
        if (teamCount >= 25) {
            throw new InvalidInputException("A team cannot have more than 25 players.");
        }
        players.add(player);
        playersById.put(player.getPlayerId(), player);
        jerseyNumbers.add(player.getJerseyNumber());
    }

    public Player findById(String playerId) {
        Player player = playersById.get(playerId);
        if (player == null) throw new InvalidInputException("Player ID was not found: " + playerId);
        return player;
    }

    public List<Player> findByName(String name) {
        String searchText = name.trim().toLowerCase();
        List<Player> foundPlayers = new ArrayList<>();
        for (Player player : players) {
            if (player.getName().toLowerCase().contains(searchText)) {
                foundPlayers.add(player);
            }
        }
        return foundPlayers;
    }

    public List<Player> findByTeam(String teamId) {
        List<Player> foundPlayers = new ArrayList<>();
        for (Player player : players) {
            if (player.getTeamId().equals(teamId)) {
                foundPlayers.add(player);
            }
        }
        return foundPlayers;
    }

    public List<Player> findByTeamAndRole(String teamId, PlayerRole role) {
        List<Player> foundPlayers = new ArrayList<>();
        for (Player player : players) {
            if (player.getTeamId().equals(teamId) && player.getRole() == role) {
                foundPlayers.add(player);
            }
        }
        return foundPlayers;
    }

    public List<Player> sortByName() {
        List<Player> sortedPlayers = new ArrayList<>(players);
        for (int i = 0; i < sortedPlayers.size(); i++) {
            for (int j = i + 1; j < sortedPlayers.size(); j++) {
                String firstName = sortedPlayers.get(i).getName();
                String secondName = sortedPlayers.get(j).getName();
                if (firstName.compareToIgnoreCase(secondName) > 0) {
                    Player temporary = sortedPlayers.get(i);
                    sortedPlayers.set(i, sortedPlayers.get(j));
                    sortedPlayers.set(j, temporary);
                }
            }
        }
        return sortedPlayers;
    }

    public List<Player> sortByStat(Map<String, Integer> statByPlayerId) {
        List<Player> sortedPlayers = new ArrayList<>(players);
        for (int i = 0; i < sortedPlayers.size(); i++) {
            for (int j = i + 1; j < sortedPlayers.size(); j++) {
                int firstStat = getStat(statByPlayerId, sortedPlayers.get(i));
                int secondStat = getStat(statByPlayerId, sortedPlayers.get(j));
                if (secondStat > firstStat) {
                    Player temporary = sortedPlayers.get(i);
                    sortedPlayers.set(i, sortedPlayers.get(j));
                    sortedPlayers.set(j, temporary);
                }
            }
        }
        return sortedPlayers;
    }

    private int getStat(Map<String, Integer> statByPlayerId, Player player) {
        Integer stat = statByPlayerId.get(player.getPlayerId());
        return stat == null ? 0 : stat;
    }

    public List<Player> topScorers(Map<String, Integer> statByPlayerId) {
        return topPlayersByStat(statByPlayerId, 5);
    }

    public List<Player> topPlayersByStat(Map<String, Integer> statByPlayerId, int limit) {
        if (limit < 0) {
            throw new InvalidInputException("Top-player limit cannot be negative.");
        }
        List<Player> sortedPlayers = sortByStat(statByPlayerId);
        List<Player> topPlayers = new ArrayList<>();
        for (int i = 0; i < sortedPlayers.size() && i < limit; i++) {
            topPlayers.add(sortedPlayers.get(i));
        }
        return topPlayers;
    }

    public List<String> playerNamesByTeamAndRole(String teamId, PlayerRole role) {
        List<String> names = new ArrayList<>();
        for (Player player : players) {
            if (player.getTeamId().equals(teamId) && player.getRole() == role) {
                names.add(player.getName());
            }
        }
        return names;
    }

    public void updatePlayer(String playerId, PlayerRole role, int jerseyNumber) {
        Player player = findById(playerId);
        Set<Integer> jerseyNumbers = jerseyNumbersByTeam.get(player.getTeamId());
        if (role == null || jerseyNumber < 1 || jerseyNumber > 99) {
            throw new InvalidInputException("Role is required and jersey number must be from 1 to 99.");
        }
        if (jerseyNumber != player.getJerseyNumber() && jerseyNumbers.contains(jerseyNumber)) {
            throw new DuplicateRecordException("Jersey number already exists in this team.");
        }
        jerseyNumbers.remove(player.getJerseyNumber());
        player.updatePlayerDetails(role, jerseyNumber);
        jerseyNumbers.add(jerseyNumber);
    }

    public void transferPlayer(String playerId, Team newTeam) {
        Player player = findById(playerId);
        if (newTeam == null) {
            throw new InvalidInputException("Destination team is required.");
        }
        Set<Integer> newTeamJerseys = jerseyNumbersByTeam.get(newTeam.getTeamId());
        if (newTeamJerseys == null) {
            newTeamJerseys = new HashSet<>();
            jerseyNumbersByTeam.put(newTeam.getTeamId(), newTeamJerseys);
        }
        if (newTeamJerseys.contains(player.getJerseyNumber())) {
            throw new DuplicateRecordException("Jersey number already exists in the destination team.");
        }
        if (findByTeam(newTeam.getTeamId()).size() >= 25) {
            throw new InvalidInputException("A team cannot have more than 25 players.");
        }
        jerseyNumbersByTeam.get(player.getTeamId()).remove(player.getJerseyNumber());
        player.transferTo(newTeam.getTeamId());
        newTeamJerseys.add(player.getJerseyNumber());
    }

    public boolean removePlayer(String playerId) {
        Player player = findById(playerId);
        Iterator<Player> iterator = players.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getPlayerId().equals(playerId)) {
                iterator.remove();
                playersById.remove(playerId);
                jerseyNumbersByTeam.get(player.getTeamId()).remove(player.getJerseyNumber());
                return true;
            }
        }
        return false;
    }

    public List<Player> findAll() {
        return new ArrayList<>(players);
    }
}
