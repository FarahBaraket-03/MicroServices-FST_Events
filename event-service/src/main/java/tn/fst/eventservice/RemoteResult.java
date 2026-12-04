package tn.fst.eventservice;

import java.time.Duration;
import java.util.List;

/**
 * Empty data accompanied by available=false must never be treated as real zero data. A stale
 * result carries the last valid payload: usable, but the response must still be flagged degraded.
 */
public record RemoteResult<T>(List<T> data, boolean available, boolean stale, String warning) {
  public static <T> RemoteResult<T> ok(List<T> data) {
    return new RemoteResult<>(List.copyOf(data), true, false, "");
  }

  public static <T> RemoteResult<T> unavailable(String dependency) {
    return new RemoteResult<>(
        List.of(), false, false, dependency + " unavailable or returned invalid data");
  }

  public static <T> RemoteResult<T> stale(List<T> data, String dependency, Duration age) {
    return new RemoteResult<>(
        List.copyOf(data),
        true,
        true,
        dependency + " unavailable; showing data cached " + age.toSeconds() + " s ago");
  }

  /** True when the caller must flag its response as degraded. */
  public boolean degraded() {
    return !available || stale;
  }
}
