package com.imagevault.backend.model.dto.user;


import lombok.Data;

/**
 * 更新用户请求
 */
@Data
public class UserUpdateRequest {
    /**
     * id
     */
    private Long id;
    /**
     * 用户昵称
     */
    private String userName;
    /**
     * 用户头像
     */
    private String userAvatar;
    /**
     * 用户简介
     */
    private String userProfile;

    private static final long serialVersionUID = 1L;
}
