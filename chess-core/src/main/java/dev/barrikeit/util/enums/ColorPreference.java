package dev.barrikeit.util.enums;

/** The colour the challenge creator wants to play. */
public enum ColorPreference {
  WHITE,
  BLACK,
  RANDOM;

  public ColorPreference opposite() {
    return switch (this) {
      case WHITE -> BLACK;
      case BLACK -> WHITE;
      case RANDOM -> RANDOM;
    };
  }
}
