package com.lonestack.keylime.aop;

import com.alibaba.fastjson.JSON;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.exception.BizException;
import io.jsonwebtoken.ExpiredJwtException;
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
            String method = joinPoint.getSignature().getDeclaringTypeName() + "." + joinPoint.getSignature().getName();
            log.info("Aspect execute method: {}, args: {}", method, JSON.toJSONString(joinPoint.getArgs()));
            return joinPoint.proceed();
        } catch (IllegalArgumentException e) {
            log.error("IllegalArgumentException error: ", e);
            return new Result<>(ErrorEnum.ILLEGAL_ARGUMENT.getCode(), e.getMessage());
        } catch (BizException e) {
            log.error("BizException error: ", e);
            return new Result<>(e.getCode(), e.getMessage());
        } catch (ExpiredJwtException e) {
            log.error("ExpiredJwtException error: ", e);
            return new Result<>(ErrorEnum.AUTH_TOKEN_EXPIRED.getCode(), ErrorEnum.AUTH_TOKEN_EXPIRED.getMessage());
        } catch (Exception e) {
            log.error("Exception error: ", e);
            return new Result<>(ErrorEnum.UNKNOWN_EXCEPTION.getCode(), ErrorEnum.UNKNOWN_EXCEPTION.getMessage() + e.getMessage());
        } catch (Throwable t) {
            log.error("Throwable error: ", t);
            return new Result<>(ErrorEnum.UNKNOWN_EXCEPTION.getCode(), ErrorEnum.UNKNOWN_EXCEPTION.getMessage() + t.getMessage());
        }

    }


}
