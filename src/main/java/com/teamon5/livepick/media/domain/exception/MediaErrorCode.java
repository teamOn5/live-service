package com.teamon5.livepick.media.domain.exception;

import com.msa.common.core.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum MediaErrorCode implements ErrorCode {

  INVALID_MEDIA_FILE_SIZE("MEDIA4001", HttpStatus.BAD_REQUEST, "이미지는 10MB 이하여야 합니다."),
  INVALID_MEDIA_FILE_TYPE("MEDIA4002", HttpStatus.BAD_REQUEST, "이미지 파일만 올릴 수 있습니다."),
  MEDIA_OBJECT_MISMATCH("MEDIA4003", HttpStatus.BAD_REQUEST, "업로드된 파일이 요청 정보와 다릅니다."),
  MEDIA_UPLOAD_FORBIDDEN("MEDIA4030", HttpStatus.FORBIDDEN, "본인이 발급받은 업로드만 완료할 수 있습니다."),
  MEDIA_NOT_FOUND("MEDIA4040", HttpStatus.NOT_FOUND, "미디어를 찾을 수 없습니다."),
  MEDIA_UPLOAD_EXPIRED("MEDIA4090", HttpStatus.CONFLICT, "업로드 URL이 만료되었습니다. 새 URL을 발급받아 주세요."),
  MEDIA_OBJECT_NOT_FOUND("MEDIA4091", HttpStatus.CONFLICT, "업로드된 파일이 없습니다. 업로드 후 다시 완료 요청해 주세요."),
  MEDIA_STORAGE_FAILED("MEDIA5000", HttpStatus.INTERNAL_SERVER_ERROR, "이미지를 저장하지 못했습니다.");

  private final String code;
  private final HttpStatus httpStatus;
  private final String message;

  MediaErrorCode(String code, HttpStatus httpStatus, String message) {
    this.code = code;
    this.httpStatus = httpStatus;
    this.message = message;
  }

  @Override
  public HttpStatus status() {
    return httpStatus;
  }

  @Override
  public String code() {
    return code;
  }

  @Override
  public String message() {
    return message;
  }
}