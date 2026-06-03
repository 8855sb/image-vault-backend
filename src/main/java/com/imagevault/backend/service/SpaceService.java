package com.imagevault.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.imagevault.backend.model.dto.space.SpaceAddRequest;
import com.imagevault.backend.model.dto.space.SpaceQueryRequest;
import com.imagevault.backend.model.entity.Space;

import com.baomidou.mybatisplus.extension.service.IService;
import com.imagevault.backend.model.entity.User;
import com.imagevault.backend.model.vo.SpaceVO;

import javax.servlet.http.HttpServletRequest;

/**
 * @author wa
 * @description 针对表【space(空间)】的数据库操作Service
 * @createDate 2026-04-16 17:30:09
 */
public interface SpaceService extends IService<Space> {


    /**
     * 创建空间
     * @param spaceAddRequest
     * @param loginUser
     * @return
     */
    long addSpace(SpaceAddRequest spaceAddRequest, User loginUser);



    /**
     * 获取查询对象
     *
     * @param spaceQueryRequest
     * @return
     */
    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);

    /**
     * 获取空间包装类（单条）
     *
     * @param space
     * @return
     */
    SpaceVO getSpaceVO(Space space, HttpServletRequest request);


    /**
     * 获取空间包装类（分页）
     *
     * @param spacePage
     * @return
     */
    Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request);


    /**
     * 空间校验
     *
     * @param space
     */
    void validSpace(Space space, boolean add);


    /**
     * 根据空间等级填充空间对象
     * @param space
     */
     void fillSpaceBySpaceLevel(Space  space);


    /**
     * 校验空间权限
     *
     * @param loginUser
     * @param space
     */
    void checkSpaceAuth(User loginUser, Space space);
}
