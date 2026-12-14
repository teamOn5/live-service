package com.teamon5.livepick.livestream.presentation.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LiveChatMessageSendRequestTest {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  void 내용이_비어_있으면_거절한다() {
    assertThat(violationsOf(new LiveChatMessageSendRequest("", false))).isNotEmpty();
  }

  @Test
  void 내용이_공백만_있으면_거절한다() {
    assertThat(violationsOf(new LiveChatMessageSendRequest("   ", false))).isNotEmpty();
  }

  @Test
  void 내용이_1자이면_허용한다() {
    assertThat(violationsOf(new LiveChatMessageSendRequest("가", false))).isEmpty();
  }

  @Test
  void 내용이_100자이면_허용한다() {
    assertThat(violationsOf(new LiveChatMessageSendRequest("가".repeat(100), false))).isEmpty();
  }

  @Test
  void 내용이_101자이면_거절한다() {
    assertThat(violationsOf(new LiveChatMessageSendRequest("가".repeat(101), false))).isNotEmpty();
  }

  private static Set<ConstraintViolation<LiveChatMessageSendRequest>> violationsOf(
      LiveChatMessageSendRequest request) {
    return VALIDATOR.validate(request);
  }
}
