package software.ulpgc.katas.ports;

import software.ulpgc.katas.domain.model.UserSummary;

public interface SummaryWriter {
    void write(UserSummary user);
}
