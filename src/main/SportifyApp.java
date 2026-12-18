package main;

import dao.AdminDAO;
import exception.InvalidInputException;
import model.Match;
import model.MatchStat;
import model.Player;
import model.PlayerRole;
import model.Sport;
import model.Team;
import model.Venue;
import rules.CricketRules;
import rules.FootballRules;
import rules.KabaddiRules;
import rules.SportRules;
import service.AdminConsoleService;
import service.AuthService;
import util.PasswordHasher;
import util.CsvImportReport;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class SportifyApp {
    private final Scanner scanner = new Scanner(System.in);
    private final AdminConsoleService consoleService;

    private SportifyApp(SportRules sportRules) {
        consoleService = new AdminConsoleService(sportRules);
    }

    public static void main(String[] args) {
        Sport sport;
        try {
            String sportName = System.getProperty("sportify.sport", "FOOTBALL");
            sport = Sport.valueOf(sportName.toUpperCase());
        } catch (IllegalArgumentException exception) {
            System.out.println("Sport must be FOOTBALL, CRICKET, or KABADDI.");
            return;
        }

        SportRules sportRules = makeRules(sport);
        SportifyApp app = new SportifyApp(sportRules);
        try {
            if (app.login()) {
                app.showMenu();
            }
        } catch (SQLException exception) {
            System.out.println("Database is unavailable: " + exception.getMessage());
        }
    }

    private static SportRules makeRules(Sport sport) {
        switch (sport) {
            case FOOTBALL:
                return new FootballRules();
            case CRICKET:
                return new CricketRules();
            case KABADDI:
                return new KabaddiRules();
            default:
                throw new IllegalArgumentException("Unknown sport.");
        }
    }

    private boolean login() throws SQLException {
        AuthService authService = new AuthService(new AdminDAO(), new PasswordHasher());

        for (int attempt = 1; attempt <= 3; attempt++) {
            String username = readText("Admin username: ");
            String passwordText = readText("Admin password: ");
            char[] password = passwordText.toCharArray();
            boolean accepted;

            try {
                accepted = authService.login(username, password);
            } finally {
                Arrays.fill(password, '\0');
            }

            if (accepted) {
                System.out.println("Login successful.");
                return true;
            }

            System.out.println("Invalid username or password. Attempts remaining: "
                    + authService.getRemainingAttempts());
        }

        System.out.println("Login locked after three failed attempts.");
        return false;
    }

    private void showMenu() {
        boolean running = true;

        while (running) {
            printMenu();
            Integer choice = readInteger("Choice: ");
            if (choice == null) {
                continue;
            }

            try {
                switch (choice) {
                    case 1: manageTeams(); break;
                    case 2: managePlayers(); break;
                    case 3: manageVenues(); break;
                    case 4: scheduleMatch(); break;
                    case 5: enterResult(); break;
                    case 6: printRows(consoleService.pointsTable()); break;
                    case 7: printRows(consoleService.leaderboard()); break;
                    case 8:
                        printPlayers(consoleService.searchPlayers(readText("Player name or team: ")));
                        break;
                    case 9:
                        printRows(consoleService.teamHistory(readText("Team ID: ")));
                        break;
                    case 10: viewUpcomingFixtures(); break;
                    case 11: importPlayers(); break;
                    case 12:
                        consoleService.exportAll(Path.of("reports"));
                        System.out.println("Reports saved in reports folder.");
                        break;
                    case 13:
                        System.out.println("Processed " + consoleService.processPendingResults()
                                + " pending result(s).");
                        break;
                    case 0: running = false; break;
                    default: System.out.println("Choose a menu number from 0 to 13.");
                }
            } catch (SQLException | IOException exception) {
                System.out.println("Could not complete that action: " + exception.getMessage());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                System.out.println("The action was interrupted.");
            } catch (RuntimeException exception) {
                System.out.println("Could not complete that action: " + exception.getMessage());
            }
        }

        System.out.println("Goodbye.");
    }

    private void printMenu() {
        System.out.println("\n1. Manage Teams       2. Manage Players");
        System.out.println("3. Manage Venues      4. Schedule Match");
        System.out.println("5. Enter Match Result 6. View Points Table");
        System.out.println("7. View Top Performers 8. Search Player");
        System.out.println("9. Team Match History 10. Upcoming Fixtures");
        System.out.println("11. Import Players    12. Export Reports");
        System.out.println("13. Process Results   0. Exit");
    }

    private void manageTeams() throws SQLException {
        int action = askInt("1 Add/update  2 Delete  3 List  4 View team players: ");
        if (action == 1) {
            String teamId = readText("Team ID: ");
            String name = readText("Name: ");
            String city = readText("City: ");
            String coach = readText("Coach: ");
            consoleService.saveTeam(new Team(teamId, name, city, coach));

            String captainId = readText("Captain player ID (blank to assign later): ");
            if (!captainId.isBlank()) {
                consoleService.assignCaptain(teamId, captainId);
            }
            System.out.println("Team saved.");
        } else if (action == 2) {
            consoleService.deleteTeam(readText("Team ID: "));
            System.out.println("Team deleted.");
        } else if (action == 3) {
            List<Team> teams = consoleService.teams();
            for (Team team : teams) {
                String captainName = "not assigned";
                if (team.getCaptain() != null) {
                    captainName = team.getCaptain().getName();
                }
                System.out.println(team.getTeamId() + " | " + team.getName() + " | "
                        + team.getCity() + " | " + team.getCoach() + " | captain: " + captainName);
            }
        } else if (action == 4) {
            String teamId = readText("Team ID: ");
            List<Player> teamPlayers = consoleService.playersByTeam(teamId);
            if (teamPlayers.isEmpty()) {
                System.out.println("No players found for team " + teamId + ".");
            } else {
                System.out.println("Players in " + teamId + " (" + teamPlayers.size() + "):");
                for (Player player : teamPlayers) {
                    System.out.println(player.getPlayerId() + " | " + player.getName()
                            + " | " + player.getRole() + " | #" + player.getJerseyNumber());
                }
            }
        } else {
            System.out.println("Unknown team action.");
        }
    }

    private void managePlayers() throws SQLException {
        int action = askInt("1 Add/update  2 Delete  3 List  4 Transfer player: ");
        if (action == 1) {
            String id = readText("Player ID: ");
            String name = readText("Name: ");
            int age = askInt("Age: ");
            String roleName = readText("Role " + Arrays.toString(PlayerRole.values()) + ": ");
            PlayerRole role = PlayerRole.valueOf(roleName.toUpperCase());
            int jersey = askInt("Jersey number: ");
            String teamId = readText("Team ID: ");
            consoleService.savePlayer(new Player(id, name, age, role, jersey, teamId));
            System.out.println("Player saved.");
        } else if (action == 2) {
            consoleService.deletePlayer(readText("Player ID: "));
            System.out.println("Player deleted.");
        } else if (action == 3) {
            printPlayers(consoleService.players());
        } else if (action == 4) {
            String playerId = readText("Player ID: ");
            Player oldPlayer = consoleService.findPlayer(playerId);
            String newTeamId = readText("Destination team ID: ");
            Player movedPlayer = new Player(oldPlayer.getPlayerId(), oldPlayer.getName(),
                    oldPlayer.getAge(), oldPlayer.getRole(), oldPlayer.getJerseyNumber(), newTeamId);
            consoleService.savePlayer(movedPlayer);
            System.out.println("Player transferred.");
        } else {
            System.out.println("Unknown player action.");
        }
    }

    private void manageVenues() throws SQLException {
        int action = askInt("1 Add/update  2 List  3 Booked venues: ");
        if (action == 1) {
            String id = readText("Venue ID: ");
            String name = readText("Name: ");
            String city = readText("City: ");
            int capacity = askInt("Capacity: ");
            consoleService.saveVenue(new Venue(id, name, city, capacity));
            System.out.println("Venue saved.");
        } else if (action == 2) {
            for (Venue venue : consoleService.venues()) {
                System.out.println(venue.getVenueId() + " | " + venue.getName() + " | "
                        + venue.getCity() + " | " + venue.getCapacity());
            }
        } else if (action == 3) {
            List<String> bookedVenues = consoleService.bookedVenues();
            System.out.println("Total booked venues: " + bookedVenues.size());
            printRows(bookedVenues);
        } else {
            System.out.println("Unknown venue action.");
        }
    }

    private void scheduleMatch() throws SQLException {
        String matchId = readText("Match ID: ");
        String team1Id = readText("Team 1 ID: ");
        String team2Id = readText("Team 2 ID: ");
        String sportText = readText("Sport " + Arrays.toString(Sport.values()) + ": ");
        Sport sport;
        try {
            sport = Sport.valueOf(sportText.toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new InvalidInputException("Sport must be FOOTBALL, CRICKET, or KABADDI.");
        }
        String venueId = readText("Venue ID: ");
        LocalDate date = LocalDate.parse(readText("Date (YYYY-MM-DD): "));
        String timeText = readText("Time (HH:MM, blank for 15:00): ");
        LocalTime time = timeText.isBlank() ? LocalTime.of(15, 0) : LocalTime.parse(timeText);
        consoleService.schedule(new Match(matchId, team1Id, team2Id, sport, venueId, date, time));
        System.out.println("Match scheduled (" + sport + ").");
    }

    private void enterResult() throws InterruptedException {
        String matchId = readText("Match ID: ");
        Sport sport = consoleService.getScheduledMatchSport(matchId);
        if (sport == null) {
            Sport fallback = consoleService.getDefaultSport();
            String sportText = readText("Sport " + Arrays.toString(Sport.values()) + " (blank for " + fallback + "): ");
            if (sportText.isBlank()) {
                sport = fallback;
            } else {
                try {
                    sport = Sport.valueOf(sportText.toUpperCase());
                } catch (IllegalArgumentException exception) {
                    throw new InvalidInputException("Sport must be FOOTBALL, CRICKET, or KABADDI.");
                }
            }
        }
        int team1Score = askInt("Team 1 score: ");
        int team2Score = askInt("Team 2 score: ");
        int statCount = askInt("Number of player stat rows: ");
        List<String> playerIds = new ArrayList<>();
        List<Integer> contributions = new ArrayList<>();

        for (int i = 0; i < statCount; i++) {
            String playerId = readText("Player ID (" + sport.getPlayerPrefix() + "*): ");
            if (!sport.allowsPlayerId(playerId)) {
                throw new InvalidInputException("In a " + sport + " match, only "
                        + sport.getPlayerPrefix() + "* players can play (invalid: " + playerId + ").");
            }
            playerIds.add(playerId);
            contributions.add(askInt("Stat contribution: "));
        }

        List<MatchStat> stats = consoleService.readStats(matchId, sport, playerIds, contributions);
        consoleService.enqueueResult(matchId, team1Score, team2Score, stats);
        System.out.println("Result queued. Choose option 13 to process pending results.");
    }

    private void viewUpcomingFixtures() throws SQLException {
        int action = askInt("1 All  2 By player  3 By team  4 By venue: ");
        if (action == 1) {
            printRows(consoleService.upcoming());
        } else if (action == 2) {
            printRows(consoleService.scheduledForPlayer(readText("Player ID: ")));
        } else if (action == 3) {
            printRows(consoleService.scheduledForTeam(readText("Team ID: ")));
        } else if (action == 4) {
            printRows(consoleService.scheduledForVenue(readText("Venue ID: ")));
        } else {
            System.out.println("Unknown fixture filter.");
        }
    }

    private void importPlayers() throws SQLException, IOException {
        Path file = Path.of(readText("CSV file path: "));
        CsvImportReport report = consoleService.importPlayers(file);
        System.out.println("Imported: " + report.getImported() + ", rejected: "
                + report.getRejected() + ", skipped: " + report.getSkipped());
        printRows(report.getDetails());
    }

    private String readText(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private Integer readInteger(String prompt) {
        System.out.print(prompt);
        try {
            return Integer.valueOf(scanner.nextLine().trim());
        } catch (NumberFormatException exception) {
            System.out.println("Enter a whole number.");
            return null;
        }
    }

    private int askInt(String prompt) {
        Integer value = readInteger(prompt);
        if (value == null) {
            throw new InvalidInputException("A whole number is required.");
        }
        return value;
    }

    private void printRows(List<String> rows) {
        if (rows.isEmpty()) {
            System.out.println("No records found.");
            return;
        }
        for (String row : rows) {
            System.out.println(row);
        }
    }

    private void printPlayers(List<Player> players) {
        if (players.isEmpty()) {
            System.out.println("No players found.");
            return;
        }
        for (Player player : players) {
            System.out.println(player.getDisplayInfo());
        }
    }
}
