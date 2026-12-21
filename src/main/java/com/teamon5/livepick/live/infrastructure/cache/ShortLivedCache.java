package com.teamon5.livepick.live.infrastructure.cache;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.LongSupplier;

// 같은 키의 동시 요청은 로더를 한 번만 실행한다. 로더가 null을 돌려주면 저장하지 않는다.
public final class ShortLivedCache<K, V> {

  private final Duration ttl;
  private final int maxEntries;
  private final LongSupplier nanoClock;
  private final Map<K, Entry<V>> entries = new ConcurrentHashMap<>();
  private final Map<K, CompletableFuture<V>> inFlight = new ConcurrentHashMap<>();

  public ShortLivedCache(Duration ttl, int maxEntries) {
    this(ttl, maxEntries, System::nanoTime);
  }

  ShortLivedCache(Duration ttl, int maxEntries, LongSupplier nanoClock) {
    this.ttl = ttl;
    this.maxEntries = maxEntries;
    this.nanoClock = nanoClock;
  }

  public V get(K key, Function<K, V> loader) {
    Entry<V> cached = entries.get(key);
    if (cached != null && cached.isFresh(nanoClock.getAsLong())) {
      return cached.value();
    }
    CompletableFuture<V> mine = new CompletableFuture<>();
    CompletableFuture<V> existing = inFlight.putIfAbsent(key, mine);
    if (existing != null) {
      return await(existing);
    }
    try {
      V value = loader.apply(key);
      if (value != null) {
        store(key, value);
      }
      mine.complete(value);
      return value;
    } catch (RuntimeException e) {
      mine.completeExceptionally(e);
      throw e;
    } finally {
      inFlight.remove(key, mine);
    }
  }

  private void store(K key, V value) {
    if (entries.size() >= maxEntries) {
      evictExpired();
    }
    if (entries.size() >= maxEntries) {
      entries.clear();
    }
    entries.put(key, new Entry<>(value, nanoClock.getAsLong() + ttl.toNanos()));
  }

  private void evictExpired() {
    long now = nanoClock.getAsLong();
    entries.entrySet().removeIf(entry -> !entry.getValue().isFresh(now));
  }

  private V await(CompletableFuture<V> future) {
    try {
      return future.join();
    } catch (CompletionException e) {
      if (e.getCause() instanceof RuntimeException runtime) {
        throw runtime;
      }
      throw e;
    }
  }

  private record Entry<V>(V value, long expiresAtNanos) {

    boolean isFresh(long nowNanos) {
      return nowNanos - expiresAtNanos < 0;
    }
  }
}
