package com.teamon5.livepick.live.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.client.ShopAuthorizationClient;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ShopPermissionServiceImpl implements ShopPermissionService {

  private final ShopAuthorizationClient shopAuthorizationClient;

  // 생성·조회·수정은 관리자(MEMBER)와 오너(OWNER) 모두 할 수 있다. 삭제와 관리자 관리는 오너만 한다.
  @Override
  public void validateWritable(UUID shopId, UUID userId) {
    if (shopAuthorizationClient.findShopRole(shopId, userId).isEmpty()) {
      throw new BusinessException(CommonErrorCode.FORBIDDEN);
    }
  }
}
