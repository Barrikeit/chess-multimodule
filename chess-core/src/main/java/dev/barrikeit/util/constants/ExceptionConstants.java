package dev.barrikeit.util.constants;

public class ExceptionConstants {
  private ExceptionConstants() {
    throw new IllegalStateException("Constants class");
  }

  // Titulos para los constructores de las excepciones
  public static final String BAD_REQUEST = "The received request has an incorrect format";

  // TODO: utilizar el LocaleConfiguration y el MessageSource para obtener el error
  public static final String INTERNAL_SERVER_ERROR = "Internal Server Error";
  public static final String NOT_FOUND = "Not found Exception";
  public static final String NO_SUCH_MERTHOD = "No method found Exception";
  // Mensages para las nuevas instancias de las Excepciones que extiendan de GenericException()
  public static final String ERROR_INTERNAL_SERVER =
      "An internal error has occurred. Please contact the administrator.";
  public static final String ERROR_NOT_FOUND = "Entity not found, {0}";
  public static final String ERROR_NO_SUCH_MERTHOD = "Method {0} doesn't exist for class {1}";
  public static final String ERROR_PARAMS_VALIDATION = "Invalid parameters";
  public static final String ERROR_FIELD_GET_VALUE =
      "Error al obtener el valor del campo {0} de la clase {1}.";
  public static final String ERROR_FIELD_SET_VALUE =
      "Error al insertar el valor al campo {0} de la clase {1}.";
  public static final String ERROR_MISSING_ANNOTATION =
      "No existe la anotación {0} en la clase {1}";
  public static final String ERROR_INVALID_PARAMETER = "Parámetro {0} no válido.";
  public static final String ERROR_INVALID_PARAMETER_VALUE =
      "Parámetro {0}  con valor {1} no válido.";
  public static final String ERROR_INVALID_SEARCH_OPERATION =
      "{0} es un operador no válido para los parámetros de la búsqueda";
  public static final String ERROR_INVALID_FILTER = "{0} no es un filtro de la búsqueda válido";
  public static final String ERROR_INVALID_SORT = "{0} no es un criterio de ordenación válido";
  // Tokens
  public static final String ERROR_TOKEN_INVALID = "";
  public static final String ERROR_TOKEN_EXPIRED = "";
  public static final String ERROR_TOKEN_MISMATCH = "";
  public static final String ERROR_TOKEN_ALREDY_USED = "";
  public static final String EMPTY_COOKIE = "";
  public static final String DESERIALIZED_COOKIE = "";
  // User
  public static final String ERROR_REQUEST_MUST_NOT_BE_NULL = "";
  public static final String ERROR_MAX_SESSIONS_CONCURRENT_USER = "";
  public static final String ERROR_USER_BANNED = "";
  public static final String ERROR_USER_NOT_ENABLED = "";
  public static final String ERROR_USER_NAME_ALREADY_EXISTS = "That username is already taken.";
  public static final String ERROR_USER_EMAIL_ALREADY_EXISTS = "That email is already registered.";
  public static final String ERROR_USER_DEACTIVATE_HIMSELF = "You cannot deactivate your own account.";

  // Chess engine / games
  public static final String ERROR_INVALID_SQUARE = "Invalid square: {0}";
  public static final String ERROR_ILLEGAL_MOVE = "Illegal move: {0}";
  public static final String ERROR_PROMOTION_REQUIRED = "A promotion piece (q, r, b or n) is required for {0}";
  public static final String ERROR_GAME_OVER = "The game is already over";
  public static final String ERROR_NOT_YOUR_TURN = "It is not your turn";
  public static final String ERROR_NOT_A_PLAYER = "You are not playing in game {0}";
  public static final String ERROR_INVALID_TIME_CONTROL = "Invalid time control: {0}";
  public static final String ERROR_ALREADY_IN_GAME = "{0} is already playing a game";
  public static final String ERROR_GAME_ALREADY_FINISHED = "Game {0} has already finished";
  // Challenges
  public static final String ERROR_CHALLENGE_NOT_OPEN = "Challenge {0} is no longer open";
  public static final String ERROR_CHALLENGE_OWN = "You cannot accept your own challenge";
  public static final String ERROR_CHALLENGE_NOT_FOR_YOU = "Challenge {0} was sent to another player";
  public static final String ERROR_CHALLENGE_RATING_RANGE = "Your rating is outside the range of challenge {0}";
  public static final String ERROR_CHALLENGE_ALREADY_OPEN = "You already have an open challenge";
  public static final String ERROR_CHALLENGE_NOT_OWNER = "Only the creator can cancel challenge {0}";
  public static final String ERROR_REMATCH_NOT_ALLOWED = "Game {0} cannot be rematched";
  public static final String ERROR_ADMIN_ONLY = "Only administrators can do this";
  public static final String ERROR_ADMIN_ONLY_FILTER = "Only administrators can search or sort users by {0}";
  // Puzzles
  public static final String ERROR_PUZZLE_INVALID = "Invalid puzzle: {0}";
}
