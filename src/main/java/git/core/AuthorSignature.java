package git.core;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents a Git author/committer/tagger identity with timestamp and timezone.
 */
public record AuthorSignature(String name, String email, long epochSeconds, String timezone) {

    public static AuthorSignature now(String name, String email) {
        ZonedDateTime zdt = ZonedDateTime.now();
        String tz = zdt.getOffset().getId().equals("Z") ? "+0000" : zdt.getOffset().getId().replace(":", "");
        return new AuthorSignature(name, email, zdt.toEpochSecond(), tz);
    }

    public String format() {
        return String.format("%s <%s> %d %s", name, email, epochSeconds, timezone);
    }

    public String formatHumanDate() {
        ZoneOffset offset = ZoneOffset.of(timezone.substring(0, 3) + ":" + timezone.substring(3));
        ZonedDateTime zdt = Instant.ofEpochSecond(epochSeconds).atZone(offset);
        return zdt.format(DateTimeFormatter.RFC_1123_DATE_TIME);
    }

    public static AuthorSignature parse(String line) {
        int lt = line.indexOf('<');
        int gt = line.indexOf('>');
        String name = line.substring(0, lt).trim();
        String email = line.substring(lt + 1, gt).trim();
        String[] rest = line.substring(gt + 1).trim().split("\\s+");
        long epoch = Long.parseLong(rest[0]);
        String tz = rest.length > 1 ? rest[1] : "+0000";
        return new AuthorSignature(name, email, epoch, tz);
    }
}
