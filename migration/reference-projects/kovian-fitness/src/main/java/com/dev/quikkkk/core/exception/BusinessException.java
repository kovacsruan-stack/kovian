package com.dev.quikkkk.core.exception;

import com.dev.quikkkk.core.enums.ErrorCode;

public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    private final Object[] args;

    public BusinessException(ErrorCode errorCode, Object... args) {
        super(getFormatterMessage(errorCode, args));
        this.errorCode = errorCode;
        this.args = args;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public Object[] getArgs() {
        return args;
    }

    private static String getFormatterMessage(ErrorCode errorCode, Object[] args) {
        if (args != null && args.length > 0) return String.format(errorCode.getDefaultMessage(), args);
        return errorCode.getDefaultMessage();
    }
}
