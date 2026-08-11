package com.campus.market.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface RbacMapper {
    @Select("SELECT DISTINCT r.code FROM `role` r JOIN user_role ur ON ur.role_id=r.id WHERE ur.user_id=#{userId} AND r.status=1")
    List<String> findRoleCodes(@Param("userId") Long userId);
    @Select("SELECT DISTINCT p.code FROM permission p JOIN role_permission rp ON rp.permission_id=p.id JOIN user_role ur ON ur.role_id=rp.role_id WHERE ur.user_id=#{userId}")
    List<String> findPermissionCodes(@Param("userId") Long userId);
    @Insert("INSERT INTO user_role(id,user_id,role_id,create_time) SELECT #{id},#{userId},r.id,CURRENT_TIMESTAMP FROM `role` r WHERE r.code=#{roleCode} AND NOT EXISTS (SELECT 1 FROM user_role ur WHERE ur.user_id=#{userId} AND ur.role_id=r.id)")
    int assignRole(@Param("id") Long id,@Param("userId") Long userId,@Param("roleCode") String roleCode);
}
