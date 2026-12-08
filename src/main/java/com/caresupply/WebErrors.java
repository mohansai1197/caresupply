package com.caresupply;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@ControllerAdvice
public class WebErrors {
    @ExceptionHandler(BusinessException.class) @ResponseStatus(HttpStatus.CONFLICT)
    String business(BusinessException e,Model model) { model.addAttribute("error",e.getMessage());return "problem"; }
    @ExceptionHandler(AccessDeniedException.class) @ResponseStatus(HttpStatus.FORBIDDEN)
    String denied(Model model) { model.addAttribute("error","Your staff role cannot access this page or perform this action.");return "problem"; }
    @ExceptionHandler({DataIntegrityViolationException.class,ObjectOptimisticLockingFailureException.class}) @ResponseStatus(HttpStatus.CONFLICT)
    String conflict(Model model) { model.addAttribute("error","This record already exists or changed during your action. Refresh the page and check the latest information.");return "problem"; }
    @ExceptionHandler({MethodArgumentTypeMismatchException.class,org.springframework.web.bind.MissingServletRequestParameterException.class}) @ResponseStatus(HttpStatus.BAD_REQUEST)
    String invalid(Model model) { model.addAttribute("error","Some form values are missing or invalid. Return to the form and check your entries.");return "problem"; }
}
