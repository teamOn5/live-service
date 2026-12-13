package com.teamon5.livepick.media.presentation.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.teamon5.livepick.media.application.service.MediaQueryService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class MediaDownloadControllerTest {

  private final MediaQueryService service = mock(MediaQueryService.class);
  private final MockMvc mockMvc = MockMvcBuilders
      .standaloneSetup(new MediaDownloadController(service)).build();

  @Test
  void 조회하면_임시_URL로_302_리다이렉트하고_응답은_캐시하지_않는다() throws Exception {
    UUID mediaId = UUID.randomUUID();
    when(service.findDownloadUrl(mediaId)).thenReturn("https://signed/k.png?X-Amz-Expires=600");

    mockMvc.perform(get("/api/v1/media/{mediaId}", mediaId))
        .andExpect(status().isFound())
        .andExpect(header().string("Location", "https://signed/k.png?X-Amz-Expires=600"))
        .andExpect(header().string("Cache-Control", "no-store"));
  }
}
