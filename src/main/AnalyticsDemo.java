package main;

import model.Match;
import model.MatchStat;
import model.Player;
import model.PlayerRole;
import model.Team;
import service.AnalyticsService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AnalyticsDemo {
    public static void main(String[] args) {
        Match match = new Match("M101", "T01", "T02", "V01",
                LocalDate.of(2026, 12, 1), LocalTime.of(18, 0));
        match.complete(2, 1);

        Player player = new Player("P01", "Asha Mehta", 22,
                PlayerRole.FORWARD, 10, "T01");
        MatchStat playerStat = new MatchStat("M101", "P01", 2, 0);
        Team mumbai = new Team("T01", "Mumbai Strikers", "Mumbai", "Coach A");
        Team delhi = new Team("T02", "Delhi Dynamos", "Delhi", "Coach B");

        List<Match> matches = new ArrayList<>();
        matches.add(match);
        List<Player> players = new ArrayList<>();
        players.add(player);
        List<MatchStat> stats = new ArrayList<>();
        stats.add(playerStat);
        List<Team> teams = new ArrayList<>();
        teams.add(mumbai);
        teams.add(delhi);

        AnalyticsService analytics = new AnalyticsService();
        System.out.println("Matches by status: " + analytics.countMatchesByStatus(matches));
        System.out.println("Wins by team: " + analytics.countWinsByTeam(matches));
        System.out.println("Average score per match: " + analytics.averageScorePerMatch(matches));
        System.out.println("Player average stat: " + analytics.averageStatsByPlayer(players, stats));
        System.out.println("Score summary: " + analytics.summarizeMatchScores(matches));
        System.out.println("Distinct team cities: " + analytics.distinctCities(teams));
    }
}
