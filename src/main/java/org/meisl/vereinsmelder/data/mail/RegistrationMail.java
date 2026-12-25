package org.meisl.vereinsmelder.data.mail;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** A team was registered or withdrawn. Plain data, because the mail is written after the transaction ended. */
public record RegistrationMail(boolean registered, UUID clubId, String teamName, UUID competitionId,
                               String competitionName, LocalDate date, String venue, LocalDateTime registrationEnd,
                               LocalDateTime happenedAt, String actorName, boolean byAdmin) {
}
