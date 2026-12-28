package com.mylabflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mylabflow.entity.Lab;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface LabMapper extends BaseMapper<Lab> {

    @Select("SELECT * FROM lab WHERE id = #{id} FOR UPDATE")
    Lab selectByIdForUpdate(@Param("id") Long id);
}