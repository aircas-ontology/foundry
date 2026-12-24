package com.aircas.ptr.foundry.ontology.service;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.model.po.SysRole;
import com.aircas.ptr.foundry.ontology.model.po.User;
import com.aircas.ptr.foundry.ontology.model.po.UserSpaceRole;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SysRoleMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.UserSpaceRoleMapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ManagedSpaceInheritanceTest {

    @BeforeAll
    static void initMybatisMetadata() {
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, UserSpaceRole.class);
        TableInfoHelper.initTableInfo(assistant, SysRole.class);
        TableInfoHelper.initTableInfo(assistant, OntologySpace.class);
    }

    @Test
    void spaceAdminCanManageDescendantTopicsButNotUnrelatedTopics() {
        AuthorizationService service = mock(AuthorizationService.class, CALLS_REAL_METHODS);
        UserSpaceRoleMapper bindingMapper = mock(UserSpaceRoleMapper.class);
        SysRoleMapper roleMapper = mock(SysRoleMapper.class);
        OntologySpaceMapper spaceMapper = mock(OntologySpaceMapper.class);
        ReflectionTestUtils.setField(service, "userSpaceRoleMapper", bindingMapper);
        ReflectionTestUtils.setField(service, "sysRoleMapper", roleMapper);
        ReflectionTestUtils.setField(service, "spaceMapper", spaceMapper);
        doReturn(User.builder().id(7).build()).when(service).currentUser();
        doReturn(false).when(service).isAdmin(7);
        when(roleMapper.selectOne(any())).thenReturn(SysRole.builder().id(10L)
                .roleCode(AuthorizationService.ROLE_SPACE_ADMIN).build());
        when(bindingMapper.selectList(any())).thenReturn(List.of(
                UserSpaceRole.builder().userId(7).spaceId(12).roleId(10L).build()));
        when(spaceMapper.selectList(any())).thenReturn(List.of(
                OntologySpace.builder().id(13).parentSpaceId(12).build(),
                OntologySpace.builder().id(14).parentSpaceId(13).build(),
                OntologySpace.builder().id(20).parentSpaceId(19).build()));
        when(spaceMapper.selectById(any())).thenAnswer(invocation ->
                OntologySpace.builder().id(invocation.getArgument(0)).build());

        assertEquals(List.of(12, 13, 14), service.managedSpaceIds());
        service.requireSpaceManager(13);
        assertThrows(BusinessException.class, () -> service.requireSpaceManager(20));
    }
}
