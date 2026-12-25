package org.meisl.vereinsmelder.data.entity;

import jakarta.persistence.Entity;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Getter;
import lombok.Setter;

/** Where competitions take place. Only the name is required. */
@Entity
@Getter
@Setter
public class Venue extends AbstractEntity {
    private String name;
    private String toponym;
    private String street;
    private String streetNumber;
    private String addition;
    private String zip;

    /** Name and address on one line, without the parts that are missing. */
    public String getDescription() {
        return join(", ", name, getAddress());
    }

    public String getAddress() {
        return join(", ", join(" ", street, streetNumber), addition, join(" ", zip, toponym));
    }

    public String getMapLink() {
        return "https://www.google.com/maps/search/?api=1&query="
                + URLEncoder.encode(getDescription(), StandardCharsets.UTF_8);
    }

    private static String join(String separator, String... parts) {
        return Stream.of(parts).filter(part -> part != null && !part.isBlank())
                .collect(Collectors.joining(separator));
    }
}
