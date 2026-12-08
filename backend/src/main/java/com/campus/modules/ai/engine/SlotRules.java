package com.campus.modules.ai.engine;

import com.campus.modules.ai.dto.AssistantQuery.Slots;
import java.time.LocalDate;
import java.util.regex.*;

/** Local deterministic fallback. Missing/ambiguous values are not guessed. */
public final class SlotRules {
    private SlotRules() {}
    private static final String N="([0-9]{1,3}|[一二三四五六七八九十两]{1,3})";
    public static Slots empty(){ return new Slots(null,null,null,null,null,null); }
    public static boolean bookingIntent(String q) {
        return q.matches("(?is).*(空教室|找.{0,12}(?:教室|会议室|场地)|找一间|查场|教室.{0,8}(?:预约|预订)|(?:想约|我要约|帮我约|预约|预订).{0,24}(?:教室|会议室|场地)|借用.{0,12}(?:教室|场地)|借教室|借场地|自习室|哪间教室|哪些教室|还有.{0,6}空位|room|reserve).*");
    }
    public static Slots merge(Slots base,Slots update){
        if(base==null)base=empty();if(update==null)return base;
        return new Slots(update.date()!=null?update.date():base.date(),update.start()!=null?update.start():base.start(),update.duration()!=null?update.duration():base.duration(),update.people()!=null?update.people():base.people(),update.projector()!=null?update.projector():base.projector(),update.building()!=null?update.building():base.building());
    }
    private static int num(String s){
        try{return Integer.parseInt(s);}catch(NumberFormatException e){String ns="零一二三四五六七八九";if(s.equals("两"))return 2;if(s.equals("十"))return 10;if(s.contains("十")){var a=s.split("十",-1);return (a[0].isEmpty()?1:num(a[0]))*10+(a[1].isEmpty()?0:num(a[1]));}return ns.indexOf(s);}
    }
    public static Slots parse(String q,LocalDate today){
        LocalDate date=null;Integer start=null,duration=null,people=null;Boolean projector=null;String building=null;
        Matcher m=Pattern.compile("(?<!\\d)(20\\d{2}-\\d{2}-\\d{2})(?!\\d)").matcher(q);
        if(m.find())try{date=LocalDate.parse(m.group(1));}catch(RuntimeException ignored){}
        if(date==null){m=Pattern.compile("(?:(20\\d{2})年)?(1[0-2]|[1-9])月([1-9]|[12]\\d|3[01])[日号]").matcher(q);if(m.find())try{int y=m.group(1)==null?today.getYear():Integer.parseInt(m.group(1));date=LocalDate.of(y,Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)));if(m.group(1)==null&&date.isBefore(today))date=date.plusYears(1);}catch(RuntimeException ignored){}}
        if(date==null){if(q.contains("后天"))date=today.plusDays(2);else if(q.contains("明天")||q.contains("明早")||q.contains("明晚"))date=today.plusDays(1);else if(q.contains("今天")||q.contains("今晚")||q.contains("今早"))date=today;}
        m=Pattern.compile("(?<!\\d)([01]?\\d|2[0-3])[:：]([0-5]\\d)(?!\\d)").matcher(q);
        if(m.find()){int h=Integer.parseInt(m.group(1));if(h<12&&q.substring(0,m.start()).matches("(?s).*(下午|晚上|傍晚).*"))h+=12;start=h*60+Integer.parseInt(m.group(2));}
        else{m=Pattern.compile("(上午|早上|下午|晚上|傍晚|中午)?\\s*"+N+"\\s*点(半|[0-5]?\\d分)?").matcher(q);if(m.find()){int h=num(m.group(2)),min=0;String part=m.group(1),sub=m.group(3);if(part!=null&&(part.equals("下午")||part.equals("晚上")||part.equals("傍晚")||part.equals("中午"))&&h<12)h+=12;if("半".equals(sub))min=30;else if(sub!=null)min=Integer.parseInt(sub.replace("分",""));if(h>=0&&h<24)start=h*60+min;}}
        m=Pattern.compile("(?<![\\d.])([0-9]{1,2}\\.[0-9]+)\\s*(?:个)?(?:小时|钟头)").matcher(q);
        if(m.find())duration=(int)Math.round(Double.parseDouble(m.group(1))*60);
        else {m=Pattern.compile(N+"个半(?:小时|钟头)").matcher(q);if(m.find())duration=num(m.group(1))*60+30;else {
            m=Pattern.compile(N+"\\s*(?:个)?(?:小时|钟头)(半)?").matcher(q);
            if(m.find())duration=num(m.group(1))*60+(m.group(2)==null?0:30);
            else if(q.contains("半小时"))duration=30;
            else {m=Pattern.compile(N+"\\s*分钟").matcher(q);if(m.find())duration=num(m.group(1));}
        }}
        m=Pattern.compile(N+"\\s*(?:个)?(?:人|位|名同学)").matcher(q);if(m.find())people=num(m.group(1));
        if(q.matches("(?s).*(不需要|不要|不用|无须|无需).{0,4}投影.*"))projector=false;else if(q.contains("投影"))projector=true;
        if(q.matches("(?s).*(三教|3教|T3|t3).*"))building="T3";else if(q.matches("(?s).*(四教|4教|T4|t4).*"))building="T4";
        if(q.matches("(?s).*(几小时|多久|一两个小时|[0-9]+[~～至-][0-9]+小时).*"))duration=null;
        if(q.matches("(?s).*(几个人|多少人|[0-9]+[~～至-][0-9]+人).*"))people=null;
        if(q.matches("(?s).*[0-9一二三四五六七八九十]+(?:点)?[~～到至-][0-9一二三四五六七八九十]+点.*"))start=null;
        return valid(new Slots(date,start,duration,people,projector,building),today);
    }
    public static Slots valid(Slots s,LocalDate today){
        if(s==null)return empty();LocalDate d=s.date();if(d!=null&&(d.isBefore(today)||d.isAfter(today.plusDays(365))))d=null;
        Integer t=s.start(),u=s.duration(),n=s.people();if(t!=null&&(t<0||t>1435||t%5!=0))t=null;if(u!=null&&(u<5||u>1440||u%5!=0))u=null;if(n!=null&&(n<1||n>1000))n=null;
        String b=s.building();if(b!=null&&!b.matches("[A-Za-z0-9_-]{1,32}"))b=null;return new Slots(d,t,u,n,s.projector(),b);
    }
    public static boolean hasUpdates(Slots s){return s!=null&&(s.date()!=null||s.start()!=null||s.duration()!=null||s.people()!=null||s.projector()!=null||s.building()!=null);}
    public static String missing(Slots s){if(s.date()==null)return "请确认预约的具体日期。";if(s.duration()==null)return "计划使用多长时间（分钟）？";if(s.people()==null)return "一共有多少人使用？";if(s.start()!=null&&s.start()+s.duration()>1440)return "该时段跨越午夜，请重新选择开始时间或时长。";return null;}
}
