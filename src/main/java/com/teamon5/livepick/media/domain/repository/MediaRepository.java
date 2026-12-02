package com.teamon5.livepick.media.domain.repository;

import com.teamon5.livepick.media.domain.model.Media;
import java.util.Collection;
import java.util.List;

public interface MediaRepository {

  Media save(Media media);

  List<Media> findAllById(Collection<Long> ids);
}
