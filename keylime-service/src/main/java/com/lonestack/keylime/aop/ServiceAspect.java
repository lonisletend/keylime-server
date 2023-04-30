package com.lonestack.keylime.aop;

import com.alibaba.fastjson.JSON;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.exception.BizException;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
public class ServiceAspect {

    @Pointcut("execution (* com.lonestack.keylime.service..*.*(..))")
    public void pointcut() {}

    @Around("pointcut()")
    public Object around(ProceedingJoinPoint joinPoint) {

        try {
            String method = joinPoint.getSignature().getDeclaringTypeName() + joinPoint.getSignature().getName();
            log.info("Aspect execute method: {}, args: {}", method, JSON.toJSONString(joinPoint.getArgs()));
            return joinPoint.proceed();
        } catch (BizException e) {
            log.error("BizException error: ", e);
            return new Result<>(e.getCode(), e.getMessage());
        } catch (Throwable t) {
            log.error("Throwable error: ", t);
            return new Result<>(ErrorEnum.UNKNOWN_EXCEPTION.getCode(), ErrorEnum.UNKNOWN_EXCEPTION.getMessage() + t.getMessage());
        }

    }


}
