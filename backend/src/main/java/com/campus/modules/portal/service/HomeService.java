package com.campus.modules.portal.service;
import com.campus.framework.aop.ActorAccess;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.service.AcademicReadService;
import com.campus.modules.identity.service.IdentityReadService;
import com.campus.modules.reservation.service.ReservationReadService;
import com.campus.modules.notify.service.NotificationReadService;
import com.campus.modules.analytics.service.AnalyticsReadService;
import com.campus.modules.portal.dto.HomeView;
import com.campus.modules.portal.dto.PortalModels.*;
import com.campus.common.api.PageQuery;
import com.campus.common.exception.BizException;
import java.util.*;
import java.time.*;
import java.util.function.Supplier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
@Service
public class HomeService {
    private final ActorAccess actors; private final ObjectProvider<IdentityReadService> identity; private final ObjectProvider<AcademicReadService> academic; private final ObjectProvider<ReservationReadService> reservations; private final ObjectProvider<NotificationReadService> notifications; private final ObjectProvider<AnalyticsReadService> analytics;
    public HomeService(ActorAccess actors,ObjectProvider<IdentityReadService> identity,ObjectProvider<AcademicReadService> academic,ObjectProvider<ReservationReadService> reservations,ObjectProvider<NotificationReadService> notifications,ObjectProvider<AnalyticsReadService> analytics){this.actors=actors;this.identity=identity;this.academic=academic;this.reservations=reservations;this.notifications=notifications;this.analytics=analytics;}
    public HomeView home() { return home(null); }

    public HomeView home(LocalDate requestedDate) {
        Actor actor = actors.require();
        ZonedDateTime now = ZonedDateTime.now(PortalService.ZONE);
        LocalDate date = requestedDate == null ? now.toLocalDate() : requestedDate;
        var account = ActorAccess.dependency(identity).account(actor.accountId(), actor);
        var academicRead = ActorAccess.dependency(academic);
        var day = academicRead.calendarDay(date, actor);
        var events = academicRead.sessions(date, actor).stream()
                .map(session -> new HomeView.Event(session.id(), session.courseName(), session.spaceId(),
                        session.start(), session.end(), "class", session.teachingClassId()))
                .toList();
        var receipts = ActorAccess.dependency(reservations).ownReservations(date, actor);
        return new HomeView(date, now.getHour() * 60 + now.getMinute(), day.week(), account.name(),
                day.semesterId(), events, receipts);
    }
    public Workbench workbench(){var a=actors.require();if(!Set.of("admin","operator","logistics","academic","counselor").contains(a.role()))throw new BizException(com.campus.common.api.ErrorCode.AUTH_FORBIDDEN);var date=LocalDate.now(PortalService.ZONE);Map<String,Object> data=new LinkedHashMap<>();List<String> unavailable=new ArrayList<>();if(!"student".equals(a.role())){optional(data,unavailable,"messages",()->ActorAccess.dependency(notifications).messages(PageQuery.defaults(),a));if(Set.of("admin","operator","logistics","academic","counselor").contains(a.role()))optional(data,unavailable,"metrics",()->ActorAccess.dependency(analytics).overview(date,date,a));}HomeView h=null;try{h=home();}catch(BizException e){if(e.code()!=com.campus.common.api.ErrorCode.SYS_UNAVAILABLE_DEPENDENCY&&e.code()!=com.campus.common.api.ErrorCode.AUTH_FORBIDDEN)throw e;unavailable.add("home");}return new Workbench(a.role(),h,data,unavailable);}
    private static void optional(Map<String,Object> output,List<String> unavailable,String name,Supplier<?> supplier){try{output.put(name,supplier.get());}catch(BizException e){if(e.code()!=com.campus.common.api.ErrorCode.SYS_UNAVAILABLE_DEPENDENCY && e.code()!=com.campus.common.api.ErrorCode.AUTH_FORBIDDEN)throw e;unavailable.add(name);}}
    public List<ServiceEntry> services(){
        Actor a=actors.require();
        if(!Set.of("student","teacher").contains(a.role()))throw new BizException(com.campus.common.api.ErrorCode.AUTH_FORBIDDEN);
        List<ServiceEntry> items=new ArrayList<>(List.of(entry("M05","通知公告"),entry("M07","办事指南"),entry("M09","我的课表"),entry("M13","teacher".equals(a.role())?"教学考勤":"考勤与签到"),entry("M26","校园活动"),entry("M29","失物招领"),entry("M33","意见反馈"),entry("M35","消息中心"),entry("M37","智能助手")));
        if("student".equals(a.role()))items.addAll(List.of(entry("M11","我的成绩"),entry("M12","考试安排"),entry("M14","请假申请"),entry("M17","我的宿舍"),entry("M18","校园报修"),entry("M22","场地查询"),entry("M24","我的预约")));
        return List.copyOf(items);
    }
    private ServiceEntry entry(String code,String title){return new ServiceEntry(code,title,"/p/"+code);}
}
