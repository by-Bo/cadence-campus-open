package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.StudentAccount;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 学号 → 学生账号的只读查询（成绩导入用）。
 *
 * <p>身份主数据归属成员 1，本模块只读，不写入、不建表。</p>
 */
@Mapper
public interface StudentDirectoryMapper {

    List<StudentAccount> selectByAccountNos(@Param("accountNos") List<String> accountNos);
}
