package com.ennedibank.interceptor;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Aspect AOP pour le logging automatique de toutes les méthodes des services
 * Journalise les entrées, sorties et erreurs de chaque appel de service
 */
@Aspect
@Component
@Slf4j
public class LoggingAspect {

    /**
     * Pointcut : toutes les méthodes dans les packages service et controller
     */
    @Pointcut("within(com.ennedibank.service..*) || within(com.ennedibank.controller..*)")
    public void applicationBeans() {}

    /**
     * Log automatique autour de chaque méthode de service/controller
     * Enregistre le temps d'exécution, les arguments et le résultat
     */
    @Around("applicationBeans()")
    public Object logAround(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        String className = joinPoint.getSignature().getDeclaringTypeName();
        String methodName = joinPoint.getSignature().getName();

        // Log de l'entrée (uniquement pour les services, pas les controllers pour éviter le bruit)
        if (className.contains(".service.")) {
            log.debug("→ {}.{}() appelée avec : {}",
                getShortClassName(className),
                methodName,
                Arrays.toString(joinPoint.getArgs())
            );
        }

        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Exception ex) {
            log.error("✗ ERREUR dans {}.{}() — {} : {}",
                getShortClassName(className), methodName,
                ex.getClass().getSimpleName(), ex.getMessage()
            );
            throw ex;
        }

        long duration = System.currentTimeMillis() - startTime;

        // Log de sortie avec durée d'exécution
        if (className.contains(".service.")) {
            log.debug("← {}.{}() terminée en {}ms",
                getShortClassName(className), methodName, duration
            );
        }

        // Alerter si une méthode prend trop de temps (> 2 secondes)
        if (duration > 2000) {
            log.warn("⚠ PERFORMANCE : {}.{}() a pris {}ms (seuil: 2000ms)",
                getShortClassName(className), methodName, duration
            );
        }

        return result;
    }

    /**
     * Log des exceptions levées dans les controllers
     */
    @AfterThrowing(pointcut = "within(com.ennedibank.controller..*)", throwing = "ex")
    public void logControllerException(JoinPoint joinPoint, Exception ex) {
        log.error("✗ Exception dans {}.{}() : {}",
            joinPoint.getSignature().getDeclaringTypeName(),
            joinPoint.getSignature().getName(),
            ex.getMessage()
        );
    }

    private String getShortClassName(String fullClassName) {
        String[] parts = fullClassName.split("\\.");
        return parts[parts.length - 1];
    }
}
