---
name: foundry-action-management
description: 查询、创建、测试、发布、执行和调度 Foundry 对象行为，并维护行为与函数、对象属性的参数映射。用户提到行为、动作、实例操作、规则树或定时调度时使用。
---

# Foundry 行为管理

行为是挂载到对象/实例上的业务动作，函数是被行为调用的算子。不要把两者混为一体。

## 工具路由

- 查询：`queryActions`；对象下分页：`pageGetActionByOntologyId`；详情：`getActionByApi`。
- 创建/修改：`createAction`、`updateAction`。
- 测试：`testAction`；发布/下线：`publishAction`、`unpublishAction`。
- 执行：通用 `executeAction`；对具体实例可用 `executeEntityAction`。
- 规则树：`getTreeDefs`、`testTree`、`executeTree`、`executeTreeBatch`。
- 调度：`createScheduling`、`updateScheduling`、`listScheduling`、`startScheduling`、`stopScheduling`、`getSchedulingResult`。

## 流程

1. 定位空间、对象和目标函数版本，确认函数已存在且参数定义完整。
2. 根据对象属性详情建立输入映射；名称相似不能作为自动绑定依据，必须校验类型。
3. 创建或修改后先取行为详情，再用代表性实例测试。
4. 测试通过且用户确认后发布；执行前确认目标实例和副作用。
5. 调度创建后默认不要擅自启动；启动、停止、批量执行均需用户明确指令。

删除、下线、规则树批量执行和调度启停属于有副作用操作。执行前展示行为 API、对象、实例范围、函数版本和计划动作。

