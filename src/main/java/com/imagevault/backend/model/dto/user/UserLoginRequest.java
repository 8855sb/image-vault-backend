package com.imagevault.backend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

@Data
public class UserLoginRequest implements Serializable {
    public static final long serialVersionUID = 3191241716373120793L;
    /**
     * 账号
     */

    private String userAccount;

    /**
     * 密码
     */
    private String userPassword;


}
