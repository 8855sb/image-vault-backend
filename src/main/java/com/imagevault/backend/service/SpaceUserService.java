package com.imagevault.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.imagevault.backend.model.dto.space.SpaceAddRequest;
import com.imagevault.backend.model.dto.space.SpaceQueryRequest;
import com.imagevault.backend.model.dto.spaceuser.SpaceUserAddRequest;
import com.imagevault.backend.model.dto.spaceuser.SpaceUserQueryRequest;
import com.imagevault.backend.model.entity.Space;
import com.imagevault.backend.model.entity.SpaceUser;
import com.baomidou.mybatisplus.extension.service.IService;
import com.imagevault.backend.model.entity.User;
import com.imagevault.backend.model.vo.SpaceUserVO;
import com.imagevault.backend.model.vo.SpaceVO;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * @author wa
 * @description 针对表【space_user(空间用户关联)】的数据库操作Service
 * @createDate 2026-05-10 02:25:31
 */
public interface SpaceUserService extends IService<SpaceUser> {

    /**
     * 创建空间成员
     *
     * @param spaceUserAddRequest
     * @return
     */
    long addSpaceUser(SpaceUserAddRequest spaceUserAddRequest);


    /**
     * 获取查询空间成员
     *
     * @param spaceUserQueryRequest
     * @return
     */
    QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);

    /**
     * 获取空间成员包装类（单条）
     *
     * @param spaceUser
     * @return
     */
    SpaceUserVO getSpaceUserVO(SpaceUser spaceUser, HttpServletRequest request);


    /**
     * 获取空间成员包装类（列表）
     *
     * @param spaceUserList
     * @return
     */
    List<SpaceUserVO> getSpaceUserVOList(List<SpaceUser> spaceUserList);


    /**
     * 空间成员校验
     *
     * @param spaceUser
     */
    void validSpaceUser(SpaceUser spaceUser, boolean add);


}
