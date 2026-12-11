package com.wzbc.BeautyMall.Service;

import com.wzbc.BeautyMall.entity.DTO.UserDTO.UserEditDTO;

import com.wzbc.BeautyMall.entity.DTO.UserDTO.UserLoginAndRegDTO;
import com.wzbc.BeautyMall.entity.DTO.UserDTO.UserMsgDTO;
import com.wzbc.BeautyMall.entity.DTO.UserDTO.UserPasswordDTO;
import com.wzbc.BeautyMall.entity.VO.User.UserLoginVO;
import com.wzbc.BeautyMall.entity.VO.User.UserVO;
import com.wzbc.BeautyMall.entity.VO.PageVO;
import java.util.List;

public interface UserService {
    /** 查询用户已启用的角色编码（如 ADMIN、USER），未绑定时返回空列表；用户不存在或禁用时抛出业务异常。 */
    List<String> getUserRoles(Long userId);

    void editUser(Long id, UserEditDTO dto);

    void disableUser(Long operatorId, Long id);

    PageVO<UserVO> pageUsers(int pageNum, int pageSize);

    void RegUser(UserLoginAndRegDTO userLoginAndRegDTO);

    UserLoginVO login(UserLoginAndRegDTO userLoginAndRegDTO);

    void updateUserInfo(Long userId, UserMsgDTO userMsgDTO);

    void updatePassword(Long userId, UserPasswordDTO passwordDTO);
}
