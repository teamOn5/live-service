package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.teamon5.livepick.live.application.dto.LiveCategoryResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class LiveCategoryQueryServiceImplTest {

  private final LiveCategoryQueryService service = new LiveCategoryQueryServiceImpl();

  @Test
  void 모든_카테고리를_선언_순서대로_코드와_한글_이름으로_반환한다() {
    List<LiveCategoryResult> categories = service.getCategories();

    assertThat(categories)
        .extracting(LiveCategoryResult::code, LiveCategoryResult::name)
        .containsExactly(
            tuple("FASHION", "패션"),
            tuple("BEAUTY", "뷰티"),
            tuple("FOOD", "푸드"),
            tuple("LIVING", "리빙"),
            tuple("DIGITAL_APPLIANCE", "디지털/가전"),
            tuple("KIDS", "키즈"),
            tuple("SPORTS", "스포츠"));
  }
}
