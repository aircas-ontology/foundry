package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.ontology.model.param.SpaceOwnerUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.SpacePermissionUpdateParam;
import com.aircas.ptr.foundry.ontology.model.vo.PermissionSpaceVO;
import com.aircas.ptr.foundry.ontology.model.vo.CurrentSpacePermissionVO;
import com.aircas.ptr.foundry.ontology.model.vo.SpacePermissionVO;

import java.util.List;

public interface SpacePermissionService {

    List<PermissionSpaceVO> listManagedSpaces();

    List<SpacePermissionVO> listSpaceUsers(Integer spaceId);

    SpacePermissionVO getPermission(Integer spaceId, Integer userId);

    CurrentSpacePermissionVO getCurrentPermission(Integer spaceId);

    void updatePermission(Integer spaceId, Integer userId, SpacePermissionUpdateParam param);

    void deletePermission(Integer spaceId, Integer userId);

    List<Integer> listOwners(Integer spaceId);

    void replaceOwners(Integer spaceId, SpaceOwnerUpdateParam param);
}
