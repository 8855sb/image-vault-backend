package com.imagevault.backend.manager.websocket;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.imagevault.backend.manager.auth.SpaceUserAuthManager;
import com.imagevault.backend.manager.auth.model.SpaceUserPermissionConstant;
import com.imagevault.backend.model.entity.Picture;
import com.imagevault.backend.model.entity.Space;
import com.imagevault.backend.model.entity.User;
import com.imagevault.backend.model.enums.SpaceTypeEnum;
import com.imagevault.backend.service.PictureService;
import com.imagevault.backend.service.SpaceService;
import com.imagevault.backend.service.UserService;
import groovyjarjarantlr4.v4.runtime.misc.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;


/**
 * WebSocket 拦截器，建立连接前要先校验
 */
@Slf4j
@Component
public class WsHandshakeInterceptor implements HandshakeInterceptor {

    @Resource
    private UserService userService;
    @Resource
    private PictureService pictureService;
    @Resource
    private SpaceService spaceService;
    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;




    @Override
    public boolean beforeHandshake( @NotNull ServerHttpRequest request, @NotNull ServerHttpResponse response, @NotNull WebSocketHandler wsHandler,@NotNull Map<String, Object> attributes) throws Exception {
        if(request instanceof ServerHttpRequest){
            HttpServletRequest httpServletRequest = ((ServletServerHttpRequest) request).getServletRequest();
            //获取请求参数
            String pictureId = httpServletRequest.getParameter("pictureId");
            if(StrUtil.isBlank(pictureId)){
                log.error("缺少图片参数，拒绝握手");
                return false;
            }
            User loginUser = userService.getLoginUser(httpServletRequest);
            if(ObjUtil.isEmpty(loginUser)){
                log.error("用户未登录，拒绝握手");
                return false;
            }
            //校验用户是否有该图片的权限
            Picture picture = pictureService.getById(pictureId);
            if(picture == null){
                log.error("图片不存在，拒绝握手");
                return false;
            }
            Long spaceId = picture.getSpaceId();
            Space space = null;
            if(spaceId != null){
                space = spaceService.getById(spaceId);
                if(space == null){
                    log.error("空间不存在，拒绝握手");
                    return false;
                }
                if(space.getSpaceType() != SpaceTypeEnum.TEAM.getValue()){
                    log.info("非团队空间，拒绝握手");
                    return false;
                }
            }
            List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
            if(!permissionList.contains(SpaceUserPermissionConstant.PICTURE_EDIT)){
                log.error("用户无图片编辑权限，拒绝握手");
                return false;
            }

            //设置 attributes
            attributes.put("user", loginUser);
            attributes.put("userId", loginUser.getId());
            attributes.put("pictureId",Long.valueOf(pictureId)); //记得转换为Long类型
        }
        return true;

    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Exception exception) {

    }
}
