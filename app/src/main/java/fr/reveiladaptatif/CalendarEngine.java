package fr.reveiladaptatif;

import java.time.*;
import java.time.format.*;
import java.util.*;

/** Pure Java parser for ADE's explicit VEVENTs and the wake-up calculation. */
public final class CalendarEngine {
    public static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    public static final int HORIZON = 14;
    public record Course(Instant start, String title, Instant end, String location) {
        public Course(Instant start, String title) { this(start,title,null,""); }
    }
    public record Day(LocalDate date, Course course, Instant wake) {}
    private record Entry(String uid, int seq, boolean cancelled, Course course) {}
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter SHORT_TIME = DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmm", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
    private CalendarEngine() {}

    public static List<Course> parse(String text) {
        if (text == null) throw new IllegalArgumentException("Agenda vide ou inaccessible.");
        String unfolded = text.replace("\uFEFF", "").replace("\r\n", "\n").replace('\r','\n').replaceAll("\n[ \\t]", "");
        String[] lines = unfolded.split("\n");
        if (!unfolded.trim().startsWith("BEGIN:VCALENDAR") || !unfolded.trim().endsWith("END:VCALENDAR"))
            throw new IllegalArgumentException("La réponse n’est pas un agenda ICS complet. Vérifie le lien UPplanning.");
        Map<String,Entry> entries = new LinkedHashMap<>();
        Map<String,String> props = null;
        int depth = 0, count = 0;
        for (String line : lines) {
            if (line.equalsIgnoreCase("BEGIN:VEVENT")) {
                if (props != null) throw new IllegalArgumentException("Agenda ICS mal formé.");
                props = new LinkedHashMap<>(); depth = 0; continue;
            }
            if (props == null) continue;
            if (line.equalsIgnoreCase("END:VEVENT") && depth == 0) {
                Entry entry = event(props, count++);
                Entry old = entries.get(entry.uid());
                if (old == null || entry.seq() > old.seq() || (entry.seq() == old.seq() && (entry.cancelled() || !old.cancelled()))) entries.put(entry.uid(),entry);
                props = null; continue;
            }
            if (line.startsWith("BEGIN:")) { depth++; continue; }
            if (line.startsWith("END:")) { depth--; if (depth < 0) throw new IllegalArgumentException("Agenda ICS mal formé."); continue; }
            if (depth != 0) continue;
            int colon = line.indexOf(':');
            if (colon > 0) props.put(line.substring(0,colon).toUpperCase(Locale.ROOT),line.substring(colon+1));
        }
        if (props != null) throw new IllegalArgumentException("Agenda ICS incomplet.");
        List<Course> courses = new ArrayList<>();
        for (Entry entry : entries.values()) if (!entry.cancelled() && entry.course() != null) courses.add(entry.course());
        courses.sort(Comparator.comparing(Course::start));
        return courses;
    }

    private static Entry event(Map<String,String> p, int index) {
        String uid = p.getOrDefault("UID", "anonymous-"+index);
        int seq = Integer.parseInt(p.getOrDefault("SEQUENCE", "0"));
        boolean cancelled = "CANCELLED".equalsIgnoreCase(p.get("STATUS"));
        if (p.keySet().stream().anyMatch(k -> k.equals("RRULE") || k.startsWith("RRULE;") || k.equals("RDATE") || k.startsWith("RDATE;") || k.equals("RECURRENCE-ID") || k.startsWith("RECURRENCE-ID;") || k.equals("EXDATE") || k.startsWith("EXDATE;")))
            throw new IllegalArgumentException("Récurrences ICS non prises en charge : utilise l’export ADE détaillé.");
        if (cancelled) return new Entry(uid,seq,true,null);
        for (var prop : p.entrySet()) {
            String key = prop.getKey(), value = prop.getValue().trim();
            if (!(key.equals("DTSTART") || key.startsWith("DTSTART;"))) continue;
            if (key.contains("VALUE=DATE;") || key.endsWith("VALUE=DATE") || value.matches("\\d{8}")) return new Entry(uid,seq,false,null);
            Instant start = parseTime(key,value);
            Instant end = null;
            for (var candidate : p.entrySet()) {
                String k=candidate.getKey();
                if (k.equals("DTEND") || k.startsWith("DTEND;")) {
                    try { Instant e=parseTime(k,candidate.getValue().trim()); if(e.isAfter(start)) end=e; } catch(RuntimeException ignored) {}
                    break;
                }
            }
            return new Entry(uid,seq,false,new Course(start,unescape(p.getOrDefault("SUMMARY", "Cours")),end,unescape(p.getOrDefault("LOCATION", ""))));
        }
        throw new IllegalArgumentException("Un événement ne contient pas de date de début.");
    }

    private static String unescape(String value) {
        StringBuilder out=new StringBuilder();
        for(int i=0;i<value.length();i++) {
            char ch=value.charAt(i);
            if(ch=='\\' && i+1<value.length()) {
                char next=value.charAt(++i);
                if(next=='n'||next=='N') out.append(' ');
                else if(next=='\\'||next==','||next==';') out.append(next);
                else out.append('\\').append(next);
            } else out.append(ch);
        }
        return out.toString().trim();
    }

    private static Instant parseTime(String key,String value) {
        String zoneName=PARIS.getId();
        for(String part:key.split(";")) if(part.startsWith("TZID=")) zoneName=part.substring(5).replace("\"", "");
        ZoneId zone=PARIS;
        if(value.endsWith("Z")) { zone=ZoneOffset.UTC; value=value.substring(0,value.length()-1); }
        else if(!zoneName.equalsIgnoreCase(PARIS.getId())) {
            String requested=zoneName;
            if(requested.equalsIgnoreCase("UTC")||requested.equalsIgnoreCase("GMT")) zone=ZoneOffset.UTC;
            else zone=ZoneId.of(ZoneId.getAvailableZoneIds().stream().filter(z->z.equalsIgnoreCase(requested)).findFirst().orElseThrow(()->new IllegalArgumentException("Fuseau ICS non reconnu : "+requested)));
        }
        return LocalDateTime.parse(value,value.length()==13?SHORT_TIME:DATE_TIME).atZone(zone).toInstant();
    }

    public static List<Course> coursesOn(List<Course> courses,LocalDate day) {
        List<Course> result=new ArrayList<>();
        for(Course course:courses) if(course.start().atZone(PARIS).toLocalDate().equals(day)) result.add(course);
        result.sort(Comparator.comparing(Course::start));
        return result;
    }

    public static List<Day> plan(List<Course> courses, Instant now, int minutes) {
        if (minutes < 0 || minutes > 720) throw new IllegalArgumentException("Délai total hors limites.");
        Map<LocalDate,Course> first = new HashMap<>();
        for (Course course : courses) {
            LocalDate day = course.start().atZone(PARIS).toLocalDate();
            first.merge(day, course, (a,b) -> a.start().isBefore(b.start()) ? a : b);
        }
        LocalDate today = now.atZone(PARIS).toLocalDate();
        List<Day> days = new ArrayList<>();
        for (int i=0; i<HORIZON; i++) {
            LocalDate day = today.plusDays(i);
            Course course = first.get(day);
            Instant wake = course == null ? null : course.start().minusSeconds(minutes*60L);
            days.add(new Day(day,course,wake));
        }
        return days;
    }
}
