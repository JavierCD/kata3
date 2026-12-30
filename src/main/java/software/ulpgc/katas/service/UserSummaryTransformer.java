package software.ulpgc.katas.service;

import software.ulpgc.katas.domain.model.User;
import software.ulpgc.katas.domain.model.UserSummary;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class UserSummaryTransformer {

    public UserSummary summarize(List<User> users) {
        Map<String, Long> byGender = new TreeMap<>();
        for (User user : users) {
            byGender.merge(user.gender().name(), 1L, Long::sum);
        }
        List<String> names = users.stream()
                .map(User::name)
                .toList();
        return new UserSummary(users.size(), byGender, names);
    }
}