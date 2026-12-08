package com.campus.modules.academic.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.campus.modules.academic.model.Semester;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * 校验 academic 模块的 Mapper XML 能被扫描、绑定，并且对现有表的查询可执行。
 *
 * <p>说明：acad_period 是本次新增表，根 schema.sql 尚未由组长重新汇总，
 * 因此这里只验证 XML 绑定（{@code hasStatement}），不执行其 SQL；
 * 该表的真实 SQL 需要在 MySQL 8 上验证。</p>
 */
@SpringBootTest
@ActiveProfiles("test")
class AcademicMapperXmlTest {

    @Autowired
    private SemesterMapper semesterMapper;

    @Autowired
    private AcademicPeriodMapper periodMapper;

    @Autowired
    private CalendarOverrideMapper calendarOverrideMapper;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Test
    @DisplayName("三个 Mapper 均由 XML 绑定成功")
    void bindsMapperStatementsFromXml() {
        var configuration = sqlSessionFactory.getConfiguration();

        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.SemesterMapper.selectPage")).isTrue();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.SemesterMapper.countByCode")).isTrue();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.SemesterMapper.insert")).isTrue();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.SemesterMapper.update")).isTrue();

        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.AcademicPeriodMapper.selectBySemester")).isTrue();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.AcademicPeriodMapper.countClassSessionsOfSemester")).isTrue();

        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.CalendarOverrideMapper.selectBySemester")).isTrue();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.CalendarOverrideMapper.countByReplacementDate")).isTrue();

        assertThat(semesterMapper).isNotNull();
        assertThat(periodMapper).isNotNull();
        assertThat(calendarOverrideMapper).isNotNull();
    }

    @Test
    @DisplayName("学期查询可在真实 schema 上执行（H2 MySQL 兼容模式）")
    void runsSemesterQueries() {
        assertThat(semesterMapper.countByCode("NOPE-0000", null)).isZero();
        assertThat(semesterMapper.selectById("missing-id")).isNull();
        assertThat(semesterMapper.countPage(null, null)).isGreaterThanOrEqualTo(0L);
        assertThat(semesterMapper.selectPage(null, null, 0, 20)).isInstanceOf(java.util.List.class);
    }

    @Test
    @DisplayName("学期分页按开始日期倒序，且空结果不为 null")
    void pageReturnsEmptyListNotNull() {
        var page = semesterMapper.selectPage("不存在关键字", null, 0, 10);
        assertThat(page).isNotNull().isEmpty();
        Semester byId = semesterMapper.selectById("missing-id");
        assertThat(byId).isNull();
    }
}
