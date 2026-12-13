package com.teamon5.livepick.media.domain.model;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;

public record MediaFile(String fileName, String fileType, Long fileSize) {

  public MediaFile {
    if (fileSize != null && fileSize < 0) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
  }
}
