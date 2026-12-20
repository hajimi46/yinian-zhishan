package cn.yinian.admin.security;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Set;

/** Authenticated admin principal stored in ThreadLocal for the current request. */
@Data
@AllArgsConstructor
public class LoginUser {
    private Long id;
    private String username;
    private String realName;
    private Set<String> permissions;
    private Set<Long> roleIds;
    private boolean superAdmin;
}
