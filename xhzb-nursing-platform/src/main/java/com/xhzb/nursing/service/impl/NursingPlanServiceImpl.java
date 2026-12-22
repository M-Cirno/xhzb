package com.xhzb.nursing.service.impl;

import java.util.List;

import com.xhzb.common.exception.base.BaseException;
import com.xhzb.common.utils.DateUtils;
import com.xhzb.common.utils.bean.BeanUtils;
import com.xhzb.nursing.domain.NursingProjectPlan;
import com.xhzb.nursing.domain.dto.NursingPlanDto;
import com.xhzb.nursing.domain.vo.NursingPlanVo;
import com.xhzb.nursing.mapper.NursingProjectPlanMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import com.xhzb.nursing.mapper.NursingPlanMapper;
import com.xhzb.nursing.domain.NursingPlan;
import com.xhzb.nursing.service.INursingPlanService;

/**
 * 护理计划Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-07-15
 */
@Service
public class NursingPlanServiceImpl implements INursingPlanService 
{
    @Autowired
    private NursingPlanMapper nursingPlanMapper;

    @Autowired
    private NursingProjectPlanMapper nursingProjectPlanMapper;

    /**
     * 根据ID查询护理计划详情
     * 先查护理计划主表，再从中间表查询关联的护理项目明细，最后封装返回
     * 
     * @param id 护理计划主键
     * @return 护理计划详情VO
     */
    @Override
    public NursingPlanVo selectNursingPlanById(Long id)
    {
        //1.查询护理计划主表数据
        NursingPlan nursingPlan = nursingPlanMapper.selectNursingPlanById(id);
        if (nursingPlan == null) {
            return null;
        }
        //2.将主表数据拷贝到VO
        NursingPlanVo vo = new NursingPlanVo();
        BeanUtils.copyProperties(nursingPlan, vo);
        //3.根据护理计划id查询中间表关联的护理项目明细
        NursingProjectPlan query = new NursingProjectPlan();
        query.setPlanId(id);
        List<NursingProjectPlan> projectPlans = nursingProjectPlanMapper.selectNursingProjectPlanList(query);
        //4.封装并返回
        vo.setProjectPlans(projectPlans);
        return vo;
    }

    /**
     * 查询护理计划列表
     * 
     * @param nursingPlan 护理计划
     * @return 护理计划
     */
    @Override
    public List<NursingPlan> selectNursingPlanList(NursingPlan nursingPlan)
    {
        return nursingPlanMapper.selectNursingPlanList(nursingPlan);
    }

    /**
     * 新增护理计划
     *
     * @param dto 护理计划
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public int insertNursingPlan(NursingPlanDto dto)
    {
        //1.插入护理计划表数据
        //1.1 将dto封装成NursingPlan
        NursingPlan nursingPlan = new NursingPlan();
        BeanUtils.copyProperties(dto,nursingPlan);
        //1.2 补全数据（接口或前端没有提供的，数据库不能为空）: 创建时间
        nursingPlan.setCreateTime(DateUtils.getNowDate());
        //1.3 插入数据库, 获取插入后的id
        nursingPlanMapper.insertNursingPlan(nursingPlan);
        //nursingPlan插入前没有id，插入后有id

        //2.插入护理计划项目中间表
        //2.0 判断关联的护理项目是否为空
        if(CollectionUtils.isEmpty(dto.getProjectPlans())) { // 利用工具判断为空
            //来到这里，说明没有关联护理项目，弹出友好错误提示
            throw new BaseException("护理计划关联护理项目不能为空");
        }
        //2.1 将List<NursingProjectPlanDto>封装成List<NursingProjectPlan>
        List<NursingProjectPlan> nursingProjectPlans = dto.getProjectPlans().stream().map(nursingPlanProjectDto -> {
            //2.1.1 将每个NursingProjectPlanDto封装成NursingProjectPlan
            NursingProjectPlan nursingProjectPlan = new NursingProjectPlan();
            BeanUtils.copyProperties(nursingPlanProjectDto, nursingProjectPlan);
            //2.1.2 NursingProjectPlan补全数据（plan_id,create_time）
            nursingProjectPlan.setPlanId(nursingPlan.getId());
            nursingProjectPlan.setCreateTime(DateUtils.getNowDate());
            return nursingProjectPlan;
        }).toList();

        //2.2 批量将List<NursingProjectPlan> 插入数据库
        return nursingProjectPlanMapper.batchInsert(nursingProjectPlans);
    }

    /**
     * 修改护理计划
     * 属性拷贝到NursingPlan新对象并修改主表；
     * 若dto中的护理项目列表不为空，先按护理计划id删除中间表旧数据，再重新写入新数据
     * 
     * @param dto 护理计划请求DTO
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public int updateNursingPlan(NursingPlanDto dto)
    {
        //1.将dto属性拷贝到NursingPlan新对象，补全更新时间
        NursingPlan nursingPlan = new NursingPlan();
        BeanUtils.copyProperties(dto, nursingPlan);
        nursingPlan.setUpdateTime(DateUtils.getNowDate());
        //2.修改护理计划主表
        int result = nursingPlanMapper.updateNursingPlan(nursingPlan);
        //3.判断关联的护理项目列表是否为空：为空则只修改护理计划主表
        if (CollectionUtils.isEmpty(dto.getProjectPlans())) {
            return result;
        }
        //4.不为空：先根据护理计划id删除中间表旧数据
        nursingProjectPlanMapper.deleteNursingProjectPlanByPlanId(dto.getId());
        //5.将新的护理项目列表封装成NursingProjectPlan并补全plan_id、create_time
        List<NursingProjectPlan> nursingProjectPlans = dto.getProjectPlans().stream().map(item -> {
            NursingProjectPlan nursingProjectPlan = new NursingProjectPlan();
            BeanUtils.copyProperties(item, nursingProjectPlan);
            nursingProjectPlan.setPlanId(dto.getId());
            nursingProjectPlan.setCreateTime(DateUtils.getNowDate());
            return nursingProjectPlan;
        }).toList();
        //6.批量写入中间表新数据
        nursingProjectPlanMapper.batchInsert(nursingProjectPlans);
        return result;
    }

    /**
     * 批量删除护理计划（同时删除中间表关联数据）
     * 
     * @param ids 需要删除的护理计划主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public int deleteNursingPlanByIds(Long[] ids)
    {
        //1.根据护理计划id集合删除中间表关联数据
        nursingProjectPlanMapper.deleteNursingProjectPlanByPlanIds(ids);
        //2.删除护理计划主表
        return nursingPlanMapper.deleteNursingPlanByIds(ids);
    }

    /**
     * 删除护理计划信息（同时删除中间表关联数据）
     * 
     * @param id 护理计划主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public int deleteNursingPlanById(Long id)
    {
        //1.根据护理计划id删除中间表关联数据
        nursingProjectPlanMapper.deleteNursingProjectPlanByPlanId(id);
        //2.删除护理计划主表
        return nursingPlanMapper.deleteNursingPlanById(id);
    }

    /**
     * 查询所有护理计划（不分页，用于下拉选择等场景）
     * 
     * @return 护理计划集合
     */
    @Override
    public List<NursingPlan> selectAll()
    {
        return nursingPlanMapper.selectAll();
    }
}
