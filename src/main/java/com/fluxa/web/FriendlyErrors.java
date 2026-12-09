package com.fluxa.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.net.URI;
import java.time.format.DateTimeParseException;

/**
 * Turns a bad form value into a message on the page the user came from,
 * instead of a 500 error page.
 */
@ControllerAdvice(assignableTypes = AppController.class)
public class FriendlyErrors {

    private static final Logger log = LoggerFactory.getLogger(FriendlyErrors.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public String badValue(IllegalArgumentException ex, HttpServletRequest request) {
        return back(request, ex.getMessage());
    }

    @ExceptionHandler({DateTimeParseException.class, NumberFormatException.class,
            MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public String badFormat(Exception ex, HttpServletRequest request) {
        return back(request, "Some of the details were not in the right format. Check the dates, times and numbers and try again.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String conflict(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Data conflict on {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return back(request, "This record is linked to other records, so the change was not saved.");
    }

    private String back(HttpServletRequest request, String message) {
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("error", message);
        return "redirect:" + safeReturnPath(request.getHeader("Referer"));
    }

    /** Only ever redirect back inside the app, never to another site. */
    static String safeReturnPath(String referer) {
        if (referer == null) return "/app";
        try {
            URI uri = URI.create(referer);
            String path = uri.getRawPath();
            if (path == null || !path.startsWith("/app") || path.contains("//")) return "/app";
            return uri.getRawQuery() == null ? path : path + "?" + uri.getRawQuery();
        } catch (IllegalArgumentException e) {
            return "/app";
        }
    }
}
