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

    /**
     * 只拦截真正的 Spring MVC 控制器和 MCP Tool。
     *
     * <p>不能使用整个 {@code controller..} 包作为切点，因为参数校验器也位于该包下，
     * 例如 {@code DatasourceValidator#isValid} 会被误记成业务操作日志。</p>
     */
    @Around("@within(org.springframework.web.bind.annotation.RestController)"
            + " || @within(org.springframework.stereotype.Controller)"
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
