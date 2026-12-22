---
name: xhzb-java-dev
description: 智慧护工项目（小护智伴/星海智伴）后端Java开发规范。当用户需要开发后端接口、编写Controller/Service/Mapper代码、创建实体类/DTO/VO、编写MyBatis SQL、处理护理业务逻辑、新增数据库表时触发此技能。适用于若依(RuoYi)框架v3.9.1的Java开发，包括CRUD功能、分页查询、权限控制、参数校验等场景。任何涉及xhzb项目的后端代码编写都应先参考本技能。
---

# 智慧护工项目（小护智伴/星海智伴）后端开发规范

## 一、开发依据

### 1.1 数据表结构查询优先级

1. **首先从 `sql/` 目录下的SQL脚本中查询表结构**（`sql/ry_20250522.sql` 为若依基础表，`sql/quartz.sql` 为定时任务表）
2. 如果SQL脚本中查不到对应的表结构，**询问用户**是否需要新建数据表
3. 新建的数据表脚本也追加到 `sql/` 目录中

### 1.2 新建数据表规范

新建表必须严格遵循 `sql/` 目录中已有的语法规范：

- 使用 `drop table if exists` 开头
- 表名使用**小写下划线**命名（snake_case），格式：`模块名_业务名`（如 `nursing_plan`）
- 主键命名 `id`，类型 `bigint(20) not null auto_increment`
- **每个字段必须带 `comment` 注释**
- 必须包含通用审计字段：

```sql
create_by   varchar(64)  default ''  comment '创建者',
create_time datetime                 comment '创建时间',
update_by   varchar(64)  default ''  comment '更新者',
update_time datetime                 comment '更新时间',
```

- 逻辑删除使用 `del_flag` 字段（`char(1) default '0' comment '删除标志（0代表存在 2代表删除）'`）
- 状态字段使用 `status`（`char(1) default '0' comment '状态（0正常 1停用）'`）
- 引擎使用 `innodb`，字符集默认 `utf8mb4`
- 初始化数据直接内嵌在 `create table` 语句之后

### 1.3 API接口文档

- 接口设计应与API文档保持一致
- 模块路径前缀与现有Controller保持一致
- 若依系统管理接口路径：`/system/xxx`
- 护理业务模块接口路径：`/nursing/xxx`

---

## 二、架构要求

### 2.1 三层架构（强制）

所有业务模块统一使用 **Controller → Service → Mapper** 三层架构，严格区分各层职责：

| 层级 | 职责范围 | 文件位置 |
|------|---------|---------|
| **Controller** | 接收请求参数、参数校验、调用Service、返回统一响应。**不写业务逻辑** | `xhzb-admin/.../controller/` 或 `xhzb-nursing-platform/.../controller/` |
| **Service** | 核心业务逻辑、业务规则校验、调用Mapper、事务管理 | `xhzb-system/.../service/` 或 `xhzb-nursing-platform/.../service/` |
| **Mapper** | 数据库操作，SQL编写，**不写业务逻辑** | `xhzb-system/.../mapper/` 或 `xhzb-nursing-platform/.../mapper/` |

### 2.2 Service层分层约定

- **接口**：`IXxxService`（放在 `service/` 包下）
- **实现**：`XxxServiceImpl`（放在 `service/impl/` 包下）
- 使用 `@Service` 注解标注实现类

### 2.3 各层职责边界（重点关注）

```
┌──────────────┐
│  Controller  │  ← 参数接收、@Validated校验、调用Service、返回AjaxResult/TableDataInfo
├──────────────┤     禁止：写SQL、写业务判断、直接调用Mapper
│   Service    │  ← 业务逻辑、数据校验、DTO→Entity转换、事务控制、调用Mapper
├──────────────┤     禁止：直接操作HttpServletRequest/Response
│   Mapper     │  ← SQL/XML映射、数据库操作
└──────────────┘     禁止：写业务逻辑、抛业务异常
```

---

## 三、实体类规则

### 3.1 实体类目录结构

以护理模块为例：

```
xhzb-nursing-platform/src/main/java/com/xhzb/nursing/domain/
├── NursingLevel.java          # 数据库实体（继承 BaseEntity）
├── NursingPlan.java           # 数据库实体
├── NursingProject.java        # 数据库实体
├── dto/                       # 【请求入参】DTO实体
│   ├── NursingPlanDto.java
│   └── NursingProjectPlanDto.java
└── vo/                        # 【接口响应】VO实体
    └── NursingProjectVo.java
```

### 3.2 创建规则

- **请求入参（DTO）**：当现有 Domain 实体无法匹配请求参数时，在 `domain/dto/` 包下创建 DTO 类，按需添加参数校验注解（`@NotNull`、`@NotBlank`、`@NotEmpty` 等）
- **接口响应（VO）**：当现有实体无法满足返回结构时，在 `domain/vo/` 包下创建 VO 类
- **数据库实体（Entity）**：
  - 继承 `com.xhzb.common.core.domain.BaseEntity`（获取审计字段）
  - 树形结构实体继承 `com.xhzb.common.core.domain.TreeEntity`

### 3.3 实体类编写规范

- **所有字段必须添加注释**：`/** 字段说明 */`
- **数据库实体**：手写 getter/setter 方法 + `ToStringBuilder` 实现 `toString()`（**不使用 Lombok @Data**，与项目现有核心实体风格一致）
- **DTO / VO**：使用 Lombok `@Data` 注解简化（与项目现有 DTO/VO 风格一致）
- 不需要写 `Serializable` 接口（BaseEntity 已实现）

**数据库实体类模板：**

```java
package com.xhzb.nursing.domain;

import com.xhzb.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 护理计划对象 nursing_plan
 *
 * @author songyu
 * @date 2026-07-06
 */
public class NursingPlan extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 计划ID */
    private Long id;

    /** 计划名称 */
    private String planName;

    /** 计划状态（0正常 1停用） */
    private String status;

    /** 删除标志（0代表存在 2代表删除） */
    private String delFlag;

    // ====== getter/setter ======

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("planName", getPlanName())
            .append("status", getStatus())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
```

**DTO 实体类模板：**

```java
package com.xhzb.nursing.domain.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 护理计划请求DTO
 *
 * @author songyu
 */
@Data
public class NursingPlanDto {

    /** 计划ID（修改时传入） */
    private Long id;

    /** 计划名称 */
    @NotBlank(message = "计划名称不能为空")
    private String planName;

    /** 计划状态 */
    private String status;
}
```

**VO 实体类模板：**

```java
package com.xhzb.nursing.domain.vo;

import lombok.Data;

/**
 * 护理计划下拉选择VO
 *
 * @author songyu
 */
@Data
public class NursingPlanVo {

    /** 计划名称（下拉显示） */
    private String label;

    /** 计划ID（下拉值） */
    private String value;
}
```

---

## 四、框架注解规范

### 4.1 Controller层

- `@RestController` + `@RequestMapping("/模块/功能")`
- 继承 `com.xhzb.common.core.controller.BaseController`（获取 `success()`、`error()`、`toAjax()`、`startPage()`、`getDataTable()` 等便捷方法）
- 依赖注入使用 `@Autowired`（字段注入）

**权限注解**（按需添加）：

```java
@PreAuthorize("@ss.hasPermi('模块:功能:操作')")
// 例如：
@PreAuthorize("@ss.hasPermi('nursing:plan:list')")    // 查询列表
@PreAuthorize("@ss.hasPermi('nursing:plan:add')")     // 新增
@PreAuthorize("@ss.hasPermi('nursing:plan:edit')")    // 修改
@PreAuthorize("@ss.hasPermi('nursing:plan:remove')")  // 删除
```

**操作日志**：当操作涉及数据变更时，添加：

```java
@Log(title = "护理计划管理", businessType = BusinessType.INSERT)  // 新增
@Log(title = "护理计划管理", businessType = BusinessType.UPDATE)  // 修改
@Log(title = "护理计划管理", businessType = BusinessType.DELETE)  // 删除
```

**参数校验**：

```java
public AjaxResult add(@Validated @RequestBody XxxDto dto)
```

### 4.2 Service层

- 实现类使用 `@Service` 注解
- 依赖注入使用 `@Autowired`（字段注入）
- **复杂业务逻辑必须添加中文注释**，说明业务规则和处理流程
- 涉及多表写操作（新增/修改/删除跨多张表）的方法，添加 `@Transactional(rollbackFor = Exception.class)` 注解
- 需要数据权限控制的方法，在 Service 实现类方法上添加 `@DataScope` 注解
- 优先使用框架提供的便捷方法（如 PageHelper 分页），简单查询可直接用 MyBatis `@Select` 注解，复杂SQL使用 XML 映射

### 4.3 Mapper层

- 接口无需再添加 `@Repository` 或 `@Mapper`（启动类已配置 `@MapperScan`）
- 多参数方法使用 `@Param` 注解传参
- 小型单表查询可用 `@Select` 注解简化
- 复杂查询/关联查询使用 XML 映射文件（位置：`resources/mapper/模块名/XxxMapper.xml`）

---

## 五、接口返回规范

### 5.1 统一响应类（强制）

所有接口必须使用项目统一响应类封装结果：

| 场景 | 响应类型 | 获取方式 |
|------|---------|---------|
| 普通增删改 | `AjaxResult` | `toAjax(result)` 或 `success()` / `error()` |
| 单条/多条查询 | `AjaxResult` | `success(data)` |
| 分页列表 | `TableDataInfo` | `startPage()` + `getDataTable(list)` |

两个响应类位置：
- `com.xhzb.common.core.domain.AjaxResult`
- `com.xhzb.common.core.page.TableDataInfo`

### 5.2 Controller 标准写法

```java
@RestController
@RequestMapping("/nursing/plan")
public class NursingPlanController extends BaseController {

    @Autowired
    private INursingPlanService nursingPlanService;

    /**
     * 查询护理计划列表（分页）
     */
    @PreAuthorize("@ss.hasPermi('nursing:plan:list')")
    @GetMapping("/list")
    public TableDataInfo list(NursingPlan nursingPlan) {
        startPage();                                      // 开启分页
        List<NursingPlan> list = nursingPlanService.selectNursingPlanList(nursingPlan);
        return getDataTable(list);                        // 返回分页数据
    }

    /**
     * 查询所有护理计划（不分页，用于下拉选择等场景）
     */
    @GetMapping("/all")
    public AjaxResult listAll() {
        List<NursingPlanVo> list = nursingPlanService.selectAll();
        return success(list);
    }

    /**
     * 获取护理计划详情
     */
    @PreAuthorize("@ss.hasPermi('nursing:plan:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(nursingPlanService.selectNursingPlanById(id));
    }

    /**
     * 新增护理计划
     */
    @PreAuthorize("@ss.hasPermi('nursing:plan:add')")
    @Log(title = "护理计划管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody NursingPlanDto dto) {
        return toAjax(nursingPlanService.insertNursingPlan(dto));
    }

    /**
     * 修改护理计划
     */
    @PreAuthorize("@ss.hasPermi('nursing:plan:edit')")
    @Log(title = "护理计划管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody NursingPlanDto dto) {
        return toAjax(nursingPlanService.updateNursingPlan(dto));
    }

    /**
     * 删除护理计划
     */
    @PreAuthorize("@ss.hasPermi('nursing:plan:remove')")
    @Log(title = "护理计划管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(nursingPlanService.deleteNursingPlanByIds(ids));
    }
}
```

---

## 六、SQL与表规范

### 6.1 命名与字段规范

- 表名、字段名**严格使用小写下划线**（snake_case），与 `sql/` 目录脚本保持一致
- 表名格式：`模块前缀_业务名`（如 `nursing_plan`、`nursing_project_plan`）
- 字段类型参考现有表脚本：
  - 主键/ID：`bigint(20) not null auto_increment`
  - 字符串：`varchar(N)` 并指定合适长度
  - 长文本：`text`
  - 日期时间：`datetime`
  - 金额/小数：`decimal(M,D)`
  - 开关/状态标志：`char(1)` 或 `int`

### 6.2 Mapper XML 编写规范

XML 文件路径：`模块名/src/main/resources/mapper/业务名/XxxMapper.xml`

```xml
<?xml version="1.0" encoding="UTF-8" ?>
<!DOCTYPE mapper
PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
"http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.xhzb.nursing.mapper.NursingPlanMapper">

    <!-- 公用字段复用 -->
    <sql id="selectNursingPlanVo">
        select id, plan_name, plan_content, start_date, end_date,
               status, del_flag, create_by, create_time, update_by, update_time, remark
        from nursing_plan
    </sql>

    <!-- 查询列表 -->
    <select id="selectNursingPlanList" parameterType="NursingPlan" resultMap="NursingPlanResult">
        <include refid="selectNursingPlanVo"/>
        <where>
            <if test="planName != null and planName != ''">
                and plan_name like concat('%', #{planName}, '%')
            </if>
            <if test="status != null and status != ''">
                and status = #{status}
            </if>
            and del_flag = '0'
        </where>
        order by create_time desc
    </select>

    <!-- 按ID查询 -->
    <select id="selectNursingPlanById" parameterType="Long" resultMap="NursingPlanResult">
        <include refid="selectNursingPlanVo"/>
        where id = #{id}
    </select>

    <!-- 新增 -->
    <insert id="insertNursingPlan" parameterType="NursingPlan" useGeneratedKeys="true" keyProperty="id">
        insert into nursing_plan (
            plan_name, plan_content, start_date, end_date,
            status, del_flag, create_by, create_time, remark
        ) values (
            #{planName}, #{planContent}, #{startDate}, #{endDate},
            #{status}, '0', #{createBy}, sysdate(), #{remark}
        )
    </insert>

    <!-- 修改 -->
    <update id="updateNursingPlan" parameterType="NursingPlan">
        update nursing_plan
        <set>
            <if test="planName != null and planName != ''">plan_name = #{planName},</if>
            <if test="planContent != null">plan_content = #{planContent},</if>
            <if test="startDate != null">start_date = #{startDate},</if>
            <if test="endDate != null">end_date = #{endDate},</if>
            <if test="status != null">status = #{status},</if>
            update_by = #{updateBy},
            update_time = sysdate()
        </set>
        where id = #{id}
    </update>

    <!-- 删除（逻辑删除） -->
    <delete id="deleteNursingPlanByIds">
        update nursing_plan set del_flag = '2' where id in
        <foreach collection="array" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
    </delete>

</mapper>
```

**注意事项：**
- 查询条件使用 `<where>` + `<if>` 拼接动态SQL
- **删除操作使用逻辑删除**（`del_flag = '2'`），不走物理删除
- 分页查询**不要写 `limit`**，由 PageHelper 自动处理
- 新增时 `del_flag` 默认 `'0'`，`create_time` / `update_time` 用 `sysdate()`

---

## 七、代码风格规范

### 7.1 命名规范

| 元素 | 规范 | 示例 |
|------|------|------|
| 类名 | 大驼峰（PascalCase） | `NursingPlanController` |
| 方法名 | 小驼峰（camelCase） | `selectNursingPlanList` |
| 变量名 | 小驼峰 | `nursingPlanService` |
| 包名 | 全小写 | `com.xhzb.nursing.service` |
| 常量 | 全大写，下划线分隔 | `CACHE_KEY_PREFIX` |

### 7.2 注释规范

- **方法注释**：每个公共方法添加 Javadoc 注释，说明方法功能
- **复杂业务逻辑**：添加中文行内注释，解释"为什么这么做"而非"做了什么"
- **字段注释**：使用 `/** 字段说明 */` 格式

### 7.3 异常处理（重要）

- **优先使用项目自定义异常**：
  - 通用业务异常：`ServiceException`（`throw new ServiceException("错误提示信息");`）
  - 文件相关：`FileException` 及其子类
  - 用户相关：`UserException` 及其子类
- **禁止**随意抛出原生 `RuntimeException` 或 `Exception`
- 全局异常处理器 `com.xhzb.framework.web.exception.GlobalExceptionHandler` 会统一捕获这些异常并返回 `AjaxResult`

```java
// ✅ 正确做法
if (nursingPlan == null) {
    throw new ServiceException("护理计划不存在");
}

// ❌ 错误做法
if (nursingPlan == null) {
    throw new RuntimeException("护理计划不存在");
}
```

### 7.4 Service层业务代码风格

```java
@Service
public class NursingPlanServiceImpl implements INursingPlanService {

    @Autowired
    private NursingPlanMapper nursingPlanMapper;

    /**
     * 查询护理计划列表
     */
    @Override
    public List<NursingPlan> selectNursingPlanList(NursingPlan nursingPlan) {
        return nursingPlanMapper.selectNursingPlanList(nursingPlan);
    }

    /**
     * 新增护理计划
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertNursingPlan(NursingPlanDto dto) {
        // 1. 业务校验：检查计划名称是否重复
        NursingPlan exist = nursingPlanMapper.selectNursingPlanByName(dto.getPlanName());
        if (exist != null) {
            throw new ServiceException("计划名称已存在，请更换");
        }

        // 2. DTO转换为实体
        NursingPlan plan = new NursingPlan();
        BeanUtils.copyProperties(dto, plan);
        plan.setCreateBy(SecurityUtils.getUsername());
        plan.setCreateTime(DateUtils.getNowDate());

        // 3. 插入数据库
        return nursingPlanMapper.insertNursingPlan(plan);
    }
}
```

### 7.5 导入依赖规范

优先使用项目已有的工具类：
- 用户信息：`com.xhzb.common.utils.SecurityUtils`
- 日期时间：`com.xhzb.common.utils.DateUtils`
- Bean 拷贝：`org.springframework.beans.BeanUtils`
- 字符串处理：`com.xhzb.common.utils.StringUtils`
- ID 生成：`com.xhzb.common.utils.uuid.IdUtils`

---

## 八、完整开发流程指导

当接到一个新功能开发需求时，按以下顺序进行：

1. **查表结构** → 从 `sql/` 目录脚本确认相关数据表是否存在
2. **创建/确认实体类** → Domain实体、DTO（有入参需求时）、VO（有特殊返回时）
3. **编写 Mapper** → Mapper接口 + XML映射文件
4. **编写 Service** → 接口 IXxxService + 实现 XxxServiceImpl，编写核心业务逻辑
5. **编写 Controller** → 继承 BaseController，调用 Service，返回统一响应
6. **添加权限** → 按需在Controller方法上添加 `@PreAuthorize` 注解
7. **编写建表SQL** → 如果新建了表，将建表语句追加到 `sql/` 目录
