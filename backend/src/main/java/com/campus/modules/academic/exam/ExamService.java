package com.campus.modules.academic.exam;
import com.campus.common.api.*;
import com.campus.common.exception.BizException;
import com.campus.common.util.*;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.CampusDomainAccess;
import com.campus.modules.academic.exam.ExamModels.*;
import com.campus.modules.reservation.service.OccupancyService;
import com.campus.modules.reservation.service.OccupancyService.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
@Service
public class ExamService {
 private final ExamMapper mapper;private final OccupancyService occupancy;
 public ExamService(ExamMapper mapper,OccupancyService occupancy){this.mapper=mapper;this.occupancy=occupancy;}
 public PageResult<Exam> list(Actor actor,PageQuery q,String semester,boolean admin){CampusDomainAccess.authenticated(actor);if(admin)manager(actor);else if(!Set.of("student","teacher").contains(actor.role()))throw new BizException(ErrorCode.AUTH_FORBIDDEN);String id=admin?null:actor.accountId();return PageResult.of(mapper.list(id,semester,q.offset(),q.size()),mapper.count(id,semester),q);}
 @Transactional public Exam create(Input input,Actor a){manager(a);var c=mapper.classInfo(input.teachingClassId());if(c==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND,"教学班不存在");mapper.lockSemester(c.semesterId());c=mapper.classInfo(input.teachingClassId());if(!c.enabled())throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,"学期已停用");
  var room=mapper.room(input.spaceId());if(room==null||!room.enabled()||!"ROOM".equals(room.nodeType()))throw new BizException(ErrorCode.PARAM_INVALID,"请选择启用的房间");if(room.capacity()!=null&&mapper.students(c.id())>room.capacity())throw new BizException(ErrorCode.PARAM_INVALID,"考场容量不足");
  var start=input.startsAt();var end=input.endsAt();if(!start.toLocalDate().equals(end.toLocalDate())||start.toLocalDate().isBefore(c.startDate())||start.toLocalDate().isAfter(c.endDate())||start.getSecond()!=0||end.getSecond()!=0||start.getNano()!=0||end.getNano()!=0)throw new BizException(ErrorCode.PARAM_TIME_SLOT,"考试必须在学期内同一天、5分钟对齐");int from=start.getHour()*60+start.getMinute(),to=end.getHour()*60+end.getMinute();var interval=new Interval(room.id(),new TimeSlots.Window(start.toLocalDate(),from,to));
  if(mapper.conflicts(c.id(),c.teacherId(),start,end)>0||mapper.teachingConflict(c.id(),c.teacherId(),start.toLocalDate(),from,to)>0)throw new BizException(ErrorCode.BIZ_CONFLICT_OCCUPANCY,"教学班、教师或学生已有冲突安排");
  String id=Ids.next();occupancy.acquire(List.of(interval),"EXAM",id,a);mapper.insert(id,c.id(),room.id(),start,end,a.accountId());return mapper.find(id);}
 @Transactional public Exam cancel(String id,Actor a){manager(a);Exam row=mapper.lock(id);if(row==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND);if(!"PUBLISHED".equals(row.status()))throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);occupancy.lock(List.of(new SpaceDay(row.spaceId(),row.startsAt().toLocalDate())));occupancy.release("EXAM",id,a);if(mapper.cancel(id,a.accountId())!=1)throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);return mapper.find(id);}
 private void manager(Actor a){CampusDomainAccess.authenticated(a);if(!Set.of("admin","academic").contains(a.role())||!CampusDomainAccess.all(a)||!a.permissions().contains("academic:manage"))throw new BizException(ErrorCode.AUTH_FORBIDDEN);}
}
