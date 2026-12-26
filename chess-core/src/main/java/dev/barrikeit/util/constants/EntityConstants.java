package dev.barrikeit.util.constants;

public class EntityConstants {
  private EntityConstants() {
    throw new IllegalStateException("Constants class");
  }

  public static final String DATE_COLUMN_DEFINITION = "TIMESTAMP WITH TIME ZONE";
  public static final String BPCHAR_COLUMN_DEFINITION = "CHAR(36)";

  // tables
  public static final String DIRECTIONS = "directions";
  public static final String LOCATIONS = "locations";
  public static final String MODULES = "modules";
  public static final String ROLES = "roles";
  public static final String USERS = "users";
  public static final String USER_SECURITY = "user_security";
  public static final String USER_SESSIONS = "user_sessions";
  public static final String USER_RATINGS = "user_ratings";
  public static final String GAMES = "games";
  public static final String CHALLENGES = "challenges";
  public static final String PUZZLES = "puzzles";
  public static final String USER_PUZZLES = "user_puzzles";

  // columns
  public static final String ID = "id";
  public static final String MAPS_ID = "owner";
  public static final String CODE = "code";

  // columns
  public static final String ID_DIRECTION = "id_direction";
  public static final String ID_LOCATION = "id_location";
  public static final String ID_USER = "id_user";
  public static final String NAME = "name";
  public static final String COUNTRY = "country";
  public static final String CITY = "city";
  public static final String STREET = "street";
  public static final String NUMBER = "number";
  public static final String POSTAL_CODE = "postal_code";
  public static final String EXTRA = "extra";
  public static final String USERNAME = "username";
  public static final String EMAIL = "email";
  public static final String PHONE = "phone";
  public static final String PASSWORD = "password";
  public static final String SURNAME1 = "surname1";
  public static final String SURNAME2 = "surname2";
  public static final String REGISTRATION_DATE = "registration_date";
  public static final String EMAIL_VERIFIED = "email_verified";
  public static final String VERIFICATION_CODE_HASH = "verification_code_hash";
  public static final String VERIFICATION_SENT_AT = "verification_sent_at";
  public static final String VERIFICATION_ATTEMPTS = "verification_attempts";
  public static final String ENABLED = "enabled";
  public static final String LOGIN_ATTEMPTS = "login_attempts";
  public static final String LOGIN_DATE = "login_date";
  public static final String BANNED = "banned";
  public static final String BAN_DATE = "ban_date";
  public static final String BAN_REASON = "ban_reason";
  public static final String JTI = "jti";
  public static final String JTI_PAIR = "jti_pair";
  public static final String ISSUED_AT = "issued_at";
  public static final String EXPIRES_AT = "expires_at";
  public static final String TOKEN_TYPE = "token_type";

  // games / challenges / ratings / puzzles
  public static final String ID_WHITE = "id_white";
  public static final String ID_BLACK = "id_black";
  public static final String ID_CREATOR = "id_creator";
  public static final String ID_OPPONENT = "id_opponent";
  public static final String ID_GAME = "id_game";
  public static final String ID_REMATCH_OF = "id_rematch_of";
  public static final String ID_PUZZLE = "id_puzzle";
  public static final String TIME_CONTROL = "time_control";
  public static final String CATEGORY = "category";
  public static final String VARIANT = "variant";
  public static final String COLOR = "color";
  public static final String RATED = "rated";
  public static final String INITIAL_FEN = "initial_fen";
  public static final String STATUS = "status";
  public static final String RESULT = "result";
  public static final String TERMINATION = "termination";
  public static final String STARTED_AT = "started_at";
  public static final String ENDED_AT = "ended_at";
  public static final String PGN = "pgn";
  public static final String PLY_COUNT = "ply_count";
  public static final String WHITE_RATING_BEFORE = "white_rating_before";
  public static final String WHITE_RATING_AFTER = "white_rating_after";
  public static final String BLACK_RATING_BEFORE = "black_rating_before";
  public static final String BLACK_RATING_AFTER = "black_rating_after";
  public static final String MIN_RATING = "min_rating";
  public static final String MAX_RATING = "max_rating";
  public static final String CREATED_AT = "created_at";
  public static final String UPDATED_AT = "updated_at";
  public static final String RATING = "rating";
  public static final String GAMES_PLAYED = "games_played";
  public static final String DESCRIPTION = "description";
  public static final String FEN = "fen";
  public static final String SETUP_MOVE = "setup_move";
  public static final String SOLUTION = "solution";
  public static final String THEMES = "themes";
  public static final String SOLVED = "solved";
  public static final String ATTEMPTS = "attempts";
  public static final String FIRST_SOLVED_AT = "first_solved_at";
  public static final String LAST_ATTEMPT_AT = "last_attempt_at";
}
