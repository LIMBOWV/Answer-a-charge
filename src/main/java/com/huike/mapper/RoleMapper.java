package com.huike.mapper;

import com.huike.entity.Permission;
import com.huike.entity.Role;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface RoleMapper {
    @Select("select * from role")
    List<Role> getAll();

    void save(Role role);

    @Insert("insert into role_permission values(#{roleId},#{permissionIds})")
    void add2Mid(Long roleId, Integer permissionIds);

    @Select("select * from role where id = #{id}")
    Role selectById(Long id);

    @Update("update role set name=#{name}, sn=#{sn} where id=#{id}")
    void update(Role role);

    @Delete("delete from role where id = #{id}")
    void deleteById(Long id);

    @Delete("delete from role_permission where role_id = #{roleId}")
    void deleteMidByRoleId(Long roleId);

    @Select("select permission_id from role_permission where role_id = #{roleId}")
    List<Long> getPermissionIdsByRoleId(Long roleId);

    @Select("select p.* from permission p join role_permission rp on p.id = rp.permission_id where rp.role_id = #{roleId}")
    List<Permission> getPermissionsByRoleId(Long roleId);
}
