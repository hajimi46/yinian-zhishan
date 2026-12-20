package cn.yinian.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
@AllArgsConstructor
public class LoginResponse {
    private String accessToken;
    private String refreshToken;
    private Long userId;
    private String username;
    private String realName;
    private List<MenuNode> menus;
    private Set<String> permissions;
    private boolean superAdmin;

    @Data
    @AllArgsConstructor
    public static class MenuNode {
        private Long id;
        private String name;
        private String code;
        private String path;
        private String icon;
        private String type;
        private Integer sort;
        private List<MenuNode> children;
    }
}
