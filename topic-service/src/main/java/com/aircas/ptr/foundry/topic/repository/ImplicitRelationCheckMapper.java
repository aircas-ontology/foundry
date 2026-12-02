package com.aircas.ptr.foundry.topic.repository;

import com.aircas.ptr.foundry.topic.model.po.ImplicitRelationCheck;
import com.aircas.ptr.foundry.topic.model.vo.ImplicitRelationCheckPageVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ImplicitRelationCheckMapper extends BaseMapper<ImplicitRelationCheck> {

    IPage<ImplicitRelationCheckPageVO> pageData(IPage<?> page,
                                                @Param("keyword") String keyword,
                                                @Param("ignoredStatus") Integer ignoredStatus,
                                                @Param("deletedFlag") Integer deletedFlag);
}
