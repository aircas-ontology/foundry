package com.aircas.ptr.foundry.ontology.intercepter;

import com.aircas.ptr.foundry.ontology.context.OntologyLogContext;
import com.aircas.ptr.foundry.ontology.service.OntologyLogService;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * 统一在业务入口结束后记录已经触发写权限校验的操作。
 * 权限资源由 AuthorizationService 写入请求上下文，参数由本切面从实际方法参数中提取。
 */
@Aspect
@Component
@RequiredArgsConstructor
public class OntologyLogAspect {

    private final OntologyLogService ontologyLogService;

    @Around("execution(* com.aircas.ptr.foundry.ontology.controller..*(..))"
            + " || @annotation(org.springframework.ai.tool.annotation.Tool)")
    public Object record(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        Throwable failure = null;
        try {
            return joinPoint.proceed();
        } catch (Throwable throwable) {
            failure = throwable;
            throw throwable;
        } finally {
            OntologyLogContext.Marker marker = OntologyLogContext.get();
            if (marker != null) {
                ontologyLogService.record(joinPoint, marker, failure,
                        System.currentTimeMillis() - start);
            }
        }
    }
}
