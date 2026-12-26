package dev.barrikeit.game;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.UUID;

/**
 * Everything the server pushes about a game. One flat shape for every {@code type} (GAME_STARTED,
 * MOVE, CLOCK, DRAW_OFFERED, DRAW_DECLINED, STATE, GAME_OVER, CHALLENGE); unused fields are omitted.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GameEvent(
    String type,
    UUID gameId,
    String white,
    String black,
    String timeControl,
    String fen,
    String turn,
    Integer ply,
    String san,
    String uci,
    List<String> moves,
    Long whiteMillis,
    Long blackMillis,
    String status,
    String result,
    String termination,
    String drawOfferedBy,
    Integer whiteRatingBefore,
    Integer whiteRatingAfter,
    Integer blackRatingBefore,
    Integer blackRatingAfter,
    Object challenge) {

  public static Builder of(String type, UUID gameId) {
    return new Builder(type, gameId);
  }

  public static final class Builder {
    private final String type;
    private final UUID gameId;
    private String white, black, timeControl, fen, turn, san, uci, status, result, termination, drawOfferedBy;
    private Integer ply, wrb, wra, brb, bra;
    private List<String> moves;
    private Long whiteMillis, blackMillis;
    private Object challenge;

    private Builder(String type, UUID gameId) {
      this.type = type;
      this.gameId = gameId;
    }

    public Builder players(String white, String black, String timeControl) {
      this.white = white;
      this.black = black;
      this.timeControl = timeControl;
      return this;
    }

    public Builder position(String fen, String turn, int ply) {
      this.fen = fen;
      this.turn = turn;
      this.ply = ply;
      return this;
    }

    public Builder move(String san, String uci) {
      this.san = san;
      this.uci = uci;
      return this;
    }

    public Builder moves(List<String> moves) {
      this.moves = moves;
      return this;
    }

    public Builder clocks(long whiteMillis, long blackMillis) {
      this.whiteMillis = whiteMillis;
      this.blackMillis = blackMillis;
      return this;
    }

    public Builder status(String status) {
      this.status = status;
      return this;
    }

    public Builder outcome(String result, String termination) {
      this.result = result;
      this.termination = termination;
      return this;
    }

    public Builder drawOfferedBy(String side) {
      this.drawOfferedBy = side;
      return this;
    }

    public Builder ratings(Integer wBefore, Integer wAfter, Integer bBefore, Integer bAfter) {
      this.wrb = wBefore;
      this.wra = wAfter;
      this.brb = bBefore;
      this.bra = bAfter;
      return this;
    }

    public Builder challenge(Object challenge) {
      this.challenge = challenge;
      return this;
    }

    public GameEvent build() {
      return new GameEvent(type, gameId, white, black, timeControl, fen, turn, ply, san, uci, moves,
          whiteMillis, blackMillis, status, result, termination, drawOfferedBy, wrb, wra, brb, bra, challenge);
    }
  }
}
