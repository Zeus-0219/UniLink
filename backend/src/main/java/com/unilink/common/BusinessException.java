package com.unilink.common;

/**
 * 业务异常：携带面向用户的中文提示信息
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
