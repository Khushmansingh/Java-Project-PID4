package model;

public enum Sport {
    FOOTBALL("PF", "TF"),
    CRICKET("PC", "TC"),
    KABADDI("PK", "TK");

    private final String playerPrefix;
    private final String teamPrefix;

    Sport(String playerPrefix, String teamPrefix) {
        this.playerPrefix = playerPrefix;
        this.teamPrefix = teamPrefix;
    }

    public String getPlayerPrefix() {
        return playerPrefix;
    }

    public String getTeamPrefix() {
        return teamPrefix;
    }

    public boolean allowsPlayerId(String playerId) {
        return playerId != null && playerId.toUpperCase().startsWith(playerPrefix);
    }

    public boolean allowsTeamId(String teamId) {
        return teamId != null && teamId.toUpperCase().startsWith(teamPrefix);
    }
}
