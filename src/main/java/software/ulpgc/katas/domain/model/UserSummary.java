package software.ulpgc.katas.domain.model;

import java.util.List;
import java.util.Map;

public record UserSummary(int total, Map<String, Long> byGender, List<String> names) {
}
