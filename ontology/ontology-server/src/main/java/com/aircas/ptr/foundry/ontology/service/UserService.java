package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.dto.JwtDTO;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserPasswordParam;
import com.aircas.ptr.foundry.ontology.model.param.AdminUserUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.UserCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.UserLoginParam;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.model.vo.AdminUserVO;
import com.aircas.ptr.foundry.ontology.model.vo.UserAssignableRoleVO;
import com.aircas.ptr.foundry.ontology.model.vo.UserLoginDataVO;
import com.baomidou.mybatisplus.spring.service.IService;

import jakarta.validation.Valid;
import java.util.List;

public interface UserService extends IService<User> {

    JwtDTO login(@Valid UserLoginParam param);

    UserLoginDataVO loginData(String username);

    void create(@Valid UserCreateParam param);

    List<AdminUserVO> adminList(String username, String userType, Integer spaceId, String roleCode);

    AdminUserVO adminDetail(Integer userId);

    List<UserAssignableRoleVO> assignableRoles(String userType);

    AdminUserVO adminCreate(@Valid AdminUserCreateParam param);

    void adminUpdate(Integer userId, @Valid AdminUserUpdateParam param);

    void adminDelete(Integer userId);

    void resetPassword(Integer userId, @Valid AdminUserPasswordParam param);

    void changeOwnPassword(String oldPassword, String newPassword);
}
