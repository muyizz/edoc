package com.edoc.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.edoc.file.entity.FileInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface FileInfoMapper extends BaseMapper<FileInfo> {

    @Update("UPDATE file_info SET deleted_at = NULL WHERE id = #{id}")
    void restoreById(String id);
}
