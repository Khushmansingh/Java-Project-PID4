package service;

import model.PointsEntry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PointsTableService {
    private final Map<String, PointsEntry> entriesByTeamId = new HashMap<>();

    public PointsEntry getOrCreate(String teamId) {
        PointsEntry entry = entriesByTeamId.get(teamId);
        if (entry == null) {
            entry = new PointsEntry(teamId);
            entriesByTeamId.put(teamId, entry);
        }
        return entry;
    }

    public List<PointsEntry> sortedTable(Map<String, String> teamNameById) {
        List<PointsEntry> entries = new ArrayList<>(entriesByTeamId.values());

        // Compare each pair. Higher points and score difference come first.
        for (int i = 0; i < entries.size(); i++) {
            for (int j = i + 1; j < entries.size(); j++) {
                if (shouldComeFirst(entries.get(j), entries.get(i), teamNameById)) {
                    PointsEntry temporary = entries.get(i);
                    entries.set(i, entries.get(j));
                    entries.set(j, temporary);
                }
            }
        }
        return entries;
    }

    private boolean shouldComeFirst(PointsEntry first, PointsEntry second,
                                    Map<String, String> teamNameById) {
        if (first.getPoints() != second.getPoints()) {
            return first.getPoints() > second.getPoints();
        }
        if (first.getScoreDifference() != second.getScoreDifference()) {
            return first.getScoreDifference() > second.getScoreDifference();
        }
        String firstName = teamNameById.get(first.getTeamId());
        String secondName = teamNameById.get(second.getTeamId());
        if (firstName == null) {
            firstName = "";
        }
        if (secondName == null) {
            secondName = "";
        }
        return firstName.compareToIgnoreCase(secondName) < 0;
    }

    public List<PointsEntry> findAll() {
        return new ArrayList<>(entriesByTeamId.values());
    }
}
