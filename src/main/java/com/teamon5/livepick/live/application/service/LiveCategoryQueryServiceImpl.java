package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.application.dto.LiveCategoryResult;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class LiveCategoryQueryServiceImpl implements LiveCategoryQueryService {

  @Override
  public List<LiveCategoryResult> getCategories() {
    return Arrays.stream(LiveCategory.values())
        .map(LiveCategoryResult::from)
        .toList();
  }
}
