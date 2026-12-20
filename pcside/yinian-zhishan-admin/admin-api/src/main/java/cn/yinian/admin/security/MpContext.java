package cn.yinian.admin.security;

/** 小程序当前登录志愿者上下文（与后台 UserContext 完全隔离）。 */
public final class MpContext {
    private static final ThreadLocal<MpUser> HOLDER = new ThreadLocal<>();

    private MpContext() {}

    public static void set(MpUser u) { HOLDER.set(u); }
    public static MpUser get() { return HOLDER.get(); }
    public static Long volunteerId() {
        MpUser u = HOLDER.get();
        return u == null ? null : u.getVolunteerId();
    }
    public static void clear() { HOLDER.remove(); }

    public static final class MpUser {
        private final Long volunteerId;
        private final String openid;
        private final String name;
        private final String phone;

        public MpUser(Long volunteerId, String openid, String name, String phone) {
            this.volunteerId = volunteerId;
            this.openid = openid;
            this.name = name;
            this.phone = phone;
        }

        public Long getVolunteerId() { return volunteerId; }
        public String getOpenid() { return openid; }
        public String getName() { return name; }
        public String getPhone() { return phone; }
    }
}
