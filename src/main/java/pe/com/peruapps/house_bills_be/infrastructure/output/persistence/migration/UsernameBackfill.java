package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.migration;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;

/**
 * Works out which stored usernames must change before usernames become unique. Users are taken in
 * id order: the first owner of a username keeps it (lowercased); a later duplicate, or a missing
 * username, gets the generated form with 4 letters of the user id, never one another user owns.
 * Deterministic, so running it again changes nothing.
 */
class UsernameBackfill {

  record StoredUser(String id, String name, String lastName, String userName) {}

  private final UsernameRules usernameRules;

  UsernameBackfill(UsernameRules usernameRules) {
    this.usernameRules = usernameRules;
  }

  /** Only the users whose stored username changes, by id. */
  Map<String, String> changes(List<StoredUser> users) {
    var ordered = users.stream().sorted(Comparator.comparing(StoredUser::id)).toList();
    Set<String> taken = new HashSet<>();
    Map<String, String> kept = new HashMap<>();
    for (var user : ordered) {
      if (isBlank(user.userName())) continue;
      String normalized = usernameRules.normalize(user.userName());
      if (taken.add(normalized)) kept.put(user.id(), normalized);
    }
    Map<String, String> changes = new HashMap<>();
    for (var user : ordered) {
      String assigned = kept.computeIfAbsent(user.id(), id -> generate(user, taken));
      if (!assigned.equals(user.userName())) changes.put(user.id(), assigned);
    }
    return changes;
  }

  private String generate(StoredUser user, Set<String> taken) {
    String base = usernameRules.withLetters(user.name(), user.lastName(), user.id());
    for (int attempt = 1; ; attempt++) {
      String candidate = usernameRules.candidate(base, attempt);
      if (taken.add(candidate)) return candidate;
    }
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
