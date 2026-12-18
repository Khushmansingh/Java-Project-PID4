package service;

import model.Match;
import model.MatchStat;
import model.MatchStatus;
import model.Player;
import model.Team;

import java.util.ArrayList;
import java.util.Collections;
import java.util.DoubleSummaryStatistics;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsService {
    public Map<MatchStatus, Long> countMatchesByStatus(List<Match> matches) {
        Map<MatchStatus, Long> counts = new HashMap<>();
        for (Match match : matches) {
            MatchStatus status = match.getStatus();
            Long oldCount = counts.get(status);
            if (oldCount == null) {
                counts.put(status, 1L);
            } else {
                counts.put(status, oldCount + 1);
            }
        }
        return counts;
    }

    public Map<String, Long> countWinsByTeam(List<Match> matches) {
        Map<String, Long> wins = new HashMap<>();
        for (Match match : matches) {
            if (match.getStatus() == MatchStatus.COMPLETED && match.getWinnerId() != null) {
                String winnerId = match.getWinnerId();
                Long oldCount = wins.get(winnerId);
                if (oldCount == null) {
                    wins.put(winnerId, 1L);
                } else {
                    wins.put(winnerId, oldCount + 1);
                }
            }
        }
        return wins;
    }

    public double averageScorePerMatch(List<Match> matches) {
        int totalScore = 0;
        int completedMatches = 0;
        for (Match match : matches) {
            if (match.getStatus() == MatchStatus.COMPLETED) {
                totalScore += match.getHomeScore() + match.getAwayScore();
                completedMatches++;
            }
        }
        if (completedMatches == 0) {
            return 0;
        }
        return (double) totalScore / completedMatches;
    }

    public Map<String, Double> averageStatsByPlayer(List<Player> players, List<MatchStat> stats) {
        Map<String, Double> averages = new HashMap<>();
        for (Player player : players) {
            int total = 0;
            int statCount = 0;
            for (MatchStat stat : stats) {
                if (stat.getPlayerId().equals(player.getPlayerId())) {
                    total += stat.getScoreContribution();
                    statCount++;
                }
            }
            double average = 0;
            if (statCount > 0) {
                average = (double) total / statCount;
            }
            averages.put(player.getPlayerId(), average);
        }
        return averages;
    }

    public DoubleSummaryStatistics summarizeMatchScores(List<Match> matches) {
        DoubleSummaryStatistics statistics = new DoubleSummaryStatistics();
        for (Match match : matches) {
            if (match.getStatus() == MatchStatus.COMPLETED) {
                statistics.accept(match.getHomeScore() + match.getAwayScore());
            }
        }
        return statistics;
    }

    public List<String> distinctCities(List<Team> teams) {
        List<String> cities = new ArrayList<>();
        for (Team team : teams) {
            String city = team.getCity();
            boolean alreadyAdded = false;
            for (String addedCity : cities) {
                if (addedCity.equalsIgnoreCase(city)) {
                    alreadyAdded = true;
                    break;
                }
            }
            if (!alreadyAdded) {
                cities.add(city);
            }
        }
        Collections.sort(cities, String.CASE_INSENSITIVE_ORDER);
        return cities;
    }
}
