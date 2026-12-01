package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.application.dto.LiveCategoryResult;
import java.util.List;

public interface LiveCategoryQueryService {

  List<LiveCategoryResult> getCategories();
}
