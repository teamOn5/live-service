package com.teamon5.livepick.live.application.dto;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand.Host;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class LiveCreateCommandTest {

  private static final LocalDateTime START = LocalDateTime.of(2099, 12, 1, 20, 0);

  @Test
  void 호스트마다_서로_다른_사진_순번을_가리키면_생성된다() {
    assertThatCode(() -> command(List.of(new Host("유진", 1), new Host("민수", null),
        new Host("지수", 0)), 2)).doesNotThrowAnyException();
  }

  @Test
  void 사진_순번이_파일_개수를_넘으면_400() {
    assertInvalid(List.of(new Host("유진", 1)), 1);
  }

  @Test
  void 두_호스트가_같은_사진을_가리키면_400() {
    assertInvalid(List.of(new Host("유진", 0), new Host("민수", 0)), 1);
  }

  @Test
  void 어느_호스트에도_연결되지_않은_사진이_있으면_400() {
    assertInvalid(List.of(new Host("유진", 0), new Host("민수", null)), 2);
  }

  private void assertInvalid(List<Host> hosts, int imageCount) {
    assertThatThrownBy(() -> command(hosts, imageCount))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.INVALID_INPUT);
  }

  private LiveCreateCommand command(List<Host> hosts, int imageCount) {
    List<ImageUpload> images = IntStream.range(0, imageCount)
        .mapToObj(i -> image())
        .toList();
    return new LiveCreateCommand(UUID.randomUUID(), UUID.randomUUID(), "겨울 니트", null,
        LiveCategory.FASHION, image(), hosts, images, List.of(), START, START.plusHours(1),
        List.of(), List.of());
  }

  private ImageUpload image() {
    return new ImageUpload("image.png", "image/png", 100L,
        () -> new ByteArrayInputStream(new byte[0]));
  }
}
