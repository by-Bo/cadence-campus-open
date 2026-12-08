package com.campus.modules.ai.engine;
import java.util.regex.Pattern;
public final class PrivacyFilter {
    private PrivacyFilter(){}
    private static final Pattern PRIVATE=Pattern.compile("(?i)(?:学号\\s*[:：是为]?\\s*[0-9a-zA-Z]|我的学号|手机号|身份证|电话|联系方式|成绩单|我的密码|密码[:：是为]|验证码[:：是为]?\\s*[0-9a-zA-Z]|请假事由|病历|住院|手术|复诊|医院|发烧|诊断|我[爸妈]|个人成绩|家庭住址|详细住址|住在|银行卡|病因|病情|病假原因|请假原因|学生证|身份证号|银行卡号|联系我|邮箱|email|passport|student id|phone number|address|password\\s*[:=]|medical record|grade report|微信号|联系地址|姓名|我叫|名字叫|我的成绩|我的分数|他的成绩|她的成绩)");
    private static final Pattern TOKENS=Pattern.compile("(?i)(?:[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}|sk-[a-z0-9_-]{8,}|(?<!\\d)\\d{7,18}[xX]?(?!\\d))");
    public static boolean sensitive(String value){return value!=null&&(PRIVATE.matcher(value).find()||TOKENS.matcher(value).find());}
    public static String redact(String value){if(value==null)return null;if(PRIVATE.matcher(value).find())return "[REDACTED_SENSITIVE_TEXT]";return TOKENS.matcher(value).replaceAll("[REDACTED]");}
}
