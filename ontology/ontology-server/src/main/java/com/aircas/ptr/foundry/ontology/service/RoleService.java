package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.param.RoleCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.RoleUpdateParam;
import com.aircas.ptr.foundry.ontology.model.po.SysRole;
import com.aircas.ptr.foundry.ontology.model.vo.PermissionVO;
import com.aircas.ptr.foundry.ontology.model.vo.RoleVO;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.List;

public interface RoleService extends IService<SysRole> {
    List<RoleVO> list(String roleType, String roleCode, String roleName);

    RoleVO create(RoleCreateParam param);

    RoleVO update(Long id, RoleUpdateParam param);

    void delete(Long id);

    List<PermissionVO> listPermissions();
}
