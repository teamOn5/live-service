package com.teamon5.livepick.live.domain.enums;

public enum LiveCategory {
  FASHION("패션"),
  BEAUTY("뷰티"),
  FOOD("푸드"),
  LIVING("리빙"),
  DIGITAL_APPLIANCE("디지털/가전"),
  KIDS("키즈"),
  SPORTS("스포츠");

  private final String displayName;

  LiveCategory(String displayName) {
    this.displayName = displayName;
  }

  public String displayName() {
    return displayName;
  }
}
