package com.campus.modules.ai.identity;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import java.util.*;
import java.util.regex.*;

/** Deterministic extraction of locally submitted account identifiers; no user PII is sent to a model. */
public final class AdminAccountIntent {
    public enum Action { CREATE, ENABLE, DISABLE, QUERY }
    public record Command(Action action, String accountNo, String name, String role, List<String> publicActionWords) {}
    private static final Pattern ACTION = Pattern.compile(
            "新建|创建|建立|添加|开通|注册|重新启用|恢复|解封|重新激活|(?<!已)(?<!是否)启用(?!状态)|删除|移除|(?<!已)停用(?!状态)|禁用|注销|查询|查找|查看|检索|查一下|查一查|看看");
    private static final Pattern AMBIGUOUS_RESTORE = Pattern.compile("恢复\\s*(?:到|为|成)?\\s*(?:停用|禁用|注销|冻结)");
    private static final Pattern NUMBER = Pattern.compile("(?:学号|工号|账号|账户|帐号|编号)\\s*(?:为|是|叫|[:：=])?\\s*([A-Za-z0-9][A-Za-z0-9_.-]{1,63})(?![A-Za-z0-9_.-])");
    private static final Pattern NAME = Pattern.compile("(?:姓名|名字|名为|叫)\\s*(?:为|是|[:：=])?\\s*([\\p{L}][\\p{L}·. -]{0,39}?)(?=\\s*(?:[,，。；;、！？!?]|学号|工号|账号|账户|角色|身份|所属|专业|学院|班级|$))");
    private static Action action(String w) {
        return switch (w) {
            case "新建", "创建", "建立", "添加", "开通", "注册" -> Action.CREATE;
            case "重新启用", "启用", "恢复", "解封", "重新激活" -> Action.ENABLE;
            case "删除", "移除", "停用", "禁用", "注销" -> Action.DISABLE;
            default -> Action.QUERY;
        };
    }
    public static Command parse(String value) {
        if (value == null || value.isBlank() || value.length() > 240) throw invalid("请输入 1–240 字的单个账号操作指令");
        String text=value.trim();
        if (Pattern.compile("不[要许用能]|无需|不必|不想|不可以|请勿|(?:不|别)\\s*(?:把|恢复|重新启用|重新激活|启用|解封|停用|删除|创建)|禁止|取消|暂缓|如果|假如|除非|或者|还是|之后|批量|所有账号|全部账户|所有账户|全部账号|每个账号|管理员|权限|授予|提升|密码|验证码|SQL|脚本|专业|学院|班级|所属",Pattern.CASE_INSENSITIVE).matcher(text).find())
            throw invalid("助手不处理否定、批量、密码、权限、管理员及组织分配指令，请使用专门管理页面");
        if (AMBIGUOUS_RESTORE.matcher(text).find()) throw invalid("请明确说明要恢复登录还是停用账号");
        Set<Action> actions=EnumSet.noneOf(Action.class);List<String> words=new ArrayList<>();
        Matcher m=ACTION.matcher(text);
        while(m.find()){actions.add(action(m.group()));words.add(m.group());}
        if(actions.size()!=1)throw invalid("请只指定创建、停用、恢复或查询中的一项操作");
        Set<String> nos=new LinkedHashSet<>();m=NUMBER.matcher(text);while(m.find())nos.add(m.group(1));
        if(nos.size()!=1)throw invalid("请明确且仅提供一个学号、工号或账号编号");
        String no=nos.iterator().next();Action a=actions.iterator().next();
        if (Pattern.compile("(?:和|及|以及|与|、)\\s*[A-Za-z0-9]").matcher(text).find())
            throw invalid("请不要在同一条指令中指定多个账号");
        String name=null,role=null;
        if(a==Action.CREATE){
            boolean student=text.contains("学生")||text.contains("学号"),teacher=text.contains("教师")||text.contains("老师")||text.contains("工号");
            if(student==teacher)throw invalid("请选择普通学生或教师身份，不支持混合角色");
            role=student?"student":"teacher";
            m=NAME.matcher(text);Set<String> names=new LinkedHashSet<>();while(m.find())names.add(m.group(1).trim());
            if(names.size()!=1||names.iterator().next().isBlank())throw invalid("请提供姓名，例如：创建学生账号，姓名张三，学号20260001");
            name=names.iterator().next();
        }
        String remaining=NUMBER.matcher(text).replaceAll("");
        remaining=NAME.matcher(remaining).replaceAll("");
        if (Pattern.compile("[A-Za-z0-9]").matcher(remaining).find())
            throw invalid("检测到额外编号或不支持的参数，请只提供一个账号");
        return new Command(a,no,name,role,List.copyOf(words));
    }
    private static BizException invalid(String text){return new BizException(ErrorCode.PARAM_INVALID,text);}
}
