import fr.reveiladaptatif.CalendarEngine;
import java.time.*;
import java.util.*;

public class CalendarEngineTest {
    static String wrap(String... events) { return "BEGIN:VCALENDAR\r\nVERSION:2.0\r\n"+String.join("\r\n",events)+"\r\nEND:VCALENDAR\r\n"; }
    static String event(String uid,String start,String extras) { return "BEGIN:VEVENT\r\nUID:"+uid+"\r\n"+start+"\r\n"+extras+"\r\nEND:VEVENT"; }
    static void eq(Object a,Object b){if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
    static void rejects(String text){try{CalendarEngine.parse(text);throw new AssertionError("Invalid feed accepted");}catch(RuntimeException expected){}}
    public static void main(String[] args) {
        var now=Instant.parse("2026-12-15T20:00:00Z");
        String a=event("early","DTSTART:20261216T070000Z","SUMMARY:Maths");
        String b=event("late","DTSTART;TZID=Europe/Paris:20261216T100000","SUMMARY:Thermo\r\n dynamique");
        String c=event("thurs","DTSTART:20261217T083000","SUMMARY:Physique");
        String d=event("holiday","DTSTART;VALUE=DATE:20261218","SUMMARY:Vacances");
        String cancel=event("early","DTSTART:20261216T070000Z","SEQUENCE:1\r\nSTATUS:CANCELLED");
        var courses=CalendarEngine.parse(wrap(a,b,c,d));eq(courses.size(),3);eq(courses.get(1).title(),"Thermodynamique");
        var plan=CalendarEngine.plan(courses,now,75);eq(plan.size(),14);eq(plan.get(1).wake(),Instant.parse("2026-12-16T05:45:00Z"));eq(plan.get(2).wake(),Instant.parse("2026-12-17T06:15:00Z"));eq(plan.get(3).wake(),null);
        var moved=CalendarEngine.plan(CalendarEngine.parse(wrap(a,b,c,d,cancel)),now,75);eq(moved.get(1).wake(),Instant.parse("2026-12-16T07:45:00Z"));
        eq(CalendarEngine.plan(CalendarEngine.parse(wrap(b,c,d)),now,75).get(1).wake(),moved.get(1).wake());
        var summer=CalendarEngine.parse(wrap(event("summer","DTSTART;TZID=Europe/Paris:20260701T080000","SUMMARY:Cours")));eq(summer.get(0).start(),Instant.parse("2026-07-01T06:00:00Z"));
        eq(CalendarEngine.parse(wrap()).size(),0);
        rejects("<html>Login</html>");rejects("BEGIN:VCALENDAR\nBEGIN:VEVENT\nEND:VCALENDAR");
        rejects(wrap(event("repeat","DTSTART:20261216T080000Z","RRULE:FREQ=WEEKLY")));
        rejects(wrap(event("bad","DTSTART:20261316T080000Z","SUMMARY:Invalid")));
        rejects(wrap(event("unknown","DTSTART;TZID=Not/AZone:20261216T080000","SUMMARY:Invalid")));
        String lab=event("lab","DTSTART;TZID=Europe/Paris:20261216T140000","SUMMARY:TP\\, groupe A\r\nLOCATION:Salle B\\; 203\r\nDTEND;TZID=Europe/Paris:20261216T160000");
        var all=CalendarEngine.parse(wrap(lab,b,a,c));
        var wednesday=CalendarEngine.coursesOn(all,LocalDate.of(2026,12,16));
        eq(wednesday.size(),3);eq(wednesday.get(0).title(),"Maths");eq(wednesday.get(2).title(),"TP, groupe A");
        eq(wednesday.get(2).location(),"Salle B; 203");eq(wednesday.get(2).end(),Instant.parse("2026-12-16T15:00:00Z"));
        eq(wednesday.get(0).end(),null);eq(wednesday.get(0).location(),"");
        eq(CalendarEngine.coursesOn(all,LocalDate.of(2026,12,18)).size(),0);
        eq(CalendarEngine.coursesOn(CalendarEngine.parse(wrap(a,b,cancel)),LocalDate.of(2026,12,16)).size(),1);
        String night=event("night","DTSTART:20261215T233000Z","DTEND:20261216T003000Z\r\nSUMMARY:Cours de nuit");
        eq(CalendarEngine.coursesOn(CalendarEngine.parse(wrap(night)),LocalDate.of(2026,12,16)).size(),1);
        String invalidEnd=event("end","DTSTART:20261216T080000Z","DTEND:invalid");
        eq(CalendarEngine.parse(wrap(invalidEnd)).get(0).end(),null);
        System.out.println("OK - 25 verifications : reveil, dates, annulations, cours du jour, horaires de fin, salles et tri.");
    }
}
