package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.param.SpacePermissionUpdateParam;
import com.aircas.ptr.foundry.ontology.model.vo.PermissionSpaceVO;
import com.aircas.ptr.foundry.ontology.model.vo.CurrentSpacePermissionVO;
import com.aircas.ptr.foundry.ontology.model.vo.SpacePermissionVO;

import java.util.List;

public interface SpacePermissionService {

    List<PermissionSpaceVO> listManagedSpaces(Integer spaceId, String displayName, String apiName, Integer type);

    List<SpacePermissionVO> listSpaceUsers(Integer spaceId, String username, String userType, String roleCode);

    SpacePermissionVO getPermission(Integer spaceId, Integer userId);

    CurrentSpacePermissionVO getCurrentPermission(Integer spaceId);

    void updatePermission(Integer spaceId, Integer userId, SpacePermissionUpdateParam param);

    void deletePermission(Integer spaceId, Integer userId);
}
