package dev.barrikeit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.barrikeit.exception.BadRequestException;
import dev.barrikeit.util.enums.RatingCategory;
import org.junit.jupiter.api.Test;

class RatingServiceTest {

  @Test
  void categoryFollowsBasePlusFortyIncrements() {
    assertEquals(RatingCategory.BULLET, RatingService.categoryFor("60+0"));
    assertEquals(RatingCategory.BULLET, RatingService.categoryFor("120+1")); // 160
    assertEquals(RatingCategory.BLITZ, RatingService.categoryFor("180+0"));
    assertEquals(RatingCategory.BLITZ, RatingService.categoryFor("300+3")); // 420
    assertEquals(RatingCategory.RAPID, RatingService.categoryFor("600+0"));
    assertEquals(RatingCategory.RAPID, RatingService.categoryFor("600+5")); // 800
    assertEquals(RatingCategory.CLASSICAL, RatingService.categoryFor("1800+0"));
  }

  @Test
  void rejectsMalformedOrOutOfRangeTimeControls() {
    for (String bad : new String[] {null, "", "300", "5+3", "300+", "abc", "300+999", "99999+0", "300 +3"}) {
      assertThrows(BadRequestException.class, () -> RatingService.categoryFor(bad), String.valueOf(bad));
    }
  }

  @Test
  void eloIsZeroSumForEqualKAndMovesTheRightWay() {
    // equal ratings, new players (K=40): winner +20, loser -20
    assertEquals(1520, RatingService.newRating(1500, 1500, 1, 0));
    assertEquals(1480, RatingService.newRating(1500, 1500, 0, 0));
    assertEquals(1500, RatingService.newRating(1500, 1500, 0.5, 0));
    // beating a stronger player earns more than beating a weaker one
    assertEquals(true, RatingService.newRating(1500, 1800, 1, 0) - 1500 > RatingService.newRating(1500, 1200, 1, 0) - 1500);
    // established players move less (K=20)
    assertEquals(1510, RatingService.newRating(1500, 1500, 1, 30));
  }
}
