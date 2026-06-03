package com.imagevault.backend.exception;


/**
 * 异常处理工具类
 */
public class ThrowUtils {


    //这叫函数的重载

    /**
     * 条件成立抛异常
     *
     * @param condition
     * @param runtimeException
     */
    public static void throwIf(boolean condition, RuntimeException runtimeException) {
        if (condition) {
            throw runtimeException;
        }
    }

    /**
     * 条件成立抛异常
     *
     * @param condition 条件
     * @param errorCode 错误码
     */
    public static void throwIf(boolean condition, ErrorCode errorCode) {
//        if(condition){
//            throw new BusinessException(errorCode);
//        }
        throwIf(condition, new BusinessException(errorCode));
    }


    /**
     * 条件成立抛异常
     *
     * @param condition 条件
     * @param errorCode 错误码
     * @param message   错误信息
     */
    public static void throwIf(boolean condition, ErrorCode errorCode, String message) {
//        if(condition){
//            throw new BusinessException(errorCode, message);
//        }
        throwIf(condition, new BusinessException(errorCode));
    }


}
