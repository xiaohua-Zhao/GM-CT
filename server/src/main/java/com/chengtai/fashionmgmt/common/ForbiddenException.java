package com.chengtai.fashionmgmt.common;

/** 当前登录员工无权访问指定资源或数据。 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
