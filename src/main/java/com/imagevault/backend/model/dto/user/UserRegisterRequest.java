package com.imagevault.backend.model.dto.user;

/**
 * dto包是用来接收前端传来的请求，或者在server层中间的一些数据
 */

import lombok.Data;

import java.io.Serializable;

/**
 * 用户注册请求
 */

@Data
public class UserRegisterRequest implements Serializable {

    private static final long serialVersionUID = 8735650154179439661L;

    /**
     * 账号
     */
    private String userAccount;

    /**
     * 密码
     */
    private String userPassword;

    /**
     * 确认密码
     */
    private String checkPassword;


}
