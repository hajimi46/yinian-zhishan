package cn.yinian.admin.util;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;

/** Activity status state machine: draft -> published -> ongoing -> finished; any -> cancelled. */
public final class ActivityStatusMachine {

    public static final String DRAFT = "draft";
    public static final String PUBLISHED = "published";
    public static final String ONGOING = "ongoing";
    public static final String FINISHED = "finished";
    public static final String CANCELLED = "cancelled";

    private ActivityStatusMachine() {}

    /** Validate a manual transition; throw BizException on illegal transition. */
    public static void assertTransition(String from, String to) {
        if (from == null || to == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "状态不能为空");
        }
        if (from.equals(to)) {
            return;
        }
        boolean legal = switch (from) {
            case DRAFT -> to.equals(PUBLISHED) || to.equals(CANCELLED);
            case PUBLISHED -> to.equals(ONGOING) || to.equals(FINISHED) || to.equals(CANCELLED);
            case ONGOING -> to.equals(FINISHED) || to.equals(CANCELLED);
            case FINISHED -> false;
            case CANCELLED -> false;
            default -> false;
        };
        if (!legal) {
            throw new BizException(ErrorCode.BAD_REQUEST,
                    "非法状态流转: " + from + " -> " + to);
        }
    }

    /** True if the given status allows editing (only draft, or published for limited fields). */
    public static boolean editable(String status) {
        return DRAFT.equals(status) || PUBLISHED.equals(status);
    }
}
