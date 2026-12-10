package dev.barrikeit.chesslib.game;

/**
 * A tournament round, parsed from the PGN {@code Round} tag - just {@code "N"}, or {@code "N.M"}
 * for a sub-round (e.g. board/table {@code M} of round {@code N}). {@code null} fields mean
 * unknown (the tag was {@code "?"} or similar).
 */
public record Round(Integer number, Integer subRound) {

  public static Round parse(String value) {
    if (value == null || value.equals("?") || value.equals("-")) return new Round(null, null);
    String[] parts = value.split("\\.");
    Integer number = parseOrNull(parts[0]);
    Integer subRound = parts.length > 1 ? parseOrNull(parts[1]) : null;
    return new Round(number, subRound);
  }

  private static Integer parseOrNull(String value) {
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      return null;
    }
  }
}
